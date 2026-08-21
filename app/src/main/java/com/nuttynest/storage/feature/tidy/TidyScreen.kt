package com.nuttynest.storage.feature.tidy

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.nuttynest.storage.R
import com.nuttynest.storage.core.designsystem.component.AppScaffold
import com.nuttynest.storage.core.designsystem.component.TopBar
import com.nuttynest.storage.core.designsystem.component.LargeTitle
import com.nuttynest.storage.core.designsystem.component.biz.FeatureCard
import com.nuttynest.storage.core.designsystem.component.biz.PageIntro
import com.nuttynest.storage.core.designsystem.component.biz.SuggestCard
import com.nuttynest.storage.core.designsystem.theme.NuttyTheme
import com.nuttynest.storage.core.designsystem.theme.NuttyType
import com.nuttynest.storage.core.common.currentLocale
import com.nuttynest.storage.core.common.formatSize
import com.nuttynest.storage.core.common.pluralCount
import com.nuttynest.storage.feature.common.InstalledAppsUiState
import com.nuttynest.storage.feature.common.InstalledAppsViewModel

/** P-24 整理首页，结构与 Web P24Tidy.vue 一一对应。 */
@Composable
fun TidyScreen(
    onOpenBigFiles: () -> Unit,
    onOpenDuplicate: () -> Unit,
    onOpen: (String) -> Unit,
    modifier: Modifier = Modifier,
    bottomNav: @Composable () -> Unit = {},
    viewModel: TidyViewModel = hiltViewModel(),
    installedAppsViewModel: InstalledAppsViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val installedAppsState by installedAppsViewModel.state.collectAsStateWithLifecycle()
    val locale = currentLocale()
    val indexedCount = state.storage.categories.sumOf { it.itemCount }
    LifecycleResumeEffect(installedAppsViewModel) {
        installedAppsViewModel.refresh()
        onPauseOrDispose { }
    }
    val appUsageSummary = when (val usage = installedAppsState) {
        is InstalledAppsUiState.Ready -> "${pluralCount(R.plurals.common_items, usage.snapshot.apps.size)} · ${formatSize(usage.snapshot.totalBytes, locale)}"
        InstalledAppsUiState.PermissionRequired -> stringResource(R.string.common_permission_needed)
        InstalledAppsUiState.Loading -> stringResource(R.string.common_loading)
        InstalledAppsUiState.Error -> stringResource(R.string.common_not_analyzed)
    }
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
    AppScaffold(modifier = modifier, overlayTop = true, topBar = { TopBar(title = stringResource(R.string.nav_tidy), large = true) }, bottomNav = bottomNav) {
        LargeTitle(stringResource(R.string.nav_tidy))
        PageIntro(
            "il_func_delete_v2",
            stringResource(
                R.string.tidy_home_index_summary,
                pluralCount(R.plurals.common_items, indexedCount),
            ),
            sub = stringResource(
                R.string.tidy_home_index_sub,
                formatSize(state.storage.indexedBytes, locale),
            ),
            size = 56.dp,
            topPadding = 0.dp,
        )
        SuggestCard(
            illus = "il_func_apk_opened_v3",
            title = stringResource(R.string.nest_suggest_apk_title, state.features.apkCount),
            desc = stringResource(
                R.string.nest_suggest_apk_desc,
                formatSize(state.features.apkBytes, locale),
            ),
            primaryText = stringResource(R.string.nest_suggest_review),
            secondaryText = stringResource(R.string.nest_suggest_more),
            onPrimary = { onOpen("P-10") }, onSecondary = { onOpen("P-10") },
            modifier = Modifier.padding(horizontal = NuttyTheme.spacing.l),
        )
        FeatureSection(stringResource(R.string.tidy_home_sec_main), listOf(
            Feature("P-05", "il_func_bigfile", R.string.tidy_bigfile_title, "${pluralCount(R.plurals.common_items, state.features.bigFileCount)} · ${formatSize(state.features.bigFileBytes, locale)}", onOpenBigFiles),
            Feature("P-12", "il_func_duplicate_v2", R.string.tidy_dup_title, duplicateSummary, onOpenDuplicate),
            Feature("P-13", "il_func_similar", R.string.tidy_similar_title, similarSummary, null),
            Feature("P-15", "il_func_download", R.string.tidy_download_title, "${pluralCount(R.plurals.common_items, state.features.downloadCount)} · ${formatSize(state.features.downloadBytes, locale)}", null),
        ), onOpen)
        FeatureSection(stringResource(R.string.tidy_home_sec_more), listOf(
            Feature("P-10", "il_func_apk", R.string.tidy_apk_title, "${pluralCount(R.plurals.common_items, state.features.apkCount)} · ${formatSize(state.features.apkBytes, locale)}", null),
            Feature("P-11", "il_func_hibernate", R.string.tidy_hibernate_title, appUsageSummary, null),
            Feature("P-14", "il_func_empty", R.string.tidy_empty_title, stringResource(R.string.common_not_analyzed), null),
            Feature("P-19", "il_func_appusage", R.string.tidy_appusage_title, appUsageSummary, null),
        ), onOpen)
    }
}

private data class Feature(val id: String, val illus: String, val title: Int, val sub: String, val direct: (() -> Unit)?)

@Composable
private fun FeatureSection(title: String, features: List<Feature>, onOpen: (String) -> Unit) {
    Column(Modifier.fillMaxWidth().padding(top = NuttyTheme.spacing.m, bottom = NuttyTheme.spacing.xl)) {
        Text(
            title,
            style = NuttyType.h2,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.padding(horizontal = NuttyTheme.spacing.l, vertical = NuttyTheme.spacing.m),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Column(verticalArrangement = Arrangement.spacedBy(NuttyTheme.spacing.m)) {
            features.chunked(2).forEach { pair ->
                Row(Modifier.fillMaxWidth().padding(horizontal = NuttyTheme.spacing.l), horizontalArrangement = Arrangement.spacedBy(NuttyTheme.spacing.m, Alignment.CenterHorizontally)) {
                    pair.forEach { f -> FeatureCard(f.illus, stringResource(f.title), modifier = Modifier.weight(1f), sub = f.sub, onClick = f.direct ?: { onOpen(f.id) }) }
                }
            }
        }
    }
}
