package com.nuttynest.storage.data.repository

import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import androidx.paging.map
import androidx.room.withTransaction
import com.nuttynest.storage.data.local.NuttyNestDatabase
import com.nuttynest.storage.data.local.dao.FileIndexDao
import com.nuttynest.storage.data.local.dao.ScanSessionDao
import com.nuttynest.storage.data.mapper.toDomain
import com.nuttynest.storage.data.mapper.toEntity
import com.nuttynest.storage.domain.model.FileQuery
import com.nuttynest.storage.domain.model.FileFeatureSummary
import com.nuttynest.storage.domain.model.IndexedFile
import com.nuttynest.storage.domain.model.ScanSession
import com.nuttynest.storage.domain.repository.FileIndexRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DefaultFileIndexRepository @Inject constructor(
    private val database: NuttyNestDatabase,
    private val fileIndexDao: FileIndexDao,
    private val scanSessionDao: ScanSessionDao,
) : FileIndexRepository {

    override fun observeFeatureSummary(): Flow<FileFeatureSummary> =
        fileIndexDao.observeFeatureAggregate(BIG_FILE_MINIMUM_BYTES).map { row ->
            FileFeatureSummary(
                bigFileCount = row.bigFileCount,
                bigFileBytes = row.bigFileBytes,
                apkCount = row.apkCount,
                apkBytes = row.apkBytes,
                downloadCount = row.downloadCount,
                downloadBytes = row.downloadBytes,
            )
        }

    override fun observeFiles(query: FileQuery): Flow<PagingData<IndexedFile>> = Pager(
        config = PagingConfig(
            pageSize = PAGE_SIZE,
            initialLoadSize = PAGE_SIZE * 2,
            prefetchDistance = PAGE_SIZE / 2,
            enablePlaceholders = false,
        ),
        pagingSourceFactory = {
            when (query) {
                is FileQuery.Category -> fileIndexDao.pageByCategory(query.category.name, query.pathHint)
                is FileQuery.Root -> if (query.directoriesOnly) {
                    fileIndexDao.pageRootDirectories()
                } else {
                    fileIndexDao.pageRoots()
                }
                is FileQuery.Directory -> if (query.directoriesOnly) {
                    fileIndexDao.pageDirectoriesByParent(query.parentPath)
                } else {
                    fileIndexDao.pageByParent(query.parentPath)
                }
                is FileQuery.Search -> fileIndexDao.search(
                    query.text.escapeLikePattern(),
                    query.category?.name,
                )
                is FileQuery.Large -> fileIndexDao.pageLargeFiles(query.minimumBytes)
            }
        },
    ).flow.map { pagingData -> pagingData.map { it.toDomain() } }

    override fun observeCategoryFiles(category: com.nuttynest.storage.domain.model.FileCategory): Flow<List<IndexedFile>> =
        fileIndexDao.observeByCategory(category.name).map { rows -> rows.map { it.toDomain() } }

    override suspend fun getFiles(ids: Collection<String>): List<IndexedFile> =
        if (ids.isEmpty()) emptyList() else fileIndexDao.getByIds(ids).map { it.toDomain() }

    override suspend fun removeFiles(ids: Collection<String>) {
        if (ids.isNotEmpty()) fileIndexDao.deleteByIds(ids)
    }

    override suspend fun findDirectory(nameHint: String): IndexedFile? =
        fileIndexDao.findDirectory(nameHint)?.toDomain()

    override suspend fun upsertFiles(files: List<IndexedFile>, scanSessionId: String) {
        if (files.isEmpty()) return
        fileIndexDao.upsertAll(files.map { it.toEntity(scanSessionId) })
    }

    override suspend fun finishVolumeScan(volumeId: String, scanSessionId: String) {
        database.withTransaction {
            fileIndexDao.deleteStale(volumeId, scanSessionId)
        }
    }

    override suspend fun saveScanSession(session: ScanSession) {
        scanSessionDao.upsert(session.toEntity())
    }

    override fun observeLatestScanSession(): Flow<ScanSession?> =
        scanSessionDao.observeLatest().map { it?.toDomain() }

    private fun String.escapeLikePattern(): String = buildString(length) {
        this@escapeLikePattern.forEach { char ->
            if (char == '\\' || char == '%' || char == '_') append('\\')
            append(char)
        }
    }

    private companion object {
        const val PAGE_SIZE = 60
        const val BIG_FILE_MINIMUM_BYTES = 50L * 1024L * 1024L
    }
}
