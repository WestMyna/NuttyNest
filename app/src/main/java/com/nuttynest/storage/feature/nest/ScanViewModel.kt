package com.nuttynest.storage.feature.nest

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nuttynest.storage.domain.model.ScanSession
import com.nuttynest.storage.domain.model.ScanState
import com.nuttynest.storage.domain.usecase.CancelScanUseCase
import com.nuttynest.storage.domain.usecase.ObserveLatestScanUseCase
import com.nuttynest.storage.domain.usecase.StartScanUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@Immutable
data class ScanUiState(
    val starting: Boolean = false,
    val startFailed: Boolean = false,
    val activeSessionId: String? = null,
    val session: ScanSession? = null,
) {
    val isActive: Boolean
        get() = starting || session?.state in setOf(ScanState.QUEUED, ScanState.RUNNING, ScanState.PAUSED)
}

@HiltViewModel
class ScanViewModel @Inject constructor(
    observeLatestScan: ObserveLatestScanUseCase,
    private val startScan: StartScanUseCase,
    private val cancelScan: CancelScanUseCase,
) : ViewModel() {
    private val activeSessionId = MutableStateFlow<String?>(null)
    private val starting = MutableStateFlow(false)
    private val startFailed = MutableStateFlow(false)

    val uiState: StateFlow<ScanUiState> = combine(
        activeSessionId,
        starting,
        startFailed,
        observeLatestScan(),
    ) { activeId, isStarting, didStartFail, latest ->
        ScanUiState(
            starting = isStarting,
            startFailed = didStartFail,
            activeSessionId = activeId,
            session = latest?.takeIf { it.id == activeId },
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ScanUiState(),
    )

    fun startIfNeeded() {
        if (activeSessionId.value != null || starting.value) return
        viewModelScope.launch {
            starting.value = true
            startFailed.value = false
            runCatching { startScan() }
                .onSuccess { activeSessionId.value = it }
                .onFailure { startFailed.value = true }
            starting.value = false
        }
    }

    fun retry() {
        activeSessionId.value = null
        startFailed.value = false
        startIfNeeded()
    }

    fun cancel() {
        viewModelScope.launch { cancelScan(uiState.value.session) }
    }
}
