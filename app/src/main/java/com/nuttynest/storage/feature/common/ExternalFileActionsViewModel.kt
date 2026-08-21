package com.nuttynest.storage.feature.common

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nuttynest.storage.domain.model.ExternalFileAction
import com.nuttynest.storage.domain.model.ExternalFileResult
import com.nuttynest.storage.domain.model.FileOperationFailure
import com.nuttynest.storage.domain.model.FileOperationResult
import com.nuttynest.storage.domain.usecase.PrepareExternalFileActionUseCase
import com.nuttynest.storage.domain.usecase.RenameFileUseCase
import com.nuttynest.storage.domain.usecase.ResolveFileMutationUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface ExternalFileEvent {
    data class Open(val action: ExternalFileAction) : ExternalFileEvent
    data class Share(val action: ExternalFileAction) : ExternalFileEvent
    data object Renamed : ExternalFileEvent
    data class Failed(val reason: FileOperationFailure) : ExternalFileEvent
}

@HiltViewModel
class ExternalFileActionsViewModel @Inject constructor(
    private val prepareExternalFileAction: PrepareExternalFileActionUseCase,
    private val renameFile: RenameFileUseCase,
    private val resolveFileMutation: ResolveFileMutationUseCase,
) : ViewModel() {
    private val eventsChannel = Channel<ExternalFileEvent>(Channel.BUFFERED)
    val events = eventsChannel.receiveAsFlow()
    private val confirmationMutable = MutableStateFlow<DeleteConfirmationRequest?>(null)
    val confirmation: StateFlow<DeleteConfirmationRequest?> = confirmationMutable.asStateFlow()

    fun open(fileId: String) = prepare(listOf(fileId), share = false)

    fun share(fileIds: Collection<String>) = prepare(fileIds, share = true)

    fun rename(fileId: String, newName: String) {
        viewModelScope.launch {
            publishRename(renameFile(fileId, newName))
        }
    }

    fun resolveConfirmation(operationId: String, approved: Boolean) {
        if (confirmationMutable.value?.operationId != operationId) return
        confirmationMutable.value = null
        viewModelScope.launch {
            publishRename(resolveFileMutation(operationId, approved))
        }
    }

    private suspend fun publishRename(result: FileOperationResult) {
        when (result) {
            is FileOperationResult.Completed -> eventsChannel.send(ExternalFileEvent.Renamed)
            is FileOperationResult.NeedsConfirmation -> confirmationMutable.value = DeleteConfirmationRequest(
                result.operationId,
                result.contentUris,
                result.alreadyCompleted,
            )
            is FileOperationResult.Rejected -> eventsChannel.send(ExternalFileEvent.Failed(result.reason))
        }
    }

    private fun prepare(fileIds: Collection<String>, share: Boolean) {
        if (fileIds.isEmpty()) return
        viewModelScope.launch {
            when (val result = prepareExternalFileAction(fileIds)) {
                is ExternalFileResult.Ready -> eventsChannel.send(
                    if (share) ExternalFileEvent.Share(result.action) else ExternalFileEvent.Open(result.action),
                )
                is ExternalFileResult.Rejected -> eventsChannel.send(ExternalFileEvent.Failed(result.reason))
            }
        }
    }
}
