package com.nuttynest.storage.feature.burrow

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nuttynest.storage.domain.model.SecretImportResult
import com.nuttynest.storage.domain.model.SecretMoveOutResult
import com.nuttynest.storage.domain.model.SecretTransferProgress
import com.nuttynest.storage.domain.model.SecretUnlockResult
import com.nuttynest.storage.domain.model.SecretVaultState
import com.nuttynest.storage.domain.usecase.ConfigureSecretPinUseCase
import com.nuttynest.storage.domain.usecase.ImportSecretItemsUseCase
import com.nuttynest.storage.domain.usecase.LockSecretVaultUseCase
import com.nuttynest.storage.domain.usecase.MoveSecretItemsOutUseCase
import com.nuttynest.storage.domain.usecase.ObserveSecretVaultUseCase
import com.nuttynest.storage.domain.usecase.UnlockSecretVaultUseCase
import com.nuttynest.storage.domain.usecase.UnlockSecretWithBiometricUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class SecretSetupStep { INTRO, CREATE_PIN, CONFIRM_PIN }

sealed interface SecretFeedback {
    data class WrongPin(val remaining: Int) : SecretFeedback
    data class LockedOut(val untilMillis: Long) : SecretFeedback
    data object SetupMismatch : SecretFeedback
    data object SetupFailed : SecretFeedback
    data object BiometricUnavailable : SecretFeedback
    data class Imported(val result: SecretImportResult) : SecretFeedback
    data class MovedOut(val result: SecretMoveOutResult) : SecretFeedback
}

sealed interface SecretTransferUiState {
    data object Idle : SecretTransferUiState
    data class Running(val progress: SecretTransferProgress) : SecretTransferUiState
}

@HiltViewModel
class SecretViewModel @Inject constructor(
    observeVault: ObserveSecretVaultUseCase,
    private val configurePin: ConfigureSecretPinUseCase,
    private val unlockVault: UnlockSecretVaultUseCase,
    private val unlockBiometric: UnlockSecretWithBiometricUseCase,
    private val lockVault: LockSecretVaultUseCase,
    private val importItems: ImportSecretItemsUseCase,
    private val moveItemsOut: MoveSecretItemsOutUseCase,
) : ViewModel() {
    val vault: StateFlow<SecretVaultState> = observeVault()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SecretVaultState())

    val setupStep = MutableStateFlow(SecretSetupStep.INTRO)
    val feedback = MutableStateFlow<SecretFeedback?>(null)
    val transfer = MutableStateFlow<SecretTransferUiState>(SecretTransferUiState.Idle)

    private var pendingPin: CharArray? = null
    private var transferJob: Job? = null
    private var backgroundLockJob: Job? = null
    private var secureExternalAction = false

    fun beginSetup() {
        feedback.value = null
        setupStep.value = SecretSetupStep.CREATE_PIN
    }

    fun submitSetupPin(pinText: String) {
        if (pinText.length != PIN_LENGTH || pinText.any { !it.isDigit() }) return
        val pin = pinText.toCharArray()
        when (setupStep.value) {
            SecretSetupStep.INTRO -> pin.fill('\u0000')
            SecretSetupStep.CREATE_PIN -> {
                pendingPin?.fill('\u0000')
                pendingPin = pin.copyOf()
                pin.fill('\u0000')
                setupStep.value = SecretSetupStep.CONFIRM_PIN
                feedback.value = null
            }
            SecretSetupStep.CONFIRM_PIN -> {
                val first = pendingPin
                if (first == null || !first.contentEquals(pin)) {
                    first?.fill('\u0000')
                    pendingPin = null
                    pin.fill('\u0000')
                    setupStep.value = SecretSetupStep.CREATE_PIN
                    feedback.value = SecretFeedback.SetupMismatch
                    return
                }
                pendingPin = null
                viewModelScope.launch {
                    val success = try {
                        configurePin(pin)
                    } finally {
                        pin.fill('\u0000')
                        first.fill('\u0000')
                    }
                    if (!success) feedback.value = SecretFeedback.SetupFailed
                    else setupStep.value = SecretSetupStep.INTRO
                }
            }
        }
    }

    fun submitUnlockPin(pinText: String) {
        if (pinText.length != PIN_LENGTH || pinText.any { !it.isDigit() }) return
        val pin = pinText.toCharArray()
        viewModelScope.launch {
            feedback.value = when (val result = try {
                unlockVault(pin)
            } finally {
                pin.fill('\u0000')
            }) {
                SecretUnlockResult.Unlocked -> null
                is SecretUnlockResult.WrongPin -> SecretFeedback.WrongPin(result.attemptsRemaining)
                is SecretUnlockResult.LockedOut -> SecretFeedback.LockedOut(result.untilMillis)
                SecretUnlockResult.Failed -> SecretFeedback.SetupFailed
            }
        }
    }

    fun biometricAuthenticated() {
        viewModelScope.launch {
            if (!unlockBiometric()) feedback.value = SecretFeedback.BiometricUnavailable
        }
    }

    fun biometricUnavailable() {
        feedback.value = SecretFeedback.BiometricUnavailable
    }

    fun import(sourceUris: List<String>) {
        if (sourceUris.isEmpty() || transferJob?.isActive == true) return
        transferJob = viewModelScope.launch {
            transfer.value = SecretTransferUiState.Running(
                SecretTransferProgress("", 0, sourceUris.size, 0L, 0L),
            )
            try {
                feedback.value = SecretFeedback.Imported(
                    importItems(sourceUris) { transfer.value = SecretTransferUiState.Running(it) },
                )
            } finally {
                transfer.value = SecretTransferUiState.Idle
            }
        }
    }

    fun moveOut(itemIds: Collection<String>, destinationTreeUri: String) {
        if (itemIds.isEmpty() || transferJob?.isActive == true) return
        transferJob = viewModelScope.launch {
            transfer.value = SecretTransferUiState.Running(
                SecretTransferProgress("", 0, itemIds.size, 0L, 0L),
            )
            try {
                feedback.value = SecretFeedback.MovedOut(
                    moveItemsOut(itemIds, destinationTreeUri) {
                        transfer.value = SecretTransferUiState.Running(it)
                    },
                )
            } finally {
                transfer.value = SecretTransferUiState.Idle
            }
        }
    }

    fun cancelTransfer() {
        transferJob?.cancel()
        transferJob = null
        transfer.value = SecretTransferUiState.Idle
    }

    fun clearFeedback() {
        feedback.value = null
    }

    fun onBackgrounded() {
        backgroundLockJob?.cancel()
        if (secureExternalAction) return
        backgroundLockJob = viewModelScope.launch {
            delay(BACKGROUND_LOCK_MILLIS)
            lockVault()
        }
    }

    fun onForegrounded() {
        backgroundLockJob?.cancel()
        backgroundLockJob = null
    }

    fun beginSecureExternalAction() {
        secureExternalAction = true
        backgroundLockJob?.cancel()
        backgroundLockJob = null
    }

    fun endSecureExternalAction() {
        secureExternalAction = false
    }

    fun lockNow() {
        secureExternalAction = false
        backgroundLockJob?.cancel()
        viewModelScope.launch { lockVault() }
    }

    override fun onCleared() {
        pendingPin?.fill('\u0000')
    }

    private companion object {
        const val PIN_LENGTH = 6
        const val BACKGROUND_LOCK_MILLIS = 30_000L
    }
}
