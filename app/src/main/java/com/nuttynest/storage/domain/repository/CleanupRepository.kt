package com.nuttynest.storage.domain.repository

import com.nuttynest.storage.domain.model.IndexedFile
import kotlinx.coroutines.flow.Flow

interface CleanupRepository {
    fun observeEmptyFiles(): Flow<List<IndexedFile>>
    fun observeEmptyDirectories(): Flow<List<IndexedFile>>
    fun observeDownloadCandidates(): Flow<List<IndexedFile>>
}
