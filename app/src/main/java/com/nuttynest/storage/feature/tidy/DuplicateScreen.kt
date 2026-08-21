package com.nuttynest.storage.feature.tidy

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.keyframes
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nuttynest.storage.R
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
import com.nuttynest.storage.core.designsystem.component.NutSnackbar
import com.nuttynest.storage.core.designsystem.component.NuttyCard
import com.nuttynest.storage.core.designsystem.component.TopBar
import com.nuttynest.storage.core.designsystem.component.pressClickable
import com.nuttynest.storage.core.designsystem.component.biz.BulkActionBar
import com.nuttynest.storage.core.designsystem.component.biz.ChipRow
import com.nuttynest.storage.core.designsystem.component.biz.NutThumb
import com.nuttynest.storage.core.designsystem.component.biz.PageIntro
import com.nuttynest.storage.core.designsystem.placeholder.NutIcon
import com.nuttynest.storage.core.designsystem.theme.NuttyTheme
import com.nuttynest.storage.core.designsystem.theme.NuttyType
import com.nuttynest.storage.domain.model.DuplicateGroup
import com.nuttynest.storage.feature.common.FileActionEffects
import com.nuttynest.storage.feature.common.FileActionsViewModel
import com.nuttynest.storage.feature.common.thumbnailModel
import com.nuttynest.storage.feature.common.displayParentPath
import com.nuttynest.storage.feature.common.toCategoryKey

/** P-12 exact duplicate analysis: size -> sampled SHA-256 -> full SHA-256 -> byte verification. */
@Composable
fun DuplicateScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    variant: String? = null,
    bottomNav: @Composable () -> Unit = {},
    viewModel: DuplicateAnalysisViewModel = hiltViewModel(),
    fileActions: FileActionsViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val locale = currentLocale()
    val scheme = MaterialTheme.colorScheme
    var selected by remember { mutableStateOf(emptySet<String>()) }
    var shakingGroup by remember { mutableStateOf<String?>(null) }
    var toast by remember { mutableStateOf(false) }
    var confirming by remember { mutableStateOf(false) }
    val groups = if (variant == "empty") emptyList() else state.groups

    LaunchedEffect(state.kind, groups) {
        selected = groups.flatMap { group ->
            group.members.filterNot { it.recommended }.map { it.file.id }
        }.toSet()
    }

    val selectedBytes = groups.sumOf { group ->
        group.members.count { it.file.id in selected } * group.eachBytes
    }

    fun smartSelect() {
        selected = groups.flatMap { group ->
            group.members.filterNot { it.recommended }.map { it.file.id }
        }.toSet()
    }

    fun toggle(group: DuplicateGroup, memberId: String) {
        if (memberId in selected) {
            selected -= memberId
            return
        }
        if (group.members.count { it.file.id != memberId && it.file.id !in selected } == 0) {
            shakingGroup = group.id
            toast = true
        } else selected += memberId
    }

    Box(modifier.fillMaxSize()) {
        AppScaffold(
            topBar = {
                TopBar(
                    title = stringResource(R.string.tidy_dup_title),
                    onBack = onBack,
                    actions = {
                        if (groups.isNotEmpty()) Text(
                            text = stringResource(R.string.tidy_dup_smart_select),
                            style = NuttyType.t2,
                            fontWeight = FontWeight.SemiBold,
                            color = scheme.primary,
                            modifier = Modifier.heightIn(min = 44.dp).pressClickable { smartSelect() }
                                .padding(horizontal = NuttyTheme.spacing.m, vertical = 11.dp),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                )
            },
            bottomNav = bottomNav,
            bottom = if (selected.isNotEmpty()) {{
                BulkActionBar(
                    count = selected.size,
                    sizeText = formatSize(selectedBytes, locale),
                    compact = true,
                    onSelectAll = ::smartSelect,
                    onDelete = { confirming = true },
                )
            }} else null,
        ) {
            ChipRow(
                options = DuplicateKind.entries,
                selected = state.kind,
                label = { stringResource(it.labelRes) },
                onSelect = viewModel::analyze,
                modifier = Modifier.padding(vertical = NuttyTheme.spacing.s),
            )
            when {
                state.loading -> AnalysisLoading(state.progress.completed, state.progress.total)
                state.failed -> NutEmpty(
                    illus = "il_empty_error",
                    title = stringResource(R.string.empty_error_title),
                    desc = stringResource(R.string.empty_error_desc),
                    action = {
                        NutButton(
                            onClick = { viewModel.analyze(state.kind, force = true) },
                            variant = NutButtonVariant.Secondary,
                            label = stringResource(R.string.common_retry),
                        )
                    },
                )
                groups.isEmpty() -> NutEmpty(
                    illus = "il_empty_all_clean",
                    title = stringResource(R.string.tidy_dup_empty_title),
                    desc = stringResource(R.string.tidy_dup_empty_desc),
                    anim = NutEmptyAnim.Sparkle,
                )
                else -> {
                    PageIntro(
                        illus = "il_func_duplicate_v2",
                        title = stringResource(
                            R.string.tidy_dup_summary,
                            groups.size.toString(),
                            formatSize(groups.sumOf(DuplicateGroup::savableBytes), locale),
                        ),
                    )
                    Box(Modifier.height(8.dp))
                    groups.forEach { group ->
                        DupGroupBlock(
                            group,
                            selected,
                            shakingGroup == group.id,
                            onShakeEnd = { shakingGroup = null },
                            onToggle = { toggle(group, it) },
                        )
                    }
                }
            }
        }

        if (toast) NutSnackbar(
            text = stringResource(R.string.tidy_dup_keep_one),
            bottomOffset = 120.dp,
            onTimeout = { toast = false },
        )
        if (confirming) NutDialog(
            illus = "il_func_delete_v2",
            title = stringResource(R.string.dialog_delete_title),
            desc = stringResource(R.string.dialog_delete_desc, selected.size.toString()),
            confirmText = stringResource(R.string.common_delete),
            cancelText = stringResource(R.string.common_cancel),
            onConfirm = {
                fileActions.moveToHollow(selected, "duplicate_files")
                confirming = false
            },
            onCancel = { confirming = false },
        )
        FileActionEffects(fileActions) { viewModel.analyze(state.kind, force = true) }
    }
}

@Composable
internal fun AnalysisLoading(completed: Int, total: Int) {
    Column(
        Modifier.fillMaxWidth().padding(top = 72.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        CircularProgressIndicator()
        Text(
            if (total > 0) stringResource(R.string.analysis_progress, completed.toString(), total.toString())
            else stringResource(R.string.analysis_preparing),
            style = NuttyType.t2,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun DupGroupBlock(
    group: DuplicateGroup,
    selected: Set<String>,
    shaking: Boolean,
    onShakeEnd: () -> Unit,
    onToggle: (String) -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val locale = currentLocale()
    val dark = NuttyTheme.isDark
    val motion = NuttyTheme.motion
    val shake = remember { Animatable(0f) }
    LaunchedEffect(shaking) {
        if (!shaking) return@LaunchedEffect
        if (!motion.reduced) shake.animateTo(
            0f,
            keyframes {
                durationMillis = 400
                0f at 0
                -6f at 80 using CubicBezierEasing(0.36f, 0.07f, 0.19f, 0.97f)
                6f at 160
                -6f at 240
                6f at 320
                0f at 400
            },
        )
        onShakeEnd()
    }
    val shakePx = with(LocalDensity.current) { shake.value.dp.toPx() }
    Column(Modifier.graphicsLayer { translationX = shakePx }.padding(bottom = 24.dp)) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                stringResource(
                    R.string.tidy_dup_group_head,
                    group.members.size.toString(),
                    formatSize(group.eachBytes, locale),
                ),
                style = NuttyType.t2,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            NutIcon("ic_expand", size = 18.dp, tint = scheme.onSurfaceVariant)
        }
        NuttyCard(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
            variant = NutCardVariant.Group,
        ) {
            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                group.members.forEach { member ->
                    Column(Modifier.width(96.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Box {
                            NutThumb(
                                size = 96.dp,
                                category = member.file.category.toCategoryKey(),
                                model = member.file.thumbnailModel(),
                                selected = member.file.id in selected,
                                shape = RoundedCornerShape(16.dp),
                            )
                            if (member.recommended) NutIcon(
                                "ic_badge_crown",
                                size = 18.dp,
                                modifier = Modifier.offset((-4).dp, (-6).dp),
                            )
                            NutCheckbox(
                                member.file.id in selected,
                                { onToggle(member.file.id) },
                                size = 22.dp,
                                modifier = Modifier.align(Alignment.TopEnd).offset((-5).dp, 5.dp),
                            )
                        }
                        Text(
                            member.file.displayParentPath(),
                            style = NuttyType.c1,
                            color = scheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (member.recommended) Text(
                            stringResource(R.string.tidy_dup_badge_keep),
                            style = NuttyType.c2,
                            color = if (dark) Color(0xFFE0C486) else Color(0xFF7A5A12),
                        )
                    }
                }
            }
        }
    }
}

private val DuplicateKind.labelRes: Int
    get() = when (this) {
        DuplicateKind.IMAGE -> R.string.tidy_dup_tab_image
        DuplicateKind.VIDEO -> R.string.tidy_dup_tab_video
        DuplicateKind.FILE -> R.string.tidy_dup_tab_file
    }
