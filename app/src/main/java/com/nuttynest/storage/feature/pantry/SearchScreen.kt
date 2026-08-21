package com.nuttynest.storage.feature.pantry

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.paging.LoadState
import androidx.paging.compose.collectAsLazyPagingItems
import com.nuttynest.storage.R
import com.nuttynest.storage.core.common.Formatters
import com.nuttynest.storage.core.common.currentLocale
import com.nuttynest.storage.core.common.formatSize
import com.nuttynest.storage.core.common.pluralCount
import com.nuttynest.storage.core.designsystem.component.AppScaffold
import com.nuttynest.storage.core.designsystem.component.NutButton
import com.nuttynest.storage.core.designsystem.component.NutButtonVariant
import com.nuttynest.storage.core.designsystem.component.NutCardVariant
import com.nuttynest.storage.core.designsystem.component.NutChip
import com.nuttynest.storage.core.designsystem.component.NutEmpty
import com.nuttynest.storage.core.designsystem.component.NutDialog
import com.nuttynest.storage.core.designsystem.component.NutListHeight
import com.nuttynest.storage.core.designsystem.component.NutListItem
import com.nuttynest.storage.core.designsystem.component.NuttyCard
import com.nuttynest.storage.core.designsystem.component.SelectTopBar
import com.nuttynest.storage.core.designsystem.component.biz.BulkActionBar
import com.nuttynest.storage.core.designsystem.component.biz.NutThumb
import com.nuttynest.storage.core.designsystem.component.isScrolledPastTop
import com.nuttynest.storage.core.designsystem.component.pressClickable
import com.nuttynest.storage.core.designsystem.placeholder.NutIcon
import com.nuttynest.storage.core.designsystem.theme.NuttyType
import com.nuttynest.storage.domain.model.FileCategory
import com.nuttynest.storage.feature.common.SearchFilesViewModel
import com.nuttynest.storage.feature.common.FileActionEffects
import com.nuttynest.storage.feature.common.FileActionsViewModel
import com.nuttynest.storage.feature.common.ExternalFileActionEffects
import com.nuttynest.storage.feature.common.ExternalFileActionsViewModel
import com.nuttynest.storage.feature.common.thumbnailModel
import com.nuttynest.storage.feature.common.displayParentPath
import com.nuttynest.storage.feature.common.toCategoryKey

/** P-08 debounced, paged search over the real Room file index. */
@Composable
fun SearchScreen(
    onBack: () -> Unit,
    variant: String? = null,
    bottomNav: @Composable () -> Unit = {},
    onMove: (List<String>) -> Unit = {},
    onCopy: (List<String>) -> Unit = {},
    viewModel: SearchFilesViewModel = hiltViewModel(),
    fileActions: FileActionsViewModel = hiltViewModel(),
    externalActions: ExternalFileActionsViewModel = hiltViewModel(),
) {
    val locale = currentLocale()
    var query by remember(variant) { mutableStateOf(if (variant == "empty") "__missing__" else "") }
    var filter by remember { mutableStateOf(SearchFilter.All) }
    var selectionMode by remember(variant) { mutableStateOf(variant == "selected") }
    var selected by remember(variant) { mutableStateOf(emptySet<String>()) }
    var confirming by remember(variant) { mutableStateOf(variant == "dialog") }
    val paging = viewModel.files.collectAsLazyPagingItems()
    val listState = rememberLazyListState()

    LaunchedEffect(query) { viewModel.search(query) }
    val loaded = paging.itemSnapshotList.items
    val loadedIds = loaded.mapTo(linkedSetOf()) { it.id }
    val selectedBytes = loaded.filter { it.id in selected }.sumOf { it.sizeBytes }
    val showEmpty = query.isNotBlank() &&
        paging.loadState.refresh is LoadState.NotLoading && paging.itemCount == 0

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
                SearchTopBar(query, { query = it }, onBack)
            }
        },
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
        bottomNav = if (selectionMode) null else bottomNav,
    ) {
        LazyColumn(Modifier.fillMaxSize(), state = listState) {
            item {
                Row(
                    Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    SearchFilter.entries.forEach { option ->
                        NutChip(
                            label = stringResource(option.labelRes),
                            selected = filter == option,
                            onClick = {
                                filter = option
                                selected = emptySet()
                                viewModel.filter(option.category)
                            },
                        )
                    }
                }
            }

            when {
                query.isBlank() -> item {
                    NutEmpty(
                        illus = "il_empty_search",
                        title = stringResource(R.string.pantry_search_start_title),
                        desc = stringResource(R.string.pantry_search_start_desc),
                    )
                }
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
                showEmpty -> item {
                    NutEmpty(
                        illus = "il_empty_search",
                        title = stringResource(R.string.pantry_search_empty_title),
                        desc = stringResource(R.string.pantry_search_empty_desc),
                    )
                }
                else -> {
                    item {
                        Text(
                            pluralCount(R.plurals.pantry_search_found, paging.itemCount),
                            style = NuttyType.t2,
                            modifier = Modifier.padding(
                                start = 16.dp,
                                end = 16.dp,
                                top = 4.dp,
                                bottom = 8.dp,
                            ),
                        )
                    }
                    items(
                        count = paging.itemCount,
                        key = { index -> paging.peek(index)?.id ?: "search-$index" },
                    ) { index ->
                        paging[index]?.let { file ->
                            NuttyCard(
                                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 5.dp),
                                variant = NutCardVariant.Plain,
                                contentPadding = 0.dp,
                            ) {
                                NutListItem(
                                    height = NutListHeight.Double,
                                    selectable = selectionMode,
                                    selected = file.id in selected,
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
                                    divider = false,
                                    leading = {
                                        NutThumb(
                                            size = 44.dp,
                                            category = file.category.toCategoryKey(),
                                            model = file.thumbnailModel(),
                                        )
                                    },
                                ) {
                                    Text(
                                        highlight(file.displayName, query),
                                        style = NuttyType.t1,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        "${formatSize(file.sizeBytes, locale)} · ${Formatters.relativeTime(file.lastModifiedMillis)}",
                                        style = NuttyType.c1,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                    )
                                    Text(
                                        file.displayParentPath(),
                                        style = NuttyType.c1,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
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
                    fileActions.moveToHollow(selected, sourceFeature = "file_search")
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

@Composable
private fun SearchTopBar(query: String, onQuery: (String) -> Unit, onBack: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().height(56.dp).padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Box(Modifier.size(44.dp).pressClickable(onClick = onBack), contentAlignment = Alignment.Center) {
            NutIcon("ic_back")
        }
        Row(
            Modifier.weight(1f).height(44.dp).clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceVariant).padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            NutIcon("ic_search", size = 20.dp, tint = MaterialTheme.colorScheme.onSurfaceVariant)
            BasicTextField(
                value = query,
                onValueChange = onQuery,
                modifier = Modifier.weight(1f).widthIn(min = 24.dp),
                textStyle = NuttyType.t2.copy(color = MaterialTheme.colorScheme.onSurface),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                singleLine = true,
                decorationBox = { inner ->
                    if (query.isEmpty()) {
                        Text(
                            stringResource(R.string.pantry_search_hint),
                            style = NuttyType.t2,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    inner()
                },
            )
            if (query.isNotEmpty()) {
                Box(Modifier.size(32.dp).pressClickable { onQuery("") }, contentAlignment = Alignment.Center) {
                    NutIcon("ic_close", size = 16.dp, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        Text(
            stringResource(R.string.pantry_search_cancel),
            style = NuttyType.t2,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.pressClickable(onClick = onBack).padding(horizontal = 8.dp, vertical = 12.dp),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

private enum class SearchFilter(val labelRes: Int, val category: FileCategory?) {
    All(R.string.common_all, null),
    Image(R.string.cat_image, FileCategory.IMAGE),
    Video(R.string.cat_video, FileCategory.VIDEO),
    Document(R.string.cat_doc, FileCategory.DOCUMENT),
    Audio(R.string.cat_audio, FileCategory.AUDIO),
    Archive(R.string.cat_archive, FileCategory.ARCHIVE),
}

private fun highlight(name: String, query: String): AnnotatedString = buildAnnotatedString {
    val start = name.indexOf(query, ignoreCase = true)
    if (start < 0 || query.isEmpty()) {
        append(name)
    } else {
        append(name.substring(0, start))
        pushStyle(SpanStyle(color = androidx.compose.ui.graphics.Color(0xFFF28C3A)))
        append(name.substring(start, start + query.length))
        pop()
        append(name.substring(start + query.length))
    }
}

private fun Set<String>.toggle(id: String): Set<String> = if (id in this) this - id else this + id
