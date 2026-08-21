package com.nuttynest.storage.core.designsystem.component.biz

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nuttynest.storage.R
import com.nuttynest.storage.core.common.currentLocale
import com.nuttynest.storage.core.common.pluralCount
import com.nuttynest.storage.core.designsystem.component.cardBorder
import com.nuttynest.storage.core.designsystem.component.pressClickable
import com.nuttynest.storage.core.designsystem.placeholder.NutIcon
import com.nuttynest.storage.core.designsystem.theme.NuttyTheme
import com.nuttynest.storage.core.designsystem.theme.NuttyType

/**
 * §6.8 批量操作栏。从底部升起，浮在底部导航之上（导航此时被完全盖住）。
 *
 * ```
 * ┌─────────────────────────────────────────────┐
 * │  已选 24 项 · 2.1 GB          [ 全选 ]      │
 * │  ┌────────┐ ┌────────┐ ┌────────┐ ┌──────┐ │
 * │  │送进树洞│ │  移动  │ │  复制  │ │ 更多 │ │
 * │  └────────┘ └────────┘ └────────┘ └──────┘ │
 * └─────────────────────────────────────────────┘
 * ```
 *
 * 紧凑高度、顶角 radius-xl、surface 底、无投影。
 * 「送进树洞」为主色填充，其余为描边。
 * 未选中任何项时按钮置灰不可点，但栏不消失 —— 消失会让列表高度跳一下。
 *
 * @param compact 只保留删除一个动作的精简形态，P-12 / P-13 用
 */
@Composable
fun BulkActionBar(
    count: Int,
    sizeText: String,
    onSelectAll: () -> Unit,
    modifier: Modifier = Modifier,
    allSelected: Boolean = false,
    compact: Boolean = false,
    deleteText: String? = null,
    deleteIcon: String? = null,
    onDelete: () -> Unit = {},
    onMove: () -> Unit = {},
    onCopy: () -> Unit = {},
    onMore: () -> Unit = {},
) {
    val scheme = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    val enabled = count > 0

    val summary = if (enabled) {
        stringResource(
            R.string.common_selected_summary,
            pluralCount(R.plurals.common_items, count),
            sizeText,
        )
    } else {
        stringResource(R.string.common_nothing_selected)
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .cardBorder(shape)
            .clip(shape)
            .background(scheme.surface)
            .padding(
                start = NuttyTheme.spacing.l,
                end = NuttyTheme.spacing.l,
                top = NuttyTheme.spacing.m,
                bottom = NuttyTheme.spacing.m,
            ),
        verticalArrangement = Arrangement.spacedBy(NuttyTheme.spacing.s),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(NuttyTheme.spacing.s),
        ) {
            Text(
                text = summary,
                style = NuttyType.t2,
                fontWeight = FontWeight.SemiBold,
                color = scheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            SelectAllPill(
                text = stringResource(
                    if (allSelected) R.string.common_deselect_all else R.string.common_select_all,
                ),
                onClick = onSelectAll,
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(NuttyTheme.spacing.s),
        ) {
            if (compact) {
                BulkButton(
                    modifier = Modifier.weight(1f),
                    text = deleteText ?: stringResource(R.string.common_delete),
                    icon = deleteIcon ?: "ic_hollow",
                    main = true,
                    enabled = enabled,
                    onClick = onDelete,
                )
            } else {
                BulkButton(
                    modifier = Modifier.weight(1.3f),
                    text = stringResource(R.string.bulk_delete),
                    icon = "ic_hollow",
                    main = true,
                    enabled = enabled,
                    onClick = onDelete,
                )
                BulkButton(
                    modifier = Modifier.weight(1f),
                    text = stringResource(R.string.common_move),
                    enabled = enabled,
                    onClick = onMove,
                )
                BulkButton(
                    modifier = Modifier.weight(1f),
                    text = stringResource(R.string.common_copy),
                    enabled = enabled,
                    onClick = onCopy,
                )
                BulkButton(
                    modifier = Modifier.width(48.dp),
                    icon = "ic_more_vert",
                    enabled = enabled,
                    onClick = onMore,
                )
            }
        }
    }
}

@Composable
private fun SelectAllPill(text: String, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Box(
        modifier = Modifier
            .heightIn(min = 32.dp)
            .clip(CircleShape)
            .border(1.5.dp, scheme.outline, CircleShape)
            .pressClickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 5.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = NuttyType.c1,
            fontWeight = FontWeight.SemiBold,
            color = scheme.secondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun BulkButton(
    modifier: Modifier = Modifier,
    text: String? = null,
    icon: String? = null,
    main: Boolean = false,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.96f else 1f,
        animationSpec = NuttyTheme.motion.micro(),
        label = "bulk-scale",
    )
    val english = currentLocale().language == "en"

    Row(
        modifier = modifier
            .scale(scale)
            .alpha(if (enabled) 1f else 0.38f)
            .height(44.dp)
            .clip(CircleShape)
            .then(
                if (main) {
                    Modifier.background(scheme.primary)
                } else {
                    Modifier.border(1.5.dp, scheme.outline, CircleShape)
                },
            )
            .clickable(
                interactionSource = interaction,
                indication = null,
                enabled = enabled,
                onClick = onClick,
            )
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
    ) {
        val fg = if (main) scheme.onPrimary else scheme.secondary
        if (icon != null) NutIcon(icon, size = 18.dp, tint = fg)
        if (text != null) {
            Text(
                text = text,
                // 英文四个按钮挤在 328dp 里放不下 13sp，降到 11sp
                fontSize = if (english) 11.sp else 13.sp,
                lineHeight = 16.sp,
                fontWeight = FontWeight.SemiBold,
                color = fg,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
        }
    }
}
