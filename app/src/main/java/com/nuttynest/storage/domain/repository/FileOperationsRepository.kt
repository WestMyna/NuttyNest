package com.nuttynest.storage.domain.repository

import com.nuttynest.storage.domain.model.ConflictPolicy
import com.nuttynest.storage.domain.model.ExternalFileResult
import com.nuttynest.storage.domain.model.FileOperationResult
import com.nuttynest.storage.domain.model.TransferMode
import com.nuttynest.storage.domain.model.TransferResult
import com.nuttynest.storage.domain.model.TransferProgress

interface FileOperationsRepository {
    suspend fun prepareExternalAction(fileIds: Collection<String>): ExternalFileResult

    suspend fun rename(fileId: String, newName: String): FileOperationResult

    suspend fun resolveMutationConfirmation(operationId: String, approved: Boolean): FileOperationResult

    suspend fun createDirectory(parentId: String, name: String): FileOperationResult

    suspend fun transfer(
        fileIds: Collection<String>,
        destinationId: String,
        mode: TransferMode,
        conflictPolicy: ConflictPolicy? = null,
        onProgress: (TransferProgress) -> Unit = {},
    ): TransferResult

    suspend fun resolveTransferConfirmation(operationId: String, approved: Boolean): TransferResult
}
