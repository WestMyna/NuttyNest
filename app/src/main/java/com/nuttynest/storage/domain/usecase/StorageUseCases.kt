package com.nuttynest.storage.domain.usecase

import com.nuttynest.storage.domain.model.StorageSummary
import com.nuttynest.storage.domain.repository.StorageStatsRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class ObserveStorageSummaryUseCase @Inject constructor(
    private val repository: StorageStatsRepository,
) {
    operator fun invoke(): Flow<StorageSummary> = repository.observeSummary()
}

class GetStorageSummaryUseCase @Inject constructor(
    private val repository: StorageStatsRepository,
) {
    suspend operator fun invoke(): StorageSummary = repository.currentSummary()
}
