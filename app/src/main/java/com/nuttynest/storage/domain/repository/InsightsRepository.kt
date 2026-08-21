package com.nuttynest.storage.domain.repository

import com.nuttynest.storage.domain.model.StorageSnapshot
import com.nuttynest.storage.domain.model.StorageSummary
import com.nuttynest.storage.domain.model.SuggestionAction
import com.nuttynest.storage.domain.model.SuggestionStat
import kotlinx.coroutines.flow.Flow

interface InsightsRepository {
    fun observeSnapshots(fromEpochDay: Long): Flow<List<StorageSnapshot>>
    suspend fun captureSnapshot(summary: StorageSummary, nowMillis: Long = System.currentTimeMillis())
    suspend fun pruneSnapshots(oldestEpochDay: Long)

    fun observeSuggestionStats(): Flow<List<SuggestionStat>>
    suspend fun recordSuggestion(type: String, action: SuggestionAction, nowMillis: Long = System.currentTimeMillis())
}
