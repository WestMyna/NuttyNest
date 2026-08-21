package com.nuttynest.storage.feature.tidy

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nuttynest.storage.domain.model.IndexedFile
import com.nuttynest.storage.domain.usecase.ObserveDownloadCandidatesUseCase
import com.nuttynest.storage.domain.usecase.ObserveEmptyDirectoriesUseCase
import com.nuttynest.storage.domain.usecase.ObserveEmptyFilesUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

sealed interface CleanupListState {
    data object Loading : CleanupListState
    data class Ready(val items: List<IndexedFile>) : CleanupListState
    data object Error : CleanupListState
}

data class EmptyCandidates(
    val files: List<IndexedFile>,
    val directories: List<IndexedFile>,
)

@HiltViewModel
class EmptyShellViewModel @Inject constructor(
    observeFiles: ObserveEmptyFilesUseCase,
    observeDirectories: ObserveEmptyDirectoriesUseCase,
) : ViewModel() {
    val state = combine(observeFiles(), observeDirectories(), ::EmptyCandidates)
        .map<EmptyCandidates, EmptyShellState>(EmptyShellState::Ready)
        .catch { emit(EmptyShellState.Error) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), EmptyShellState.Loading)
}

sealed interface EmptyShellState {
    data object Loading : EmptyShellState
    data class Ready(val candidates: EmptyCandidates) : EmptyShellState
    data object Error : EmptyShellState
}

@HiltViewModel
class DownloadCleanupViewModel @Inject constructor(
    observeDownloads: ObserveDownloadCandidatesUseCase,
) : ViewModel() {
    val state = observeDownloads()
        .map<List<IndexedFile>, CleanupListState>(CleanupListState::Ready)
        .catch { emit(CleanupListState.Error) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), CleanupListState.Loading)
}
