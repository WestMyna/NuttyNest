package com.nuttynest.storage.feature.pantry

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.paging.LoadState
import androidx.paging.compose.collectAsLazyPagingItems
import com.nuttynest.storage.R
import com.nuttynest.storage.core.common.currentLocale
import com.nuttynest.storage.core.common.formatSize
import com.nuttynest.storage.core.designsystem.component.AppScaffold
import com.nuttynest.storage.core.designsystem.component.NutButton
import com.nuttynest.storage.core.designsystem.component.NutButtonVariant
import com.nuttynest.storage.core.designsystem.component.NutCardVariant
import com.nuttynest.storage.core.designsystem.component.NutEmpty
import com.nuttynest.storage.core.designsystem.component.NutDialog
import com.nuttynest.storage.core.designsystem.component.NutListHeight
import com.nuttynest.storage.core.designsystem.component.NutListItem
import com.nuttynest.storage.core.designsystem.component.NutSheet
import com.nuttynest.storage.core.designsystem.component.NuttyCard
import com.nuttynest.storage.core.designsystem.component.SelectTopBar
import com.nuttynest.storage.core.designsystem.component.TopBar
import com.nuttynest.storage.core.designsystem.component.biz.BulkActionBar
import com.nuttynest.storage.core.designsystem.component.biz.FileRow
import com.nuttynest.storage.core.designsystem.component.isScrolledPastTop
import com.nuttynest.storage.core.designsystem.component.pressClickable
import com.nuttynest.storage.core.designsystem.placeholder.NutIcon
import com.nuttynest.storage.core.designsystem.theme.NuttyType
import com.nuttynest.storage.domain.model.IndexedFile
import com.nuttynest.storage.feature.common.BrowseFilesViewModel
import com.nuttynest.storage.feature.common.FileActionEffects
import com.nuttynest.storage.feature.common.FileActionsViewModel
import com.nuttynest.storage.feature.common.ExternalFileActionEffects
import com.nuttynest.storage.feature.common.ExternalFileActionsViewModel
import com.nuttynest.storage.feature.common.NameInputSheet
import com.nuttynest.storage.feature.common.toFileRowData

/** P-07 directory browser. Directory traversal is driven by indexed paths, never by the UI. */
@Composable
fun BrowseScreen(
    onBack: () -> Unit,
    variant: String? = null,
    bottomNav: @Composable () -> Unit = {},
    onMove: (List<String>) -> Unit = {},
    onCopy: (List<String>) -> Unit = {},
    viewModel: BrowseFilesViewModel = hiltViewModel(),
    fileActions: FileActionsViewModel = hiltViewModel(),
    externalActions: ExternalFileActionsViewModel = hiltViewModel(),
) {
    val locale = currentLocale()
    val paging = viewModel.files.collectAsLazyPagingItems()
    val breadcrumbs by viewModel.breadcrumbs.collectAsStateWithLifecycle()
    val listState = rememberLazyListState()
    var selectionMode by remember(variant) { mutableStateOf(variant == "selected") }
    var selected by remember(variant) { mutableStateOf(emptySet<String>()) }
    var sheetFile by remember { mutableStateOf<IndexedFile?>(null) }
    var renamingFile by remember { mutableStateOf<IndexedFile?>(null) }
    var confirming by remember(variant) { mutableStateOf(variant == "dialog") }

    val loaded = paging.itemSnapshotList.items
    val selectableFiles = loaded.filterNot { it.isDirectory }
    val loadedIds = selectableFiles.mapTo(linkedSetOf()) { it.id }
    val selectedBytes = selectableFiles.filter { it.id in selected }.sumOf { it.sizeBytes }
    val isEmpty = variant == "empty" ||
        (paging.loadState.refresh is LoadState.NotLoading && paging.itemCount == 0)

    Box(Modifier.fillMaxSize()) {
        AppScaffold(
            scrolled = listState.isScrolledPastTop(),
            topBar = {
                if (selectionMode) {
                    SelectTopBar(
                        count = selected.size,
                        allSelected = loadedIds.isNotEmpty() && selected.containsAll(loadedIds),
                        onExit = { selectionMode = false; selected = emptySet() },
                        onSelectAll = {
                            selected = if (selected.containsAll(loadedIds)) emptySet() else loadedIds
                        },
                    )
                } else {
                    TopBar(
                        onBack = { if (!viewModel.up()) onBack() },
                        below = { Breadcrumb(breadcrumbs, viewModel::goToRoot) },
                    )
                }
            },
            bottomNav = if (selectionMode) null else bottomNav,
            bottom = if (selectionMode) {{
                BulkActionBar(
                    count = selected.size,
                    sizeText = formatSize(selectedBytes, locale),
                    allSelected = loadedIds.isNotEmpty() && selected.containsAll(loadedIds),
                    onSelectAll = {
                        selected = if (selected.containsAll(loadedIds)) emptySet() else loadedIds
                    },
                    onDelete = { if (selected.isNotEmpty()) confirming = true },
                    onMove = { onMove(selected.toList()) },
                    onCopy = { onCopy(selected.toList()) },
                    onMore = { externalActions.share(selected) },
                )
            }} else null,
        ) {
            LazyColumn(Modifier.fillMaxSize(), state = listState) {
                item { ShortcutRow(viewModel::openShortcut) }
                when {
                    paging.loadState.refresh is LoadState.Loading -> item {
                        Box(Modifier.fillParentMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator()
                        }
                    }
                    paging.loadState.refresh is LoadState.Error -> item {
                        NutEmpty(
                            illus = "il_empty_error",
                            title = stringResource(R.string.empty_error_title),
                            desc = stringResource(R.string.empty_error_desc),
                            action = {
                                NutButton(
                                    label = stringResource(R.string.common_retry),
                                    variant = NutButtonVariant.Secondary,
                                    onClick = paging::retry,
                                )
                            },
                        )
                    }
                    isEmpty -> item {
                        NutEmpty(
                            illus = "il_empty_folder",
                            title = stringResource(R.string.pantry_empty_title),
                            desc = stringResource(R.string.pantry_empty_desc),
                        )
                    }
                    else -> items(
                        count = paging.itemCount,
                        key = { index -> paging.peek(index)?.id ?: "browse-$index" },
                    ) { index ->
                        paging[index]?.let { entry ->
                            NuttyCard(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 5.dp),
                                variant = NutCardVariant.Plain,
                                contentPadding = 0.dp,
                            ) {
                                if (entry.isDirectory) {
                                    FolderRow(entry) { viewModel.open(entry) }
                                } else {
                                    FileRow(
                                        file = entry.toFileRowData(),
                                        selectable = selectionMode,
                                        selected = entry.id in selected,
                                        showMore = true,
                                        divider = false,
                                        onToggle = { selected = selected.toggle(entry.id) },
                                        onClick = {
                                            if (selectionMode) selected = selected.toggle(entry.id)
                                            else externalActions.open(entry.id)
                                        },
                                        onLongClick = {
                                            if (!selectionMode) {
                                                selectionMode = true
                                                selected = setOf(entry.id)
                                            }
                                        },
                                        onMore = { sheetFile = entry },
                                    )
                                }
                            }
                        }
                    }
                }
                item { Spacer(Modifier.height(24.dp)) }
            }
        }

        sheetFile?.let { file ->
            NutSheet(title = file.displayName, onClose = { sheetFile = null }) {
                SheetAction("ic_info", stringResource(R.string.common_open)) {
                    externalActions.open(file.id)
                    sheetFile = null
                }
                SheetAction("ic_share", stringResource(R.string.common_share)) {
                    externalActions.share(listOf(file.id))
                    sheetFile = null
                }
                SheetAction("ic_folder", stringResource(R.string.row_more_rename)) {
                    renamingFile = file
                    sheetFile = null
                }
                SheetAction("ic_hollow", stringResource(R.string.common_delete), danger = true) {
                    selected = setOf(file.id)
                    confirming = true
                    sheetFile = null
                }
                Box(Modifier.height(8.dp))
            }
        }

        if (confirming) {
            NutDialog(
                illus = "il_func_delete_v2",
                title = stringResource(R.string.dialog_delete_title),
                desc = stringResource(R.string.dialog_delete_desc, selected.size.toString()),
                confirmText = stringResource(R.string.common_delete),
                cancelText = stringResource(R.string.common_cancel),
                onConfirm = {
                    fileActions.moveToHollow(selected, sourceFeature = "file_browser")
                    confirming = false
                },
                onCancel = { confirming = false },
            )
        }

        FileActionEffects(fileActions) {
            selectionMode = false
            selected = emptySet()
            paging.refresh()
        }
        ExternalFileActionEffects(externalActions) { paging.refresh() }
    }

    renamingFile?.let { file ->
        NameInputSheet(
            title = stringResource(R.string.common_rename),
            initialValue = file.displayName,
            hint = stringResource(R.string.common_rename),
            onClose = { renamingFile = null },
            onConfirm = { externalActions.rename(file.id, it) },
        )
    }
}

@Composable
private fun Breadcrumb(breadcrumbs: List<IndexedFile>, onRoot: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            stringResource(R.string.common_internal_storage),
            style = NuttyType.c1,
            color = if (breadcrumbs.isEmpty()) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.primary,
            modifier = Modifier.pressClickable(onClick = onRoot),
        )
        breadcrumbs.forEachIndexed { index, directory ->
            Text("/", style = NuttyType.c1, color = MaterialTheme.colorScheme.outline)
            Text(
                directory.displayName,
                style = NuttyType.c1,
                color = if (index == breadcrumbs.lastIndex) {
                    MaterialTheme.colorScheme.onSurface
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
            )
        }
    }
}

@Composable
private fun ShortcutRow(onOpen: (String) -> Unit) {
    val shortcuts = listOf(
        Triple("ic_cat_archive", R.string.pantry_shortcut_download, "Download"),
        Triple("ic_cat_image", R.string.pantry_shortcut_album, "DCIM"),
        Triple("ic_cat_doc", R.string.pantry_shortcut_doc, "Document"),
        Triple("ic_cat_app", R.string.pantry_shortcut_wechat, "MicroMsg"),
    )
    Row(
        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        shortcuts.forEach { (icon, label, hint) ->
            Column(
                Modifier.size(64.dp).clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .pressClickable { onOpen(hint) }
                    .padding(6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                NutIcon(icon, size = 24.dp)
                Text(
                    stringResource(label),
                    style = NuttyType.c2,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun FolderRow(folder: IndexedFile, onClick: () -> Unit) {
    NutListItem(
        height = NutListHeight.Single,
        showChevron = true,
        divider = false,
        onClick = onClick,
        leading = { NutIcon("ic_folder", size = 28.dp) },
    ) {
        Text(folder.displayName, style = NuttyType.t1, maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun SheetAction(icon: String, title: String, danger: Boolean = false, onClick: () -> Unit) {
    val color = if (danger) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
    NutListItem(
        height = NutListHeight.Single,
        onClick = onClick,
        leading = { NutIcon(icon, size = 24.dp) },
    ) { Text(title, style = NuttyType.t1, color = color) }
}

private fun Set<String>.toggle(id: String): Set<String> = if (id in this) this - id else this + id
