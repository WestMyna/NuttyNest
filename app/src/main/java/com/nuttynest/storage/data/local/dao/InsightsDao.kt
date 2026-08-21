package com.nuttynest.storage.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.nuttynest.storage.data.local.entity.StorageSnapshotEntity
import com.nuttynest.storage.data.local.entity.SuggestionStatEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface InsightsDao {
    @Query(
        """
        SELECT * FROM storage_snapshot
        WHERE epoch_day >= :fromEpochDay
        ORDER BY epoch_day ASC
        """,
    )
    fun observeSnapshots(fromEpochDay: Long): Flow<List<StorageSnapshotEntity>>

    @Upsert
    suspend fun upsertSnapshot(snapshot: StorageSnapshotEntity)

    @Query("DELETE FROM storage_snapshot WHERE epoch_day < :oldestEpochDay")
    suspend fun deleteSnapshotsBefore(oldestEpochDay: Long): Int

    @Query("SELECT * FROM suggestion_stat")
    fun observeSuggestionStats(): Flow<List<SuggestionStatEntity>>

    @Query("SELECT * FROM suggestion_stat WHERE type = :type LIMIT 1")
    suspend fun suggestionStat(type: String): SuggestionStatEntity?

    @Upsert
    suspend fun upsertSuggestionStat(stat: SuggestionStatEntity)
}
