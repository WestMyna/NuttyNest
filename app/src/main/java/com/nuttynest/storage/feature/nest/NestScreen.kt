package com.nuttynest.storage.feature.nest

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.nuttynest.storage.R
import com.nuttynest.storage.core.common.currentLocale
import com.nuttynest.storage.core.common.pluralCount
import com.nuttynest.storage.core.common.formatSize
import com.nuttynest.storage.core.designsystem.component.AppScaffold
import com.nuttynest.storage.core.designsystem.component.NutButton
import com.nuttynest.storage.core.designsystem.component.pressClickable
import com.nuttynest.storage.core.designsystem.component.biz.FeatureCard
import com.nuttynest.storage.core.designsystem.component.biz.SuggestCard
import com.nuttynest.storage.core.designsystem.component.chart.GranaryRing
import com.nuttynest.storage.core.designsystem.placeholder.NutIcon
import com.nuttynest.storage.core.designsystem.theme.CreamBase
import com.nuttynest.storage.core.designsystem.theme.NuttyTheme
import com.nuttynest.storage.core.designsystem.theme.NuttyType
import com.nuttynest.storage.core.designsystem.theme.SkyBlueLight
import com.nuttynest.storage.feature.common.InstalledAppsUiState
import com.nuttynest.storage.feature.common.InstalledAppsViewModel
import java.util.Calendar

/**
 * P-01 小窝首页。线框见 docs/UI_DESIGN.md §7 P-01。
 *
 * - 顶部渐变高 280dp，SkyBlueLight → CreamBase，§10.3 要求延伸到状态栏后方，
 *   所以这一屏 `insetTop = false`，状态栏的高度由 hero 自己的 padding 补。
 * - 问候语随时间变化。
 * - 功能卡两列，宽度写死 152dp（§5.4：(360 - 16*2 - 12) / 2）。
 */
@Composable
fun NestScreen(
    onOpenGranary: () -> Unit,
    onOpenBigFiles: () -> Unit,
    onOpenDuplicate: () -> Unit,
    onOpenSimilar: () -> Unit,
    onOpenHibernate: () -> Unit,
    onOpenApk: () -> Unit,
    onOpenDownload: () -> Unit,
    onOpenScanning: () -> Unit,
    onOpenPermission: () -> Unit,
    modifier: Modifier = Modifier,
    bottomNav: @Composable () -> Unit = {},
    viewModel: NestViewModel = hiltViewModel(),
    installedAppsViewModel: InstalledAppsViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val installedAppsState by installedAppsViewModel.state.collectAsStateWithLifecycle()
    val scheme = MaterialTheme.colorScheme
    val locale = currentLocale()
    val dark = NuttyTheme.isDark
    val statusBar = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    LaunchedEffect(Unit) { viewModel.refreshStorageAccess() }
    LifecycleResumeEffect(installedAppsViewModel) {
        installedAppsViewModel.refresh()
        onPauseOrDispose { }
    }
    val onScanRequest = if (state.storageAccessGranted) onOpenScanning else onOpenPermission
    val duplicateSummary = state.duplicateAnalysis?.let {
        if (it.groupCount == 0) {
            stringResource(R.string.tidy_dup_empty_title)
        } else {
            stringResource(
                R.string.tidy_dup_summary,
                it.groupCount.toString(),
                formatSize(it.reclaimableBytes, locale),
            )
        }
    } ?: stringResource(R.string.common_not_analyzed)
    val similarSummary = state.similarAnalysis?.let {
        if (it.groupCount == 0) {
            stringResource(R.string.tidy_similar_empty_title)
        } else {
            pluralCount(R.plurals.tidy_similar_summary, it.groupCount)
        }
    } ?: stringResource(R.string.common_not_analyzed)
    val hibernateSummary = when (val usage = installedAppsState) {
        is InstalledAppsUiState.Ready -> "${pluralCount(R.plurals.common_items, usage.snapshot.apps.size)} · ${formatSize(usage.snapshot.totalBytes, locale)}"
        InstalledAppsUiState.PermissionRequired -> stringResource(R.string.common_permission_needed)
        InstalledAppsUiState.Loading -> stringResource(R.string.common_loading)
        InstalledAppsUiState.Error -> stringResource(R.string.common_not_analyzed)
    }

    AppScaffold(
        modifier = modifier,
        insetTop = false,
        bottomNav = bottomNav,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 280.dp)
                .background(
                    // 渐变顶随 background 一起抬亮：旧值 #26343D 是配 #1F1712 调的，现在会显脏。
                    // 色标停在 78%，剩下 22% 是纯背景色，与 web 的 linear-gradient 一致
                    Brush.verticalGradient(
                        0f to if (dark) Color(0xFF354650) else SkyBlueLight,
                        0.78f to if (dark) scheme.background else CreamBase,
                    ),
                )
                .padding(
                    start = NuttyTheme.spacing.l,
                    end = NuttyTheme.spacing.l,
                    top = statusBar + NuttyTheme.spacing.m,
                    bottom = NuttyTheme.spacing.xl,
                ),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(NuttyTheme.spacing.l),
        ) {
            Column(Modifier.fillMaxWidth()) {
                Text(
                    text = greeting(),
                    style = NuttyType.h2,
                    color = scheme.onBackground,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = stringResource(R.string.nest_greeting_sub),
                    style = NuttyType.t2,
                    color = scheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            GranaryRing(
                segments = state.segments,
                totalBytes = state.storage.totalBytes.coerceAtLeast(1L),
                modifier = Modifier.padding(top = NuttyTheme.spacing.s),
            )
            NutButton(
                onClick = onScanRequest,
                modifier = Modifier.padding(top = NuttyTheme.spacing.xs),
                nut = true,
                label = stringResource(R.string.nest_scan_button),
            )
        }

        Section(title = stringResource(R.string.nest_suggest_title), more = {
            MoreLink(stringResource(R.string.nest_suggest_more), onClick = onOpenApk)
        }) {
            val hasApk = state.features.apkCount > 0
            SuggestCard(
                illus = if (hasApk) "il_func_suggest_v2" else "il_scene_scan",
                title = if (hasApk) {
                    stringResource(R.string.nest_suggest_apk_title, state.features.apkCount)
                } else {
                    stringResource(R.string.nest_suggest_scan_title)
                },
                desc = if (hasApk) {
                    stringResource(
                        R.string.nest_suggest_apk_desc,
                        formatSize(state.features.apkBytes, locale),
                    )
                } else {
                    stringResource(R.string.nest_suggest_scan_desc)
                },
                primaryText = if (hasApk) {
                    stringResource(R.string.nest_suggest_review)
                } else {
                    stringResource(R.string.nest_scan_button)
                },
                secondaryText = stringResource(R.string.storage_title),
                onPrimary = if (hasApk) onOpenApk else onScanRequest,
                onSecondary = onOpenGranary,
                modifier = Modifier.padding(horizontal = NuttyTheme.spacing.l),
            )
        }

        Section(title = stringResource(R.string.nest_entry_title)) {
            val cards = listOf(
                FeatureSpec(
                    "il_func_bigfile",
                    stringResource(R.string.tidy_bigfile_title),
                    "${pluralCount(R.plurals.common_items, state.features.bigFileCount)} · " +
                        formatSize(state.features.bigFileBytes, locale),
                    onOpenBigFiles,
                ),
                FeatureSpec(
                    "il_func_duplicate_v2",
                    stringResource(R.string.tidy_dup_title),
                    duplicateSummary,
                    onOpenDuplicate,
                ),
                FeatureSpec(
                    "il_func_similar",
                    stringResource(R.string.tidy_similar_title),
                    similarSummary,
                    onOpenSimilar,
                ),
                FeatureSpec(
                    "il_func_hibernate",
                    stringResource(R.string.tidy_hibernate_title),
                    hibernateSummary,
                    onOpenHibernate,
                ),
                FeatureSpec(
                    "il_func_apk",
                    stringResource(R.string.tidy_apk_title),
                    "${pluralCount(R.plurals.common_items, state.features.apkCount)} · " +
                        formatSize(state.features.apkBytes, locale),
                    onOpenApk,
                ),
                FeatureSpec(
                    "il_func_download",
                    stringResource(R.string.tidy_download_title),
                    "${pluralCount(R.plurals.common_items, state.features.downloadCount)} · " +
                        formatSize(state.features.downloadBytes, locale),
                    onOpenDownload,
                ),
            )

            // 两列固定 152dp，间距 12dp。不用 LazyVerticalGrid：它在可滚动 Column 里
            // 需要固定高度，卡片数量变化时反而更难维护
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(NuttyTheme.spacing.m),
            ) {
                cards.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = NuttyTheme.spacing.l),
                        horizontalArrangement = Arrangement.spacedBy(
                            NuttyTheme.spacing.m,
                            Alignment.CenterHorizontally,
                        ),
                    ) {
                        pair.forEach { spec ->
                            FeatureCard(
                                illus = spec.illus,
                                title = spec.title,
                                sub = spec.sub,
                                onClick = spec.onClick,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }
        }
    }
}

private data class FeatureSpec(
    val illus: String,
    val title: String,
    val sub: String,
    val onClick: (() -> Unit)?,
)

@Composable
private fun Section(
    title: String,
    more: @Composable (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    Column(Modifier.padding(bottom = NuttyTheme.spacing.xl)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    start = NuttyTheme.spacing.l,
                    end = NuttyTheme.spacing.l,
                    bottom = NuttyTheme.spacing.m,
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = title,
                style = NuttyType.h2,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.weight(1f),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            more?.invoke()
        }
        content()
    }
}

@Composable
private fun MoreLink(text: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier.pressClickable(onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            text = text,
            style = NuttyType.c1,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.primary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        NutIcon("ic_chevron_right", size = 14.dp, tint = MaterialTheme.colorScheme.primary)
    }
}

@Composable
private fun greeting(): String {
    val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
    return stringResource(
        when {
            hour < 11 -> R.string.nest_greeting_morning
            hour < 18 -> R.string.nest_greeting_afternoon
            hour < 23 -> R.string.nest_greeting_evening
            else -> R.string.nest_greeting_night
        },
    )
}
