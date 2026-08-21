package com.nuttynest.storage.core.designsystem.component

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import com.nuttynest.storage.R
import com.nuttynest.storage.core.designsystem.placeholder.NutIcon
import com.nuttynest.storage.core.designsystem.theme.NuttyDimens
import com.nuttynest.storage.core.designsystem.theme.NuttyTheme

/**
 * §6.4 列表项。
 *
 * ```
 * ┌─────────────────────────────────────────────┐
 * │ ▢  ┌────┐  文件名.jpg              ●●●     │  80dp
 * │    │缩略│  12.4 MB · 3天前                 │
 * │    └────┘  /DCIM/Camera                    │
 * └─────────────────────────────────────────────┘
 * ```
 *
 * 高度：[NutListHeight.Single] 56dp / [NutListHeight.Double] 72dp / [NutListHeight.Thumb] 80dp。
 * 用 minHeight 而不是固定高度，§10.2 要求大字体下能撑开。
 * 选中时整行使用 Web color-mix 后的浅色值；深色使用 primaryContainer @ 40%。
 */
enum class NutListHeight(val min: Dp) {
    Single(NuttyDimens.listItemSingle),
    Double(NuttyDimens.listItemDouble),
    Thumb(NuttyDimens.listItemThumb),
}

@Composable
fun NutListItem(
    modifier: Modifier = Modifier,
    height: NutListHeight = NutListHeight.Double,
    selectable: Boolean = false,
    selected: Boolean = false,
    /** 常驻勾选列表只显示复选框，不给整行着色；长按多选列表保留整行选中底色。 */
    highlightSelected: Boolean = true,
    divider: Boolean = true,
    onToggle: (() -> Unit)? = null,
    onMore: (() -> Unit)? = null,
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
    showChevron: Boolean = false,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable RowScope.() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val dark = NuttyTheme.isDark
    val dividerColor = scheme.outlineVariant
    val density = LocalDensity.current
    val dividerInset = with(density) { NuttyTheme.spacing.l.toPx() }
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val haptic = LocalHapticFeedback.current
    val effectiveClick = onClick ?: onToggle.takeIf { selectable }
    val pressScale by animateFloatAsState(
        targetValue = if (pressed && effectiveClick != null) 0.995f else 1f,
        animationSpec = NuttyTheme.motion.micro(),
        label = "li-scale",
    )

    val selectedBg = if (dark) {
        scheme.primaryContainer.copy(alpha = 0.40f)
    } else {
        Color(0xFFFFF0DF)
    }
    val bg by animateColorAsState(
        when {
            selected && highlightSelected -> selectedBg
            pressed && effectiveClick != null -> scheme.surfaceVariant
            else -> Color.Transparent
        },
        NuttyTheme.motion.micro(),
        label = "li-bg",
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .scale(pressScale)
            .defaultMinSize(minHeight = height.min)
            .background(bg)
            .let {
                when {
                    onLongClick != null -> it.combinedClickable(
                        interactionSource = interaction,
                        indication = null,
                        onClick = effectiveClick ?: {},
                        onLongClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onLongClick()
                        },
                    )
                    effectiveClick != null -> it.clickable(
                        interactionSource = interaction,
                        indication = null,
                        onClick = effectiveClick,
                    )
                    else -> it
                }
            }
            .drawBehind {
                if (divider) {
                    drawRect(
                        color = dividerColor,
                        topLeft = Offset(dividerInset, size.height - 1f),
                        size = Size(size.width - dividerInset, 1f),
                    )
                }
            }
            .padding(horizontal = NuttyTheme.spacing.l),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(NuttyTheme.spacing.m),
    ) {
        AnimatedVisibility(
            visible = selectable,
            enter = fadeIn(NuttyTheme.motion.micro()) +
                expandHorizontally(NuttyTheme.motion.enter(), expandFrom = Alignment.Start) +
                slideInHorizontally(NuttyTheme.motion.enter()) { -it / 2 },
            exit = fadeOut(NuttyTheme.motion.micro()) +
                shrinkHorizontally(NuttyTheme.motion.sheetOut(), shrinkTowards = Alignment.Start) +
                slideOutHorizontally(NuttyTheme.motion.sheetOut()) { -it / 2 },
        ) {
            NutCheckbox(
                checked = selected,
                onCheckedChange = { onToggle?.invoke() },
            )
        }

        if (leading != null) leading()

        Column(
            modifier = Modifier.weight(1f).padding(vertical = 10.dp),
            content = content,
        )

        if (trailing != null) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(NuttyTheme.spacing.s),
                content = trailing,
            )
        }

        if (onMore != null) {
            val moreLabel = stringResource(R.string.a11y_more_actions)
            // 触控区扩到 44dp（§10.2），再往右挪 10dp 抵消掉多出来的视觉边距
            Box(
                modifier = Modifier
                    .offset(x = 10.dp)
                    .size(44.dp)
                    .pressClickable(onClick = onMore),
                contentAlignment = Alignment.Center,
            ) {
                NutIcon("ic_more_vert", size = 20.dp, tint = scheme.onSurfaceVariant)
            }
        }

        if (showChevron) {
            NutIcon("ic_chevron_right", size = 20.dp, tint = scheme.onSurfaceVariant)
        }
    }
}
