package com.nuttynest.storage.core.designsystem.theme

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf

/**
 * §9.1 动效时长与缓动。
 *
 * [reduced] 对应 §9.3：系统动画时长为 0 或开着省电模式时，装饰性动效整体跳过，
 * 所有 spec 退化成 snap。业务代码不用自己判断，直接取 spec 就行。
 * 粒子这类纯装饰效果要额外判断 [reduced] 决定要不要渲染。
 */
@Immutable
data class NuttyMotion(
    /** 微交互：按压、复选框 */
    val microMs: Int = 120,
    /** 元素进出场 */
    val enterMs: Int = 250,
    /** 页面转场 */
    val transitionMs: Int = 320,
    val sheetInMs: Int = 280,
    val sheetOutMs: Int = 220,
    /** 强调回弹：贴纸弹入、导航图标弹跳 */
    val bouncyMs: Int = 400,
    /** 数字滚动 */
    val counterMs: Int = 800,
    /** 循环动画：扫描 8 字轨迹 */
    val loopMs: Int = 2400,
    val reduced: Boolean = false,
) {
    fun <T> micro(): FiniteAnimationSpec<T> =
        if (reduced) snap() else tween(microMs, easing = FastOutSlowInEasing)

    /** spring(dampingRatio = 0.75, stiffness = Medium) */
    fun <T> enter(): FiniteAnimationSpec<T> =
        if (reduced) snap() else spring(dampingRatio = 0.75f, stiffness = Spring.StiffnessMedium)

    fun <T> transition(): FiniteAnimationSpec<T> =
        if (reduced) snap() else tween(transitionMs, easing = FastOutSlowInEasing)

    /** spring(dampingRatio = 0.85) */
    fun <T> sheetIn(): FiniteAnimationSpec<T> =
        if (reduced) snap() else spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMedium)

    fun <T> sheetOut(): FiniteAnimationSpec<T> =
        if (reduced) snap() else tween(sheetOutMs, easing = FastOutSlowInEasing)

    /** spring(dampingRatio = 0.5, stiffness = Low)，回弹明显 */
    fun <T> bouncy(): FiniteAnimationSpec<T> =
        if (reduced) snap() else spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessLow)

    fun <T> counter(): FiniteAnimationSpec<T> =
        if (reduced) snap() else tween(counterMs, easing = FastOutSlowInEasing)

    fun <T> loop(): FiniteAnimationSpec<T> =
        if (reduced) snap() else tween(loopMs, easing = LinearEasing)
}

val LocalMotion = staticCompositionLocalOf { NuttyMotion() }
