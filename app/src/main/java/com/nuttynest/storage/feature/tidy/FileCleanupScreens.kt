package com.nuttynest.storage.feature.tidy

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nuttynest.storage.R
import com.nuttynest.storage.core.common.Formatters
import com.nuttynest.storage.core.common.currentLocale
import com.nuttynest.storage.core.common.formatSize
import com.nuttynest.storage.core.designsystem.component.AppScaffold
import com.nuttynest.storage.core.designsystem.component.BottomPrimaryAction
import com.nuttynest.storage.core.designsystem.component.isScrolledPastTop
import com.nuttynest.storage.core.designsystem.component.NutButton
import com.nuttynest.storage.core.designsystem.component.NutCardVariant
import com.nuttynest.storage.core.designsystem.component.NutDialog
import com.nuttynest.storage.core.designsystem.component.NutEmpty
import com.nuttynest.storage.core.designsystem.component.NutEmptyAnim
import com.nuttynest.storage.core.designsystem.component.NutListHeight
import com.nuttynest.storage.core.designsystem.component.NutListItem
import com.nuttynest.storage.core.designsystem.component.NuttyCard
import com.nuttynest.storage.core.designsystem.component.TopBar
import com.nuttynest.storage.core.designsystem.component.biz.BulkActionBar
import com.nuttynest.storage.core.designsystem.component.biz.ChipRow
import com.nuttynest.storage.core.designsystem.component.biz.NutThumb
import com.nuttynest.storage.core.designsystem.component.biz.PageIntro
import com.nuttynest.storage.core.designsystem.placeholder.NutIcon
import com.nuttynest.storage.core.designsystem.theme.NuttyType
import com.nuttynest.storage.domain.model.IndexedFile
import com.nuttynest.storage.feature.common.FileActionEffects
import com.nuttynest.storage.feature.common.FileActionsViewModel
import com.nuttynest.storage.feature.common.thumbnailModel
import com.nuttynest.storage.feature.common.displayParentPath
import com.nuttynest.storage.feature.common.toCategoryKey

private enum class EmptyTab(val label: Int) {
    File(R.string.tidy_empty_tab_file),
    Dir(R.string.tidy_empty_tab_dir),
}

@Composable
fun EmptyShellScreen(
    onBack: () -> Unit,
    variant: String? = null,
    bottomNav: @Composable () -> Unit = {},
    viewModel: EmptyShellViewModel = hiltViewModel(),
    fileActions: FileActionsViewModel = hiltViewModel(),
) {
    val listState = rememberLazyListState()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val candidates = (state as? EmptyShellState.Ready)?.candidates
    var tab by remember { mutableStateOf(EmptyTab.File) }
    val realItems = when (tab) {
        EmptyTab.File -> candidates?.files.orEmpty()
        EmptyTab.Dir -> candidates?.directories.orEmpty()
    }
    val pageItems = if (variant == "empty") emptyList() else realItems
    val ids = pageItems.mapTo(linkedSetOf(), IndexedFile::id)
    var selected by remember(variant) { mutableStateOf(emptySet<String>()) }
    var initializedTabs by remember { mutableStateOf(emptySet<EmptyTab>()) }
    var confirming by remember(variant) { mutableStateOf(variant == "dialog") }

    LaunchedEffect(tab, ids) {
        if (tab !in initializedTabs && ids.isNotEmpty()) {
            selected = ids
            initializedTabs = initializedTabs + tab
        } else {
            selected = selected.intersect(ids)
        }
    }

    Box(Modifier.fillMaxSize()) {
        AppScaffold(
            scrolled = listState.isScrolledPastTop(),
            topBar = { TopBar(title = stringResource(R.string.tidy_empty_title), onBack = onBack) },
            bottom = if (pageItems.isNotEmpty()) {{
                BulkActionBar(
                    count = selected.size,
                    sizeText = stringResource(R.string.tidy_empty_zero_byte),
                    compact = true,
                    allSelected = ids.isNotEmpty() && selected.containsAll(ids),
                    onSelectAll = { selected = if (selected.containsAll(ids)) emptySet() else ids },
                    onDelete = { if (selected.isNotEmpty()) confirming = true },
                )
            }} else null,
            bottomNav = bottomNav,
        ) {
            LazyColumn(Modifier.fillMaxSize(), state = listState) {
                item {
                    ChipRow(
                        EmptyTab.entries,
                        tab,
                        { stringResource(it.label) },
                        { tab = it; selected = emptySet() },
                        Modifier.padding(bottom = 8.dp),
                    )
                }
                when {
                    variant == "error" || state is EmptyShellState.Error -> item {
                        NutEmpty("il_empty_error", stringResource(R.string.empty_error_title), desc = stringResource(R.string.empty_error_desc))
                    }
                    state is EmptyShellState.Loading -> item {
                        Box(Modifier.fillParentMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
                    }
                    pageItems.isEmpty() -> item {
                        NutEmpty(
                            "il_empty_all_clean",
                            stringResource(R.string.tidy_empty_none_title),
                            desc = stringResource(R.string.tidy_empty_none_desc),
                            anim = NutEmptyAnim.Sparkle,
                            modifier = Modifier.padding(top = 8.dp),
                        )
                    }
                    else -> {
                        item {
                            PageIntro(
                                "il_func_empty",
                                stringResource(
                                    if (tab == EmptyTab.File) R.string.tidy_empty_summary else R.string.tidy_empty_dir_summary,
                                    Formatters.number(pageItems.size.toLong(), currentLocale()),
                                ),
                                modifier = Modifier.padding(top = 8.dp),
                            )
                        }
                        items(pageItems, key = IndexedFile::id) { item -> EmptyCandidateRow(item, item.id in selected) {
                            selected = selected.toggleValue(item.id)
                        } }
                        item { Spacer(Modifier.height(24.dp)) }
                    }
                }
            }
        }

        if (confirming) {
            DeleteToHollowDialog(selected.size, onConfirm = {
                fileActions.moveToHollow(selected, sourceFeature = "empty_items")
                confirming = false
            }, onCancel = { confirming = false })
        }
        FileActionEffects(fileActions) { selected = emptySet() }
    }
}

@Composable
private fun EmptyCandidateRow(item: IndexedFile, selected: Boolean, onToggle: () -> Unit) {
    NuttyCard(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 5.dp),
        variant = NutCardVariant.Plain,
        contentPadding = 0.dp,
    ) {
        NutListItem(
            height = NutListHeight.Double,
            selectable = true,
            selected = selected,
            onToggle = onToggle,
            divider = false,
            leading = {
                if (item.isDirectory) {
                    NutIcon("ic_folder", size = 28.dp)
                } else {
                    NutThumb(
                        size = 48.dp,
                        category = item.category.toCategoryKey(),
                        model = item.thumbnailModel(),
                    )
                }
            },
        ) {
            Text(item.displayName, style = NuttyType.t1, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                if (item.isDirectory) item.displayParentPath() else "${stringResource(R.string.tidy_empty_zero_byte)} · ${item.displayParentPath()}",
                style = NuttyType.c1,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

private enum class DownloadGroup(val titleRes: Int) {
    Old(R.string.tidy_download_group_old),
    Aging(R.string.tidy_download_group_installed),
    Recent(R.string.tidy_download_group_recent),
}

@Composable
fun DownloadScreen(
    onBack: () -> Unit,
    variant: String? = null,
    bottomNav: @Composable () -> Unit = {},
    viewModel: DownloadCleanupViewModel = hiltViewModel(),
    fileActions: FileActionsViewModel = hiltViewModel(),
) {
    val listState = rememberLazyListState()
    val locale = currentLocale()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val items = if (variant == "empty") emptyList() else (state as? CleanupListState.Ready)?.items.orEmpty()
    val now = System.currentTimeMillis()
    val groups = DownloadGroup.entries.associateWith { group -> items.filter { it.downloadGroup(now) == group } }
    val suggestedIds = groups[DownloadGroup.Old].orEmpty().mapTo(linkedSetOf(), IndexedFile::id)
    var selected by remember(variant) { mutableStateOf(emptySet<String>()) }
    var initialized by remember(variant) { mutableStateOf(false) }
    var confirming by remember(variant) { mutableStateOf(variant == "dialog") }
    val selectedBytes = items.filter { it.id in selected }.sumOf { it.sizeBytes }

    LaunchedEffect(items.map(IndexedFile::id)) {
        if (!initialized && items.isNotEmpty()) {
            selected = suggestedIds
            initialized = true
        } else {
            selected = selected.intersect(items.mapTo(hashSetOf(), IndexedFile::id))
        }
    }

    Box(Modifier.fillMaxSize()) {
        AppScaffold(
            scrolled = listState.isScrolledPastTop(),
            topBar = { TopBar(title = stringResource(R.string.tidy_download_title), onBack = onBack) },
            bottom = if (items.isNotEmpty()) {{
                BottomPrimaryAction(
                    onClick = { if (selected.isNotEmpty()) confirming = true },
                    enabled = selected.isNotEmpty(),
                    label = stringResource(R.string.result_action, formatSize(selectedBytes, locale)),
                )
            }} else null,
            bottomNav = bottomNav,
        ) {
            LazyColumn(Modifier.fillMaxSize(), state = listState) {
                when {
                    variant == "error" || state is CleanupListState.Error -> item {
                        NutEmpty("il_empty_error", stringResource(R.string.empty_error_title), desc = stringResource(R.string.empty_error_desc))
                    }
                    state is CleanupListState.Loading -> item {
                        Box(Modifier.fillParentMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
                    }
                    items.isEmpty() -> item {
                        NutEmpty(
                            "il_empty_box",
                            stringResource(R.string.tidy_download_empty_title),
                            desc = stringResource(R.string.tidy_download_empty_desc),
                            anim = NutEmptyAnim.Sway,
                        )
                    }
                    else -> {
                        item {
                            PageIntro(
                                "il_func_download",
                                stringResource(
                                    R.string.tidy_download_summary,
                                    Formatters.number(items.size.toLong(), locale),
                                    formatSize(items.sumOf { it.sizeBytes }, locale),
                                ),
                                size = 56.dp,
                            )
                        }
                        groups.forEach { (group, groupItems) ->
                            if (groupItems.isNotEmpty()) {
                                item { SectionTitle(stringResource(group.titleRes), "(${groupItems.size})") }
                                items(groupItems, key = IndexedFile::id) { item ->
                                    DownloadRow(item, item.ageDays(now), item.id in selected) {
                                        selected = selected.toggleValue(item.id)
                                    }
                                }
                                item { Box(Modifier.height(16.dp)) }
                            }
                        }
                    }
                }
            }
        }
        if (confirming) {
            DeleteToHollowDialog(selected.size, onConfirm = {
                fileActions.moveToHollow(selected, sourceFeature = "downloads")
                confirming = false
            }, onCancel = { confirming = false })
        }
        FileActionEffects(fileActions, bottomOffset = 112.dp) { selected = emptySet() }
    }
}

@Composable
private fun DownloadRow(item: IndexedFile, days: Int, selected: Boolean, onToggle: () -> Unit) {
    NuttyCard(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
        variant = NutCardVariant.Plain,
        contentPadding = 0.dp,
    ) {
        NutListItem(
            height = NutListHeight.Thumb,
            selectable = true,
            selected = selected,
            onToggle = onToggle,
            divider = false,
            leading = {
                NutThumb(size = 48.dp, category = item.category.toCategoryKey(), model = item.thumbnailModel())
            },
        ) {
            Text(item.displayName, style = NuttyType.t1, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                "${formatSize(item.sizeBytes, currentLocale())} · ${stringResource(R.string.tidy_download_kept_days, Formatters.number(days.toLong(), currentLocale()))}",
                style = NuttyType.c1,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                stringResource(R.string.tidy_download_location, item.displayParentPath()),
                style = NuttyType.c1,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun DeleteToHollowDialog(count: Int, onConfirm: () -> Unit, onCancel: () -> Unit) {
    NutDialog(
        illus = "il_func_delete_v2",
        title = stringResource(R.string.dialog_delete_title),
        desc = stringResource(R.string.dialog_delete_desc, count.toString()),
        confirmText = stringResource(R.string.common_delete),
        cancelText = stringResource(R.string.common_cancel),
        onConfirm = onConfirm,
        onCancel = onCancel,
    )
}

private fun IndexedFile.ageDays(now: Long): Int =
    ((now - lastModifiedMillis).coerceAtLeast(0L) / DOWNLOAD_DAY_MILLIS).toInt()

private fun IndexedFile.downloadGroup(now: Long): DownloadGroup = when (ageDays(now)) {
    in 90..Int.MAX_VALUE -> DownloadGroup.Old
    in 30..89 -> DownloadGroup.Aging
    else -> DownloadGroup.Recent
}

private fun Set<String>.toggleValue(id: String): Set<String> = if (id in this) this - id else this + id

private const val DOWNLOAD_DAY_MILLIS = 24L * 60L * 60L * 1_000L
