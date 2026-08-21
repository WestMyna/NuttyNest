@file:OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)

package com.nuttynest.storage.feature.common

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nuttynest.storage.domain.model.AppUsageSnapshot
import com.nuttynest.storage.domain.usecase.LoadAppUsageUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn

sealed interface InstalledAppsUiState {
    data object Loading : InstalledAppsUiState
    data object PermissionRequired : InstalledAppsUiState
    data class Ready(val snapshot: AppUsageSnapshot) : InstalledAppsUiState
    data object Error : InstalledAppsUiState
}

@HiltViewModel
class InstalledAppsViewModel @Inject constructor(
    private val loadAppUsage: LoadAppUsageUseCase,
) : ViewModel() {
    private val refreshes = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val state = refreshes.onStart { emit(Unit) }
        .mapLatest {
            val snapshot = loadAppUsage()
            if (snapshot.hasUsageAccess) InstalledAppsUiState.Ready(snapshot)
            else InstalledAppsUiState.PermissionRequired
        }
        .catch { emit(InstalledAppsUiState.Error) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), InstalledAppsUiState.Loading)

    fun refresh() {
        refreshes.tryEmit(Unit)
    }
}
