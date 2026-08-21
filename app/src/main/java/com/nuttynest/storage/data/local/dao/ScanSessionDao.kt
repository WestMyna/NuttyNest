package com.nuttynest.storage.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.nuttynest.storage.data.local.entity.ScanSessionEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ScanSessionDao {
    @Query("SELECT * FROM scan_session ORDER BY updated_at_millis DESC LIMIT 1")
    fun observeLatest(): Flow<ScanSessionEntity?>

    @Query("SELECT * FROM scan_session WHERE id = :id")
    suspend fun get(id: String): ScanSessionEntity?

    @Upsert
    suspend fun upsert(session: ScanSessionEntity)
}
