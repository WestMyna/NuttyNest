package com.nuttynest.storage.feature.tidy

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nuttynest.storage.R
import com.nuttynest.storage.core.common.Formatters
import com.nuttynest.storage.core.common.currentLocale
import com.nuttynest.storage.core.common.formatSize
import com.nuttynest.storage.core.designsystem.component.AppScaffold
import com.nuttynest.storage.core.designsystem.component.NutButton
import com.nuttynest.storage.core.designsystem.component.NutButtonVariant
import com.nuttynest.storage.core.designsystem.component.NutCardVariant
import com.nuttynest.storage.core.designsystem.component.NutCheckbox
import com.nuttynest.storage.core.designsystem.component.NutDialog
import com.nuttynest.storage.core.designsystem.component.NutEmpty
import com.nuttynest.storage.core.designsystem.component.NutEmptyAnim
import com.nuttynest.storage.core.designsystem.component.NutSheet
import com.nuttynest.storage.core.designsystem.component.NuttyCard
import com.nuttynest.storage.core.designsystem.component.TopBar
import com.nuttynest.storage.core.designsystem.component.pressClickable
import com.nuttynest.storage.core.designsystem.component.biz.BulkActionBar
import com.nuttynest.storage.core.designsystem.component.biz.ChipRow
import com.nuttynest.storage.core.designsystem.component.biz.NutThumb
import com.nuttynest.storage.core.designsystem.component.biz.PageIntro
import com.nuttynest.storage.core.designsystem.placeholder.NutIcon
import com.nuttynest.storage.core.designsystem.theme.NuttyType
import com.nuttynest.storage.domain.model.SimilarGroup
import com.nuttynest.storage.domain.model.SimilarMember
import com.nuttynest.storage.domain.model.SimilarityLevel
import com.nuttynest.storage.feature.common.FileActionEffects
import com.nuttynest.storage.feature.common.FileActionsViewModel
import com.nuttynest.storage.feature.common.thumbnailModel
import com.nuttynest.storage.feature.common.toCategoryKey

/** P-13 local pHash clustering with aspect/histogram checks and quality recommendations. */
@Composable
fun SimilarScreen(
    onBack: () -> Unit,
    variant: String? = null,
    bottomNav: @Composable () -> Unit = {},
    viewModel: SimilarAnalysisViewModel = hiltViewModel(),
    fileActions: FileActionsViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val locale = currentLocale()
    val groups = if (variant == "empty") emptyList() else state.groups
    var selected by remember { mutableStateOf(emptySet<String>()) }
    var compareGroup by remember { mutableStateOf<SimilarGroup?>(null) }
    var confirming by remember { mutableStateOf(false) }
    val selectableIds = remember(groups) {
        groups.flatMap { group ->
            group.members.filterNot(SimilarMember::recommended).map { it.file.id }
        }.toSet()
    }
    val allSelected = selectableIds.isNotEmpty() && selected.containsAll(selectableIds)

    fun selectRecommendations() {
        selected = selectableIds
    }

    fun toggleAll() {
        selected = toggleAllSimilarSelection(selected, selectableIds)
    }

    LaunchedEffect(state.level, selectableIds) { selectRecommendations() }
    val selectedBytes = groups.flatMap(SimilarGroup::members)
        .filter { it.file.id in selected }.sumOf { it.file.sizeBytes }

    Box(Modifier.fillMaxSize()) {
        AppScaffold(
            topBar = {
                TopBar(
                    title = stringResource(R.string.tidy_similar_title),
                    onBack = onBack,
                    actions = {
                        if (groups.isNotEmpty()) NutButton(
                            onClick = ::selectRecommendations,
                            variant = NutButtonVariant.Text,
                            label = stringResource(R.string.tidy_similar_auto_select),
                        )
                    },
                )
            },
            bottom = if (selected.isNotEmpty()) {{
                BulkActionBar(
                    selected.size,
                    formatSize(selectedBytes, locale),
                    compact = true,
                    allSelected = allSelected,
                    onSelectAll = ::toggleAll,
                    onDelete = { confirming = true },
                )
            }} else null,
            bottomNav = bottomNav,
        ) {
            Text(
                stringResource(R.string.tidy_similar_level),
                style = NuttyType.c1,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            )
            ChipRow(
                SimilarityLevel.entries,
                state.level,
                { stringResource(it.labelRes) },
                { viewModel.analyze(it) },
            )
            when {
                state.loading -> AnalysisLoading(state.progress.completed, state.progress.total)
                state.failed -> NutEmpty(
                    illus = "il_empty_error",
                    title = stringResource(R.string.empty_error_title),
                    desc = stringResource(R.string.empty_error_desc),
                    action = {
                        NutButton(
                            onClick = { viewModel.analyze(state.level, force = true) },
                            variant = NutButtonVariant.Secondary,
                            label = stringResource(R.string.common_retry),
                        )
                    },
                )
                groups.isEmpty() -> NutEmpty(
                    illus = "il_empty_all_clean",
                    title = stringResource(R.string.tidy_similar_empty_title),
                    desc = stringResource(R.string.tidy_similar_empty_desc),
                    anim = NutEmptyAnim.Sparkle,
                )
                else -> {
                    PageIntro(
                        "il_func_similar",
                        pluralStringResource(R.plurals.tidy_similar_summary, groups.size, groups.size),
                    )
                    Column(
                        Modifier.padding(horizontal = 16.dp, vertical = 2.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        groups.forEach { group ->
                            SimilarCard(
                                group = group,
                                selected = selected,
                                onToggle = { id -> selected = if (id in selected) selected - id else selected + id },
                                onCompare = { compareGroup = group },
                            )
                        }
                    }
                }
            }
        }

        if (confirming) NutDialog(
            illus = "il_func_delete_v2",
            title = stringResource(R.string.dialog_delete_title),
            desc = stringResource(R.string.dialog_delete_desc, selected.size.toString()),
            confirmText = stringResource(R.string.common_delete),
            cancelText = stringResource(R.string.common_cancel),
            onConfirm = {
                fileActions.moveToHollow(selected, "similar_images")
                confirming = false
            },
            onCancel = { confirming = false },
        )
        FileActionEffects(fileActions) { viewModel.analyze(state.level, force = true) }
    }

    compareGroup?.let { group ->
        NutSheet(
            title = stringResource(R.string.tidy_similar_compare_title),
            onClose = { compareGroup = null },
        ) {
            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                group.members.forEach { member ->
                    Column(Modifier.width(180.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        NutThumb(
                            size = 180.dp,
                            category = member.file.category.toCategoryKey(),
                            model = member.file.thumbnailModel(),
                            shape = RoundedCornerShape(18.dp),
                        )
                        Text(member.file.displayName, style = NuttyType.t2, maxLines = 1)
                        Text(
                            "${member.width}×${member.height} · ${formatSize(member.file.sizeBytes, locale)}",
                            style = NuttyType.c1,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SimilarCard(
    group: SimilarGroup,
    selected: Set<String>,
    onToggle: (String) -> Unit,
    onCompare: () -> Unit,
) {
    val locale = currentLocale()
    val recommended = group.members.firstOrNull(SimilarMember::recommended) ?: group.members.first()
    val alternatives = group.members.filterNot { it.file.id == recommended.file.id }
    val pages = alternatives.chunked(4)
    val pagerState = rememberPagerState(pageCount = pages::size)
    NuttyCard(variant = NutCardVariant.Plain) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                stringResource(
                    R.string.tidy_similar_group_burst,
                    group.members.size.toString(),
                    Formatters.date(group.members.maxOf { it.file.lastModifiedMillis }, locale),
                ),
                style = NuttyType.t2,
                fontWeight = FontWeight.SemiBold,
            )
            BoxWithConstraints(Modifier.fillMaxWidth()) {
                val panelWidth = ((maxWidth - 8.dp) / 2f).coerceAtMost(140.dp)
                val cellSize = (panelWidth - 4.dp) / 2f
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                ) {
                Box(Modifier.size(panelWidth)) {
                    NutThumb(
                        size = panelWidth,
                        category = recommended.file.category.toCategoryKey(),
                        model = recommended.file.thumbnailModel(),
                        shape = RoundedCornerShape(16.dp),
                    )
                    NutIcon("ic_badge_crown", Modifier.offset((-6).dp, (-6).dp), 20.dp)
                    Column(
                        Modifier.align(Alignment.BottomCenter).fillMaxWidth()
                            .background(
                                Color(0xFF3D2B1E).copy(alpha = .72f),
                                RoundedCornerShape(bottomStart = 16.dp, bottomEnd = 16.dp),
                            ).padding(horizontal = 8.dp, vertical = 6.dp),
                    ) {
                        Text(stringResource(R.string.tidy_similar_reason_sharp), style = NuttyType.c2, color = Color.White)
                        Text("${recommended.width}×${recommended.height}", style = NuttyType.c2, color = Color.White)
                    }
                }
                Box(Modifier.width(panelWidth)) {
                    HorizontalPager(
                        state = pagerState,
                        pageSpacing = 4.dp,
                    ) { pageIndex ->
                        val page = pages[pageIndex]
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            repeat(2) { row ->
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    repeat(2) { column ->
                                        val member = page.getOrNull(row * 2 + column)
                                        if (member == null) Box(Modifier.size(cellSize)) else Box(
                                            Modifier
                                                .size(cellSize)
                                                .pressClickable { onToggle(member.file.id) },
                                        ) {
                                            val memberSelected = member.file.id in selected
                                            NutThumb(
                                                size = cellSize,
                                                category = member.file.category.toCategoryKey(),
                                                model = member.file.thumbnailModel(),
                                                selected = memberSelected,
                                            )
                                            Box(
                                                modifier = Modifier
                                                    .align(Alignment.TopEnd)
                                                    .padding(6.dp)
                                                    .size(24.dp)
                                                    .background(MaterialTheme.colorScheme.surface, CircleShape),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                NutCheckbox(
                                                    memberSelected,
                                                    { onToggle(member.file.id) },
                                                    size = 20.dp,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    if (pages.size > 1) {
                        Text(
                            text = "${pagerState.currentPage + 1}/${pages.size}",
                            style = NuttyType.c2,
                            color = Color.White,
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .background(Color(0xFF3D2B1E).copy(alpha = .68f), RoundedCornerShape(8.dp))
                                .padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }
                }
                }
            }
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                NutButton(
                    onClick = onCompare,
                    variant = NutButtonVariant.Pill,
                    label = stringResource(R.string.tidy_similar_compare),
                )
            }
        }
    }
}

internal fun toggleAllSimilarSelection(
    selected: Set<String>,
    selectableIds: Set<String>,
): Set<String> = when {
    selectableIds.isEmpty() -> selected
    selected.containsAll(selectableIds) -> selected - selectableIds
    else -> selectableIds
}

private val SimilarityLevel.labelRes: Int
    get() = when (this) {
        SimilarityLevel.STRICT -> R.string.tidy_similar_strict
        SimilarityLevel.NORMAL -> R.string.tidy_similar_normal
        SimilarityLevel.LOOSE -> R.string.tidy_similar_loose
    }
