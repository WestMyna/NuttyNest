package com.nuttynest.storage.domain.usecase

import com.nuttynest.storage.domain.model.AppLanguage
import com.nuttynest.storage.domain.repository.AppLanguageRepository
import com.nuttynest.storage.domain.repository.OnboardingRepository
import javax.inject.Inject

class ObserveOnboardingStatusUseCase @Inject constructor(
    private val repository: OnboardingRepository,
) {
    operator fun invoke() = repository.onboardingCompleted
}

class CompleteOnboardingUseCase @Inject constructor(
    private val repository: OnboardingRepository,
) {
    suspend operator fun invoke() = repository.completeOnboarding()
}

class ObserveAppLanguageUseCase @Inject constructor(
    private val repository: AppLanguageRepository,
) {
    operator fun invoke() = repository.language
}

class RefreshAppLanguageUseCase @Inject constructor(
    private val repository: AppLanguageRepository,
) {
    operator fun invoke() = repository.refresh()
}

class SetAppLanguageUseCase @Inject constructor(
    private val repository: AppLanguageRepository,
) {
    operator fun invoke(language: AppLanguage) = repository.setLanguage(language)
}
