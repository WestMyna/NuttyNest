package com.nuttynest.storage.feature.common

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.nuttynest.storage.R
import com.nuttynest.storage.core.common.currentLocale
import com.nuttynest.storage.core.common.formatSize
import com.nuttynest.storage.core.designsystem.component.NutButton
import com.nuttynest.storage.core.designsystem.component.NutButtonVariant
import com.nuttynest.storage.core.designsystem.component.NutCardVariant
import com.nuttynest.storage.core.designsystem.component.NuttyCard
import com.nuttynest.storage.core.designsystem.theme.NuttyType
import com.nuttynest.storage.domain.model.TransferProgress

@Composable
fun TransferProgressDialog(progress: TransferProgress, onCancel: () -> Unit) {
    val locale = currentLocale()
    val view = LocalView.current
    DisposableEffect(view) {
        val wasKeepingScreenOn = view.keepScreenOn
        view.keepScreenOn = true
        onDispose { view.keepScreenOn = wasKeepingScreenOn }
    }
    val fraction = when {
        progress.totalBytes > 0 -> progress.copiedBytes.toFloat() / progress.totalBytes
        progress.totalItems > 0 -> progress.processedItems.toFloat() / progress.totalItems
        else -> 0f
    }.coerceIn(0f, 1f)
    Dialog(
        onDismissRequest = {},
        properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false),
    ) {
        NuttyCard(
            modifier = Modifier.fillMaxWidth(),
            variant = NutCardVariant.Plain,
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    stringResource(R.string.transfer_progress_title, progress.currentFileName),
                    style = NuttyType.h2,
                )
                Text(
                    stringResource(
                        R.string.transfer_progress_items,
                        progress.processedItems.toString(),
                        progress.totalItems.toString(),
                    ),
                    style = NuttyType.t2,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                LinearProgressIndicator(
                    progress = { fraction },
                    modifier = Modifier.fillMaxWidth(),
                )
                if (progress.totalBytes > 0) Text(
                    "${formatSize(progress.copiedBytes, locale)} / ${formatSize(progress.totalBytes, locale)}",
                    style = NuttyType.c1,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                NutButton(
                    onClick = onCancel,
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                    variant = NutButtonVariant.Secondary,
                    label = stringResource(R.string.common_cancel),
                )
            }
        }
    }
}
