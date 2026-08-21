package com.nuttynest.storage.core.designsystem.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * §5.3 层级。移动端统一采用底色 + 1dp 暖色细描边，不使用投影。
 *
 * level 字段保留是为了兼容既有组件调用；亮/暗主题均为 0dp，由
 * [NuttyElevation.cardBorderWidth] 提供稳定边界，按压反馈改用缩放和底色变化。
 */
@Immutable
data class NuttyElevation(
    /** L1 卡片 */
    val level1: Dp,
    /** L2 浮起 */
    val level2: Dp,
    /** L3 弹层，向上投 */
    val level3: Dp,
    /** 暖色投影，深色模式为透明 */
    val shadowColor: Color,
    /** 深色模式下代替阴影的卡片描边宽度，描边取 colorScheme.outline，浅色为 0 */
    val cardBorderWidth: Dp,
    /** 卡片外沿颜色：浅色 cardHairline，深色 outline */
    val cardBorderColor: Color,
)

/** #C9A57F，§5.3 指定的暖色投影基色 */
private val WarmShadow = Color(0xFFC9A57F)

internal val LightElevation = NuttyElevation(
    level1 = 0.dp,
    level2 = 0.dp,
    level3 = 0.dp,
    shadowColor = WarmShadow,
    cardBorderWidth = 1.dp,
    cardBorderColor = LightCardHairline,
)

internal val DarkElevation = NuttyElevation(
    level1 = 0.dp,
    level2 = 0.dp,
    level3 = 0.dp,
    shadowColor = Color.Transparent,
    cardBorderWidth = 1.dp,
    cardBorderColor = DarkCardHairline,
)

val LocalElevation = staticCompositionLocalOf { LightElevation }
