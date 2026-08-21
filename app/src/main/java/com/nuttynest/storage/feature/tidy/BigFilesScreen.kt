package com.nuttynest.storage.feature.tidy

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.paging.LoadState
import androidx.paging.compose.collectAsLazyPagingItems
import com.nuttynest.storage.R
import com.nuttynest.storage.core.common.MB
import com.nuttynest.storage.core.common.currentLocale
import com.nuttynest.storage.core.common.formatSize
import com.nuttynest.storage.core.designsystem.component.AppScaffold
import com.nuttynest.storage.core.designsystem.component.NutButton
import com.nuttynest.storage.core.designsystem.component.NutButtonVariant
import com.nuttynest.storage.core.designsystem.component.NutCardVariant
import com.nuttynest.storage.core.designsystem.component.NutDialog
import com.nuttynest.storage.core.designsystem.component.NutEmpty
import com.nuttynest.storage.core.designsystem.component.NuttyCard
import com.nuttynest.storage.core.designsystem.component.SelectTopBar
import com.nuttynest.storage.core.designsystem.component.TopBar
import com.nuttynest.storage.core.designsystem.component.biz.BulkActionBar
import com.nuttynest.storage.core.designsystem.component.biz.ChipRow
import com.nuttynest.storage.core.designsystem.component.biz.FileRow
import com.nuttynest.storage.core.designsystem.component.biz.PageIntro
import com.nuttynest.storage.core.designsystem.component.isScrolledPastTop
import com.nuttynest.storage.feature.common.BigFilesViewModel
import com.nuttynest.storage.feature.common.FileActionEffects
import com.nuttynest.storage.feature.common.FileActionsViewModel
import com.nuttynest.storage.feature.common.ExternalFileActionEffects
import com.nuttynest.storage.feature.common.ExternalFileActionsViewModel
import com.nuttynest.storage.feature.common.toFileRowData

/** P-05. The list is backed by the Room index and paged by size. */
@Composable
fun BigFilesScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    bottomNav: @Composable () -> Unit = {},
    variant: String? = null,
    onMove: (List<String>) -> Unit = {},
    onCopy: (List<String>) -> Unit = {},
    viewModel: BigFilesViewModel = hiltViewModel(),
    fileActions: FileActionsViewModel = hiltViewModel(),
    externalActions: ExternalFileActionsViewModel = hiltViewModel(),
) {
    val locale = currentLocale()
    val paging = viewModel.files.collectAsLazyPagingItems()
    val listState = rememberLazyListState()
    var filter by remember { mutableStateOf(SizeFilter.All) }
    var selectionMode by remember(variant) { mutableStateOf(variant == "selected") }
    var selected by remember(variant) { mutableStateOf(emptySet<String>()) }
    var confirming by remember(variant) { mutableStateOf(variant == "dialog") }

    val loadedFiles = paging.itemSnapshotList.items
    val loadedIds = loadedFiles.mapTo(linkedSetOf()) { it.id }
    val selectedBytes = loadedFiles.filter { it.id in selected }.sumOf { it.sizeBytes }
    val totalBytes = loadedFiles.sumOf { it.sizeBytes }
    val biggestBytes = loadedFiles.maxOfOrNull { it.sizeBytes } ?: 0L
    val isEmpty = variant == "empty" ||
        (paging.loadState.refresh is LoadState.NotLoading && paging.itemCount == 0)
    val hasSelection = selectionMode && !isEmpty

    Box(modifier.fillMaxSize()) {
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
                        title = stringResource(R.string.tidy_bigfile_title),
                        onBack = onBack,
                    )
                }
            },
            bottomNav = if (hasSelection) null else bottomNav,
            bottom = if (hasSelection) {{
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
            LazyColumn(modifier = Modifier.fillMaxSize(), state = listState) {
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
                            illus = "il_empty_nut",
                            title = stringResource(R.string.tidy_bigfile_empty_title),
                            desc = stringResource(R.string.tidy_bigfile_empty_desc),
                        )
                    }
                    else -> {
                        item {
                            PageIntro(
                                illus = "il_func_bigfile",
                                title = stringResource(
                                    R.string.tidy_bigfile_summary,
                                    paging.itemCount.toString(),
                                    formatSize(totalBytes, locale),
                                ),
                                sub = stringResource(
                                    R.string.tidy_bigfile_biggest,
                                    formatSize(biggestBytes, locale),
                                ),
                            )
                            Spacer(Modifier.height(8.dp))
                            ChipRow(
                                options = SizeFilter.entries,
                                selected = filter,
                                label = { it.label() },
                                onSelect = {
                                    filter = it
                                    selected = emptySet()
                                    viewModel.setMinimumBytes(it.minBytes)
                                },
                            )
                            Spacer(Modifier.height(16.dp))
                        }
                        items(
                            count = paging.itemCount,
                            key = { index -> paging.peek(index)?.id ?: "large-$index" },
                        ) { index ->
                            paging[index]?.let { file ->
                                NuttyCard(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 5.dp),
                                    variant = NutCardVariant.Plain,
                                    contentPadding = 0.dp,
                                ) {
                                    FileRow(
                                        file = file.toFileRowData(),
                                        selectable = selectionMode,
                                        selected = file.id in selected,
                                        showMore = true,
                                        divider = false,
                                        onToggle = { selected = selected.toggle(file.id) },
                                        onClick = {
                                            if (selectionMode) selected = selected.toggle(file.id)
                                            else externalActions.open(file.id)
                                        },
                                        onLongClick = {
                                            if (!selectionMode) {
                                                selectionMode = true
                                                selected = setOf(file.id)
                                            }
                                        },
                                        onMore = {
                                            selectionMode = true
                                            selected = selected + file.id
                                        },
                                    )
                                }
                            }
                        }
                        if (paging.loadState.append is LoadState.Loading) item {
                            Box(
                                Modifier.fillMaxWidth().padding(24.dp),
                                contentAlignment = Alignment.Center,
                            ) { CircularProgressIndicator() }
                        }
                        item { Spacer(Modifier.height(24.dp)) }
                    }
                }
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
                    fileActions.moveToHollow(selected, sourceFeature = "big_files")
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
        ExternalFileActionEffects(externalActions)
    }
}

private enum class SizeFilter(val minBytes: Long) {
    All(50 * MB),
    Over100(100 * MB),
    Over500(500 * MB),
    Over1024(1024 * MB),
    ;

    @Composable
    fun label(): String = stringResource(
        when (this) {
            All -> R.string.common_all
            Over100 -> R.string.bigfile_filter_100
            Over500 -> R.string.bigfile_filter_500
            Over1024 -> R.string.bigfile_filter_1024
        },
    )
}

private fun Set<String>.toggle(id: String): Set<String> = if (id in this) this - id else this + id
