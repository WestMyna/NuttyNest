package com.nuttynest.storage.feature.burrow

import android.content.Intent
import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import com.nuttynest.storage.capability.StorageAccessor
import com.nuttynest.storage.capability.StorageGrantMode
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

@Immutable
data class PermissionUiState(
    val mode: StorageGrantMode = StorageGrantMode.ALL_FILES,
    val granted: Boolean = false,
    val failed: Boolean = false,
)

@HiltViewModel
class PermissionViewModel @Inject constructor(
    private val storageAccessor: StorageAccessor,
) : ViewModel() {
    private val mutableState = MutableStateFlow(readState())
    val uiState: StateFlow<PermissionUiState> = mutableState.asStateFlow()

    fun createGrantIntent(): Intent = storageAccessor.createGrantIntent()

    fun requiredRuntimePermissions(): Array<String> =
        storageAccessor.requiredRuntimePermissions()

    fun onGrantResult(resultData: Intent?) {
        val failed = runCatching { storageAccessor.persistGrantResult(resultData) }.isFailure
        mutableState.value = readState().copy(failed = failed)
    }

    fun onRuntimePermissionResult() {
        refresh()
    }

    fun refresh() {
        mutableState.value = readState()
    }

    private fun readState() = PermissionUiState(
        mode = storageAccessor.grantMode,
        granted = storageAccessor.hasExtendedAccess,
    )
}
