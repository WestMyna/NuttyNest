package com.nuttynest.storage.core.designsystem.component

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.nuttynest.storage.core.designsystem.theme.CreamBase
import com.nuttynest.storage.core.designsystem.theme.NuttyDimens
import com.nuttynest.storage.core.designsystem.theme.NuttyTheme
import com.nuttynest.storage.core.designsystem.theme.SkyBlueLight

/**
 * §6.2 卡片的五种变体，与 web NutCard.vue 的 variant 一一对应。
 *
 * | 类型     | 规格                                                      |
 * | granary  | 全宽 高 200dp radius-xl，SkyBlueLight → CreamBase 垂直渐变 |
 * | entry    | 半宽 高 132dp radius-l                                    |
 * | suggest  | 全宽 高 148dp radius-l                                    |
 * | group    | 全宽 radius-l，内边距 0 且裁剪子内容，装分组列表用          |
 * | plain    | 内边距 0，其余同基础卡                                     |
 */
enum class NutCardVariant { Granary, Entry, Suggest, Group, Plain }

/**
 * 统一无投影，使用底色和 1dp 暖色细描边区分层级。
 * 描边由 LocalElevation 的 cardBorderWidth 驱动，调用处不判主题。
 *
 * 用 outline 而不是 outlineVariant：后者对 surface 只有 1.4:1，描边等于没画。
 */
@Composable
fun NuttyCard(
    modifier: Modifier = Modifier,
    variant: NutCardVariant = NutCardVariant.Plain,
    /** 大卡片内边距 20dp，标准 16dp（§5.1） */
    roomy: Boolean = false,
    onClick: (() -> Unit)? = null,
    shape: Shape? = null,
    contentPadding: Dp? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val elevation = NuttyTheme.elevation
    val scheme = MaterialTheme.colorScheme

    val resolvedShape = shape ?: when (variant) {
        NutCardVariant.Granary -> RoundedCornerShape(28.dp)
        else -> RoundedCornerShape(20.dp)
    }

    val padding = contentPadding ?: when {
        variant == NutCardVariant.Group -> 0.dp
        roomy -> NuttyDimens.cardPaddingLarge
        else -> NuttyDimens.cardPadding
    }

    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && onClick != null) 0.98f else 1f,
        animationSpec = NuttyTheme.motion.micro(),
        label = "card-scale",
    )

    // 粮仓卡是唯一带渐变底的卡；深色下换成 tertiaryContainer → surface，
    // 直接沿用浅色那对（天蓝 → 奶油）会在暗底上炸出一大块高亮
    val granaryBrush: Brush? = if (variant == NutCardVariant.Granary) {
        Brush.verticalGradient(
            if (NuttyTheme.isDark) {
                listOf(scheme.tertiaryContainer, scheme.surface)
            } else {
                listOf(SkyBlueLight, CreamBase)
            },
        )
    } else {
        null
    }

    var shell = modifier
        .scale(scale)
        .shadow(
            elevation = elevation.level1,
            shape = resolvedShape,
            ambientColor = elevation.shadowColor,
            spotColor = elevation.shadowColor,
        )
        .cardBorder(resolvedShape)
        .clip(resolvedShape)

    shell = when (variant) {
        NutCardVariant.Granary -> shell.defaultMinSize(minHeight = 200.dp)
        NutCardVariant.Entry -> shell.defaultMinSize(minHeight = 132.dp)
        NutCardVariant.Suggest -> shell.defaultMinSize(minHeight = 148.dp)
        else -> shell
    }

    shell = if (granaryBrush != null) {
        shell.background(granaryBrush)
    } else {
        shell.background(scheme.surface)
    }

    if (onClick != null) {
        shell = shell.clickable(
            interactionSource = interaction,
            indication = null,
            onClick = onClick,
        )
    }

    Column(shell.padding(padding), content = content)
}

/** §6.2 下沉分组：surfaceVariant 底、16dp 圆角、无投影 */
@Composable
fun NuttySunkenCard(
    modifier: Modifier = Modifier,
    contentPadding: Dp = NuttyDimens.cardPadding,
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
    ) {
        Column(Modifier.padding(contentPadding), content = content)
    }
}
