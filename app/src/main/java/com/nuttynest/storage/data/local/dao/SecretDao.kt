package com.nuttynest.storage.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.nuttynest.storage.data.local.entity.SecretItemEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface SecretDao {
    @Query("SELECT * FROM secret_item ORDER BY added_at_millis DESC")
    fun observeAll(): Flow<List<SecretItemEntity>>

    @Query("SELECT * FROM secret_item ORDER BY added_at_millis DESC")
    suspend fun getAll(): List<SecretItemEntity>

    @Query("SELECT * FROM secret_item WHERE id IN (:ids)")
    suspend fun get(ids: Collection<String>): List<SecretItemEntity>

    @Upsert
    suspend fun upsert(items: List<SecretItemEntity>)

    @Query("DELETE FROM secret_item WHERE id IN (:ids)")
    suspend fun delete(ids: Collection<String>)
}
