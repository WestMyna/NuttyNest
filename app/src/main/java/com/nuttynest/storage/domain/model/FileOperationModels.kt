package com.nuttynest.storage.domain.model

enum class TransferMode { COPY, MOVE }

enum class ConflictPolicy { SKIP, REPLACE, KEEP_BOTH }

data class TransferProgress(
    val currentFileName: String,
    val processedItems: Int,
    val totalItems: Int,
    val copiedBytes: Long,
    val totalBytes: Long,
)

data class ExternalFileAction(
    val contentUris: List<String>,
    val mimeType: String,
)

sealed interface ExternalFileResult {
    data class Ready(val action: ExternalFileAction) : ExternalFileResult
    data class Rejected(val reason: FileOperationFailure) : ExternalFileResult
}

sealed interface TransferResult {
    data class Completed(
        val succeeded: Int,
        val skipped: Int = 0,
        val failed: Int = 0,
    ) : TransferResult

    data class Conflicts(val names: List<String>) : TransferResult

    data class NeedsConfirmation(
        val operationId: String,
        val contentUris: List<String>,
        val alreadyCompleted: Int,
    ) : TransferResult

    data class Rejected(val reason: FileOperationFailure) : TransferResult
}
