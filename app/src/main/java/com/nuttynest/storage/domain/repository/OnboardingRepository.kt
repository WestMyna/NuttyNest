package com.nuttynest.storage.domain.repository

import kotlinx.coroutines.flow.Flow

interface OnboardingRepository {
    val onboardingCompleted: Flow<Boolean>

    suspend fun completeOnboarding()
}
