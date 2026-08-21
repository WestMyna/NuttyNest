package com.nuttynest.storage.feature.tidy

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.net.toUri
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.LifecycleResumeEffect
import coil3.compose.AsyncImage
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
import com.nuttynest.storage.core.designsystem.component.NuttyCard
import com.nuttynest.storage.core.designsystem.component.NutSnackbar
import com.nuttynest.storage.core.designsystem.component.TopBar
import com.nuttynest.storage.core.designsystem.component.pressClickable
import com.nuttynest.storage.core.designsystem.component.biz.NutThumb
import com.nuttynest.storage.core.designsystem.component.biz.PageIntro
import com.nuttynest.storage.core.designsystem.placeholder.NutIcon
import com.nuttynest.storage.core.designsystem.theme.CategoryKey
import com.nuttynest.storage.core.designsystem.theme.NuttyType
import com.nuttynest.storage.core.common.currentLocale
import com.nuttynest.storage.core.common.Formatters
import com.nuttynest.storage.core.common.formatSize
import com.nuttynest.storage.domain.model.ApkArchive
import com.nuttynest.storage.domain.model.ApkGroup
import com.nuttynest.storage.domain.model.ApkStatus
import com.nuttynest.storage.domain.model.InstalledAppUsage
import com.nuttynest.storage.feature.common.FileActionEffects
import com.nuttynest.storage.feature.common.FileActionsViewModel
import com.nuttynest.storage.feature.common.InstalledAppsUiState
import com.nuttynest.storage.feature.common.InstalledAppsViewModel
import java.io.File

@Composable
fun ApkScreen(
    onBack: () -> Unit,
    variant: String? = null,
    bottomNav: @Composable () -> Unit = {},
    viewModel: ApkViewModel = hiltViewModel(),
    fileActions: FileActionsViewModel = hiltViewModel(),
) {
    val locale = currentLocale()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val catalog = (state as? ApkUiState.Ready)?.catalog
    val items = if (variant == "empty") emptyList() else catalog?.items.orEmpty()
    var selected by remember(variant) { mutableStateOf(emptySet<String>()) }
    var selectionInitialized by remember(variant) { mutableStateOf(false) }
    var confirming by remember(variant) { mutableStateOf(variant == "dialog") }
    var installError by remember { mutableStateOf(false) }
    val selectedBytes = items.filter { it.fileId in selected }.sumOf { it.sizeBytes }

    LaunchedEffect(items.map { it.fileId to it.status }, selectionInitialized) {
        if (!selectionInitialized && items.isNotEmpty()) {
            selected = items.filter { it.group == ApkGroup.SAFE_TO_REMOVE }.mapTo(linkedSetOf()) { it.fileId }
            selectionInitialized = true
        }
    }

    val installer = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        viewModel.refresh()
    }
    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is ApkEvent.LaunchInstaller -> {
                    val intent = Intent(Intent.ACTION_VIEW).apply {
                        setDataAndType(event.contentUri.toUri(), "application/vnd.android.package-archive")
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    if (runCatching { installer.launch(intent) }.isFailure) installError = true
                }
                ApkEvent.InstallUnavailable -> installError = true
            }
        }
    }

    Box(Modifier.fillMaxSize()) {
        val readyWithItems = state is ApkUiState.Ready && items.isNotEmpty()
        AppScaffold(
            topBar = { TopBar(title = stringResource(R.string.tidy_apk_title), onBack = onBack) },
            bottom = if (readyWithItems) {{
                BottomPrimaryAction(
                    onClick = { if (selected.isNotEmpty()) confirming = true },
                    enabled = selected.isNotEmpty(),
                    label = stringResource(R.string.tidy_apk_action, formatSize(selectedBytes, locale)),
                )
            }} else null,
            bottomNav = bottomNav,
        ) {
            when {
                variant == "error" || state is ApkUiState.Error -> NutEmpty(
                    illus = "il_empty_error",
                    title = stringResource(R.string.empty_error_title),
                    desc = stringResource(R.string.empty_error_desc),
                    action = { NutButton(viewModel::refresh, label = stringResource(R.string.common_retry)) },
                )
                state is ApkUiState.Loading -> Box(
                    Modifier.fillMaxWidth().padding(64.dp),
                    contentAlignment = Alignment.Center,
                ) { CircularProgressIndicator() }
                items.isEmpty() -> NutEmpty(
                    illus = "il_empty_box",
                    title = stringResource(R.string.tidy_apk_empty_title),
                    desc = stringResource(R.string.tidy_apk_empty_desc),
                    anim = NutEmptyAnim.Sway,
                )
                else -> {
                    PageIntro(
                        "il_func_apk",
                        stringResource(R.string.tidy_apk_summary, items.size.toString(), formatSize(catalog!!.totalBytes, locale)),
                        sub = if (catalog.canResolveInstalledPackages) {
                            stringResource(R.string.tidy_apk_summary_sub, catalog.safeCount.toString())
                        } else {
                            stringResource(R.string.tidy_apk_status_limited)
                        },
                        size = 56.dp,
                    )
                    ApkGroup(
                        stringResource(R.string.tidy_apk_group_safe),
                        items.filter { it.group == ApkGroup.SAFE_TO_REMOVE },
                        selected,
                        onToggle = { selected = selected.toggle(it) },
                        onInstall = viewModel::install,
                    )
                    ApkGroup(
                        stringResource(R.string.tidy_apk_group_review),
                        items.filter { it.group == ApkGroup.REVIEW },
                        selected,
                        onToggle = { selected = selected.toggle(it) },
                        onInstall = viewModel::install,
                    )
                    ApkGroup(
                        stringResource(R.string.tidy_apk_group_broken),
                        items.filter { it.group == ApkGroup.BROKEN },
                        selected,
                        onToggle = { selected = selected.toggle(it) },
                        onInstall = viewModel::install,
                    )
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
                    fileActions.moveToHollow(selected, sourceFeature = "apk_packages")
                    confirming = false
                },
                onCancel = { confirming = false },
            )
        }
        FileActionEffects(fileActions, bottomOffset = 112.dp) {
            selected = emptySet()
            viewModel.refresh()
        }
        if (installError) {
            NutSnackbar(
                stringResource(R.string.snack_install_unavailable),
                bottomOffset = 112.dp,
                onTimeout = { installError = false },
            )
        }
    }
}

@Composable
private fun ApkGroup(
    title: String,
    items: List<ApkArchive>,
    selected: Set<String>,
    onToggle: (String) -> Unit,
    onInstall: (String) -> Unit,
) {
    if (items.isEmpty()) return
    val largeText = LocalDensity.current.fontScale > 1.15f
    SectionTitle(title, "(${items.size})")
    NuttyCard(Modifier.fillMaxWidth().padding(horizontal = 16.dp), variant = NutCardVariant.Group) {
        items.forEachIndexed { index, item ->
            NutListItem(
                height = NutListHeight.Thumb,
                selectable = true,
                selected = item.fileId in selected,
                onToggle = { onToggle(item.fileId) },
                divider = index != items.lastIndex,
                leading = {
                    Box(
                        Modifier.size(48.dp)
                            .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(12.dp)),
                        contentAlignment = Alignment.Center,
                    ) {
                        NutIcon("ic_cat_app", size = 28.dp)
                        item.iconPath?.let { path ->
                            AsyncImage(
                                model = File(path),
                                contentDescription = item.applicationLabel,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.height(48.dp).fillMaxWidth(),
                            )
                        }
                    }
                },
                trailing = if (item.installable && !largeText) {{
                    SmallPill(stringResource(R.string.common_install)) { onInstall(item.fileId) }
                }} else null,
            ) {
                Text(
                    item.applicationLabel,
                    style = NuttyType.t1,
                    maxLines = if (largeText) 2 else 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    "${item.versionName?.let { "v$it" } ?: "—"} · ${formatSize(item.sizeBytes, currentLocale())}",
                    style = NuttyType.c1,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    StatusBadge(apkStatusLabel(item.status), item.status == ApkStatus.BROKEN)
                    if (largeText && item.installable) {
                        Box(Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) {
                            SmallPill(stringResource(R.string.common_install)) { onInstall(item.fileId) }
                        }
                    }
                }
            }
        }
    }
    Box(Modifier.height(16.dp))
}

@Composable
private fun apkStatusLabel(status: ApkStatus): String = stringResource(
    when (status) {
        ApkStatus.INSTALLED_SAME -> R.string.tidy_apk_tag_same
        ApkStatus.ARCHIVE_NEWER -> R.string.tidy_apk_tag_archive_newer
        ApkStatus.ARCHIVE_OLDER -> R.string.tidy_apk_tag_archive_older
        ApkStatus.NOT_INSTALLED -> R.string.tidy_apk_tag_not_installed
        ApkStatus.BROKEN -> R.string.tidy_apk_tag_broken
        ApkStatus.UNKNOWN -> R.string.tidy_apk_tag_unknown
    },
)

@Composable
fun HibernateScreen(
    onBack: () -> Unit,
    onOpenPermission: () -> Unit,
    variant: String? = null,
    bottomNav: @Composable () -> Unit = {},
    viewModel: InstalledAppsViewModel = hiltViewModel(),
) {
    val locale = currentLocale()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snapshot = (state as? InstalledAppsUiState.Ready)?.snapshot
    val now = System.currentTimeMillis()
    val items = snapshot?.apps.orEmpty().map { app ->
        val reference = app.lastUsedMillis.takeIf { it > 0L } ?: app.firstInstalledMillis
        HibernateEntry(app, ((now - reference).coerceAtLeast(0L) / DAY_MILLIS).toInt())
    }.filter { entry ->
        entry.unusedDays >= 7 && now - entry.app.firstInstalledMillis >= 7 * DAY_MILLIS
    }
    var actionError by remember { mutableStateOf(false) }

    val uninstaller = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        viewModel.refresh()
    }
    fun uninstall(packageName: String) {
        val intent = Intent(Intent.ACTION_DELETE, "package:$packageName".toUri())
        if (runCatching { uninstaller.launch(intent) }.isFailure) actionError = true
    }
    LifecycleResumeEffect(viewModel) {
        viewModel.refresh()
        onPauseOrDispose { }
    }

    Box(Modifier.fillMaxSize()) {
        AppScaffold(
            topBar = { TopBar(title = stringResource(R.string.tidy_hibernate_title), onBack = onBack) },
            bottomNav = bottomNav,
        ) {
            when {
                variant == "denied" || state is InstalledAppsUiState.PermissionRequired -> NutEmpty(
                    illus = "il_scene_permission",
                    title = stringResource(R.string.tidy_hibernate_perm_title),
                    desc = stringResource(R.string.tidy_hibernate_perm_desc),
                    anim = NutEmptyAnim.Breathe,
                    action = {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            NutButton(onOpenPermission, label = stringResource(R.string.common_go_enable))
                            NutButton(onBack, variant = NutButtonVariant.Text, label = stringResource(R.string.common_not_now))
                        }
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
                variant == "empty" || items.isEmpty() -> NutEmpty(
                    illus = "il_empty_all_clean",
                    title = stringResource(R.string.tidy_hibernate_empty_title),
                    desc = stringResource(R.string.tidy_hibernate_empty_desc),
                )
                else -> {
                    PageIntro(
                        "il_func_hibernate",
                        stringResource(R.string.tidy_hibernate_summary, Formatters.number(items.size.toLong(), locale)),
                        sub = stringResource(
                            R.string.tidy_hibernate_summary_sub,
                            formatSize(items.sumOf { it.app.totalBytes }, locale),
                        ),
                        size = 56.dp,
                    )
                    HibernateGroup(
                        stringResource(R.string.tidy_hibernate_group_deep),
                        items.filter { it.unusedDays >= 90 },
                        onUninstall = ::uninstall,
                    )
                    HibernateGroup(
                        stringResource(R.string.tidy_hibernate_group_light),
                        items.filter { it.unusedDays in 30..89 },
                        onUninstall = ::uninstall,
                    )
                    HibernateGroup(
                        stringResource(R.string.tidy_hibernate_group_occasional),
                        items.filter { it.unusedDays in 7..29 },
                        onUninstall = ::uninstall,
                    )
                }
            }
        }
        if (actionError) {
            NutSnackbar(
                stringResource(R.string.snack_uninstall_unavailable),
                onTimeout = { actionError = false },
            )
        }
    }
}

private data class HibernateEntry(val app: InstalledAppUsage, val unusedDays: Int)

@Composable
private fun HibernateGroup(
    title: String,
    items: List<HibernateEntry>,
    onUninstall: (String) -> Unit,
) {
    if (items.isEmpty()) return
    SectionTitle(title, items.size.toString())
    NuttyCard(Modifier.fillMaxWidth().padding(horizontal = 16.dp), variant = NutCardVariant.Group) {
        items.forEachIndexed { index, item ->
            NutListItem(
                height = NutListHeight.Thumb,
                divider = index != items.lastIndex,
                leading = {
                    Box {
                        NutThumb(
                            size = 44.dp,
                            model = item.app.iconPath?.let(::File),
                            category = CategoryKey.APP,
                        )
                        NutIcon("ic_badge_sleep", Modifier.align(Alignment.TopEnd), 16.dp)
                    }
                },
                trailing = {
                    CompactListAction(stringResource(R.string.common_uninstall)) {
                        onUninstall(item.app.packageName)
                    }
                },
            ) {
                Text(item.app.label, style = NuttyType.t1, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    "${formatSize(item.app.totalBytes, currentLocale())} · ${stringResource(R.string.tidy_hibernate_slept, Formatters.number(item.unusedDays.toLong(), currentLocale()))}",
                    style = NuttyType.c1,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
    Box(Modifier.height(16.dp))
}

/**
 * 列表尾部的轻量动作：可见胶囊只有 28dp 高、8dp 横向内边距，
 * 但外层仍保留至少 44dp 触控区，避免为了“看起来小”牺牲可点性。
 */
@Composable
private fun CompactListAction(text: String, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Box(
        modifier = Modifier
            .defaultMinSize(minWidth = 44.dp, minHeight = 44.dp)
            .pressClickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .clip(CircleShape)
                .background(scheme.surfaceVariant)
                .heightIn(min = 28.dp)
                .padding(horizontal = 8.dp, vertical = 4.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = text,
                style = NuttyType.c1,
                color = scheme.secondary,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

private const val DAY_MILLIS = 24L * 60L * 60L * 1_000L

@Composable internal fun SectionTitle(title: String, count: String) = Row(
    Modifier.fillMaxWidth().heightIn(min = 40.dp).padding(horizontal = 16.dp, vertical = 8.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(6.dp),
) {
    Text(
        title,
        style = NuttyType.t2,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.weight(1f),
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
    )
    Text(count, style = NuttyType.c1, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
}

@Composable private fun StatusBadge(text: String, danger: Boolean) = Box(
    Modifier.background(if (danger) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.secondaryContainer, CircleShape).padding(horizontal = 8.dp, vertical = 2.dp),
) {
    Text(
        text,
        style = NuttyType.c2,
        color = if (danger) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onSecondaryContainer,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}

@Composable private fun SmallPill(text: String, onClick: (() -> Unit)? = null) = Box(
    Modifier.border(1.5.dp, MaterialTheme.colorScheme.outline, CircleShape)
        .then(if (onClick != null) Modifier.pressClickable(onClick = onClick) else Modifier)
        .padding(horizontal = 12.dp, vertical = 7.dp),
) {
    Text(
        text,
        style = NuttyType.c1,
        color = MaterialTheme.colorScheme.secondary,
        fontWeight = FontWeight.SemiBold,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
    )
}

private fun Set<String>.toggle(id: String) = if (id in this) this - id else this + id
