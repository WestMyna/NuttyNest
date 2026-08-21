package com.nuttynest.storage.feature.nest

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nuttynest.storage.R
import com.nuttynest.storage.core.common.currentLocale
import com.nuttynest.storage.core.common.pluralCount
import com.nuttynest.storage.core.common.formatSize
import com.nuttynest.storage.core.designsystem.component.AppScaffold
import com.nuttynest.storage.core.designsystem.component.NutCardVariant
import com.nuttynest.storage.core.designsystem.component.NutListItem
import com.nuttynest.storage.core.designsystem.component.NutSheet
import com.nuttynest.storage.core.designsystem.component.NuttyCard
import com.nuttynest.storage.core.designsystem.component.TopBar
import com.nuttynest.storage.core.designsystem.component.pressClickable
import com.nuttynest.storage.core.designsystem.component.LargeTitle
import com.nuttynest.storage.core.designsystem.component.chart.StackedBar
import com.nuttynest.storage.core.designsystem.placeholder.NutIcon
import com.nuttynest.storage.core.designsystem.placeholder.NutIllus
import com.nuttynest.storage.core.designsystem.theme.CategoryKey
import com.nuttynest.storage.core.designsystem.theme.iconName
import com.nuttynest.storage.core.designsystem.theme.NuttyTheme
import com.nuttynest.storage.core.designsystem.theme.NuttyType

/**
 * P-04 存储空间分析详情。线框见 docs/UI_DESIGN.md §7 P-04。
 *
 * - 堆叠横条 20dp + 已存 / 共计文案
 * - 图例 2 列，颜色统一走 §3.3 分类色
 * - 分类列表 72dp，可下钻的带右箭头
 * - 「够不着的部分」点 ⓘ 弹底部弹层，解释系统与应用内部占用
 */
@Composable
fun GranaryScreen(
    onBack: () -> Unit,
    onScan: () -> Unit,
    onOpenCategory: (CategoryKey) -> Unit,
    modifier: Modifier = Modifier,
    bottomNav: @Composable () -> Unit = {},
    viewModel: NestViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val scheme = MaterialTheme.colorScheme
    val locale = currentLocale()
    var showUnreachable by remember { mutableStateOf(false) }

    Box(modifier) {
        AppScaffold(
            bottomNav = bottomNav,
            topBar = {
                TopBar(
                    title = stringResource(R.string.storage_title),
                    onBack = onBack,
                    large = true,
                    actions = { VolumePill() },
                )
            },
        ) {
            LargeTitle(stringResource(R.string.storage_title))
            Column(
                Modifier.padding(
                    start = NuttyTheme.spacing.l,
                    end = NuttyTheme.spacing.l,
                    top = NuttyTheme.spacing.s,
                ),
            ) {
                StackedBar(
                    segments = state.segments,
                    totalBytes = state.storage.totalBytes.coerceAtLeast(1L),
                )
                Text(
                    text = stringResource(
                        R.string.storage_stored_of,
                        formatSize(state.storage.usedBytes, locale),
                        formatSize(state.storage.totalBytes, locale),
                    ),
                    style = NuttyType.t2,
                    fontWeight = FontWeight.SemiBold,
                    color = scheme.onSurface,
                    modifier = Modifier.padding(top = NuttyTheme.spacing.s),
                )

                Legend(
                    categories = state.categories,
                    modifier = Modifier.padding(top = NuttyTheme.spacing.l),
                )

                NuttyCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = NuttyTheme.spacing.xl),
                    variant = NutCardVariant.Group,
                ) {
                    state.categories.forEachIndexed { index, stat ->
                        CategoryRow(
                            stat = stat,
                            divider = index != state.categories.lastIndex,
                            onInfo = { showUnreachable = true },
                            onOpen = { onOpenCategory(stat.category) },
                        )
                    }
                }

                IndexHint(indexedBytes = state.storage.indexedBytes, onScan = onScan)
            }
        }

        if (showUnreachable) {
            NutSheet(
                onClose = { showUnreachable = false },
                title = stringResource(R.string.storage_unreachable),
            ) {
                Text(
                    text = stringResource(R.string.storage_unreachable_desc),
                    style = NuttyType.t2,
                    color = scheme.onSurfaceVariant,
                    modifier = Modifier.padding(
                        start = NuttyTheme.spacing.l,
                        end = NuttyTheme.spacing.l,
                        bottom = NuttyTheme.spacing.l,
                    ),
                )
            }
        }
    }
}

/** 当前真实扫描范围只有内部存储，因此保持为静态标签，不展示不可点击的展开箭头。 */
@Composable
private fun VolumePill() {
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .height(32.dp)
            .clip(CircleShape)
            .background(scheme.surfaceVariant)
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            text = stringResource(R.string.common_internal_storage),
            style = NuttyType.c1,
            fontWeight = FontWeight.SemiBold,
            color = scheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun Legend(categories: List<CategoryStat>, modifier: Modifier = Modifier) {
    val category = NuttyTheme.category
    val locale = currentLocale()
    val scheme = MaterialTheme.colorScheme

    Column(modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        categories.chunked(2).forEach { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(NuttyTheme.spacing.m),
            ) {
                pair.forEach { stat ->
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Box(
                            Modifier
                                .size(8.dp)
                                .background(category.of(stat.category), CircleShape),
                        )
                        Text(
                            text = categoryLabel(stat),
                            style = NuttyType.c1,
                            color = scheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = formatSize(stat.bytes, locale),
                            style = NuttyType.c1,
                            fontWeight = FontWeight.SemiBold,
                            color = scheme.onSurface,
                        )
                    }
                }
                // 奇数行右侧留空，两列宽度才不会跳
                if (pair.size == 1) Box(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun CategoryRow(
    stat: CategoryStat,
    divider: Boolean,
    onInfo: () -> Unit,
    onOpen: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val locale = currentLocale()

    NutListItem(
        divider = divider,
        showChevron = stat.drillable,
        onClick = if (stat.drillable) onOpen else null,
        leading = { NutIcon(stat.category.iconName, size = 28.dp) },
        trailing = {
            Text(
                text = formatSize(stat.bytes, locale),
                style = NuttyType.t2,
                fontWeight = FontWeight.SemiBold,
                color = scheme.onSurface,
            )
            if (!stat.drillable) {
                val label = stringResource(R.string.storage_unreachable)
                Box(
                    modifier = Modifier
                        .width(32.dp)
                        .height(44.dp)
                        .pressClickable(onClick = onInfo),
                    contentAlignment = Alignment.Center,
                ) {
                    NutIcon("ic_info", size = 20.dp, tint = scheme.onSurfaceVariant)
                }
            }
        },
    ) {
        Text(
            text = categoryLabel(stat),
            style = NuttyType.t1,
            color = scheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (stat.drillable) {
            Text(
                text = pluralCount(R.plurals.common_items, stat.count),
                style = NuttyType.c1,
                color = scheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun IndexHint(indexedBytes: Long, onScan: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val locale = currentLocale()

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = NuttyTheme.spacing.l)
            .clip(RoundedCornerShape(16.dp))
            .background(scheme.surfaceVariant)
            .padding(NuttyTheme.spacing.m),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(NuttyTheme.spacing.s),
    ) {
        NutIllus("il_scene_granary", size = 40.dp)
        Text(
            text = stringResource(
                R.string.storage_indexed,
                formatSize(indexedBytes, locale),
            ),
            style = NuttyType.t2,
            color = scheme.onSurface,
            modifier = Modifier.weight(1f),
        )
        Box(
            modifier = Modifier
                .heightIn(min = 30.dp)
                .clip(CircleShape)
                .background(scheme.primary)
                .pressClickable(onClick = onScan)
                .padding(horizontal = 12.dp, vertical = 4.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = stringResource(R.string.storage_rescan_action),
                style = NuttyType.c1,
                fontWeight = FontWeight.SemiBold,
                color = scheme.onPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** 「够不着的部分」在文案上不叫 other，单独取串 */
@Composable
private fun categoryLabel(stat: CategoryStat): String = stringResource(
    if (stat.unreachable) {
        R.string.storage_unreachable
    } else when (stat.category) {
        CategoryKey.IMAGE -> R.string.cat_image
        CategoryKey.VIDEO -> R.string.cat_video
        CategoryKey.AUDIO -> R.string.cat_audio
        CategoryKey.DOC -> R.string.cat_doc
        CategoryKey.APK -> R.string.cat_apk
        CategoryKey.ARCHIVE -> R.string.cat_archive
        CategoryKey.APP -> R.string.cat_app
        CategoryKey.OTHER -> R.string.cat_other
    },
)
