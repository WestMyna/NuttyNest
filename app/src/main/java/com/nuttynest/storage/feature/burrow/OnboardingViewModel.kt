package com.nuttynest.storage.feature.burrow

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nuttynest.storage.domain.usecase.CompleteOnboardingUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@Immutable
data class OnboardingUiState(
    val completing: Boolean = false,
    val completed: Boolean = false,
    val saveFailed: Boolean = false,
)

@HiltViewModel
class OnboardingViewModel @Inject constructor(
    private val completeOnboarding: CompleteOnboardingUseCase,
) : ViewModel() {
    private val mutableState = MutableStateFlow(OnboardingUiState())
    val uiState: StateFlow<OnboardingUiState> = mutableState.asStateFlow()

    fun complete() {
        if (mutableState.value.completing || mutableState.value.completed) return
        viewModelScope.launch {
            mutableState.update { it.copy(completing = true, saveFailed = false) }
            runCatching { completeOnboarding() }
                .onSuccess {
                    mutableState.value = OnboardingUiState(completed = true)
                }
                .onFailure {
                    mutableState.update { state ->
                        state.copy(completing = false, saveFailed = true)
                    }
                }
        }
    }
}
