package com.nuttynest.storage.feature.burrow

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nuttynest.storage.R
import com.nuttynest.storage.core.designsystem.component.AppScaffold
import com.nuttynest.storage.core.designsystem.component.LargeTitle
import com.nuttynest.storage.core.designsystem.component.NutCardVariant
import com.nuttynest.storage.core.designsystem.component.NutListHeight
import com.nuttynest.storage.core.designsystem.component.NutListItem
import com.nuttynest.storage.core.designsystem.component.NutSheet
import com.nuttynest.storage.core.designsystem.component.LocalNutSheetDismiss
import com.nuttynest.storage.core.designsystem.component.NuttyCard
import com.nuttynest.storage.core.designsystem.component.TopBar
import com.nuttynest.storage.core.designsystem.placeholder.NutIcon
import com.nuttynest.storage.core.designsystem.theme.NuttyType
import com.nuttynest.storage.data.settings.ThemeMode
import com.nuttynest.storage.data.settings.AppFontScale
import com.nuttynest.storage.domain.model.AppLanguage
import com.nuttynest.storage.core.common.formatSize
import com.nuttynest.storage.core.common.currentLocale
import com.nuttynest.storage.core.common.pluralCount

@Composable
fun BurrowScreen(
    onOpen: (String) -> Unit,
    modifier: Modifier = Modifier,
    bottomNav: @Composable () -> Unit = {},
    viewModel: BurrowViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val configuration = LocalConfiguration.current
    val localeTags = configuration.locales.toLanguageTags()
    val locale = currentLocale()
    LaunchedEffect(localeTags) { viewModel.refreshLanguage() }
    var sheet by remember { mutableStateOf<BurrowSheet?>(null) }
    AppScaffold(
        modifier = modifier,
        overlayTop = true,
        topBar = { TopBar(title = stringResource(R.string.nav_burrow), large = true) },
        bottomNav = bottomNav,
    ) {
        LargeTitle(stringResource(R.string.nav_burrow))
        BurrowSection(stringResource(R.string.burrow_home_sec_keep)) {
            BurrowRow(
                R.string.burrow_hollow_title,
                "ic_hollow",
                stringResource(
                    R.string.burrow_home_hollow_summary,
                    pluralCount(R.plurals.common_items, state.hollowItemCount),
                    formatSize(state.hollowBytes, locale),
                ),
            ) { onOpen("P-16") }
            BurrowRow(R.string.burrow_secret_title, "ic_folder_lock", stringResource(R.string.burrow_home_secret_locked)) { onOpen("P-21") }
            BurrowRow(R.string.burrow_home_trend, "ic_sort") { onOpen("P-18") }
        }
        BurrowSection(stringResource(R.string.burrow_home_sec_settings)) {
            BurrowRow(R.string.burrow_home_font, value = stringResource(fontLabel(state.fontScale))) { sheet = BurrowSheet.Font }
            BurrowRow(R.string.burrow_home_theme, value = stringResource(themeLabel(state.themeMode))) { sheet = BurrowSheet.Theme }
            BurrowRow(R.string.burrow_home_language, value = stringResource(languageLabel(state.language))) { sheet = BurrowSheet.Language }
            NutListItem(
                height = NutListHeight.Single,
                onClick = { viewModel.setReduceMotion(!state.reduceMotion) },
                trailing = { MotionSwitch(state.reduceMotion) },
            ) { Text(stringResource(R.string.burrow_home_reduce_motion), style = NuttyType.t1) }
        }
        BurrowSection(stringResource(R.string.burrow_home_sec_about)) {
            BurrowRow(R.string.burrow_home_permission) { onOpen("P-22") }
            BurrowRow(R.string.burrow_home_about, value = state.versionName) { sheet = BurrowSheet.About }
        }
    }
    sheet?.let { current ->
        NutSheet(title = stringResource(current.title), onClose = { sheet = null }) {
            val dismissSheet = LocalNutSheetDismiss.current
            if (current == BurrowSheet.About) {
                Text(
                    stringResource(R.string.burrow_home_about_desc),
                    style = NuttyType.t2,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                )
                Text(
                    stringResource(R.string.burrow_home_version, state.versionName),
                    style = NuttyType.c1,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                )
                return@NutSheet
            }
            val options = when (current) {
                BurrowSheet.Font -> listOf(R.string.burrow_home_font_small, R.string.burrow_home_font_standard, R.string.burrow_home_font_large)
                BurrowSheet.Theme -> listOf(R.string.burrow_home_theme_system, R.string.burrow_home_theme_light, R.string.burrow_home_theme_dark)
                BurrowSheet.Language -> listOf(R.string.burrow_home_language_system, R.string.burrow_home_language_zh, R.string.burrow_home_language_en)
                BurrowSheet.About -> emptyList()
            }
            options.forEachIndexed { index, label ->
                NutListItem(
                    height = NutListHeight.Single,
                    onClick = {
                        when (current) {
                            BurrowSheet.Font -> viewModel.setFontScale(AppFontScale.entries[index])
                            BurrowSheet.Theme -> viewModel.setThemeMode(ThemeMode.entries[index])
                            BurrowSheet.Language -> viewModel.setLanguage(AppLanguage.entries[index])
                            BurrowSheet.About -> Unit
                        }
                        dismissSheet()
                    },
                    leading = {
                        val selected = when (current) {
                            BurrowSheet.Font -> AppFontScale.entries[index] == state.fontScale
                            BurrowSheet.Theme -> ThemeMode.entries[index] == state.themeMode
                            BurrowSheet.Language -> AppLanguage.entries[index] == state.language
                            BurrowSheet.About -> false
                        }
                        if (selected) NutIcon("ic_check", size = 20.dp)
                    },
                ) {
                    val optionScale = if (current == BurrowSheet.Font) {
                        AppFontScale.entries[index].factor / state.fontScale.factor
                    } else {
                        1f
                    }
                    Text(
                        stringResource(label),
                        style = NuttyType.t1.copy(
                            fontSize = NuttyType.t1.fontSize * optionScale,
                            lineHeight = NuttyType.t1.lineHeight * optionScale,
                        ),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

private enum class BurrowSheet(val title: Int) {
    Font(R.string.burrow_home_font), Theme(R.string.burrow_home_theme), Language(R.string.burrow_home_language),
    About(R.string.burrow_home_about),
}

@Composable
private fun BurrowSection(title: String, content: @Composable () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(bottom = 24.dp)) {
        Text(
            title,
            style = NuttyType.h2,
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 12.dp),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        NuttyCard(Modifier.fillMaxWidth().padding(horizontal = 16.dp), variant = NutCardVariant.Group) { content() }
    }
}

@Composable
private fun BurrowRow(title: Int, icon: String? = null, value: String? = null, chevron: Boolean = true, onClick: () -> Unit) {
    NutListItem(
        height = NutListHeight.Single,
        onClick = onClick,
        showChevron = chevron,
        leading = icon?.let { { NutIcon(it, size = 28.dp) } },
        trailing = value?.let {{
            Text(
                it,
                style = NuttyType.c1,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }},
    ) {
        Text(stringResource(title), style = NuttyType.t1, maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun RowScope.MotionSwitch(on: Boolean) {
    val track by animateColorAsState(
        if (on) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
        com.nuttynest.storage.core.designsystem.theme.NuttyTheme.motion.micro(),
        label = "motion-track",
    )
    val thumbOffset by animateDpAsState(
        if (on) 18.dp else 0.dp,
        com.nuttynest.storage.core.designsystem.theme.NuttyTheme.motion.micro(),
        label = "motion-thumb",
    )
    Box(
        Modifier.size(width = 44.dp, height = 26.dp).clip(CircleShape)
            .background(track),
    ) {
        Box(
            Modifier.padding(3.dp).offset(x = thumbOffset).size(20.dp).align(Alignment.CenterStart)
                .clip(CircleShape).background(MaterialTheme.colorScheme.surface),
        )
    }
}

private fun themeLabel(mode: ThemeMode): Int = when (mode) {
    ThemeMode.SYSTEM -> R.string.burrow_home_theme_system
    ThemeMode.LIGHT -> R.string.burrow_home_theme_light
    ThemeMode.DARK -> R.string.burrow_home_theme_dark
}

private fun fontLabel(scale: AppFontScale): Int = when (scale) {
    AppFontScale.SMALL -> R.string.burrow_home_font_small
    AppFontScale.STANDARD -> R.string.burrow_home_font_standard
    AppFontScale.LARGE -> R.string.burrow_home_font_large
}

private fun languageLabel(language: AppLanguage): Int = when (language) {
    AppLanguage.SYSTEM -> R.string.burrow_home_language_system
    AppLanguage.ZH_CN -> R.string.burrow_home_language_zh
    AppLanguage.EN -> R.string.burrow_home_language_en
}
