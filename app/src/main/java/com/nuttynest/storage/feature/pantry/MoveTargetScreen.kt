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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.paging.LoadState
import androidx.paging.compose.collectAsLazyPagingItems
import com.nuttynest.storage.R
import com.nuttynest.storage.core.common.currentLocale
import com.nuttynest.storage.core.common.formatSize
import com.nuttynest.storage.core.designsystem.component.AppScaffold
import com.nuttynest.storage.core.designsystem.component.BottomActionArea
import com.nuttynest.storage.core.designsystem.component.NutButton
import com.nuttynest.storage.core.designsystem.component.NutButtonVariant
import com.nuttynest.storage.core.designsystem.component.NutCardVariant
import com.nuttynest.storage.core.designsystem.component.NutCheckbox
import com.nuttynest.storage.core.designsystem.component.NutEmpty
import com.nuttynest.storage.core.designsystem.component.NutListHeight
import com.nuttynest.storage.core.designsystem.component.NutListItem
import com.nuttynest.storage.core.designsystem.component.NutSheet
import com.nuttynest.storage.core.designsystem.component.NuttyCard
import com.nuttynest.storage.core.designsystem.component.TopBar
import com.nuttynest.storage.core.designsystem.component.isScrolledPastTop
import com.nuttynest.storage.core.designsystem.component.pressClickable
import com.nuttynest.storage.core.designsystem.placeholder.NutIcon
import com.nuttynest.storage.core.designsystem.theme.NuttyType
import com.nuttynest.storage.domain.model.ConflictPolicy
import com.nuttynest.storage.domain.model.IndexedFile
import com.nuttynest.storage.domain.model.TransferMode
import com.nuttynest.storage.feature.common.MoveTargetViewModel
import com.nuttynest.storage.feature.common.NameInputSheet
import com.nuttynest.storage.feature.common.TransferActionEffects
import com.nuttynest.storage.feature.common.TransferProgressDialog

/** P-09 destination picker. It lists only real indexed directories. */
@Composable
fun MoveTargetScreen(
    onBack: () -> Unit,
    sourceIds: List<String> = emptyList(),
    mode: TransferMode = TransferMode.MOVE,
    onFinished: () -> Unit = onBack,
    variant: String? = null,
    viewModel: MoveTargetViewModel = hiltViewModel(),
) {
    LaunchedEffect(sourceIds) { viewModel.setSourceIds(sourceIds) }
    val directories = viewModel.directories.collectAsLazyPagingItems()
    val breadcrumbs by viewModel.breadcrumbs.collectAsStateWithLifecycle()
    val sourceFiles by viewModel.sourceFiles.collectAsStateWithLifecycle()
    val storage by viewModel.storageSummary.collectAsStateWithLifecycle()
    val conflicts by viewModel.conflicts.collectAsStateWithLifecycle()
    val running by viewModel.running.collectAsStateWithLifecycle()
    val progress by viewModel.progress.collectAsStateWithLifecycle()
    val listState = rememberLazyListState()
    var prototypeConflict by remember(variant) { mutableStateOf(variant == "sheet") }
    var rememberChoice by remember { mutableStateOf(false) }
    var createFolder by remember { mutableStateOf(false) }
    val sourceBytes = sourceFiles.sumOf { it.sizeBytes }
    val destination = breadcrumbs.lastOrNull()

    Box(Modifier.fillMaxSize()) {
    AppScaffold(
        scrolled = listState.isScrolledPastTop(),
        topBar = {
            Column {
                TopBar(
                    title = stringResource(
                        if (mode == TransferMode.MOVE) R.string.pantry_move_title else R.string.pantry_copy_title,
                        sourceFiles.size.toString(),
                    ),
                    onBack = { if (!viewModel.up()) onBack() },
                    closeIcon = true,
                )
                MoveBreadcrumb(breadcrumbs, viewModel::goToRoot)
            }
        },
        bottom = {
            MoveBottom(
                availableBytes = storage.availableBytes,
                selectedBytes = sourceBytes,
                enabled = sourceFiles.isNotEmpty() && destination != null &&
                    sourceBytes <= storage.availableBytes && !running,
                mode = mode,
                onNewFolder = { createFolder = true },
                onConfirm = {
                    destination?.let { viewModel.transfer(it.id, mode) }
                },
            )
        },
    ) {
        LazyColumn(Modifier.fillMaxSize(), state = listState) {
            item { MoveShortcutRow(viewModel::openShortcut) }
            when {
                directories.loadState.refresh is LoadState.Loading -> item {
                    Box(Modifier.fillParentMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
                directories.loadState.refresh is LoadState.Error -> item {
                    NutEmpty(
                        illus = "il_empty_error",
                        title = stringResource(R.string.empty_error_title),
                        desc = stringResource(R.string.empty_error_desc),
                        action = {
                            NutButton(
                                label = stringResource(R.string.common_retry),
                                variant = NutButtonVariant.Secondary,
                                onClick = directories::retry,
                            )
                        },
                    )
                }
                variant == "empty" ||
                    (directories.loadState.refresh is LoadState.NotLoading && directories.itemCount == 0) -> item {
                    NutEmpty(
                        illus = "il_empty_folder",
                        title = stringResource(R.string.pantry_move_empty_title),
                        desc = stringResource(R.string.pantry_move_empty_desc),
                    )
                }
                else -> items(
                    count = directories.itemCount,
                    key = { index -> directories.peek(index)?.id ?: "move-$index" },
                ) { index ->
                    directories[index]?.let { directory ->
                        NuttyCard(
                            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 5.dp),
                            variant = NutCardVariant.Plain,
                            contentPadding = 0.dp,
                        ) {
                            NutListItem(
                                height = NutListHeight.Single,
                                divider = false,
                                leading = {
                                    NutIcon(
                                        "ic_folder",
                                        size = 28.dp,
                                        tint = MaterialTheme.colorScheme.secondary,
                                    )
                                },
                                showChevron = true,
                                onClick = { viewModel.open(directory) },
                            ) { Text(directory.displayName, style = NuttyType.t1) }
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(24.dp)) }
        }
    }

        TransferActionEffects(viewModel = viewModel, onCompleted = onFinished)
    }

    if (conflicts.isNotEmpty() || prototypeConflict) {
        NutSheet(
            title = stringResource(R.string.pantry_conflict_title),
            onClose = {
                prototypeConflict = false
                viewModel.dismissConflict()
            },
        ) {
            Column(Modifier.padding(horizontal = 16.dp)) {
                listOf(
                    R.string.pantry_conflict_skip to ConflictPolicy.SKIP,
                    R.string.pantry_conflict_replace to ConflictPolicy.REPLACE,
                    R.string.pantry_conflict_keep_both to ConflictPolicy.KEEP_BOTH,
                ).forEach { (label, policy) ->
                    NutListItem(
                        height = NutListHeight.Single,
                        onClick = {
                            prototypeConflict = false
                            viewModel.resolveConflict(policy, rememberChoice)
                        },
                    ) {
                        Text(stringResource(label), style = NuttyType.t1)
                    }
                }
                Row(
                    Modifier.fillMaxWidth().height(56.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    NutCheckbox(rememberChoice, { rememberChoice = it })
                    Text(stringResource(R.string.pantry_conflict_remember), style = NuttyType.t2)
                }
            }
        }
    }

    if (createFolder) {
        NameInputSheet(
            title = stringResource(R.string.pantry_new_folder_title),
            initialValue = "",
            hint = stringResource(R.string.pantry_new_folder_hint),
            onClose = { createFolder = false },
            onConfirm = { name -> destination?.let { viewModel.createDirectory(it.id, name) } },
        )
    }

    progress?.takeIf { sourceFiles.size >= 10 || sourceBytes >= 50L * 1024L * 1024L }?.let {
        TransferProgressDialog(it, viewModel::cancelTransfer)
    }
}

@Composable
private fun MoveBreadcrumb(breadcrumbs: List<IndexedFile>, onRoot: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            stringResource(R.string.common_internal_storage),
            style = NuttyType.c1,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.pressClickable(onClick = onRoot),
        )
        breadcrumbs.forEach { directory ->
            NutIcon("ic_chevron_right", size = 16.dp, tint = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                directory.displayName,
                style = NuttyType.c1,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

@Composable
private fun MoveShortcutRow(onOpen: (String) -> Unit) {
    val shortcuts = listOf(
        Triple("ic_cat_archive", R.string.pantry_shortcut_download, "Download"),
        Triple("ic_cat_image", R.string.pantry_shortcut_album, "DCIM"),
        Triple("ic_cat_doc", R.string.pantry_shortcut_doc, "Document"),
    )
    Row(
        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        shortcuts.forEach { (icon, label, hint) ->
            Column(
                Modifier.width(64.dp).height(64.dp)
                    .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(16.dp))
                    .pressClickable { onOpen(hint) },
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
private fun MoveBottom(
    availableBytes: Long,
    selectedBytes: Long,
    enabled: Boolean,
    mode: TransferMode,
    onNewFolder: () -> Unit,
    onConfirm: () -> Unit,
) {
    val locale = currentLocale()
    BottomActionArea {
        Text(
            stringResource(
                R.string.pantry_move_space,
                formatSize(availableBytes, locale),
                formatSize(selectedBytes, locale),
            ),
            style = NuttyType.c1,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            NutButton(
                onClick = onNewFolder,
                modifier = Modifier.weight(1f),
                variant = NutButtonVariant.Secondary,
                label = stringResource(R.string.pantry_new_folder),
            )
            NutButton(
                onConfirm,
                modifier = Modifier.weight(1f),
                enabled = enabled,
                label = stringResource(
                    if (mode == TransferMode.MOVE) R.string.pantry_move_confirm else R.string.pantry_copy_confirm,
                ),
            )
        }
    }
}
