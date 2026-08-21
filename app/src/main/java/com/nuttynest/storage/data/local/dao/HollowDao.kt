package com.nuttynest.storage.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.nuttynest.storage.data.local.entity.HollowItemEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface HollowDao {
    @Query("SELECT * FROM hollow_item WHERE state = 'READY' ORDER BY deleted_at_millis DESC")
    fun observeAll(): Flow<List<HollowItemEntity>>

    @Query("SELECT * FROM hollow_item WHERE id IN (:ids)")
    suspend fun get(ids: Collection<String>): List<HollowItemEntity>

    @Query("SELECT * FROM hollow_item WHERE operation_id = :operationId")
    suspend fun getByOperation(operationId: String): List<HollowItemEntity>

    @Query("SELECT * FROM hollow_item WHERE state = 'READY' AND expire_at_millis IS NOT NULL AND expire_at_millis <= :nowMillis")
    suspend fun expired(nowMillis: Long): List<HollowItemEntity>

    @Upsert
    suspend fun upsert(items: List<HollowItemEntity>)

    @Query("UPDATE hollow_item SET state = :state, operation_id = NULL WHERE operation_id = :operationId")
    suspend fun resolveOperation(operationId: String, state: String)

    @Query("SELECT COALESCE(SUM(size_bytes), 0) FROM hollow_item")
    suspend fun totalSize(): Long

    @Query("SELECT * FROM hollow_item")
    suspend fun all(): List<HollowItemEntity>

    @Query("DELETE FROM hollow_item WHERE id IN (:ids)")
    suspend fun delete(ids: Collection<String>)
}
