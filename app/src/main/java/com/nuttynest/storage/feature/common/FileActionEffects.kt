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

/** Owns the one Android UI boundary required by MediaStore: the system delete consent dialog. */
@Composable
fun BoxScope.FileActionEffects(
    viewModel: FileActionsViewModel,
    bottomOffset: Dp = 104.dp,
    onMoved: () -> Unit = {},
) {
    val context = LocalContext.current
    val confirmation by viewModel.confirmation.collectAsStateWithLifecycle()
    var activeOperationId by remember { mutableStateOf<String?>(null) }
    var feedback by remember { mutableStateOf<FileActionEvent?>(null) }

    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult(),
    ) { result ->
        activeOperationId?.let { operationId ->
            viewModel.resolveConfirmation(operationId, result.resultCode == Activity.RESULT_OK)
        }
        activeOperationId = null
    }

    LaunchedEffect(confirmation?.operationId) {
        val request = confirmation ?: return@LaunchedEffect
        if (Build.VERSION.SDK_INT < 30 || request.contentUris.isEmpty()) {
            viewModel.resolveConfirmation(request.operationId, approved = false)
            return@LaunchedEffect
        }
        val pendingIntent = runCatching {
            MediaStore.createDeleteRequest(
                context.contentResolver,
                request.contentUris.map { it.toUri() },
            )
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
            if (event is FileActionEvent.MovedToHollow) onMoved()
        }
    }

    feedback?.let { event ->
        val message = when (event) {
            is FileActionEvent.MovedToHollow -> stringResource(R.string.snack_deleted, event.count.toString())
            is FileActionEvent.Failed -> stringResource(R.string.snack_operation_failed)
        }
        NutSnackbar(message, bottomOffset = bottomOffset, onTimeout = { feedback = null })
    }
}
