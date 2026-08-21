package com.nuttynest.storage.feature.common

import android.app.Activity
import android.os.Build
import android.provider.MediaStore
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nuttynest.storage.R
import com.nuttynest.storage.core.designsystem.component.NutSnackbar

@Composable
fun BoxScope.TransferActionEffects(
    viewModel: MoveTargetViewModel,
    bottomOffset: Dp = 104.dp,
    onCompleted: () -> Unit,
) {
    val context = LocalContext.current
    val confirmation by viewModel.confirmation.collectAsStateWithLifecycle()
    var activeOperationId by remember { mutableStateOf<String?>(null) }
    var feedback by remember { mutableStateOf<TransferEvent?>(null) }

    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult(),
    ) { result ->
        activeOperationId?.let { viewModel.resolveConfirmation(it, result.resultCode == Activity.RESULT_OK) }
        activeOperationId = null
    }

    LaunchedEffect(confirmation?.operationId) {
        val request = confirmation ?: return@LaunchedEffect
        if (Build.VERSION.SDK_INT < 30 || request.contentUris.isEmpty()) {
            viewModel.resolveConfirmation(request.operationId, approved = false)
            return@LaunchedEffect
        }
        val pendingIntent = runCatching {
            MediaStore.createDeleteRequest(context.contentResolver, request.contentUris.map { it.toUri() })
        }.getOrNull()
        if (pendingIntent == null) {
            viewModel.resolveConfirmation(request.operationId, approved = false)
        } else {
            activeOperationId = request.operationId
            launcher.launch(IntentSenderRequest.Builder(pendingIntent.intentSender).build())
        }
    }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            feedback = event
            if (event is TransferEvent.Completed && event.succeeded > 0) onCompleted()
        }
    }

    feedback?.let { event ->
        val text = when (event) {
            is TransferEvent.Completed -> if (event.failed > 0) {
                stringResource(
                    R.string.snack_transfer_with_failures,
                    event.succeeded.toString(),
                    event.skipped.toString(),
                    event.failed.toString(),
                )
            } else if (event.skipped > 0) {
                stringResource(R.string.snack_transfer_partial, event.succeeded.toString(), event.skipped.toString())
            } else {
                stringResource(R.string.snack_transfer_done, event.succeeded.toString())
            }
            TransferEvent.DirectoryCreated -> stringResource(R.string.snack_folder_created)
            TransferEvent.Cancelled -> stringResource(R.string.snack_transfer_cancelled)
            is TransferEvent.Failed -> when (event.reason) {
                com.nuttynest.storage.domain.model.FileOperationFailure.NAME_CONFLICT -> stringResource(R.string.snack_name_conflict)
                com.nuttynest.storage.domain.model.FileOperationFailure.INVALID_NAME -> stringResource(R.string.snack_invalid_name)
                else -> stringResource(R.string.snack_operation_failed)
            }
        }
        NutSnackbar(text, bottomOffset = bottomOffset, onTimeout = { feedback = null })
    }
}
