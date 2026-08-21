package com.nuttynest.storage.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.nuttynest.storage.data.local.entity.FileHashEntity
import com.nuttynest.storage.data.local.entity.ImagePHashEntity
import com.nuttynest.storage.data.local.entity.AnalysisRunEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface AnalysisDao {
    @Query("SELECT * FROM analysis_run WHERE type = :type LIMIT 1")
    fun observeRun(type: String): Flow<AnalysisRunEntity?>

    @Upsert
    suspend fun upsertRun(run: AnalysisRunEntity)

    @Query("SELECT * FROM file_hash WHERE file_id IN (:fileIds)")
    suspend fun hashes(fileIds: Collection<String>): List<FileHashEntity>

    @Upsert
    suspend fun upsertHashes(hashes: List<FileHashEntity>)

    @Query("DELETE FROM file_hash WHERE file_id NOT IN (SELECT id FROM file_index)")
    suspend fun deleteOrphanHashes(): Int

    @Query("SELECT * FROM image_phash WHERE file_id IN (:fileIds)")
    suspend fun imageHashes(fileIds: Collection<String>): List<ImagePHashEntity>

    @Upsert
    suspend fun upsertImageHashes(hashes: List<ImagePHashEntity>)

    @Query("DELETE FROM image_phash WHERE file_id NOT IN (SELECT id FROM file_index)")
    suspend fun deleteOrphanImageHashes(): Int
}
