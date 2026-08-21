package com.nuttynest.storage.domain.usecase

import com.nuttynest.storage.domain.model.ConflictPolicy
import com.nuttynest.storage.domain.model.ExternalFileResult
import com.nuttynest.storage.domain.model.FileOperationResult
import com.nuttynest.storage.domain.model.TransferMode
import com.nuttynest.storage.domain.model.TransferResult
import com.nuttynest.storage.domain.model.TransferProgress
import com.nuttynest.storage.domain.repository.FileOperationsRepository
import javax.inject.Inject

class PrepareExternalFileActionUseCase @Inject constructor(
    private val repository: FileOperationsRepository,
) {
    suspend operator fun invoke(ids: Collection<String>): ExternalFileResult =
        repository.prepareExternalAction(ids)
}

class RenameFileUseCase @Inject constructor(
    private val repository: FileOperationsRepository,
) {
    suspend operator fun invoke(id: String, name: String): FileOperationResult = repository.rename(id, name)
}

class ResolveFileMutationUseCase @Inject constructor(
    private val repository: FileOperationsRepository,
) {
    suspend operator fun invoke(operationId: String, approved: Boolean): FileOperationResult =
        repository.resolveMutationConfirmation(operationId, approved)
}

class CreateDirectoryUseCase @Inject constructor(
    private val repository: FileOperationsRepository,
) {
    suspend operator fun invoke(parentId: String, name: String): FileOperationResult =
        repository.createDirectory(parentId, name)
}

class TransferFilesUseCase @Inject constructor(
    private val repository: FileOperationsRepository,
) {
    suspend operator fun invoke(
        ids: Collection<String>,
        destinationId: String,
        mode: TransferMode,
        policy: ConflictPolicy?,
        onProgress: (TransferProgress) -> Unit,
    ): TransferResult = repository.transfer(ids, destinationId, mode, policy, onProgress)
}

class ResolveTransferConfirmationUseCase @Inject constructor(
    private val repository: FileOperationsRepository,
) {
    suspend operator fun invoke(operationId: String, approved: Boolean): TransferResult =
        repository.resolveTransferConfirmation(operationId, approved)
}
