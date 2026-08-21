package com.nuttynest.storage.core.designsystem.component.chart

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.nuttynest.storage.core.designsystem.component.rememberGrowth
import com.nuttynest.storage.core.designsystem.theme.NuttyTheme

/**
 * P-04 顶部的堆叠横条，高 20dp。
 * 分段配色统一走 §3.3 分类色，与 [GranaryRing] 是同一份数据的两种表达。
 * 未占用部分留白为 surfaceVariant。
 */
@Composable
fun StackedBar(
    segments: List<StorageSegment>,
    totalBytes: Long,
    modifier: Modifier = Modifier,
    height: Dp = 20.dp,
) {
    val category = NuttyTheme.category
    val track = MaterialTheme.colorScheme.surfaceVariant
    val seam = MaterialTheme.colorScheme.surface
    val grow by rememberGrowth()

    Canvas(
        modifier
            .fillMaxWidth()
            .height(height),
    ) {
        val radius = size.height / 2f
        drawRoundRect(
            color = track,
            cornerRadius = CornerRadius(radius, radius),
        )

        val visibleSegments = segments.filter { it.bytes > 0 }
        val safeTotal = totalBytes.coerceAtLeast(1L)
        val usedFraction = visibleSegments.sumOf { it.bytes }
            .toDouble()
            .div(safeTotal.toDouble())
            .coerceIn(0.0, 1.0)
            .toFloat()
        val filledWidth = size.width * usedFraction * grow
        if (filledWidth <= 0f) return@Canvas

        // 已用部分单独形成一个完整胶囊。真实存储数据里图片、音频等分类可能不足
        // 1px；若只裁剪整条轨道，连续的 1dp 分隔线会覆盖左圆头，看起来像被切掉。
        val filledRadius = radius.coerceAtMost(filledWidth / 2f)
        val filledClip = Path().apply {
            addRoundRect(
                RoundRect(
                    left = 0f,
                    top = 0f,
                    right = filledWidth,
                    bottom = size.height,
                    cornerRadius = CornerRadius(filledRadius, filledRadius),
                ),
            )
        }

        clipPath(filledClip) {
            var x = 0f
            visibleSegments.forEachIndexed { index, segment ->
                val width = size.width * (segment.bytes.toDouble() / safeTotal) * grow
                drawRect(
                    color = category.of(segment.category),
                    topLeft = Offset(x, 0f),
                    size = Size(width.toFloat(), size.height),
                )
                x += width.toFloat()

                // 圆头区域不画分隔线，避免极小分类把左右圆头凿出缺口。
                if (
                    index != visibleSegments.lastIndex &&
                    x > filledRadius &&
                    x < filledWidth - filledRadius
                ) {
                    drawRect(
                        color = seam,
                        topLeft = Offset(x, 0f),
                        size = Size(1.dp.toPx(), size.height),
                    )
                }
            }
        }
    }
}
