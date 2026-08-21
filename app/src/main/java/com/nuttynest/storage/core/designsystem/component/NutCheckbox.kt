package com.nuttynest.storage.core.designsystem.component

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.nuttynest.storage.core.designsystem.theme.NuttyTheme

/**
 * §6.4 复选框：圆形，未选为 2dp outline 描边空心，选中为 primary 填充 + 白色对勾。
 *
 * §9.2 勾选动效：圆圈填充扩散 + 对勾路径描边动画，150ms 弹性缩放。
 * §10.2：选中态除颜色外必须有对勾，不能只靠颜色。
 */
@Composable
fun NutCheckbox(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    /** 分组全选的半选态 */
    indeterminate: Boolean = false,
    size: Dp = 24.dp,
    enabled: Boolean = true,
) {
    val on = checked || indeterminate
    val motion = NuttyTheme.motion
    val scheme = MaterialTheme.colorScheme

    // cubic-bezier(0.18, 1.4, 0.4, 1)，与 web 的 --mo-bouncy 同一条曲线
    val bouncy = remember { CubicBezierEasing(0.18f, 1.4f, 0.4f, 1f) }

    val fillScale by animateFloatAsState(
        targetValue = if (on) 1f else 0f,
        animationSpec = if (motion.reduced) snap() else tween(150, easing = bouncy),
        label = "cbx-fill",
    )
    val tickProgress by animateFloatAsState(
        targetValue = if (on) 1f else 0f,
        animationSpec = if (motion.reduced) snap() else tween(200, delayMillis = 60),
        label = "cbx-tick",
    )
    val ring by animateColorAsState(
        if (on) scheme.primary else scheme.outline,
        motion.micro(),
        label = "cbx-ring",
    )

    val tickPath = remember { PathParser().parsePathString("m6.8 12.3 3.5 3.5 6.9-7.6").toPath() }
    val dashPath = remember { PathParser().parsePathString("M7.4 12h9.2").toPath() }
    val primary = scheme.primary

    Canvas(
        modifier
            .size(size)
            .alpha(if (enabled) 1f else 0.35f)
            .toggleable(
                value = checked,
                enabled = enabled,
                role = Role.Checkbox,
                onValueChange = onCheckedChange,
            ),
    ) {
        val k = this.size.minDimension / 24f
        val center = Offset(this.size.width / 2f, this.size.height / 2f)

        if (fillScale > 0f) {
            drawCircle(color = primary, radius = 11f * k * fillScale, center = center)
        }
        drawCircle(color = ring, radius = 10f * k, center = center, style = Stroke(2f * k))

        if (tickProgress > 0f) {
            withScale(k) {
                if (indeterminate) {
                    drawPath(
                        path = dashPath,
                        color = Color.White,
                        alpha = tickProgress,
                        style = Stroke(2.6f, cap = StrokeCap.Round),
                    )
                } else {
                    // stroke-dasharray 20 / dashoffset 20→0，20 大于路径全长 15.2，所以
                    // progress 0 时整条不可见、1 时整条画满
                    drawPath(
                        path = tickPath,
                        color = Color.White,
                        style = Stroke(
                            width = 2.6f,
                            cap = StrokeCap.Round,
                            join = androidx.compose.ui.graphics.StrokeJoin.Round,
                            pathEffect = if (tickProgress >= 1f) {
                                null
                            } else {
                                PathEffect.dashPathEffect(
                                    floatArrayOf(20f * tickProgress, 20f),
                                    0f,
                                )
                            },
                        ),
                    )
                }
            }
        }
    }
}

private inline fun DrawScope.withScale(k: Float, crossinline block: DrawScope.() -> Unit) {
    scale(k, k, Offset.Zero) { block() }
}

/** 三态版本，分组头的全选用 */
@Composable
fun NutCheckbox(
    state: ToggleableState,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 24.dp,
    enabled: Boolean = true,
) {
    NutCheckbox(
        checked = state == ToggleableState.On,
        onCheckedChange = { onClick() },
        modifier = modifier,
        indeterminate = state == ToggleableState.Indeterminate,
        size = size,
        enabled = enabled,
    )
}
