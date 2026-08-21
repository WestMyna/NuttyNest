package com.nuttynest.storage.feature.nest

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nuttynest.storage.R
import com.nuttynest.storage.core.designsystem.component.AppScaffold
import com.nuttynest.storage.core.designsystem.component.NutButton
import com.nuttynest.storage.core.designsystem.component.NutButtonVariant
import com.nuttynest.storage.core.designsystem.component.NutCardVariant
import com.nuttynest.storage.core.designsystem.component.NutDialog
import com.nuttynest.storage.core.designsystem.component.NutEmpty
import com.nuttynest.storage.core.designsystem.component.NutEmptyAnim
import com.nuttynest.storage.core.designsystem.component.NutListHeight
import com.nuttynest.storage.core.designsystem.component.NutListItem
import com.nuttynest.storage.core.designsystem.component.NuttyCard
import com.nuttynest.storage.core.designsystem.component.TopBar
import com.nuttynest.storage.core.designsystem.placeholder.NutIcon
import com.nuttynest.storage.core.designsystem.placeholder.NutIllus
import com.nuttynest.storage.core.designsystem.theme.NuttyTheme
import com.nuttynest.storage.core.designsystem.theme.NuttyType
import com.nuttynest.storage.core.common.pluralCount
import com.nuttynest.storage.core.common.currentLocale
import com.nuttynest.storage.core.common.formatSizeParts
import com.nuttynest.storage.core.common.formatSize
import com.nuttynest.storage.domain.model.ScanState
import com.nuttynest.storage.core.designsystem.theme.iconName
import com.nuttynest.storage.core.designsystem.theme.CategoryKey

@Composable
fun ScanningScreen(
    onBack: () -> Unit,
    onDone: () -> Unit,
    variant: String? = null,
    viewModel: ScanViewModel = hiltViewModel(),
) {
    var askStop by remember(variant) { mutableStateOf(variant == "dialog") }
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val session = state.session

    LaunchedEffect(variant) {
        if (variant == null) viewModel.startIfNeeded()
    }
    LaunchedEffect(session?.id, session?.state, variant) {
        // Debug 逐页截图会传入 variant，用它冻结 P-02，避免真机历史会话已完成时
        // 直达后立刻跳到 P-03。正常流程 variant 为 null，行为完全不变。
        if (variant == null && session?.state == ScanState.COMPLETED) onDone()
    }

    Box(Modifier.fillMaxSize()) {
        AppScaffold(topBar = { TopBar(onBack = { askStop = true }) }) {
            if (state.startFailed || session?.state == ScanState.FAILED) {
                NutEmpty(
                    illus = "il_empty_error",
                    title = stringResource(R.string.scan_failed_title),
                    desc = stringResource(
                        if (session?.errorMessage == "permission_required") {
                            R.string.scan_permission_required
                        } else {
                            R.string.scan_failed_desc
                        },
                    ),
                    action = {
                        NutButton(
                            label = stringResource(R.string.common_retry),
                            onClick = viewModel::retry,
                        )
                    },
                )
            } else {
                Column(
                    Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    NutIllus("il_scene_scan", size = 200.dp)
                    Spacer(Modifier.height(8.dp))
                    Text(stringResource(R.string.scan_title), style = NuttyType.h2)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = session?.currentLocation?.let { stringResource(R.string.scan_path, it) }
                            ?: stringResource(R.string.scan_preparing),
                        style = NuttyType.c1,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(24.dp))
                    LinearProgressIndicator(
                        modifier = Modifier.fillMaxWidth().height(10.dp).clip(CircleShape),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant,
                    )
                    Spacer(Modifier.height(24.dp))
                    FindingSticker(session?.indexedCount ?: 0L)
                    Spacer(Modifier.height(40.dp))
                    NutButton(
                        label = stringResource(R.string.scan_stop),
                        variant = NutButtonVariant.Text,
                        onClick = { askStop = true },
                    )
                }
            }
        }
        if (askStop) NutDialog(
            title = stringResource(R.string.scan_stop_confirm_title),
            desc = stringResource(R.string.scan_stop_confirm_desc),
            confirmText = stringResource(R.string.scan_stop_confirm_ok),
            cancelText = stringResource(R.string.scan_stop_confirm_cancel),
            illus = "il_scene_scan",
            onConfirm = {
                viewModel.cancel()
                onBack()
            },
            onCancel = { askStop = false },
        )
    }
}

@Composable
private fun FindingSticker(indexedCount: Long) {
    Column(
        Modifier.widthIn(min = 74.dp, max = 132.dp).heightIn(min = 82.dp).clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surface).padding(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        NutIcon("ic_folder", size = 20.dp)
        Text(
            stringResource(R.string.scan_indexed),
            style = NuttyType.c2,
            maxLines = 2,
            textAlign = TextAlign.Center,
        )
        Text(
            pluralCount(R.plurals.common_items, indexedCount.coerceAtMost(Int.MAX_VALUE.toLong()).toInt()),
            style = NuttyType.c1,
            fontWeight = FontWeight.SemiBold,
            maxLines = 2,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
fun ResultScreen(
    onBack: () -> Unit,
    variant: String? = null,
    viewModel: NestViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val locale = currentLocale()
    val rows = state.categories.filter { it.count > 0 && !it.unreachable }
    val empty = variant == "empty" || rows.isEmpty()
    val indexedSize = formatSizeParts(state.storage.indexedBytes, locale)

    AppScaffold(
        topBar = {
            TopBar(
                onBack = onBack,
                actions = {
                    NutButton(
                        label = stringResource(R.string.common_done),
                        variant = NutButtonVariant.Text,
                        onClick = onBack,
                    )
                },
            )
        },
    ) {
        if (empty) {
            NutEmpty(
                "il_empty_all_clean",
                stringResource(R.string.result_empty_title),
                desc = stringResource(R.string.result_empty_desc),
                anim = NutEmptyAnim.Sparkle,
            )
        } else {
            Column(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                NutIllus("il_scene_celebrate", size = 240.dp)
                Text(
                    stringResource(R.string.result_indexed_title),
                    style = NuttyType.t2,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                )
                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(indexedSize.value, style = NuttyType.d2)
                    Text(
                        indexedSize.unit,
                        style = NuttyType.t1,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Text(
                    stringResource(R.string.result_indexed_desc),
                    style = NuttyType.t2,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(24.dp))
                NuttyCard(modifier = Modifier.fillMaxWidth(), variant = NutCardVariant.Group) {
                    rows.forEachIndexed { index, row ->
                        NutListItem(
                            height = NutListHeight.Double,
                            divider = index != rows.lastIndex,
                            leading = { NutIcon(row.category.iconName, size = 32.dp) },
                        ) {
                            Text(resultCategoryLabel(row.category), style = NuttyType.t1)
                            Text(
                                "${pluralCount(R.plurals.common_items, row.count)} · ${formatSize(row.bytes, locale)}",
                                style = NuttyType.c1,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun resultCategoryLabel(category: CategoryKey): String = stringResource(
    when (category) {
        CategoryKey.IMAGE -> R.string.cat_image
        CategoryKey.VIDEO -> R.string.cat_video
        CategoryKey.AUDIO -> R.string.cat_audio
        CategoryKey.DOC -> R.string.cat_doc
        CategoryKey.APK -> R.string.cat_apk
        CategoryKey.ARCHIVE -> R.string.cat_archive
        CategoryKey.APP -> R.string.cat_app
        CategoryKey.OTHER -> R.string.cat_other
    },
)
