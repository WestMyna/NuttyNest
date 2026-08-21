package com.nuttynest.storage.feature.burrow

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nuttynest.storage.R
import com.nuttynest.storage.core.common.Formatters
import com.nuttynest.storage.core.common.currentLocale
import com.nuttynest.storage.core.common.formatSize
import com.nuttynest.storage.core.common.pluralCount
import com.nuttynest.storage.core.designsystem.component.AppScaffold
import com.nuttynest.storage.core.designsystem.component.NutCardVariant
import com.nuttynest.storage.core.designsystem.component.NutDialog
import com.nuttynest.storage.core.designsystem.component.NutEmpty
import com.nuttynest.storage.core.designsystem.component.NutEmptyAnim
import com.nuttynest.storage.core.designsystem.component.NutListHeight
import com.nuttynest.storage.core.designsystem.component.NutListItem
import com.nuttynest.storage.core.designsystem.component.NutSnackbar
import com.nuttynest.storage.core.designsystem.component.NuttyCard
import com.nuttynest.storage.core.designsystem.component.SelectTopBar
import com.nuttynest.storage.core.designsystem.component.TopBar
import com.nuttynest.storage.core.designsystem.component.pressClickable
import com.nuttynest.storage.core.designsystem.component.biz.BulkActionBar
import com.nuttynest.storage.core.designsystem.component.biz.NutThumb
import com.nuttynest.storage.core.designsystem.component.biz.PageIntro
import com.nuttynest.storage.core.designsystem.theme.CategoryKey
import com.nuttynest.storage.core.designsystem.theme.NuttyType
import com.nuttynest.storage.core.media.ApkIconModel
import com.nuttynest.storage.feature.common.categoryKeyFor
import java.io.File
import java.util.concurrent.TimeUnit

/** P-16 tree hollow backed by private files plus Room metadata. */
@Composable
fun HollowScreen(
    onBack: () -> Unit,
    variant: String? = null,
    bottomNav: @Composable () -> Unit = {},
    viewModel: HollowViewModel = hiltViewModel(),
) {
    val locale = currentLocale()
    val realItems by viewModel.items.collectAsStateWithLifecycle()
    val items = if (variant == "empty") emptyList() else realItems
    var selectionMode by remember(variant) { mutableStateOf(variant == "selected") }
    var selected by remember(variant) { mutableStateOf(emptySet<String>()) }
    var purging by remember(variant) { mutableStateOf(variant == "dialog") }
    var snackbar by remember { mutableStateOf<HollowEvent?>(null) }
    val totalBytes = items.sumOf { it.sizeBytes }
    val selectedBytes = items.filter { it.id in selected }.sumOf { it.sizeBytes }
    val allIds = items.mapTo(linkedSetOf()) { it.id }

    LaunchedEffect(viewModel) { viewModel.events.collect { snackbar = it } }

    Box(Modifier.fillMaxSize()) {
        AppScaffold(
            topBar = {
                if (selectionMode) {
                    SelectTopBar(
                        count = selected.size,
                        allSelected = allIds.isNotEmpty() && selected.containsAll(allIds),
                        onExit = { selectionMode = false; selected = emptySet() },
                        onSelectAll = { selected = if (selected.containsAll(allIds)) emptySet() else allIds },
                    )
                } else {
                    TopBar(
                        title = stringResource(R.string.burrow_hollow_title),
                        onBack = onBack,
                        actions = {
                            if (items.isNotEmpty()) {
                                Text(
                                    text = stringResource(R.string.burrow_hollow_empty_all),
                                    style = NuttyType.t2,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.pressClickable { purging = true }.padding(horizontal = 16.dp, vertical = 12.dp),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        },
                    )
                }
            },
            bottomNav = if (selectionMode) null else bottomNav,
            bottom = if (selectionMode) {{
                BulkActionBar(
                    count = selected.size,
                    sizeText = formatSize(selectedBytes, locale),
                    compact = true,
                    deleteText = stringResource(R.string.common_restore),
                    deleteIcon = "ic_refresh",
                    allSelected = allIds.isNotEmpty() && selected.containsAll(allIds),
                    onSelectAll = { selected = if (selected.containsAll(allIds)) emptySet() else allIds },
                    onDelete = {
                        if (selected.isNotEmpty()) {
                            viewModel.restore(selected)
                            selectionMode = false
                            selected = emptySet()
                        }
                    },
                )
            }} else null,
        ) {
            if (items.isEmpty()) {
                NutEmpty(
                    "il_empty_hollow",
                    stringResource(R.string.burrow_hollow_empty_title),
                    desc = stringResource(R.string.burrow_hollow_empty_desc),
                    anim = NutEmptyAnim.Leaf,
                )
            } else {
                PageIntro(
                    illus = "il_func_hollow",
                    title = stringResource(
                        R.string.burrow_hollow_summary,
                        items.size.toString(),
                        formatSize(totalBytes, locale),
                    ),
                    sub = stringResource(R.string.burrow_hollow_auto_clear),
                )
                Box(Modifier.height(9.dp))
                NuttyCard(
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    variant = NutCardVariant.Group,
                ) {
                    items.forEachIndexed { index, item ->
                        val previewCategory = categoryKeyFor(item.displayName, item.mimeType)
                        val previewModel = when {
                            item.isDirectory -> null
                            previewCategory == CategoryKey.APK -> ApkIconModel(
                                stableKey = "hollow:${item.id}:${item.sizeBytes}:${item.deletedAtMillis}",
                                displayName = item.displayName,
                                path = item.hollowPath,
                                contentUri = null,
                                sizeBytes = item.sizeBytes,
                            )
                            previewCategory in setOf(CategoryKey.IMAGE, CategoryKey.VIDEO) -> File(item.hollowPath)
                            else -> null
                        }
                        val remainingDays = item.expireAtMillis?.let { expiry ->
                            TimeUnit.MILLISECONDS.toDays((expiry - System.currentTimeMillis()).coerceAtLeast(0L)).toInt()
                        }
                        val originText = stringResource(R.string.burrow_hollow_origin, item.originalParentPath)
                        val expiryText = remainingDays?.let {
                            pluralCount(R.plurals.burrow_hollow_expire_days, it)
                        }
                        NutListItem(
                            height = NutListHeight.Thumb,
                            selectable = selectionMode,
                            selected = item.id in selected,
                            onToggle = { selected = selected.toggle(item.id) },
                            onClick = { if (selectionMode) selected = selected.toggle(item.id) },
                            onLongClick = {
                                selectionMode = true
                                selected = selected + item.id
                            },
                            divider = index != items.lastIndex,
                            leading = {
                                NutThumb(
                                    size = 56.dp,
                                    model = previewModel,
                                    category = previewCategory,
                                )
                            },
                            trailing = { RestorePill { viewModel.restore(listOf(item.id)) } },
                        ) {
                            Text(item.displayName, style = NuttyType.t1, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                "${formatSize(item.sizeBytes, locale)} · ${stringResource(R.string.burrow_hollow_deleted_at, Formatters.relativeTime(item.deletedAtMillis))}",
                                style = NuttyType.c1,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                listOfNotNull(originText, expiryText).joinToString(" · "),
                                style = NuttyType.c1,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }

        if (purging) {
            NutDialog(
                title = stringResource(R.string.burrow_hollow_purge_title),
                desc = stringResource(R.string.burrow_hollow_purge_desc),
                warnText = stringResource(R.string.dialog_delete_forever_desc),
                confirmText = stringResource(R.string.common_delete_forever),
                cancelText = stringResource(R.string.common_cancel),
                destructive = true,
                illus = "il_func_hollow",
                onConfirm = { viewModel.purgeAll(); purging = false },
                onCancel = { purging = false },
            )
        }

        snackbar?.let { event ->
            val message = when (event) {
                is HollowEvent.Restored -> stringResource(R.string.snack_restored, event.count.toString())
                is HollowEvent.Purged -> stringResource(R.string.snack_purged, event.count.toString())
                HollowEvent.Failed -> stringResource(R.string.snack_operation_failed)
            }
            NutSnackbar(message, bottomOffset = 104.dp, onTimeout = { snackbar = null })
        }
    }
}

private fun Set<String>.toggle(id: String): Set<String> = if (id in this) this - id else this + id

@Composable
private fun RestorePill(onClick: () -> Unit) {
    Box(
        Modifier.heightIn(min = 32.dp).widthIn(min = 64.dp)
            .border(1.5.dp, MaterialTheme.colorScheme.outline, CircleShape)
            .pressClickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 5.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            stringResource(R.string.common_restore),
            style = NuttyType.c1,
            color = MaterialTheme.colorScheme.secondary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
