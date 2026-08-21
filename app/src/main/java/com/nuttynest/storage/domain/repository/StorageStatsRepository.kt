package com.nuttynest.storage.domain.repository

import com.nuttynest.storage.domain.model.StorageSummary
import kotlinx.coroutines.flow.Flow

interface StorageStatsRepository {
    fun observeSummary(): Flow<StorageSummary>

    suspend fun currentSummary(): StorageSummary
}
