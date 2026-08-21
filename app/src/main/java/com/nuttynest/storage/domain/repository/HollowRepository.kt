package com.nuttynest.storage.domain.repository

import com.nuttynest.storage.domain.model.FileOperationResult
import com.nuttynest.storage.domain.model.HollowItem
import kotlinx.coroutines.flow.Flow

interface HollowRepository {
    fun observeItems(): Flow<List<HollowItem>>
    suspend fun moveToHollow(fileIds: Collection<String>, sourceFeature: String): FileOperationResult
    suspend fun resolveConfirmation(operationId: String, approved: Boolean): FileOperationResult
    suspend fun restore(ids: Collection<String>): FileOperationResult
    suspend fun purge(ids: Collection<String>): FileOperationResult
    suspend fun purgeAll(): FileOperationResult
    suspend fun purgeExpired(nowMillis: Long): FileOperationResult
}
