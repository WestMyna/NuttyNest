package com.nuttynest.storage.core.designsystem.component

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nuttynest.storage.core.designsystem.theme.NutOrangeLight
import com.nuttynest.storage.core.designsystem.theme.NuttyTheme
import com.nuttynest.storage.core.designsystem.theme.NuttyType

/**
 * §6.7 筛选 Chip。高 34dp，胶囊，水平内边距 14dp，文字 T2。
 *
 * 未选：surfaceVariant 底 + onSurfaceVariant 文字。
 * 选中：NutOrangeLight 底 + InkBrown 文字 + 1.5dp primary 描边；深色下换 primaryContainer。
 *
 * §12.4：Chip 内容自适应宽度，横向滚动，不做等宽。
 */
@Composable
fun NutChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val motion = NuttyTheme.motion
    val scheme = MaterialTheme.colorScheme
    val dark = NuttyTheme.isDark

    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.96f else 1f,
        animationSpec = motion.micro(),
        label = "chip-scale",
    )

    val targetBg = when {
        !selected -> scheme.surfaceVariant
        dark -> scheme.primaryContainer
        else -> NutOrangeLight
    }
    val targetFg = when {
        !selected -> scheme.onSurfaceVariant
        dark -> scheme.onPrimaryContainer
        else -> scheme.onPrimaryContainer
    }
    val bg by animateColorAsState(targetBg, motion.micro(), label = "chip-bg")
    val fg by animateColorAsState(targetFg, motion.micro(), label = "chip-fg")
    val stroke by animateColorAsState(
        if (selected) scheme.primary else Color.Transparent,
        motion.micro(),
        label = "chip-stroke",
    )

    Row(
        modifier = modifier
            .scale(scale)
            .height(34.dp)
            .clip(CircleShape)
            .background(bg)
            .border(1.5.dp, stroke, CircleShape)
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(NuttyTheme.spacing.xs),
    ) {
        Text(
            text = label,
            style = NuttyType.t2,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            color = fg,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
