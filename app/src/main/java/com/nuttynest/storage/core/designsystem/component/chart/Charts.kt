package com.nuttynest.storage.core.designsystem.component.chart

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.nuttynest.storage.core.designsystem.theme.NuttyTheme
import kotlin.math.max

data class DonutSlice(val value: Float, val color: Color)

/** Web DonutChart.vue：与粮仓环同一套圆头分段视觉，不带中心文字。 */
@Composable
fun DonutChart(
    slices: List<DonutSlice>,
    modifier: Modifier = Modifier,
    size: Dp = 120.dp,
    stroke: Dp = 14.dp,
) {
    Canvas(modifier.size(size)) {
        val width = stroke.toPx()
        val inset = width / 2f
        val total = max(1f, slices.sumOf { it.value.toDouble() }.toFloat())
        drawArc(
            color = Color(0x1A7A6551), startAngle = -90f, sweepAngle = 360f,
            useCenter = false, topLeft = Offset(inset, inset),
            size = Size(this.size.width - width, this.size.height - width),
            style = Stroke(width, cap = StrokeCap.Round),
        )
        var start = -90f
        slices.forEach { slice ->
            val sweep = slice.value / total * 360f
            drawArc(
                color = slice.color, startAngle = start + 1f, sweepAngle = (sweep - 2f).coerceAtLeast(0f),
                useCenter = false, topLeft = Offset(inset, inset),
                size = Size(this.size.width - width, this.size.height - width),
                style = Stroke(width, cap = StrokeCap.Round),
            )
            start += sweep
        }
    }
}

/** Web TrendChart.vue：296×132dp、3dp 平滑线、渐变面积与末端圆点。 */
@Composable
fun TrendChart(
    values: List<Float>,
    modifier: Modifier = Modifier,
    height: Dp = 132.dp,
    color: Color? = null,
) {
    val lineColor = color ?: NuttyTheme.category.video
    val surfaceColor = androidx.compose.material3.MaterialTheme.colorScheme.surface
    Canvas(modifier.fillMaxWidth().height(height)) {
        if (values.size < 2) return@Canvas
        val pad = 8.dp.toPx()
        val rawMin = values.min()
        val rawRange = (values.max() - rawMin).coerceAtLeast(1f)
        // 与 Web TrendChart 一致：上下各留数据跨度的 12%，避免曲线贴住画布边缘。
        val min = rawMin - rawRange * .12f
        val range = rawRange * 1.24f
        val points = values.mapIndexed { index, value ->
            Offset(
                pad + (this.size.width - pad * 2) * index / (values.size - 1),
                pad + (this.size.height - pad * 2) * (1f - (value - min) / range),
            )
        }
        val line = Path().apply {
            moveTo(points.first().x, points.first().y)
            for (index in 0 until points.lastIndex) {
                val p0 = points.getOrElse(index - 1) { points[index] }
                val p1 = points[index]
                val p2 = points[index + 1]
                val p3 = points.getOrElse(index + 2) { p2 }
                cubicTo(
                    p1.x + (p2.x - p0.x) / 6f,
                    p1.y + (p2.y - p0.y) / 6f,
                    p2.x - (p3.x - p1.x) / 6f,
                    p2.y - (p3.y - p1.y) / 6f,
                    p2.x,
                    p2.y,
                )
            }
        }
        val canvasHeight = this.size.height
        val area = Path().apply {
            addPath(line)
            lineTo(points.last().x, canvasHeight)
            lineTo(points.first().x, canvasHeight)
            close()
        }
        drawPath(area, Brush.verticalGradient(listOf(lineColor.copy(alpha = .26f), Color.Transparent)))
        drawPath(line, lineColor, style = Stroke(3.dp.toPx(), cap = StrokeCap.Round))
        drawCircle(surfaceColor, 6.25.dp.toPx(), points.last())
        drawCircle(lineColor, 5.dp.toPx(), points.last())
    }
}
