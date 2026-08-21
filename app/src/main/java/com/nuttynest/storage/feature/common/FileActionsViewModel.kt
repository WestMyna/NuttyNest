package com.nuttynest.storage.feature.common

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nuttynest.storage.domain.model.FileOperationFailure
import com.nuttynest.storage.domain.model.FileOperationResult
import com.nuttynest.storage.domain.usecase.MoveToHollowUseCase
import com.nuttynest.storage.domain.usecase.ResolveHollowConfirmationUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch

data class DeleteConfirmationRequest(
    val operationId: String,
    val contentUris: List<String>,
    val alreadyCompleted: Int,
)

sealed interface FileActionEvent {
    data class MovedToHollow(val count: Int) : FileActionEvent
    data class Failed(val reason: FileOperationFailure) : FileActionEvent
}

/**
 * Shared coordinator for destructive file actions. Screens only submit stable index IDs;
 * repository and Android system boundaries perform all actual I/O and authorization.
 */
@HiltViewModel
class FileActionsViewModel @Inject constructor(
    private val moveToHollowUseCase: MoveToHollowUseCase,
    private val resolveHollowConfirmation: ResolveHollowConfirmationUseCase,
) : ViewModel() {
    private val confirmationMutable = MutableStateFlow<DeleteConfirmationRequest?>(null)
    val confirmation: StateFlow<DeleteConfirmationRequest?> = confirmationMutable.asStateFlow()

    private val eventsChannel = Channel<FileActionEvent>(Channel.BUFFERED)
    val events = eventsChannel.receiveAsFlow()

    private var operationRunning = false

    fun moveToHollow(ids: Collection<String>, sourceFeature: String) {
        if (ids.isEmpty() || operationRunning) return
        operationRunning = true
        viewModelScope.launch {
            publish(moveToHollowUseCase(ids, sourceFeature))
            if (confirmationMutable.value == null) operationRunning = false
        }
    }

    fun resolveConfirmation(operationId: String, approved: Boolean) {
        val request = confirmationMutable.value?.takeIf { it.operationId == operationId } ?: return
        confirmationMutable.value = null
        viewModelScope.launch {
            when (val result = resolveHollowConfirmation(operationId, approved)) {
                is FileOperationResult.Completed -> {
                    val completed = request.alreadyCompleted + result.succeeded
                    if (completed > 0) eventsChannel.send(FileActionEvent.MovedToHollow(completed))
                }
                is FileOperationResult.Rejected -> eventsChannel.send(FileActionEvent.Failed(result.reason))
                is FileOperationResult.NeedsConfirmation -> publish(result)
            }
            operationRunning = false
        }
    }

    private suspend fun publish(result: FileOperationResult) {
        when (result) {
            is FileOperationResult.Completed -> {
                if (result.succeeded > 0) eventsChannel.send(FileActionEvent.MovedToHollow(result.succeeded))
                else eventsChannel.send(FileActionEvent.Failed(FileOperationFailure.DELETE_FAILED))
            }
            is FileOperationResult.NeedsConfirmation -> {
                confirmationMutable.value = DeleteConfirmationRequest(
                    operationId = result.operationId,
                    contentUris = result.contentUris,
                    alreadyCompleted = result.alreadyCompleted,
                )
            }
            is FileOperationResult.Rejected -> eventsChannel.send(FileActionEvent.Failed(result.reason))
        }
    }
}
