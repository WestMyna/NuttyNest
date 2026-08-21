package com.nuttynest.storage.domain.repository

import androidx.paging.PagingData
import com.nuttynest.storage.domain.model.FileQuery
import com.nuttynest.storage.domain.model.FileFeatureSummary
import com.nuttynest.storage.domain.model.FileCategory
import com.nuttynest.storage.domain.model.IndexedFile
import com.nuttynest.storage.domain.model.ScanSession
import kotlinx.coroutines.flow.Flow

interface FileIndexRepository {
    fun observeFeatureSummary(): Flow<FileFeatureSummary>

    fun observeFiles(query: FileQuery): Flow<PagingData<IndexedFile>>

    fun observeCategoryFiles(category: FileCategory): Flow<List<IndexedFile>>

    suspend fun getFiles(ids: Collection<String>): List<IndexedFile>

    suspend fun removeFiles(ids: Collection<String>)

    suspend fun findDirectory(nameHint: String): IndexedFile?

    suspend fun upsertFiles(files: List<IndexedFile>, scanSessionId: String)

    suspend fun finishVolumeScan(volumeId: String, scanSessionId: String)

    suspend fun saveScanSession(session: ScanSession)

    fun observeLatestScanSession(): Flow<ScanSession?>
}
