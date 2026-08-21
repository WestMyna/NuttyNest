package com.nuttynest.storage.domain.repository

import com.nuttynest.storage.domain.model.SecretImportResult
import com.nuttynest.storage.domain.model.SecretMoveOutResult
import com.nuttynest.storage.domain.model.SecretTransferProgress
import com.nuttynest.storage.domain.model.SecretUnlockResult
import com.nuttynest.storage.domain.model.SecretVaultState
import kotlinx.coroutines.flow.Flow

interface SecretRepository {
    val state: Flow<SecretVaultState>

    suspend fun configurePin(pin: CharArray): Boolean
    suspend fun unlock(pin: CharArray): SecretUnlockResult
    suspend fun unlockAfterBiometric(): Boolean
    suspend fun lock()

    suspend fun import(
        sourceUris: List<String>,
        onProgress: (SecretTransferProgress) -> Unit = {},
    ): SecretImportResult

    suspend fun moveOut(
        itemIds: Collection<String>,
        destinationTreeUri: String,
        onProgress: (SecretTransferProgress) -> Unit = {},
    ): SecretMoveOutResult
}
