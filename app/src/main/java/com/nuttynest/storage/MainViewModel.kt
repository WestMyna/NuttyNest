package com.nuttynest.storage

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nuttynest.storage.data.settings.SettingsRepository
import com.nuttynest.storage.data.settings.UserSettings
import com.nuttynest.storage.domain.usecase.ObserveOnboardingStatusUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.combine
import javax.inject.Inject

/**
 * 只给 MainActivity 供主题相关的偏好。用 Eagerly 而不是 WhileSubscribed，
 * 是为了让首帧就拿到已存的主题，避免冷启动闪一下浅色再切深色。
 */
data class MainUiState(
    val settings: UserSettings = UserSettings(),
    val onboardingResolved: Boolean = false,
    val onboardingCompleted: Boolean = false,
)

@HiltViewModel
class MainViewModel @Inject constructor(
    settingsRepository: SettingsRepository,
    observeOnboardingStatus: ObserveOnboardingStatusUseCase,
) : ViewModel() {

    val uiState: StateFlow<MainUiState> = combine(
        settingsRepository.settings,
        observeOnboardingStatus(),
    ) { settings, onboardingCompleted ->
        MainUiState(
            settings = settings,
            onboardingResolved = true,
            onboardingCompleted = onboardingCompleted,
        )
    }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = MainUiState(),
        )
}
