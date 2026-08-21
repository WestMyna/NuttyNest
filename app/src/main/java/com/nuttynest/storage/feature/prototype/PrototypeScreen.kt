package com.nuttynest.storage.feature.prototype

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.nuttynest.storage.R
import com.nuttynest.storage.core.designsystem.component.AppScaffold
import com.nuttynest.storage.core.designsystem.component.NutButton
import com.nuttynest.storage.core.designsystem.component.NutButtonVariant
import com.nuttynest.storage.core.designsystem.component.NutCardVariant
import com.nuttynest.storage.core.designsystem.component.NutDialog
import com.nuttynest.storage.core.designsystem.component.NutListHeight
import com.nuttynest.storage.core.designsystem.component.NutListItem
import com.nuttynest.storage.core.designsystem.component.NutSheet
import com.nuttynest.storage.core.designsystem.component.NuttyCard
import com.nuttynest.storage.core.designsystem.component.TopBar
import com.nuttynest.storage.core.designsystem.component.biz.PageIntro
import com.nuttynest.storage.core.designsystem.component.biz.BulkActionBar
import com.nuttynest.storage.core.designsystem.placeholder.NutIcon
import com.nuttynest.storage.core.designsystem.theme.NuttyTheme
import com.nuttynest.storage.core.designsystem.theme.NuttyType

/**
 * Web P-02…P-23 的 Compose 共用外壳。每个页面仍有独立规格与状态，集中在这里是为了
 * 在 UI 迁移阶段保证 26 个入口始终可编译、可截图；真实数据接入时再按 feature 拆文件。
 */
@Composable
fun PrototypeScreen(
    id: String,
    onBack: () -> Unit,
    onOpen: (String) -> Unit,
    variant: String? = null,
    modifier: Modifier = Modifier,
    bottomNav: @Composable () -> Unit = {},
) {
    val spec = specs.getValue(id)
    var dialog by remember(variant) { mutableStateOf(variant == "dialog") }
    var sheet by remember(variant) { mutableStateOf(variant == "sheet") }
    var selected by remember(variant) {
        mutableStateOf(if (variant == "selected") setOf(0, 1) else emptySet())
    }

    Box(modifier.fillMaxSize()) {
        AppScaffold(
            topBar = {
                TopBar(
                    title = stringResource(spec.title),
                    onBack = onBack,
                    closeIcon = id in setOf("P-09", "P-22"),
                    actions = {
                        if (spec.action != null) {
                            NutButton(
                                label = stringResource(spec.action),
                                variant = NutButtonVariant.Secondary,
                                onClick = { if (spec.overlay == Overlay.Sheet) sheet = true else dialog = true },
                            )
                        }
                    },
                )
            },
            bottom = if (spec.selectable && variant == "selected") {
                {
                    BulkActionBar(
                        count = selected.size,
                        sizeText = "1.2 GB",
                        allSelected = selected.size == spec.rows.size,
                        onSelectAll = {
                            selected = if (selected.size == spec.rows.size) emptySet() else spec.rows.indices.toSet()
                        },
                    )
                }
            } else {
                null
            },
            bottomNav = bottomNav,
        ) {
            PageIntro(
                illus = spec.illus,
                title = stringResource(spec.intro),
                sub = stringResource(spec.sub),
                size = if (id in setOf("P-02", "P-21", "P-22", "P-23")) 96.dp else 56.dp,
            )

            if (variant == "empty") {
                EmptyBody(spec)
            } else if (variant == "error") {
                ErrorBody()
            } else if (id == "P-02") {
                ScanningBody(onDone = { onOpen("P-03") }, onStop = { dialog = true })
            } else if (id == "P-21") {
                SecretBody()
            } else {
                NuttyCard(
                    modifier = Modifier.padding(horizontal = 16.dp).fillMaxWidth(),
                    variant = NutCardVariant.Group,
                ) {
                    spec.rows.forEachIndexed { index, row ->
                        NutListItem(
                            height = if (spec.thumbnails) NutListHeight.Thumb else NutListHeight.Double,
                            selectable = spec.selectable,
                            selected = index in selected,
                            onToggle = { selected = selected.toggle(index) },
                            onClick = { selected = selected.toggle(index) },
                            onMore = if (spec.moreSheet) ({ sheet = true }) else null,
                            leading = {
                                NutIcon(
                                    if (spec.thumbnails) "ic_cat_image" else row.icon,
                                    size = if (spec.thumbnails) 44.dp else 28.dp,
                                )
                            },
                            showChevron = row.target != null,
                        ) {
                            Text(stringResource(row.title), style = NuttyType.t1)
                            Text(
                                stringResource(row.subtitle),
                                style = NuttyType.c1,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }

        if (dialog) {
            NutDialog(
                title = stringResource(if (id == "P-02") R.string.scan_stop_confirm_title else R.string.dialog_delete_title),
                desc = stringResource(if (id == "P-02") R.string.scan_stop_confirm_desc else R.string.dialog_delete_desc),
                confirmText = stringResource(if (id == "P-02") R.string.scan_stop_confirm_ok else R.string.common_delete),
                cancelText = stringResource(R.string.common_cancel),
                destructive = id != "P-02",
                illus = spec.illus,
                onConfirm = { dialog = false },
                onCancel = { dialog = false },
            )
        }
        if (sheet) {
            NutSheet(title = stringResource(spec.title), onClose = { sheet = false }) {
                SheetOptions(onClose = { sheet = false })
            }
        }
    }
}

@Composable
private fun EmptyBody(spec: ScreenSpec) {
    Column(
        Modifier.fillMaxWidth().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        com.nuttynest.storage.core.designsystem.placeholder.NutIllus(spec.illus, size = 200.dp, breathe = true)
        Text(stringResource(R.string.pantry_empty_title), style = NuttyType.h2)
        Text(stringResource(R.string.tidy_bigfile_empty_desc), style = NuttyType.t2, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun ErrorBody() {
    Column(
        Modifier.fillMaxWidth().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        com.nuttynest.storage.core.designsystem.placeholder.NutIllus("il_empty_error", size = 200.dp)
        Text(stringResource(R.string.empty_error_title), style = NuttyType.h2)
        Text(stringResource(R.string.empty_error_desc), style = NuttyType.t2, color = MaterialTheme.colorScheme.onSurfaceVariant)
        NutButton(label = stringResource(R.string.empty_error_action), variant = NutButtonVariant.Secondary, onClick = {})
    }
}

@Composable
private fun ScanningBody(onDone: () -> Unit, onStop: () -> Unit) {
    Column(
        Modifier.fillMaxWidth().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text("68%", style = NuttyType.d1, color = MaterialTheme.colorScheme.primary)
        Text(stringResource(R.string.scan_path, "/DCIM/Camera"), style = NuttyType.t2)
        NutButton(label = stringResource(R.string.scan_stop), variant = NutButtonVariant.Text, onClick = onStop)
        NutButton(label = stringResource(R.string.common_done), onClick = onDone)
    }
}

@Composable
private fun SecretBody() {
    Column(
        Modifier.fillMaxWidth().padding(horizontal = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text("••••••", style = NuttyType.d1, color = MaterialTheme.colorScheme.primary)
        Text(stringResource(R.string.burrow_secret_hint), style = NuttyType.t2)
        NutButton(label = stringResource(R.string.burrow_secret_fingerprint), variant = NutButtonVariant.Secondary, onClick = {})
    }
}

@Composable
private fun SheetOptions(onClose: () -> Unit) {
    Column {
        listOf(R.string.common_move, R.string.common_copy, R.string.common_rename, R.string.common_delete).forEachIndexed { i, label ->
            NutListItem(height = NutListHeight.Single, divider = i != 3, onClick = onClose) {
                Text(stringResource(label), style = NuttyType.t1)
            }
        }
    }
}

private fun Set<Int>.toggle(value: Int) = if (value in this) this - value else this + value

private enum class Overlay { Dialog, Sheet }
private data class RowSpec(@StringRes val title: Int, @StringRes val subtitle: Int, val icon: String, val target: String? = null)
private data class ScreenSpec(
    @StringRes val title: Int,
    @StringRes val intro: Int,
    @StringRes val sub: Int,
    val illus: String,
    val rows: List<RowSpec>,
    val selectable: Boolean = true,
    val thumbnails: Boolean = true,
    val moreSheet: Boolean = true,
    @StringRes val action: Int? = R.string.common_more,
    val overlay: Overlay = Overlay.Sheet,
)

private val fileRows = listOf(
    RowSpec(R.string.pantry_sub_camera, R.string.pantry_group_today, "ic_cat_image"),
    RowSpec(R.string.pantry_sub_download, R.string.pantry_group_week, "ic_cat_archive"),
    RowSpec(R.string.pantry_sub_wechat, R.string.pantry_group_month, "ic_cat_doc"),
)

private val specs = mapOf(
    "P-02" to ScreenSpec(R.string.scan_title, R.string.scan_title, R.string.scan_path, "il_scan_running", emptyList(), action = null, overlay = Overlay.Dialog),
    "P-03" to ScreenSpec(R.string.result_can_tidy, R.string.result_encourage, R.string.result_action, "il_scan_done", fileRows, overlay = Overlay.Dialog),
    "P-06" to ScreenSpec(R.string.cat_image, R.string.cat_image, R.string.pantry_group_today, "il_func_image", fileRows),
    "P-07" to ScreenSpec(R.string.pantry_browse_title, R.string.common_internal_storage, R.string.pantry_shortcut_download, "il_func_pantry", fileRows.map { it.copy(target = "P-07") }, thumbnails = false),
    "P-08" to ScreenSpec(R.string.common_search, R.string.pantry_search_hint, R.string.pantry_search_recent, "il_empty_search", fileRows),
    "P-09" to ScreenSpec(R.string.common_move, R.string.pantry_move_confirm, R.string.pantry_move_space, "il_func_move", fileRows.map { it.copy(target = "P-09") }, thumbnails = false, action = R.string.pantry_new_folder, overlay = Overlay.Sheet),
    "P-10" to ScreenSpec(R.string.tidy_apk_title, R.string.tidy_apk_summary, R.string.tidy_apk_summary_sub, "il_func_apk", fileRows, thumbnails = false, moreSheet = false),
    "P-11" to ScreenSpec(R.string.tidy_hibernate_title, R.string.tidy_hibernate_summary, R.string.tidy_hibernate_summary_sub, "il_func_hibernate", fileRows, thumbnails = false),
    "P-13" to ScreenSpec(R.string.tidy_similar_title, R.string.tidy_similar_title, R.string.tidy_similar_level, "il_func_similar", fileRows),
    "P-14" to ScreenSpec(R.string.tidy_empty_title, R.string.tidy_empty_summary, R.string.tidy_empty_zero_byte, "il_func_empty", fileRows, thumbnails = false),
    "P-15" to ScreenSpec(R.string.tidy_download_title, R.string.tidy_download_summary, R.string.tidy_download_group_old, "il_func_download", fileRows),
    "P-16" to ScreenSpec(R.string.burrow_hollow_title, R.string.burrow_hollow_summary, R.string.burrow_hollow_auto_clear, "il_func_hollow", fileRows, action = R.string.burrow_hollow_empty_all, overlay = Overlay.Dialog),
    "P-17" to ScreenSpec(R.string.nest_picks_title, R.string.nest_picks_summary, R.string.nest_picks_safe, "il_func_suggest", fileRows, thumbnails = false),
    "P-18" to ScreenSpec(R.string.burrow_trend_title, R.string.burrow_trend_delta_up, R.string.burrow_trend_forecast, "il_func_trend", fileRows, thumbnails = false, moreSheet = false, action = null),
    "P-19" to ScreenSpec(R.string.tidy_appusage_title, R.string.tidy_appusage_summary, R.string.tidy_appusage_data, "il_func_appusage", fileRows, thumbnails = false, moreSheet = false, action = null),
    "P-20" to ScreenSpec(R.string.pantry_archive_title, R.string.pantry_archive_summary, R.string.pantry_archive_extract, "il_func_archive", fileRows),
    "P-21" to ScreenSpec(R.string.burrow_secret_title, R.string.burrow_secret_hint, R.string.burrow_secret_fingerprint, "il_secret_locked", emptyList(), action = null),
    "P-22" to ScreenSpec(R.string.perm_title, R.string.perm_title, R.string.perm_desc, "il_permission", fileRows.take(1), selectable = false, thumbnails = false, moreSheet = false, action = null),
    "P-23" to ScreenSpec(R.string.onboard_1_title, R.string.onboard_1_title, R.string.onboard_1_desc, "il_onboard_1", fileRows.take(1), selectable = false, thumbnails = false, moreSheet = false, action = null),
)
