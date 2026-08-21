package com.nuttynest.storage.data.repository

import com.nuttynest.storage.data.local.dao.FileIndexDao
import com.nuttynest.storage.data.mapper.toDomain
import com.nuttynest.storage.domain.model.IndexedFile
import com.nuttynest.storage.domain.repository.CleanupRepository
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

@Singleton
class RoomCleanupRepository @Inject constructor(
    private val fileIndexDao: FileIndexDao,
) : CleanupRepository {
    override fun observeEmptyFiles(): Flow<List<IndexedFile>> =
        fileIndexDao.observeEmptyFiles().map { rows -> rows.map { it.toDomain() } }

    override fun observeEmptyDirectories(): Flow<List<IndexedFile>> =
        fileIndexDao.observeEmptyDirectories().map { rows -> rows.map { it.toDomain() } }

    override fun observeDownloadCandidates(): Flow<List<IndexedFile>> =
        fileIndexDao.observeDownloadCandidates().map { rows -> rows.map { it.toDomain() } }
}
