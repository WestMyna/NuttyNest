@file:OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)

package com.nuttynest.storage.feature.tidy

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nuttynest.storage.domain.model.ApkCatalog
import com.nuttynest.storage.domain.usecase.ObserveApkCatalogUseCase
import com.nuttynest.storage.domain.usecase.PrepareApkInstallerUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface ApkUiState {
    data object Loading : ApkUiState
    data class Ready(val catalog: ApkCatalog) : ApkUiState
    data object Error : ApkUiState
}

sealed interface ApkEvent {
    data class LaunchInstaller(val contentUri: String) : ApkEvent
    data object InstallUnavailable : ApkEvent
}

@HiltViewModel
class ApkViewModel @Inject constructor(
    observeCatalog: ObserveApkCatalogUseCase,
    private val prepareInstaller: PrepareApkInstallerUseCase,
) : ViewModel() {
    private val refreshes = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val state = refreshes.onStart { emit(Unit) }
        .flatMapLatest { observeCatalog() }
        .map<ApkCatalog, ApkUiState>(ApkUiState::Ready)
        .catch { emit(ApkUiState.Error) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ApkUiState.Loading)

    private val eventChannel = Channel<ApkEvent>(Channel.BUFFERED)
    val events = eventChannel.receiveAsFlow()

    fun install(fileId: String) {
        viewModelScope.launch {
            val uri = runCatching { prepareInstaller(fileId) }.getOrNull()
            eventChannel.send(uri?.let(ApkEvent::LaunchInstaller) ?: ApkEvent.InstallUnavailable)
        }
    }

    fun refresh() {
        refreshes.tryEmit(Unit)
    }
}
