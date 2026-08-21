package com.nuttynest.storage.domain.model

data class SecretItem(
    val id: String,
    val displayName: String,
    val sizeBytes: Long,
    val mimeType: String?,
    val addedAtMillis: Long,
)

data class SecretVaultState(
    val configured: Boolean = false,
    val unlocked: Boolean = false,
    val items: List<SecretItem> = emptyList(),
    val failedAttempts: Int = 0,
    val lockoutUntilMillis: Long = 0L,
)

sealed interface SecretUnlockResult {
    data object Unlocked : SecretUnlockResult
    data class WrongPin(val attemptsRemaining: Int) : SecretUnlockResult
    data class LockedOut(val untilMillis: Long) : SecretUnlockResult
    data object Failed : SecretUnlockResult
}

data class SecretImportResult(
    val imported: Int,
    val originalsRetained: Int,
    val failed: Int,
)

data class SecretMoveOutResult(
    val moved: Int,
    val failed: Int,
)

data class SecretTransferProgress(
    val currentName: String,
    val completedItems: Int,
    val totalItems: Int,
    val processedBytes: Long,
    val totalBytes: Long,
)
