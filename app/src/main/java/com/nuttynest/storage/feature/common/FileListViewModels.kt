@file:OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)

package com.nuttynest.storage.feature.common

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.PagingData
import androidx.paging.cachedIn
import com.nuttynest.storage.core.common.MB
import com.nuttynest.storage.domain.model.FileCategory
import com.nuttynest.storage.domain.model.FileQuery
import com.nuttynest.storage.domain.model.IndexedFile
import com.nuttynest.storage.domain.model.ConflictPolicy
import com.nuttynest.storage.domain.model.FileOperationFailure
import com.nuttynest.storage.domain.model.FileOperationResult
import com.nuttynest.storage.domain.model.TransferMode
import com.nuttynest.storage.domain.model.TransferProgress
import com.nuttynest.storage.domain.model.TransferResult
import com.nuttynest.storage.domain.usecase.CreateDirectoryUseCase
import com.nuttynest.storage.domain.usecase.TransferFilesUseCase
import com.nuttynest.storage.domain.usecase.ResolveTransferConfirmationUseCase
import com.nuttynest.storage.domain.usecase.ObserveFilesUseCase
import com.nuttynest.storage.domain.usecase.FindDirectoryUseCase
import com.nuttynest.storage.domain.usecase.GetFilesUseCase
import com.nuttynest.storage.domain.usecase.ObserveStorageSummaryUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.Job
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.receiveAsFlow

data class TransferConfirmationRequest(
    val operationId: String,
    val contentUris: List<String>,
    val alreadyCompleted: Int,
)

sealed interface TransferEvent {
    data class Completed(val succeeded: Int, val skipped: Int, val failed: Int) : TransferEvent
    data object DirectoryCreated : TransferEvent
    data class Failed(val reason: FileOperationFailure) : TransferEvent
    data object Cancelled : TransferEvent
}

@HiltViewModel
class BigFilesViewModel @Inject constructor(
    observeFiles: ObserveFilesUseCase,
) : ViewModel() {
    private val minimumBytes = MutableStateFlow(DEFAULT_MINIMUM_BYTES)
    val files: Flow<PagingData<IndexedFile>> = minimumBytes
        .flatMapLatest { observeFiles(FileQuery.Large(it)) }
        .cachedIn(viewModelScope)

    fun setMinimumBytes(bytes: Long) {
        minimumBytes.value = bytes.coerceAtLeast(DEFAULT_MINIMUM_BYTES)
    }

    companion object {
        const val DEFAULT_MINIMUM_BYTES = 50L * MB
    }
}

@HiltViewModel
class CategoryFilesViewModel @Inject constructor(
    private val observeFiles: ObserveFilesUseCase,
) : ViewModel() {
    private val query = MutableStateFlow(FileQuery.Category(FileCategory.IMAGE))
    val files: Flow<PagingData<IndexedFile>> = query
        .flatMapLatest(observeFiles::invoke)
        .cachedIn(viewModelScope)

    fun setCategory(value: FileCategory) {
        // 分类页的 ViewModel 会在多个 CategoryKey 之间复用。切换分类必须同时清空旧路径筛选，
        // 否则储藏室显示有音频，进入详情却仍按上次的 Camera/Download 路径查询而为空。
        query.value = FileQuery.Category(value)
    }

    fun setPathHint(value: String?) {
        query.value = query.value.copy(pathHint = value)
    }
}

@HiltViewModel
class BrowseFilesViewModel @Inject constructor(
    private val observeFiles: ObserveFilesUseCase,
    private val findDirectory: FindDirectoryUseCase,
) : ViewModel() {
    private val directoryStack = MutableStateFlow<List<IndexedFile>>(emptyList())
    val breadcrumbs: StateFlow<List<IndexedFile>> = directoryStack.asStateFlow()
    val files: Flow<PagingData<IndexedFile>> = directoryStack
        .flatMapLatest { stack ->
            observeFiles(stack.lastOrNull()?.path?.let { FileQuery.Directory(it) } ?: FileQuery.Root())
        }
        .cachedIn(viewModelScope)

    fun open(directory: IndexedFile) {
        if (!directory.isDirectory) return
        directoryStack.value = directoryStack.value + directory
    }

    fun up(): Boolean {
        if (directoryStack.value.isEmpty()) return false
        directoryStack.value = directoryStack.value.dropLast(1)
        return true
    }

    fun goToRoot() {
        directoryStack.value = emptyList()
    }

    fun openShortcut(nameHint: String) {
        viewModelScope.launch {
            findDirectory(nameHint)?.let { directoryStack.value = listOf(it) }
        }
    }
}

@OptIn(FlowPreview::class)
@HiltViewModel
class SearchFilesViewModel @Inject constructor(
    private val observeFiles: ObserveFilesUseCase,
) : ViewModel() {
    private val query = MutableStateFlow("")
    private val category = MutableStateFlow<FileCategory?>(null)

    val files: Flow<PagingData<IndexedFile>> = kotlinx.coroutines.flow.combine(
        query.debounce(250).distinctUntilChanged(),
        category,
    ) { text, type -> text.trim() to type }
        .flatMapLatest { (text, type) ->
            if (text.isBlank()) flowOf(PagingData.empty())
            else observeFiles(FileQuery.Search(text, type))
        }
        .cachedIn(viewModelScope)

    fun search(text: String) {
        query.value = text
    }

    fun filter(category: FileCategory?) {
        this.category.value = category
    }
}

@HiltViewModel
class MoveTargetViewModel @Inject constructor(
    private val observeFiles: ObserveFilesUseCase,
    private val getFiles: GetFilesUseCase,
    private val findDirectory: FindDirectoryUseCase,
    observeStorageSummary: ObserveStorageSummaryUseCase,
    private val createDirectoryUseCase: CreateDirectoryUseCase,
    private val transferFiles: TransferFilesUseCase,
    private val resolveTransferConfirmation: ResolveTransferConfirmationUseCase,
) : ViewModel() {
    private val directoryStack = MutableStateFlow<List<IndexedFile>>(emptyList())
    val breadcrumbs: StateFlow<List<IndexedFile>> = directoryStack.asStateFlow()
    private val sourceFilesMutable = MutableStateFlow<List<IndexedFile>>(emptyList())
    val sourceFiles: StateFlow<List<IndexedFile>> = sourceFilesMutable.asStateFlow()
    private val conflictsMutable = MutableStateFlow<List<String>>(emptyList())
    val conflicts: StateFlow<List<String>> = conflictsMutable.asStateFlow()
    private val confirmationMutable = MutableStateFlow<TransferConfirmationRequest?>(null)
    val confirmation: StateFlow<TransferConfirmationRequest?> = confirmationMutable.asStateFlow()
    private val runningMutable = MutableStateFlow(false)
    val running: StateFlow<Boolean> = runningMutable.asStateFlow()
    private val progressMutable = MutableStateFlow<TransferProgress?>(null)
    val progress: StateFlow<TransferProgress?> = progressMutable.asStateFlow()
    private val eventsChannel = Channel<TransferEvent>(Channel.BUFFERED)
    val events = eventsChannel.receiveAsFlow()
    private var pendingTransfer: PendingTransfer? = null
    private var rememberedPolicy: ConflictPolicy? = null
    private var transferJob: Job? = null
    val storageSummary = observeStorageSummary()
        .stateIn(
            scope = viewModelScope,
            started = kotlinx.coroutines.flow.SharingStarted.WhileSubscribed(5_000),
            initialValue = com.nuttynest.storage.domain.model.StorageSummary(
                totalBytes = 0,
                usedBytes = 0,
                availableBytes = 0,
                indexedBytes = 0,
                unreachableBytes = 0,
                categories = emptyList(),
            ),
        )
    val directories: Flow<PagingData<IndexedFile>> = directoryStack
        .flatMapLatest { stack ->
            observeFiles(
                stack.lastOrNull()?.path?.let { FileQuery.Directory(it, directoriesOnly = true) }
                    ?: FileQuery.Root(directoriesOnly = true),
            )
        }
        .cachedIn(viewModelScope)

    fun open(directory: IndexedFile) {
        if (!directory.isDirectory) return
        directoryStack.value = directoryStack.value + directory
    }

    fun up(): Boolean {
        if (directoryStack.value.isEmpty()) return false
        directoryStack.value = directoryStack.value.dropLast(1)
        return true
    }

    fun goToRoot() {
        directoryStack.value = emptyList()
    }

    fun setSourceIds(ids: List<String>) {
        viewModelScope.launch { sourceFilesMutable.value = getFiles(ids.distinct()) }
    }

    fun openShortcut(nameHint: String) {
        viewModelScope.launch {
            findDirectory(nameHint)?.let { directoryStack.value = listOf(it) }
        }
    }

    fun transfer(destinationId: String, mode: TransferMode) {
        if (runningMutable.value) return
        val request = PendingTransfer(sourceFilesMutable.value.map(IndexedFile::id), destinationId, mode)
        pendingTransfer = request
        executeTransfer(request, rememberedPolicy)
    }

    fun resolveConflict(policy: ConflictPolicy, remember: Boolean) {
        val request = pendingTransfer ?: return
        conflictsMutable.value = emptyList()
        if (remember) rememberedPolicy = policy
        executeTransfer(request, policy)
    }

    fun dismissConflict() {
        conflictsMutable.value = emptyList()
    }

    fun resolveConfirmation(operationId: String, approved: Boolean) {
        if (confirmationMutable.value?.operationId != operationId) return
        confirmationMutable.value = null
        viewModelScope.launch {
            publish(resolveTransferConfirmation(operationId, approved))
            runningMutable.value = false
        }
    }

    fun createDirectory(parentId: String, name: String) {
        if (runningMutable.value) return
        runningMutable.value = true
        viewModelScope.launch {
            when (val result = createDirectoryUseCase(parentId, name)) {
                is FileOperationResult.Completed -> eventsChannel.send(TransferEvent.DirectoryCreated)
                is FileOperationResult.NeedsConfirmation -> eventsChannel.send(
                    TransferEvent.Failed(FileOperationFailure.PERMISSION_REQUIRED),
                )
                is FileOperationResult.Rejected -> eventsChannel.send(TransferEvent.Failed(result.reason))
            }
            runningMutable.value = false
        }
    }

    fun cancelTransfer() {
        transferJob?.cancel()
    }

    private fun executeTransfer(request: PendingTransfer, policy: ConflictPolicy?) {
        runningMutable.value = true
        transferJob = viewModelScope.launch {
            try {
                publish(
                    transferFiles(
                        request.fileIds,
                        request.destinationId,
                        request.mode,
                        policy,
                    ) { progressMutable.value = it },
                )
            } catch (error: CancellationException) {
                eventsChannel.send(TransferEvent.Cancelled)
                throw error
            } finally {
                progressMutable.value = null
                if (confirmationMutable.value == null) runningMutable.value = false
            }
        }
    }

    private suspend fun publish(result: TransferResult) {
        when (result) {
            is TransferResult.Completed -> eventsChannel.send(
                TransferEvent.Completed(result.succeeded, result.skipped, result.failed),
            )
            is TransferResult.Conflicts -> conflictsMutable.value = result.names
            is TransferResult.NeedsConfirmation -> confirmationMutable.value = TransferConfirmationRequest(
                result.operationId,
                result.contentUris,
                result.alreadyCompleted,
            )
            is TransferResult.Rejected -> eventsChannel.send(TransferEvent.Failed(result.reason))
        }
    }

    private data class PendingTransfer(
        val fileIds: List<String>,
        val destinationId: String,
        val mode: TransferMode,
    )
}
