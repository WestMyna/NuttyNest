package com.nuttynest.storage.feature.insights

import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.net.toUri
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nuttynest.storage.R
import com.nuttynest.storage.core.designsystem.component.AppScaffold
import com.nuttynest.storage.core.designsystem.component.BottomPrimaryAction
import com.nuttynest.storage.core.designsystem.component.NutButton
import com.nuttynest.storage.core.designsystem.component.NutButtonVariant
import com.nuttynest.storage.core.designsystem.component.NutCardVariant
import com.nuttynest.storage.core.designsystem.component.NutEmpty
import com.nuttynest.storage.core.designsystem.component.NutEmptyAnim
import com.nuttynest.storage.core.designsystem.component.NutDialog
import com.nuttynest.storage.core.designsystem.component.NutListHeight
import com.nuttynest.storage.core.designsystem.component.NutListItem
import com.nuttynest.storage.core.designsystem.component.NutSheet
import com.nuttynest.storage.core.designsystem.component.NutCheckbox
import com.nuttynest.storage.core.designsystem.component.NuttyCard
import com.nuttynest.storage.core.designsystem.component.NutSnackbar
import com.nuttynest.storage.core.designsystem.component.SelectTopBar
import com.nuttynest.storage.core.designsystem.component.TopBar
import com.nuttynest.storage.core.designsystem.component.pressClickable
import com.nuttynest.storage.core.designsystem.component.biz.BulkActionBar
import com.nuttynest.storage.core.designsystem.component.biz.ChipRow
import com.nuttynest.storage.core.designsystem.component.biz.NutThumb
import com.nuttynest.storage.core.designsystem.component.biz.PageIntro
import com.nuttynest.storage.core.designsystem.component.chart.DonutChart
import com.nuttynest.storage.core.designsystem.component.chart.DonutSlice
import com.nuttynest.storage.core.designsystem.component.chart.TrendChart
import com.nuttynest.storage.core.designsystem.placeholder.NutIcon
import com.nuttynest.storage.core.designsystem.placeholder.NutIllus
import com.nuttynest.storage.core.designsystem.theme.CategoryKey
import com.nuttynest.storage.core.designsystem.theme.NuttyType
import com.nuttynest.storage.core.designsystem.theme.NuttyTheme
import com.nuttynest.storage.core.designsystem.theme.SproutGreen
import com.nuttynest.storage.core.common.Formatters
import com.nuttynest.storage.core.common.currentLocale
import com.nuttynest.storage.core.common.formatSize
import com.nuttynest.storage.core.common.pluralCount
import com.nuttynest.storage.domain.model.FileCategory
import com.nuttynest.storage.domain.model.ArchiveCompression
import com.nuttynest.storage.domain.model.ArchiveFormat
import com.nuttynest.storage.domain.model.IndexedFile
import com.nuttynest.storage.domain.model.InstalledAppUsage
import com.nuttynest.storage.domain.model.AppUsageSnapshot
import com.nuttynest.storage.domain.model.FileOperationFailure
import com.nuttynest.storage.domain.model.TransferProgress
import com.nuttynest.storage.feature.common.InstalledAppsUiState
import com.nuttynest.storage.feature.common.InstalledAppsViewModel
import com.nuttynest.storage.feature.common.FileActionEffects
import com.nuttynest.storage.feature.common.FileActionsViewModel
import com.nuttynest.storage.feature.common.displayParentPath
import com.nuttynest.storage.feature.common.ExternalFileActionEffects
import com.nuttynest.storage.feature.common.ExternalFileActionsViewModel
import com.nuttynest.storage.feature.common.TransferProgressDialog
import kotlin.math.ceil
import java.io.File
import java.text.NumberFormat
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.TextStyle

@Composable
fun PicksScreen(
    onBack: () -> Unit,
    onOpen: (String) -> Unit,
    variant: String? = null,
    bottomNav: @Composable () -> Unit = {},
    viewModel: PicksViewModel = hiltViewModel(),
    fileActions: FileActionsViewModel = hiltViewModel(),
) {
    val locale = currentLocale()
    val realState by viewModel.state.collectAsStateWithLifecycle()
    val state = when (variant) {
        "empty" -> PicksUiState.Ready(emptyList())
        "error" -> PicksUiState.Error
        else -> realState
    }
    val candidates = (state as? PicksUiState.Ready)?.candidates.orEmpty()
    val selectable = candidates.filter(PickCandidate::canCleanDirectly)
    val selectableKinds = selectable.mapTo(linkedSetOf(), PickCandidate::kind)
    var selected by remember(variant) { mutableStateOf(emptySet<PickKind>()) }
    var initialized by remember(variant) { mutableStateOf(false) }
    var pendingAccepted by remember { mutableStateOf(emptySet<PickKind>()) }

    LaunchedEffect(selectableKinds) {
        selected = if (!initialized) selectableKinds else selected.intersect(selectableKinds)
        initialized = true
    }
    val selectedCandidates = selectable.filter { it.kind in selected }
    val selectedBytes = selectedCandidates.sumOf(PickCandidate::bytes)

    Box(Modifier.fillMaxSize()) {
        AppScaffold(
            topBar = { TopBar(title = stringResource(R.string.nest_picks_title), onBack = onBack) },
            bottom = if (selectable.isNotEmpty()) {{
                BottomPrimaryAction(
                    onClick = {
                        val ids = selectedCandidates.flatMap(PickCandidate::fileIds).distinct()
                        if (ids.isNotEmpty()) {
                            pendingAccepted = selectedCandidates.mapTo(linkedSetOf(), PickCandidate::kind)
                            fileActions.moveToHollow(ids, "P-17")
                        }
                    },
                    enabled = selectedCandidates.isNotEmpty(),
                    label = stringResource(R.string.nest_picks_do_all, formatSize(selectedBytes, locale)),
                )
            }} else null,
            bottomNav = bottomNav,
        ) {
            when (state) {
                PicksUiState.Loading -> Box(Modifier.fillMaxWidth().padding(64.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
                PicksUiState.Error -> NutEmpty(
                    illus = "il_empty_error",
                    title = stringResource(R.string.empty_error_title),
                    desc = stringResource(R.string.empty_error_desc),
                )
                is PicksUiState.Ready -> if (candidates.isEmpty()) {
                    NutEmpty(
                        illus = "il_empty_all_clean",
                        title = stringResource(R.string.nest_picks_empty_title),
                        desc = stringResource(R.string.nest_picks_empty_desc),
                        anim = NutEmptyAnim.Sparkle,
                    )
                } else {
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(top = 8.dp, bottom = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        NutIllus("il_func_suggest", size = 88.dp)
                        Column(Modifier.weight(1f)) {
                            Text(formatSize(candidates.sumOf(PickCandidate::bytes), locale), style = NuttyType.d2)
                            Text(
                                stringResource(R.string.nest_picks_summary, candidates.size.toString(), formatSize(candidates.sumOf(PickCandidate::bytes), locale)),
                                style = NuttyType.c1,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    listOf(true, false).forEach { safe ->
                        val group = candidates.filter { it.canCleanDirectly == safe }
                        if (group.isNotEmpty()) SectionHead(stringResource(if (safe) R.string.nest_picks_safe else R.string.nest_picks_review))
                        group.forEach { pick ->
                            NuttyCard(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp), variant = NutCardVariant.Plain) {
                                Row(Modifier.padding(vertical = 3.dp), verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    if (pick.canCleanDirectly) NutCheckbox(
                                        pick.kind in selected,
                                        { selected = if (pick.kind in selected) selected - pick.kind else selected + pick.kind },
                                    )
                                    NutIllus(pick.kind.illus(), size = 48.dp)
                                    Column(Modifier.weight(1f)) {
                                        Text(stringResource(pick.kind.title()), style = NuttyType.t1)
                                        Text(
                                            "${pluralCount(R.plurals.common_items, pick.count)} · ${formatSize(pick.bytes, locale)}",
                                            style = NuttyType.c1,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                        Text(stringResource(pick.kind.reason()), style = NuttyType.c1, color = MaterialTheme.colorScheme.secondary)
                                        Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                                            PickSafetyBadge(pick.canCleanDirectly)
                                            Text(
                                                stringResource(R.string.nest_picks_ignore),
                                                style = NuttyType.c2,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.weight(1f).pressClickable { viewModel.ignore(pick.kind) }.padding(8.dp),
                                                textAlign = TextAlign.End,
                                            )
                                        }
                                        NutButton(
                                            onClick = { onOpen(pick.kind.detailScreen) },
                                            variant = NutButtonVariant.Text,
                                            label = stringResource(R.string.nest_picks_review),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        FileActionEffects(fileActions, bottomOffset = 112.dp) {
            pendingAccepted.forEach(viewModel::accepted)
            pendingAccepted = emptySet()
            selected = emptySet()
        }
    }
}

private fun PickKind.title(): Int = when (this) {
    PickKind.APK -> R.string.tidy_apk_title
    PickKind.OLD_DOWNLOADS -> R.string.tidy_download_title
    PickKind.EMPTY_ITEMS -> R.string.tidy_empty_title
    PickKind.BIG_FILES -> R.string.tidy_bigfile_title
}

private fun PickKind.reason(): Int = when (this) {
    PickKind.APK -> R.string.pick_reason_apk
    PickKind.OLD_DOWNLOADS -> R.string.pick_reason_download
    PickKind.EMPTY_ITEMS -> R.string.pick_reason_empty
    PickKind.BIG_FILES -> R.string.pick_reason_bigfile
}

private fun PickKind.illus(): String = when (this) {
    PickKind.APK -> "il_func_apk"
    PickKind.OLD_DOWNLOADS -> "il_func_download"
    PickKind.EMPTY_ITEMS -> "il_func_empty"
    PickKind.BIG_FILES -> "il_func_bigfile"
}

@Composable
private fun PickSafetyBadge(safe: Boolean) {
    Row(
        modifier = Modifier
            .heightIn(min = 20.dp)
            .background(if (safe) SproutGreen.copy(alpha = .28f) else MaterialTheme.colorScheme.secondaryContainer, CircleShape)
            .padding(horizontal = 8.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Box(
            Modifier
                .size(6.dp)
                .background(if (safe) Color(0xFF477D4B) else MaterialTheme.colorScheme.secondary, CircleShape),
        )
        Text(
            stringResource(if (safe) R.string.nest_picks_safe else R.string.nest_picks_review),
            style = NuttyType.c2,
            color = if (safe) Color(0xFF477D4B) else MaterialTheme.colorScheme.secondary,
        )
    }
}

private enum class TrendRange(val label: Int, val days: Long) {
    Week(R.string.burrow_trend_range_week, 7),
    Month(R.string.burrow_trend_range_month, 30),
    Quarter(R.string.burrow_trend_range_quarter, 90),
}

@Composable fun TrendScreen(
    onBack: () -> Unit,
    bottomNav: @Composable () -> Unit = {},
    viewModel: TrendViewModel = hiltViewModel(),
) {
    var range by remember { mutableStateOf(TrendRange.Week) }
    val locale = currentLocale()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val cutoff = LocalDate.now().minusDays(range.days - 1).toEpochDay()
    val points = state.snapshots.filter { it.epochDay >= cutoff }
    val enoughHistory = points.map { it.epochDay }.distinct().size >= 3
    AppScaffold(topBar = { TopBar(title = stringResource(R.string.burrow_trend_title), onBack = onBack) }, bottomNav = bottomNav) {
        ChipRow(TrendRange.entries, range, { stringResource(it.label) }, { range = it }, Modifier.padding(bottom = 12.dp))
        if (!enoughHistory) {
            NutEmpty(
                illus = "il_func_trend",
                title = stringResource(R.string.burrow_trend_insufficient_title),
                desc = stringResource(R.string.burrow_trend_insufficient_desc),
            )
        } else {
            val first = points.first()
            val last = points.last()
            val delta = last.usedBytes - first.usedBytes
            NuttyCard(Modifier.fillMaxWidth().padding(horizontal = 16.dp), roomy = true) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NutIllus("il_func_trend", size = 40.dp)
                    Text(
                        stringResource(
                            if (delta >= 0L) R.string.burrow_trend_delta_range_up else R.string.burrow_trend_delta_range_down,
                            formatSize(kotlin.math.abs(delta), locale),
                        ),
                        style = NuttyType.t1,
                    )
                }
                TrendChart(
                    points.map { (it.usedBytes.toDouble() / (1024.0 * 1024.0 * 1024.0)).toFloat() },
                    Modifier.padding(top = 21.dp),
                    height = 132.dp,
                    color = MaterialTheme.colorScheme.primary,
                )
                Row(Modifier.fillMaxWidth().padding(top = 8.dp)) {
                    listOf(points.first(), points[points.lastIndex / 2], points.last()).forEachIndexed { index, point ->
                        Text(
                            Formatters.date(
                                java.time.LocalDate.ofEpochDay(point.epochDay)
                                    .atStartOfDay(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli(),
                                locale,
                            ),
                            style = NuttyType.c2,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = when (index) {
                                0 -> TextAlign.Start
                                1 -> TextAlign.Center
                                else -> TextAlign.End
                            },
                        )
                    }
                }
            }
            val elapsedDays = (last.epochDay - first.epochDay).coerceAtLeast(1L)
            val dailyGrowth = delta.toDouble() / elapsedDays
            val remaining = last.totalBytes * 0.95 - last.usedBytes
            val forecastDays = if (dailyGrowth > 0.0 && remaining > 0.0) ceil(remaining / dailyGrowth).toLong() else null
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(top = 16.dp, bottom = 24.dp).background(MaterialTheme.colorScheme.tertiaryContainer, androidx.compose.foundation.shape.RoundedCornerShape(16.dp)).padding(12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                NutIcon("ic_info", tint = MaterialTheme.colorScheme.onTertiaryContainer)
                Text(
                    forecastDays?.let { stringResource(R.string.burrow_trend_forecast, Formatters.number(it, locale)) }
                        ?: stringResource(R.string.burrow_trend_forecast_stable),
                    style = NuttyType.t2,
                    modifier = Modifier.weight(1f),
                )
            }
            val categoryGrowth = FileCategory.entries.map { category ->
                category to ((last.categoryBytes[category] ?: 0L) - (first.categoryBytes[category] ?: 0L))
            }.filter { it.second > 0L }.sortedByDescending { it.second }.take(3)
            if (categoryGrowth.isNotEmpty()) {
                SectionHead(stringResource(R.string.burrow_trend_grower))
                NuttyCard(Modifier.fillMaxWidth().padding(horizontal = 16.dp), variant = NutCardVariant.Group) {
                    categoryGrowth.forEachIndexed { index, (category, growth) ->
                        NutListItem(
                            height = NutListHeight.Single,
                            divider = index != categoryGrowth.lastIndex,
                            leading = { NutIcon(category.insightIcon(), size = 28.dp) },
                            trailing = { Text("+${formatSize(growth, locale)}", style = NuttyType.t2, color = MaterialTheme.colorScheme.primary) },
                        ) { Text(stringResource(category.insightLabel()), style = NuttyType.t1) }
                    }
                }
            }
        }
    }
}

private fun FileCategory.insightLabel(): Int = when (this) {
    FileCategory.IMAGE -> R.string.cat_image
    FileCategory.VIDEO -> R.string.cat_video
    FileCategory.AUDIO -> R.string.cat_audio
    FileCategory.DOCUMENT -> R.string.cat_doc
    FileCategory.APK -> R.string.cat_apk
    FileCategory.ARCHIVE -> R.string.cat_archive
    FileCategory.APP -> R.string.cat_app
    FileCategory.OTHER -> R.string.cat_other
}

private fun FileCategory.insightIcon(): String = when (this) {
    FileCategory.IMAGE -> "ic_cat_image"
    FileCategory.VIDEO -> "ic_cat_video"
    FileCategory.AUDIO -> "ic_cat_audio"
    FileCategory.DOCUMENT -> "ic_cat_doc"
    FileCategory.APK -> "ic_cat_apk"
    FileCategory.ARCHIVE -> "ic_cat_archive"
    FileCategory.APP -> "ic_cat_app"
    FileCategory.OTHER -> "ic_cat_other"
}

@Composable
fun AppUsageScreen(
    onBack: () -> Unit,
    variant: String? = null,
    bottomNav: @Composable () -> Unit = {},
    viewModel: InstalledAppsViewModel = hiltViewModel(),
) {
    val locale = currentLocale()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snapshot = (state as? InstalledAppsUiState.Ready)?.snapshot
    val apps = if (variant == "empty") emptyList() else snapshot?.apps.orEmpty()
    var launchError by remember { mutableStateOf(false) }
    val systemScreen = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        viewModel.refresh()
    }
    fun launch(intent: Intent) {
        if (runCatching { systemScreen.launch(intent) }.isFailure) launchError = true
    }
    LifecycleResumeEffect(viewModel) {
        viewModel.refresh()
        onPauseOrDispose { }
    }

    Box(Modifier.fillMaxSize()) {
        val readyWithItems = state is InstalledAppsUiState.Ready && apps.isNotEmpty()
        AppScaffold(
            topBar = { TopBar(title = stringResource(R.string.tidy_appusage_title), onBack = onBack) },
            bottomNav = bottomNav,
            bottom = if (readyWithItems) {{
                BottomPrimaryAction(
                    onClick = { launch(Intent(Settings.ACTION_MANAGE_APPLICATIONS_SETTINGS)) },
                    label = stringResource(R.string.tidy_appusage_open_settings),
                )
            }} else null,
        ) {
            when {
                state is InstalledAppsUiState.PermissionRequired -> NutEmpty(
                    illus = "il_scene_permission",
                    title = stringResource(R.string.tidy_appusage_perm_title),
                    desc = stringResource(R.string.tidy_appusage_perm_desc),
                    anim = NutEmptyAnim.Breathe,
                    action = {
                        NutButton(
                            { launch(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)) },
                            label = stringResource(R.string.common_go_enable),
                        )
                    },
                )
                variant == "error" || state is InstalledAppsUiState.Error -> NutEmpty(
                    illus = "il_empty_error",
                    title = stringResource(R.string.empty_error_title),
                    desc = stringResource(R.string.empty_error_desc),
                    action = { NutButton(viewModel::refresh, label = stringResource(R.string.common_retry)) },
                )
                state is InstalledAppsUiState.Loading -> Box(
                    Modifier.fillMaxWidth().padding(64.dp),
                    contentAlignment = Alignment.Center,
                ) { CircularProgressIndicator() }
                apps.isEmpty() -> NutEmpty(
                    illus = "il_empty_folder",
                    title = stringResource(R.string.tidy_appusage_empty_title),
                    desc = stringResource(R.string.tidy_appusage_empty_desc),
                )
                else -> {
                    val usage = checkNotNull(snapshot)
                    PageIntro(
                        "il_func_appusage",
                        stringResource(
                            R.string.tidy_appusage_summary,
                            Formatters.number(apps.size.toLong(), locale),
                            formatSize(usage.totalBytes, locale),
                        ),
                        size = 56.dp,
                    )
                    val colors = listOf(Color(0xFF98643C), Color(0xFFF6953B), Color(0xFFF4C44E))
                    AppUsageSummaryCard(usage, colors)
                    Box(Modifier.height(16.dp))
                    NuttyCard(Modifier.fillMaxWidth().padding(horizontal = 16.dp), variant = NutCardVariant.Group) {
                        apps.forEachIndexed { index, app ->
                            AppUsageRow(app, colors) {
                                launch(
                                    Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, "package:${app.packageName}".toUri()),
                                )
                            }
                            if (index != apps.lastIndex) {
                                Box(Modifier.fillMaxWidth().height(1.dp).background(MaterialTheme.colorScheme.outlineVariant))
                            }
                        }
                    }
                }
            }
        }
        if (launchError) {
            NutSnackbar(
                stringResource(R.string.snack_operation_failed),
                bottomOffset = 96.dp,
                onTimeout = { launchError = false },
            )
        }
    }
}

@Composable
private fun AppUsageRow(app: InstalledAppUsage, colors: List<Color>, onClick: () -> Unit) {
    val locale = currentLocale()
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val rowBackground by animateColorAsState(
        if (pressed) MaterialTheme.colorScheme.surfaceVariant else Color.Transparent,
        NuttyTheme.motion.micro(),
        label = "app-usage-row-bg",
    )
    val rowScale by animateFloatAsState(
        if (pressed) 0.995f else 1f,
        NuttyTheme.motion.micro(),
        label = "app-usage-row-scale",
    )
    Row(
        Modifier
            .fillMaxWidth()
            .scale(rowScale)
            .background(rowBackground)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        NutThumb(size = 40.dp, model = app.iconPath?.let(::File), category = CategoryKey.APP)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row {
                Text(app.label, style = NuttyType.t1, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(formatSize(app.totalBytes, locale), style = NuttyType.t2)
            }
            Row(
                Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(androidx.compose.foundation.shape.RoundedCornerShape(4.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant),
            ) {
                listOf(app.appBytes, app.dataBytes, app.cacheBytes).forEachIndexed { index, part ->
                    if (part > 0L) Box(Modifier.weight(part.toChartValue()).height(8.dp).background(colors[index]))
                }
            }
            Text(
                "${stringResource(R.string.tidy_appusage_cache)} ${formatSize(app.cacheBytes, locale)} · ${stringResource(R.string.tidy_appusage_last_used, Formatters.relativeTime(app.lastUsedMillis.takeIf { it > 0L } ?: app.firstInstalledMillis))}",
                style = NuttyType.c1,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun AppUsageSummaryCard(usage: AppUsageSnapshot, colors: List<Color>) {
    val locale = currentLocale()
    val slices = listOf(
        DonutSlice(usage.appBytes.toChartValue(), colors[0]),
        DonutSlice(usage.dataBytes.toChartValue(), colors[1]),
        DonutSlice(usage.cacheBytes.toChartValue(), colors[2]),
    )
    NuttyCard(Modifier.fillMaxWidth().padding(horizontal = 16.dp), roomy = true) {
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val compact = maxWidth < 280.dp || LocalDensity.current.fontScale > 1.15f
            val chart: @Composable () -> Unit = {
                Box(contentAlignment = Alignment.Center) {
                    DonutChart(slices, size = if (compact) 104.dp else 112.dp)
                    Text(
                        formatSize(usage.totalBytes, locale),
                        style = NuttyType.t2,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            val legend: @Composable () -> Unit = {
                Column(
                    Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Legend(stringResource(R.string.tidy_appusage_app), formatSize(usage.appBytes, locale), colors[0])
                    Legend(stringResource(R.string.tidy_appusage_data), formatSize(usage.dataBytes, locale), colors[1])
                    Legend(stringResource(R.string.tidy_appusage_cache), formatSize(usage.cacheBytes, locale), colors[2])
                }
            }
            if (compact) {
                Column(
                    Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    chart()
                    legend()
                }
            } else {
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(20.dp),
                ) {
                    chart()
                    Box(Modifier.weight(1f)) { legend() }
                }
            }
        }
    }
}

private fun Long.toChartValue(): Float = (this.coerceAtLeast(0L).toDouble() / (1024.0 * 1024.0)).toFloat().coerceAtLeast(0.001f)

@Composable
fun ArchiveScreen(
    onBack: () -> Unit,
    variant: String? = null,
    bottomNav: @Composable () -> Unit = {},
    viewModel: ArchiveViewModel = hiltViewModel(),
    fileActions: FileActionsViewModel = hiltViewModel(),
    externalActions: ExternalFileActionsViewModel = hiltViewModel(),
) {
    val locale = currentLocale()
    val realState by viewModel.state.collectAsStateWithLifecycle()
    val extraction by viewModel.extraction.collectAsStateWithLifecycle()
    val packing by viewModel.packing.collectAsStateWithLifecycle()
    val state = when (variant) {
        "empty" -> ArchiveUiState.Ready(emptyList())
        "error" -> ArchiveUiState.Error
        else -> realState
    }
    val rows = (state as? ArchiveUiState.Ready)?.rows.orEmpty()
    val files = rows.map(ArchiveRow::file)
    val allIds = files.mapTo(linkedSetOf(), IndexedFile::id)
    var selected by remember(variant) { mutableStateOf(emptySet<String>()) }
    var selectionMode by remember(variant) { mutableStateOf(variant == "selected") }
    var confirming by remember(variant) { mutableStateOf(variant == "dialog") }
    var browsingRow by remember { mutableStateOf<ArchiveRow?>(null) }
    var extractingRow by remember { mutableStateOf<ArchiveRow?>(null) }
    var passwordRow by remember { mutableStateOf<ArchiveRow?>(null) }
    var archivePassword by remember { mutableStateOf("") }
    var packSources by remember { mutableStateOf(emptyList<String>()) }
    var showPackOptions by remember { mutableStateOf(false) }
    var packFormat by remember { mutableStateOf(ArchiveFormat.ZIP) }
    var packCompression by remember { mutableStateOf(ArchiveCompression.BALANCED) }
    var packPassword by remember { mutableStateOf("") }
    val selectedBytes = files.filter { it.id in selected }.sumOf(IndexedFile::sizeBytes)

    fun completePackDestination(destination: android.net.Uri?) {
        if (destination != null && packSources.isNotEmpty()) {
            viewModel.pack(
                sourceUris = packSources,
                destinationUri = destination.toString(),
                format = packFormat,
                compression = packCompression,
                password = packPassword.takeIf { packFormat == ArchiveFormat.ZIP && it.isNotEmpty() },
            )
        }
        packSources = emptyList()
        packPassword = ""
    }

    val zipDestination = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/zip"),
        ::completePackDestination,
    )
    val sevenZDestination = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/x-7z-compressed"),
        ::completePackDestination,
    )
    val sourcePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenMultipleDocuments(),
    ) { uris ->
        packSources = uris.map(android.net.Uri::toString)
        showPackOptions = packSources.isNotEmpty()
    }
    val choosePackSources = { sourcePicker.launch(arrayOf("*/*")) }

    LaunchedEffect(files.map(IndexedFile::id), variant) {
        selected = if (variant == "selected" && selected.isEmpty()) allIds.take(2).toSet() else selected.intersect(allIds)
    }

    Box(Modifier.fillMaxSize()) {
        AppScaffold(
            topBar = {
                if (selectionMode) SelectTopBar(
                    selected.size,
                    allIds.isNotEmpty() && selected.containsAll(allIds),
                    { selectionMode = false; selected = emptySet() },
                    { selected = if (selected.containsAll(allIds)) emptySet() else allIds },
                ) else TopBar(
                    title = stringResource(R.string.pantry_archive_title),
                    onBack = onBack,
                )
            },
            bottomNav = if (selectionMode) null else bottomNav,
            bottom = if (selectionMode) {{
                BulkActionBar(
                    selected.size,
                    formatSize(selectedBytes, locale),
                    onSelectAll = { selected = if (selected.containsAll(allIds)) emptySet() else allIds },
                    allSelected = allIds.isNotEmpty() && selected.containsAll(allIds),
                    onDelete = { if (selected.isNotEmpty()) confirming = true },
                    onMore = { externalActions.share(selected) },
                )
            }} else {{
                BottomPrimaryAction(
                    onClick = choosePackSources,
                    enabled = packing !is ArchivePackingUiState.Running,
                    label = stringResource(R.string.pantry_archive_create),
                )
            }},
        ) {
            when (state) {
                ArchiveUiState.Loading -> Box(Modifier.fillMaxWidth().padding(64.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
                ArchiveUiState.Error -> NutEmpty(
                    illus = "il_empty_error",
                    title = stringResource(R.string.empty_error_title),
                    desc = stringResource(R.string.empty_error_desc),
                )
                is ArchiveUiState.Ready -> if (files.isEmpty()) {
                    NutEmpty(
                        illus = "il_empty_nut",
                        title = stringResource(R.string.pantry_archive_empty_title),
                        desc = stringResource(R.string.pantry_archive_empty_desc),
                        action = {
                            NutButton(
                                onClick = choosePackSources,
                                label = stringResource(R.string.pantry_archive_create),
                            )
                        },
                    )
                } else {
                    PageIntro(
                        "il_func_archive",
                        stringResource(R.string.pantry_archive_summary, files.size.toString(), formatSize(files.sumOf(IndexedFile::sizeBytes), locale)),
                        size = 56.dp,
                    )
                    NuttyCard(Modifier.fillMaxWidth().padding(horizontal = 16.dp), variant = NutCardVariant.Group) {
                        rows.forEachIndexed { index, row ->
                            val file = row.file
                            val entryText = row.inspection?.entryCount?.let { count ->
                                pluralStringResource(
                                    R.plurals.pantry_archive_entries,
                                    count,
                                    Formatters.number(count.toLong(), locale),
                                )
                            }
                            val encryptedText = stringResource(R.string.pantry_archive_encrypted)
                                .takeIf { row.inspection?.encrypted == true }
                            val archiveFacts = listOfNotNull(
                                formatSize(file.sizeBytes, locale),
                                entryText,
                                encryptedText,
                            ).joinToString(" · ")
                            NutListItem(
                                height = NutListHeight.Thumb,
                                selectable = selectionMode,
                                selected = file.id in selected,
                                onToggle = { selected = selected.toggle(file.id) },
                                onClick = {
                                    if (selectionMode) selected = selected.toggle(file.id)
                                    else if (row.inspection?.readable == true) {
                                        if (row.inspection.encrypted == true) {
                                            archivePassword = ""
                                            passwordRow = row
                                        } else browsingRow = row
                                    }
                                    else externalActions.open(file.id)
                                },
                                onLongClick = {
                                    selectionMode = true
                                    selected = selected + file.id
                                },
                                onMore = { externalActions.share(listOf(file.id)) },
                                divider = index != files.lastIndex,
                                leading = {
                                    Box(
                                        Modifier.size(44.dp).background(
                                            MaterialTheme.colorScheme.surfaceVariant,
                                            androidx.compose.foundation.shape.RoundedCornerShape(12.dp),
                                        ),
                                        contentAlignment = Alignment.Center,
                                    ) { NutIcon("ic_cat_archive", size = 32.dp) }
                                },
                            ) {
                                Text(file.displayName, style = NuttyType.t1, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(archiveFacts, style = NuttyType.c1, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(file.displayParentPath(), style = NuttyType.c1, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }
        }
        if (confirming) NutDialog(
            title = stringResource(R.string.dialog_delete_title),
            desc = stringResource(R.string.dialog_delete_desc, selected.size.toString()),
            illus = "il_func_delete",
            confirmText = stringResource(R.string.common_delete),
            cancelText = stringResource(R.string.common_cancel),
            onConfirm = {
                confirming = false
                fileActions.moveToHollow(selected, "P-20")
            },
            onCancel = { confirming = false },
        )
        browsingRow?.let { row ->
            val inspection = row.inspection
            NutSheet(
                title = stringResource(R.string.pantry_archive_contents_title, row.file.displayName),
                onClose = { browsingRow = null },
            ) {
                if (inspection == null || inspection.entries.isEmpty()) {
                    Text(
                        stringResource(R.string.pantry_archive_contents_empty),
                        style = NuttyType.t2,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 20.dp),
                    )
                } else {
                    inspection.entries.forEach { entry ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            NutIcon(if (entry.isDirectory) "ic_folder" else "ic_cat_doc", size = 28.dp)
                            Column(Modifier.weight(1f)) {
                                Text(
                                    entry.path,
                                    style = NuttyType.t1,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    if (entry.isDirectory) stringResource(R.string.pantry_archive_entry_folder)
                                    else formatSize(entry.uncompressedBytes, locale),
                                    style = NuttyType.c1,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                    if (inspection.truncated) {
                        Text(
                            stringResource(R.string.pantry_archive_contents_truncated, inspection.entries.size.toString()),
                            style = NuttyType.c1,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        )
                    }
                }
                NutButton(
                    onClick = {
                        browsingRow = null
                        extractingRow = row
                    },
                    block = true,
                    label = stringResource(R.string.pantry_archive_extract_all),
                    modifier = Modifier.padding(16.dp),
                )
            }
        }
        extractingRow?.let { row ->
            NutDialog(
                title = stringResource(R.string.pantry_archive_extract),
                desc = stringResource(
                    R.string.pantry_archive_extract_confirm_desc,
                    row.file.displayName.substringBeforeLast('.', row.file.displayName),
                ),
                illus = "il_func_archive",
                confirmText = stringResource(R.string.pantry_archive_extract_new),
                cancelText = stringResource(R.string.common_cancel),
                onConfirm = {
                    extractingRow = null
                    viewModel.extract(row.file.id)
                },
                onCancel = { extractingRow = null },
            )
        }
        passwordRow?.let { row ->
            NutSheet(
                title = stringResource(R.string.pantry_archive_password_title),
                onClose = {
                    archivePassword = ""
                    passwordRow = null
                },
            ) {
                Text(
                    stringResource(R.string.pantry_archive_password_desc, row.file.displayName),
                    style = NuttyType.t2,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 16.dp).padding(bottom = 12.dp),
                )
                BasicTextField(
                    value = archivePassword,
                    onValueChange = { archivePassword = it.take(MAX_ARCHIVE_PASSWORD_LENGTH) },
                    singleLine = true,
                    textStyle = NuttyType.t1.copy(color = MaterialTheme.colorScheme.onSurface),
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .background(
                            MaterialTheme.colorScheme.surfaceVariant,
                            androidx.compose.foundation.shape.RoundedCornerShape(16.dp),
                        )
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    decorationBox = { inner ->
                        Box {
                            if (archivePassword.isEmpty()) {
                                Text(
                                    stringResource(R.string.pantry_archive_password_hint),
                                    style = NuttyType.t1,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            inner()
                        }
                    },
                )
                NutButton(
                    onClick = {
                        val password = archivePassword
                        archivePassword = ""
                        passwordRow = null
                        viewModel.extract(row.file.id, password)
                    },
                    enabled = archivePassword.isNotEmpty(),
                    block = true,
                    label = stringResource(R.string.pantry_archive_extract_new),
                    modifier = Modifier.padding(16.dp),
                )
            }
        }
        if (showPackOptions) {
            NutSheet(
                title = stringResource(R.string.pantry_archive_pack_options),
                onClose = {
                    showPackOptions = false
                    packSources = emptyList()
                    packPassword = ""
                },
            ) {
                Text(
                    stringResource(R.string.pantry_archive_pack_selected, packSources.size.toString()),
                    style = NuttyType.t2,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                )
                SectionHead(stringResource(R.string.pantry_archive_pack_format))
                ChipRow(
                    options = listOf(ArchiveFormat.ZIP, ArchiveFormat.SEVEN_Z),
                    selected = packFormat,
                    label = { if (it == ArchiveFormat.ZIP) "ZIP" else "7Z" },
                    onSelect = {
                        packFormat = it
                        if (it == ArchiveFormat.SEVEN_Z) packPassword = ""
                    },
                )
                SectionHead(stringResource(R.string.pantry_archive_pack_compression))
                ChipRow(
                    options = ArchiveCompression.entries,
                    selected = packCompression,
                    label = {
                        stringResource(
                            when (it) {
                                ArchiveCompression.FAST -> R.string.pantry_archive_pack_fast
                                ArchiveCompression.BALANCED -> R.string.pantry_archive_pack_balanced
                                ArchiveCompression.SMALLEST -> R.string.pantry_archive_pack_smallest
                            },
                        )
                    },
                    onSelect = { packCompression = it },
                )
                if (packFormat == ArchiveFormat.ZIP) {
                    SectionHead(stringResource(R.string.pantry_archive_pack_password_optional))
                    BasicTextField(
                        value = packPassword,
                        onValueChange = { packPassword = it.take(MAX_ARCHIVE_PASSWORD_LENGTH) },
                        singleLine = true,
                        textStyle = NuttyType.t1.copy(color = MaterialTheme.colorScheme.onSurface),
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .background(
                                MaterialTheme.colorScheme.surfaceVariant,
                                androidx.compose.foundation.shape.RoundedCornerShape(16.dp),
                            )
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        decorationBox = { inner ->
                            Box {
                                if (packPassword.isEmpty()) {
                                    Text(
                                        stringResource(R.string.pantry_archive_pack_password_empty),
                                        style = NuttyType.t1,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                inner()
                            }
                        },
                    )
                } else {
                    Text(
                        stringResource(R.string.pantry_archive_pack_7z_no_password),
                        style = NuttyType.c1,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    )
                }
                NutButton(
                    onClick = {
                        showPackOptions = false
                        val name = "NuttyNest-${LocalDate.now()}." +
                            if (packFormat == ArchiveFormat.ZIP) "zip" else "7z"
                        if (packFormat == ArchiveFormat.ZIP) zipDestination.launch(name)
                        else sevenZDestination.launch(name)
                    },
                    block = true,
                    label = stringResource(R.string.pantry_archive_pack_choose_destination),
                    modifier = Modifier.padding(16.dp),
                )
            }
        }
        when (val current = extraction) {
            ArchiveExtractionUiState.Idle -> Unit
            is ArchiveExtractionUiState.Running -> TransferProgressDialog(
                TransferProgress(
                    currentFileName = current.progress.currentPath.ifBlank { stringResource(R.string.pantry_archive_title) },
                    processedItems = current.progress.completedEntries,
                    totalItems = current.progress.totalEntries,
                    copiedBytes = current.progress.writtenBytes,
                    totalBytes = current.progress.expectedBytes,
                ),
                onCancel = viewModel::cancelExtraction,
            )
            is ArchiveExtractionUiState.Completed -> NutSnackbar(
                stringResource(R.string.pantry_archive_extract_success, current.count.toString()),
                bottomOffset = 96.dp,
                onTimeout = viewModel::dismissExtractionFeedback,
            )
            is ArchiveExtractionUiState.Failed -> NutSnackbar(
                stringResource(
                    when (current.reason) {
                        FileOperationFailure.PERMISSION_REQUIRED -> R.string.pantry_archive_extract_permission
                        FileOperationFailure.INSUFFICIENT_SPACE -> R.string.pantry_archive_extract_space
                        FileOperationFailure.PASSWORD_REQUIRED -> R.string.pantry_archive_password_required
                        FileOperationFailure.WRONG_PASSWORD -> R.string.pantry_archive_password_wrong
                        FileOperationFailure.UNSUPPORTED, FileOperationFailure.READ_FAILED -> R.string.pantry_archive_extract_unsupported
                        else -> R.string.snack_operation_failed
                    },
                ),
                bottomOffset = 96.dp,
                onTimeout = viewModel::dismissExtractionFeedback,
            )
        }
        when (val current = packing) {
            ArchivePackingUiState.Idle -> Unit
            is ArchivePackingUiState.Running -> TransferProgressDialog(
                TransferProgress(
                    currentFileName = current.progress.currentName.ifBlank { stringResource(R.string.pantry_archive_create) },
                    processedItems = current.progress.completedItems,
                    totalItems = current.progress.totalItems,
                    copiedBytes = current.progress.readBytes,
                    totalBytes = current.progress.totalBytes,
                ),
                onCancel = viewModel::cancelPacking,
            )
            is ArchivePackingUiState.Completed -> NutSnackbar(
                stringResource(R.string.pantry_archive_pack_success, current.count.toString()),
                bottomOffset = 96.dp,
                onTimeout = viewModel::dismissPackingFeedback,
            )
            is ArchivePackingUiState.Failed -> NutSnackbar(
                stringResource(
                    when (current.reason) {
                        FileOperationFailure.READ_FAILED -> R.string.pantry_archive_pack_read_failed
                        FileOperationFailure.INSUFFICIENT_SPACE -> R.string.pantry_archive_extract_space
                        FileOperationFailure.UNSUPPORTED -> R.string.pantry_archive_pack_unsupported
                        else -> R.string.snack_operation_failed
                    },
                ),
                bottomOffset = 96.dp,
                onTimeout = viewModel::dismissPackingFeedback,
            )
        }
        FileActionEffects(fileActions) {
            selectionMode = false
            selected = emptySet()
        }
        ExternalFileActionEffects(externalActions)
    }
}

@Composable private fun SectionHead(text: String) { Text(text, style = NuttyType.t2, fontWeight = FontWeight.SemiBold, modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp)) }
@Composable private fun Legend(label: String, value: String, color: Color) { Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { Box(Modifier.size(8.dp).background(color, CircleShape)); Text(label, style = NuttyType.c1, modifier = Modifier.weight(1f)); Text(value, style = NuttyType.c1, fontWeight = FontWeight.SemiBold) } }
private fun Set<String>.toggle(id: String) = if (id in this) this - id else this + id
private const val MAX_ARCHIVE_PASSWORD_LENGTH = 128
