package com.nuttynest.storage.core.designsystem.component.chart

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.keyframes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nuttynest.storage.R
import com.nuttynest.storage.core.common.currentLocale
import com.nuttynest.storage.core.common.formatSize
import com.nuttynest.storage.core.common.formatSizeParts
import com.nuttynest.storage.core.designsystem.component.rememberCountUp
import com.nuttynest.storage.core.designsystem.component.rememberGrowth
import com.nuttynest.storage.core.designsystem.placeholder.NutIllus
import com.nuttynest.storage.core.designsystem.theme.NuttyTheme
import com.nuttynest.storage.core.designsystem.theme.NuttyType
import com.nuttynest.storage.core.designsystem.theme.singleLineBox
import kotlinx.coroutines.delay

/**
 * §6.3 粮仓环形进度。
 *
 * - 外径 160dp，环宽 18dp，圆头端点
 * - 轨道色 surfaceVariant；进度按分类色分段，各段之间留 2dp 间隙
 * - 中心：D1 大数字（可用空间）+ T2「还能放下」+ C1「已存 x / 共 y」
 * - 环外顶部 12 点方向坐一只 40dp 的小松，进度长完后做一次轻微跳动
 * - 占用超 90% 时环末段变蜂蜜黄，中心文案变「小窝快满啦」，不变红、不加感叹号
 */
@Composable
fun GranaryRing(
    segments: List<StorageSegment>,
    totalBytes: Long,
    modifier: Modifier = Modifier,
    size: Dp = 160.dp,
    stroke: Dp = 18.dp,
) {
    val scheme = MaterialTheme.colorScheme
    val locale = currentLocale()
    val category = NuttyTheme.category

    val usedBytes = remember(segments) { segments.sumOf { it.bytes } }
    val usedRatio = (usedBytes.toFloat() / totalBytes).coerceAtMost(1f)
    val freeBytes = (totalBytes - usedBytes).coerceAtLeast(0L)
    val almostFull = usedRatio > 0.9f

    val grow by rememberGrowth()
    val freeCount by rememberCountUp(freeBytes.toFloat())
    val freeParts = formatSizeParts(freeCount.toDouble(), locale)

    // 环心可用宽度只有 108dp，两个容量单位相同时省掉前一个：
    // 「85.8 GB / 128 GB」写成「85.8 / 128 GB」
    val usedText = formatSizeParts(usedBytes, locale)
    val totalText = formatSizeParts(totalBytes, locale)
    val storedFirst = if (usedText.unit == totalText.unit) usedText.value else usedText.toString()

    val a11y = stringResource(
        R.string.a11y_granary,
        formatSize(usedBytes, locale),
        formatSize(totalBytes, locale),
    )

    Box(
        modifier = modifier
            .size(size)
            .semantics {
                contentDescription = a11y
                progressBarRangeInfo = ProgressBarRangeInfo(usedRatio, 0f..1f)
            },
        contentAlignment = Alignment.Center,
    ) {
        val trackColor = scheme.surfaceVariant
        val honey = if (NuttyTheme.isDark) HoneyDark else HoneyLight
        val arcColors = remember(segments, category) {
            segments.filter { it.bytes > 0 }.map { category.of(it.category) to it.bytes }
        }

        Canvas(Modifier.size(size)) {
            val strokePx = stroke.toPx()
            val inset = strokePx / 2f
            val arcSize = Size(this.size.width - strokePx, this.size.height - strokePx)
            val topLeft = Offset(inset, inset)
            val circumference = (Math.PI * (this.size.minDimension - strokePx)).toFloat()
            // 2dp 间隙换成角度，与 web 的 GAP = 2px 弧长同一口径
            val gapDeg = 2f / circumference * 360f

            drawArc(
                color = trackColor,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(strokePx),
            )

            var start = -90f
            arcColors.forEachIndexed { index, (color, bytes) ->
                val full = bytes.toFloat() / totalBytes * 360f * grow
                val sweep = (full - gapDeg).coerceAtLeast(0f)
                if (sweep > 0f) {
                    drawArc(
                        color = if (index == arcColors.lastIndex && almostFull) honey else color,
                        startAngle = start,
                        sweepAngle = sweep,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(strokePx, cap = StrokeCap.Round),
                    )
                }
                start += full
            }
        }

        Column(
            modifier = Modifier.padding(horizontal = 26.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(1.dp),
        ) {
            // §4.2 容量数字「数值 + 单位」分开排版，基线对齐
            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Text(
                    text = freeParts.value,
                    style = NuttyType.d1,
                    color = scheme.onSurface,
                    // Nunito 40sp 的自然行高有 55sp，比 D1 的 48dp 行盒还高
                    modifier = Modifier.alignByBaseline().singleLineBox(NuttyType.d1),
                )
                Text(
                    text = freeParts.unit,
                    style = NuttyType.t1.copy(fontFamily = NuttyType.d1.fontFamily),
                    color = scheme.onSurfaceVariant,
                    modifier = Modifier.alignByBaseline(),
                )
            }

            // §12.4：Room left 比「还能放下」长，英文下降到 12sp
            val english = locale.language == "en"
            Text(
                text = stringResource(
                    if (almostFull) R.string.nest_granary_almost_full
                    else R.string.nest_granary_room_left,
                ),
                style = if (english) NuttyType.c1 else NuttyType.t2,
                color = if (almostFull) {
                    if (NuttyTheme.isDark) HoneyDark else AlmostFullLight
                } else {
                    scheme.onSurface
                },
            )

            Text(
                text = stringResource(R.string.nest_granary_stored, storedFirst, totalText.toString()),
                style = NuttyType.c1,
                color = scheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        // 环外顶部 12 点方向坐一只 40dp 的小松，进度长完后跳一下
        val hop by rememberHop()
        NutIllus(
            name = "il_scene_granary",
            size = 40.dp,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .offset(y = (-22).dp)
                .graphicsLayer { translationY = hop.dp.toPx() },
        )
    }
}

/** 收过饱和度的蜂蜜黄。品牌原色 S=90%，在暗底上会发光 */
private val HoneyDark = Color(0xFFE0C486)
private val HoneyLight = Color(0xFFF6C453)

/** 浅色下「小窝快满啦」这行字用压暗的金褐，直接用蜂蜜黄在白底上读不清 */
private val AlmostFullLight = Color(0xFF8A6A1C)

/**
 * §9.2 小松跳一下：等环长完（700ms）再起跳，400ms 内上浮 6dp 落回。只跳一次，返回值单位 dp。
 */
@Composable
private fun rememberHop(): State<Float> {
    val reduced = NuttyTheme.motion.reduced
    val anim = remember { Animatable(0f) }
    LaunchedEffect(reduced) {
        if (reduced) return@LaunchedEffect
        delay(700)
        anim.animateTo(
            targetValue = 0f,
            animationSpec = keyframes {
                durationMillis = 400
                0f at 0
                -6f at 180 using CubicBezierEasing(0.18f, 1.4f, 0.4f, 1f)
                0f at 400
            },
        )
    }
    return anim.asState()
}
