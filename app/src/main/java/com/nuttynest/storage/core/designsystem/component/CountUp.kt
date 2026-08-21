package com.nuttynest.storage.core.designsystem.component

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import com.nuttynest.storage.core.designsystem.theme.NuttyTheme

/**
 * §9.2 数字滚动：800ms，FastOutSlowIn，从 0 滚到目标值。
 * 对应 web 的 composables/useCountUp.ts。
 *
 * §9.3：系统「减少动效」开着时直接跳终值，不做过渡。截图比对也依赖这条 ——
 * 动画跑到一半截图，数字对不上会被误判成算错了。
 */
@Composable
fun rememberCountUp(target: Float, durationMs: Int = 800): State<Float> {
    val reduced = NuttyTheme.motion.reduced
    if (reduced) {
        val snapped = remember { mutableFloatStateOf(target) }
        snapped.floatValue = target
        return snapped
    }

    val animatable = remember { Animatable(0f) }
    LaunchedEffect(target) {
        animatable.animateTo(target, tween(durationMs, easing = FastOutSlowInEasing))
    }
    return animatable.asState()
}

/** 环形与条形图的「从 0 扫到满」用同一条曲线，单独给个语义化入口 */
@Composable
fun rememberGrowth(durationMs: Int = 800): State<Float> = rememberCountUp(1f, durationMs)
