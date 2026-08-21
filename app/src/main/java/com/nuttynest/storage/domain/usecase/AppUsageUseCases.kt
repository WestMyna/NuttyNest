package com.nuttynest.storage.domain.usecase

import com.nuttynest.storage.domain.model.AppUsageSnapshot
import com.nuttynest.storage.domain.repository.AppUsageRepository
import javax.inject.Inject

class LoadAppUsageUseCase @Inject constructor(
    private val repository: AppUsageRepository,
) {
    suspend operator fun invoke(): AppUsageSnapshot = repository.loadSnapshot()
}
