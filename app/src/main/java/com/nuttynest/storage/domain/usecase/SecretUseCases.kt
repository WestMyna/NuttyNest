package com.nuttynest.storage.domain.usecase

import com.nuttynest.storage.domain.repository.SecretRepository
import javax.inject.Inject

class ObserveSecretVaultUseCase @Inject constructor(private val repository: SecretRepository) {
    operator fun invoke() = repository.state
}

class ConfigureSecretPinUseCase @Inject constructor(private val repository: SecretRepository) {
    suspend operator fun invoke(pin: CharArray) = repository.configurePin(pin)
}

class UnlockSecretVaultUseCase @Inject constructor(private val repository: SecretRepository) {
    suspend operator fun invoke(pin: CharArray) = repository.unlock(pin)
}

class UnlockSecretWithBiometricUseCase @Inject constructor(private val repository: SecretRepository) {
    suspend operator fun invoke() = repository.unlockAfterBiometric()
}

class LockSecretVaultUseCase @Inject constructor(private val repository: SecretRepository) {
    suspend operator fun invoke() = repository.lock()
}

class ImportSecretItemsUseCase @Inject constructor(private val repository: SecretRepository) {
    suspend operator fun invoke(
        sourceUris: List<String>,
        onProgress: (com.nuttynest.storage.domain.model.SecretTransferProgress) -> Unit = {},
    ) = repository.import(sourceUris, onProgress)
}

class MoveSecretItemsOutUseCase @Inject constructor(private val repository: SecretRepository) {
    suspend operator fun invoke(
        itemIds: Collection<String>,
        destinationTreeUri: String,
        onProgress: (com.nuttynest.storage.domain.model.SecretTransferProgress) -> Unit = {},
    ) = repository.moveOut(itemIds, destinationTreeUri, onProgress)
}
