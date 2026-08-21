package com.nuttynest.storage.feature.pantry

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.paging.LoadState
import androidx.paging.compose.collectAsLazyPagingItems
import com.nuttynest.storage.R
import com.nuttynest.storage.core.common.currentLocale
import com.nuttynest.storage.core.common.Formatters
import com.nuttynest.storage.core.common.formatSize
import com.nuttynest.storage.core.designsystem.component.AppScaffold
import com.nuttynest.storage.core.designsystem.component.NutButton
import com.nuttynest.storage.core.designsystem.component.NutButtonVariant
import com.nuttynest.storage.core.designsystem.component.NutCheckbox
import com.nuttynest.storage.core.designsystem.component.NutChip
import com.nuttynest.storage.core.designsystem.component.NutDialog
import com.nuttynest.storage.core.designsystem.component.NutEmpty
import com.nuttynest.storage.core.designsystem.component.NutCardVariant
import com.nuttynest.storage.core.designsystem.component.NutListHeight
import com.nuttynest.storage.core.designsystem.component.NutListItem
import com.nuttynest.storage.core.designsystem.component.NuttyCard
import com.nuttynest.storage.core.designsystem.component.SelectTopBar
import com.nuttynest.storage.core.designsystem.component.TopBar
import com.nuttynest.storage.core.designsystem.component.biz.BulkActionBar
import com.nuttynest.storage.core.designsystem.component.biz.NutMediaPreview
import com.nuttynest.storage.core.designsystem.component.biz.NutThumb
import com.nuttynest.storage.core.designsystem.theme.NuttyType
import com.nuttynest.storage.core.designsystem.theme.NuttyTheme
import com.nuttynest.storage.feature.common.CategoryFilesViewModel
import com.nuttynest.storage.feature.common.FileActionEffects
import com.nuttynest.storage.feature.common.FileActionsViewModel
import com.nuttynest.storage.feature.common.ExternalFileActionEffects
import com.nuttynest.storage.feature.common.ExternalFileActionsViewModel
import com.nuttynest.storage.feature.common.thumbnailModel
import com.nuttynest.storage.feature.common.displayParentPath
import com.nuttynest.storage.feature.common.toCategoryKey
import com.nuttynest.storage.domain.model.FileCategory
import com.nuttynest.storage.domain.model.IndexedFile

/** P-06 category browser backed by the local index, with real media thumbnails. */
@Composable
fun CategoryScreen(
    onBack: () -> Unit,
    category: FileCategory = FileCategory.IMAGE,
    variant: String? = null,
    modifier: Modifier = Modifier,
    bottomNav: @Composable () -> Unit = {},
    onMove: (List<String>) -> Unit = {},
    onCopy: (List<String>) -> Unit = {},
    viewModel: CategoryFilesViewModel = hiltViewModel(),
    fileActions: FileActionsViewModel = hiltViewModel(),
    externalActions: ExternalFileActionsViewModel = hiltViewModel(),
) {
    LaunchedEffect(category) { viewModel.setCategory(category) }
    val paging = viewModel.files.collectAsLazyPagingItems()
    val gridState = rememberLazyGridState()
    val locale = currentLocale()
    var filter by remember(category) { mutableStateOf(CategoryPathFilter.All) }
    var selectionMode by remember(variant) { mutableStateOf(variant == "selected") }
    var selected by remember(variant) { mutableStateOf(emptySet<String>()) }
    var confirming by remember(variant) { mutableStateOf(variant == "dialog") }

    val loaded = paging.itemSnapshotList.items
    val loadedIds = loaded.mapTo(linkedSetOf()) { it.id }
    val selectedBytes = loaded.filter { it.id in selected }.sumOf { it.sizeBytes }
    val forcedEmpty = variant == "empty"
    val forcedError = variant == "error"
    val isEmpty = forcedEmpty ||
        (paging.loadState.refresh is LoadState.NotLoading && paging.itemCount == 0)
    val visualGrid = category == FileCategory.IMAGE || category == FileCategory.VIDEO

    Box(modifier.fillMaxSize()) {
    AppScaffold(
        modifier = Modifier.fillMaxSize(),
        scrolled = gridState.firstVisibleItemIndex > 0 || gridState.firstVisibleItemScrollOffset > 8,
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
                    title = categoryLabel(category),
                    onBack = onBack,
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
        Column(Modifier.fillMaxSize()) {
            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 9.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                CategoryPathFilter.entries.forEach { option ->
                    NutChip(
                        label = stringResource(option.labelRes),
                        selected = filter == option,
                        onClick = {
                            filter = option
                            selected = emptySet()
                            viewModel.setPathHint(option.pathHint)
                        },
                    )
                }
            }

            LazyVerticalGrid(
                columns = GridCells.Fixed(if (visualGrid) 3 else 1),
                modifier = Modifier.fillMaxSize(),
                state = gridState,
                horizontalArrangement = Arrangement.spacedBy(if (visualGrid) 2.dp else 0.dp),
                verticalArrangement = Arrangement.spacedBy(if (visualGrid) 2.dp else 0.dp),
            ) {
                when {
                    forcedError || paging.loadState.refresh is LoadState.Error -> item(
                        span = { GridItemSpan(maxLineSpan) },
                    ) {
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
                    paging.loadState.refresh is LoadState.Loading -> item(
                        span = { GridItemSpan(maxLineSpan) },
                    ) {
                        Box(Modifier.fillMaxWidth().padding(64.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator()
                        }
                    }
                    isEmpty -> item(span = { GridItemSpan(maxLineSpan) }) {
                        NutEmpty(
                            illus = "il_empty_folder",
                            title = stringResource(R.string.pantry_empty_title),
                            desc = stringResource(R.string.pantry_empty_desc),
                        )
                    }
                    else -> items(
                        count = paging.itemCount,
                        key = { index -> paging.peek(index)?.id ?: "category-$index" },
                    ) { index ->
                        paging[index]?.let { file ->
                            val open = { externalActions.open(file.id) }
                            val longPress = {
                                selectionMode = true
                                selected = selected + file.id
                            }
                            val toggle = { selected = selected.toggle(file.id) }
                            if (visualGrid) {
                                CategoryTile(
                                    file = file,
                                    selectable = true,
                                    selectionMode = selectionMode,
                                    selected = file.id in selected,
                                    onOpen = open,
                                    onLongPress = longPress,
                                    onToggle = toggle,
                                )
                            } else {
                                CategoryFileRow(
                                    file = file,
                                    selectionMode = selectionMode,
                                    selected = file.id in selected,
                                    onOpen = open,
                                    onLongPress = longPress,
                                    onToggle = toggle,
                                )
                            }
                        }
                    }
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
                    fileActions.moveToHollow(selected, sourceFeature = "category_files")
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

/**
 * 音频、文档、APK 与压缩包需要先让用户认出“它是什么”，不能复用照片宫格只露默认图标。
 * 名称、大小/时间和位置固定为三层信息；长按后才切换为复选模式。
 */
@Composable
private fun CategoryFileRow(
    file: IndexedFile,
    selectionMode: Boolean,
    selected: Boolean,
    onOpen: () -> Unit,
    onLongPress: () -> Unit,
    onToggle: () -> Unit,
) {
    val locale = currentLocale()
    NuttyCard(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 5.dp),
        variant = NutCardVariant.Plain,
        contentPadding = 0.dp,
    ) {
        NutListItem(
            height = NutListHeight.Thumb,
            selectable = selectionMode,
            selected = selected,
            onToggle = onToggle,
            onClick = { if (selectionMode) onToggle() else onOpen() },
            onLongClick = if (selectionMode) null else onLongPress,
            showChevron = !selectionMode,
            divider = false,
            leading = {
                NutThumb(
                    size = 48.dp,
                    category = file.category.toCategoryKey(),
                    model = file.thumbnailModel(),
                )
            },
        ) {
            Text(
                text = file.displayName,
                style = NuttyType.t1,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = "${formatSize(file.sizeBytes, locale)} · ${Formatters.relativeTime(file.lastModifiedMillis)}",
                style = NuttyType.c1,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = file.displayParentPath(),
                style = NuttyType.c1,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun CategoryTile(
    file: IndexedFile,
    selectable: Boolean,
    selectionMode: Boolean,
    selected: Boolean,
    onOpen: () -> Unit,
    onLongPress: () -> Unit,
    onToggle: () -> Unit,
) {
    val interaction = remember(file.id) { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val haptic = LocalHapticFeedback.current
    val tileScale by animateFloatAsState(
        when {
            selected -> 0.92f
            pressed -> 0.98f
            else -> 1f
        },
        NuttyTheme.motion.micro(),
        label = "category-tile-scale",
    )
    Box(
        Modifier.aspectRatio(1f)
            .scale(tileScale)
            .then(if (selected) Modifier.border(2.dp, MaterialTheme.colorScheme.primary) else Modifier)
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .combinedClickable(
                interactionSource = interaction,
                indication = null,
                onClick = { if (selectable && selectionMode) onToggle() else onOpen() },
                onLongClick = {
                    if (selectable && !selectionMode) {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onLongPress()
                    }
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        NutMediaPreview(
            model = file.thumbnailModel(),
            category = file.category.toCategoryKey(),
            contentDescription = file.displayName,
            modifier = Modifier.fillMaxSize(),
            iconSize = 32.dp,
        )
        if (selectionMode) {
            NutCheckbox(
                checked = selected,
                onCheckedChange = { onToggle() },
                size = 22.dp,
                modifier = Modifier.align(Alignment.TopEnd).padding(4.dp),
            )
        }
    }
}

private enum class CategoryPathFilter(
    val labelRes: Int,
    val pathHint: String?,
) {
    All(R.string.common_all, null),
    Camera(R.string.category_filter_camera, "Camera"),
    Screenshot(R.string.category_filter_screenshot, "Screenshot"),
    Download(R.string.category_filter_download, "Download"),
    WeChat(R.string.category_filter_wechat, "MicroMsg"),
}

@Composable
private fun categoryLabel(category: FileCategory): String = stringResource(
    when (category) {
        FileCategory.IMAGE -> R.string.cat_image
        FileCategory.VIDEO -> R.string.cat_video
        FileCategory.AUDIO -> R.string.cat_audio
        FileCategory.DOCUMENT -> R.string.cat_doc
        FileCategory.APK -> R.string.cat_apk
        FileCategory.ARCHIVE -> R.string.cat_archive
        FileCategory.APP -> R.string.cat_app
        FileCategory.OTHER -> R.string.cat_other
    },
)

private fun Set<String>.toggle(id: String): Set<String> = if (id in this) this - id else this + id
