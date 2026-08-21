package com.nuttynest.storage.core.designsystem.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * §5.1 间距，8dp 基准。M3 没有间距 token，所以自己补一套走 CompositionLocal。
 *
 * 深浅色不影响间距，所以只有一份实例，用 staticCompositionLocalOf 即可。
 */
@Immutable
data class Spacing(
    /** 图标与文字的间隙 */
    val xs: Dp = 4.dp,
    /** 紧密排列的元素之间 */
    val s: Dp = 8.dp,
    /** 列表项内部 */
    val m: Dp = 12.dp,
    /** 页面左右边距、卡片内边距 */
    val l: Dp = 16.dp,
    /** 区块之间 */
    val xl: Dp = 24.dp,
    /** 大区块、插画上下留白 */
    val xxl: Dp = 32.dp,
)

/** §5.1 里那些不属于 8dp 阶梯、但被反复引用的固定尺寸 */
object NuttyDimens {
    /** 页面左右边距 */
    val pageHorizontal = 16.dp

    /** 卡片内边距；大卡片用 20dp */
    val cardPadding = 16.dp
    val cardPaddingLarge = 20.dp

    /** §5.1 列表项三档高度 */
    val listItemSingle = 56.dp
    val listItemDouble = 72.dp
    val listItemThumb = 80.dp

    /** §6.5 底部导航，另加系统导航栏 inset */
    val bottomNavHeight = 64.dp
    val bottomNavIcon = 26.dp

    /** §6.4 顶栏 */
    val topBarHeight = 56.dp
}

val LocalSpacing = staticCompositionLocalOf { Spacing() }
