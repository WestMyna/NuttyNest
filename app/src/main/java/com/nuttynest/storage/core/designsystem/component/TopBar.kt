package com.nuttynest.storage.core.designsystem.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.draw.alpha
import com.nuttynest.storage.R
import com.nuttynest.storage.core.designsystem.theme.NuttyTheme
import com.nuttynest.storage.core.designsystem.theme.NuttyType
import com.nuttynest.storage.core.designsystem.theme.singleLineBox

/**
 * §6.6 顶部栏。高度 56dp，背景透明（跟随页面背景），无阴影。
 * 滚动后的 1dp 分割线由 [AppScaffold] 统一处理，这里不画。
 *
 * 常规模式标题 20sp（H2，折叠后的形态），[large] 为首页与分类页的大标题区。
 */
@Composable
fun TopBar(
    modifier: Modifier = Modifier,
    title: String? = null,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    closeIcon: Boolean = false,
    large: Boolean = false,
    /** 大标题页面滚过 24dp 后显示紧凑标题。 */
    collapsed: Boolean? = null,
    actions: @Composable RowScope.() -> Unit = {},
    below: @Composable ColumnScope.() -> Unit = {},
) {
    val scrollInfo = LocalAppScrollInfo.current
    val resolvedCollapsed = collapsed ?: scrollInfo.collapsed
    Column(modifier) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 56.dp)
                .padding(horizontal = NuttyTheme.spacing.s)
                ,
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(NuttyTheme.spacing.xs),
        ) {
            if (onBack != null) {
                NutButton(
                    onClick = onBack,
                    variant = NutButtonVariant.Icon,
                    icon = if (closeIcon) "ic_close" else "ic_back",
                    contentDescription = stringResource(R.string.a11y_back),
                )
            } else {
                // 无返回键时标题仍与内容左边距 16dp 对齐：8dp 外边距 + 8dp 占位
                Spacer8()
            }

            Column(Modifier.weight(1f)) {
                if (title != null) {
                    val titleStyle = NuttyType.h2
                    Text(
                        text = title,
                        style = titleStyle,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.singleLineBox(titleStyle).alpha(if (large && !resolvedCollapsed) 0f else 1f)
                            .then(if (large && resolvedCollapsed) Modifier.pressClickable(onClick = scrollInfo.scrollToTop) else Modifier),
                    )
                }
                if (subtitle != null) {
                    Text(
                        text = subtitle,
                        style = NuttyType.c1,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Row(
                modifier = Modifier.padding(end = NuttyTheme.spacing.s),
                verticalAlignment = Alignment.CenterVertically,
                content = actions,
            )
        }
        below()
    }
}

/** Web LargeTitle.vue：滚动内容首项，48dp 块，H1 22sp。 */
@Composable
fun LargeTitle(
    title: String,
    modifier: Modifier = Modifier,
    sub: String? = null,
) {
    Column(
        modifier = modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp)
            .padding(start = NuttyTheme.spacing.l, end = NuttyTheme.spacing.l, bottom = NuttyTheme.spacing.s),
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            title,
            style = NuttyType.h1,
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        if (sub != null) Text(
            sub,
            style = NuttyType.t2,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** 多选态顶栏：关闭、已选数量、全选/取消全选。 */
@Composable
fun SelectTopBar(
    count: Int,
    allSelected: Boolean,
    onExit: () -> Unit,
    onSelectAll: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth().defaultMinSize(minHeight = 56.dp)
            .padding(horizontal = NuttyTheme.spacing.s),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(NuttyTheme.spacing.xs),
    ) {
        NutButton(
            onClick = onExit,
            variant = NutButtonVariant.Icon,
            icon = "ic_close",
            contentDescription = stringResource(R.string.common_cancel),
        )
        Text(
            text = androidx.compose.ui.res.pluralStringResource(R.plurals.common_selected_count, count, count),
            style = NuttyType.h2,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = stringResource(if (allSelected) R.string.common_deselect_all else R.string.common_select_all),
            style = NuttyType.c1,
            fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.primary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.pressClickable(onClick = onSelectAll).padding(horizontal = NuttyTheme.spacing.m, vertical = 13.dp),
        )
    }
}

@Composable
private fun Spacer8() {
    Box(Modifier.width(8.dp).height(0.dp))
}
