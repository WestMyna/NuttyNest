package com.nuttynest.storage.domain.model

data class HollowItem(
    val id: String,
    val originalFileId: String,
    val originalPath: String,
    val originalParentPath: String,
    val originalContentUri: String?,
    val origin: StorageOrigin,
    val volumeId: String,
    val hollowPath: String,
    val displayName: String,
    val sizeBytes: Long,
    val mimeType: String?,
    val isDirectory: Boolean,
    val deletedAtMillis: Long,
    val expireAtMillis: Long?,
    val sourceFeature: String,
)

sealed interface FileOperationResult {
    data class Completed(val succeeded: Int, val failed: Int = 0) : FileOperationResult
    data class NeedsConfirmation(
        val operationId: String,
        val contentUris: List<String>,
        val alreadyCompleted: Int,
    ) : FileOperationResult
    data class Rejected(val reason: FileOperationFailure) : FileOperationResult
}

enum class FileOperationFailure {
    NOT_FOUND,
    INVALID_NAME,
    NAME_CONFLICT,
    UNSUPPORTED,
    PERMISSION_REQUIRED,
    HOLLOW_FULL,
    INSUFFICIENT_SPACE,
    PASSWORD_REQUIRED,
    WRONG_PASSWORD,
    READ_FAILED,
    WRITE_FAILED,
    DELETE_FAILED,
    RESTORE_FAILED,
}
