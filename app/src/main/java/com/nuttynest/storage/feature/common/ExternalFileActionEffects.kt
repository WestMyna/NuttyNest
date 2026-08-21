package com.nuttynest.storage.feature.common

import android.content.ClipData
import android.content.Intent
import android.net.Uri
import android.app.Activity
import android.os.Build
import android.provider.MediaStore
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nuttynest.storage.R
import com.nuttynest.storage.core.designsystem.component.NutSnackbar
import com.nuttynest.storage.domain.model.ExternalFileAction

@Composable
fun BoxScope.ExternalFileActionEffects(
    viewModel: ExternalFileActionsViewModel,
    bottomOffset: Dp = 104.dp,
    onRenamed: () -> Unit = {},
) {
    val context = LocalContext.current
    val confirmation by viewModel.confirmation.collectAsStateWithLifecycle()
    var activeOperationId by remember { mutableStateOf<String?>(null) }
    var message by remember { mutableStateOf<Int?>(null) }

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
            MediaStore.createWriteRequest(context.contentResolver, request.contentUris.map { it.toUri() })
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
            when (event) {
                is ExternalFileEvent.Open -> runCatching {
                    context.startActivity(event.action.openIntent())
                }.onFailure { message = R.string.snack_no_app_to_open }
                is ExternalFileEvent.Share -> runCatching {
                    context.startActivity(Intent.createChooser(event.action.shareIntent(), null))
                }.onFailure { message = R.string.snack_operation_failed }
                ExternalFileEvent.Renamed -> {
                    message = R.string.snack_renamed
                    onRenamed()
                }
                is ExternalFileEvent.Failed -> message = when (event.reason) {
                    com.nuttynest.storage.domain.model.FileOperationFailure.INVALID_NAME -> R.string.snack_invalid_name
                    com.nuttynest.storage.domain.model.FileOperationFailure.NAME_CONFLICT -> R.string.snack_name_conflict
                    else -> R.string.snack_operation_failed
                }
            }
        }
    }

    message?.let { text ->
        NutSnackbar(stringResource(text), bottomOffset = bottomOffset, onTimeout = { message = null })
    }
}

private fun ExternalFileAction.openIntent(): Intent = Intent(Intent.ACTION_VIEW).apply {
    setDataAndType(contentUris.first().toUri(), mimeType)
    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    attachClipData(contentUris)
}

private fun ExternalFileAction.shareIntent(): Intent {
    val uris = ArrayList(contentUris.map(String::toUri))
    return if (uris.size == 1) {
        Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uris.single())
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            attachClipData(contentUris)
        }
    } else {
        Intent(Intent.ACTION_SEND_MULTIPLE).apply {
            type = mimeType
            putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            attachClipData(contentUris)
        }
    }
}

private fun Intent.attachClipData(uriStrings: List<String>) {
    val uris = uriStrings.map(String::toUri)
    if (uris.isEmpty()) return
    clipData = ClipData.newRawUri("NuttyNest file", uris.first()).also { clip ->
        uris.drop(1).forEach { uri: Uri -> clip.addItem(ClipData.Item(uri)) }
    }
}
