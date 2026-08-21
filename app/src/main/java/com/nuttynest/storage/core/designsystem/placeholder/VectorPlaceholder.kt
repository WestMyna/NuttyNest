/**
 * 占位资产层 —— 全部是临时代码，真图到位后整包删除。
 *
 * 背景：ASSET_SPEC 规定 Android 端图标与插画一律用 res/drawable-*&#47;{name}.webp 栅格位图，
 * 明确禁用 Vector Drawable。但那 40 个图标 + 34 张插画目前一张都还没生成，
 * 而 UI 又要先做出来并和 web 原型逐屏比对，所以这里放一套临时的 Compose 绘制占位。
 *
 * 这不违反上面那条规定 —— 那条针对的是 res/drawable 下的矢量资源文件，
 * 这里是纯 Compose 绘制代码，且刻意关在同一个包里方便整体摘除。
 *
 * 几何数据逐字符抄自 web 原型的 iconRegistry.ts / illusRegistry.ts / NutIllus.vue，
 * 保证两端渲染出来的形状完全一致，截图才对得上。
 *
 * 真图落地后的替换方式：[NutIcon] 与 [NutIllus] 的签名保持不变，
 * 内部换成 Image(painterResource(...))，调用处一行都不用改，然后删掉本包其余文件。
 */
package com.nuttynest.storage.core.designsystem.placeholder

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.PathParser

/**
 * 描边或填充的取色方式，对应 SVG 里 `currentColor` 与写死色值两种写法。
 */
@Immutable
sealed interface Ink {
    /** 跟随调用方传入的 tint */
    data object Current : Ink

    /** 图标自带固定色，分类图标与徽标用 */
    @Immutable
    data class Fixed(val color: Color) : Ink

    fun resolve(tint: Color): Color = when (this) {
        Current -> tint
        is Fixed -> color
    }
}

/**
 * 一次绘制的画笔配置。fill / stroke 为 null 表示该通道不画，对应 SVG 的 `fill="none"`。
 *
 * 默认值就是 web iconRegistry.ts 里那个复用最多的 `S` 常量：
 * `stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round" fill="none"`
 */
@Immutable
data class VecPaint(
    val fill: Ink? = null,
    val stroke: Ink? = Ink.Current,
    val strokeWidth: Float = 2.2f,
    val cap: StrokeCap = StrokeCap.Round,
    val join: StrokeJoin = StrokeJoin.Round,
    val alpha: Float = 1f,
)

/**
 * 受限的 SVG 图元子集。只覆盖两个 registry 里实际用到的四种，不做通用 SVG 解析。
 *
 * 坐标一律是 viewBox 单位（图标 24，插画 100），缩放交给 [DrawScope.scale]，
 * 描边宽度会跟着一起缩放，与 SVG 的行为一致。
 */
@Immutable
sealed interface VecShape {
    val paint: VecPaint

    /** `<path d="...">` */
    @Immutable
    data class P(val d: String, override val paint: VecPaint = VecPaint()) : VecShape

    /** `<circle cx cy r>` */
    @Immutable
    data class C(
        val cx: Float,
        val cy: Float,
        val r: Float,
        override val paint: VecPaint,
    ) : VecShape

    /** `<ellipse cx cy rx ry>` */
    @Immutable
    data class E(
        val cx: Float,
        val cy: Float,
        val rx: Float,
        val ry: Float,
        override val paint: VecPaint,
    ) : VecShape

    /** `<rect x y width height rx>` */
    @Immutable
    data class R(
        val x: Float,
        val y: Float,
        val w: Float,
        val h: Float,
        val rx: Float,
        override val paint: VecPaint,
    ) : VecShape
}

private fun VecShape.toPath(): Path = when (this) {
    is VecShape.P -> PathParser().parsePathString(d).toPath()

    is VecShape.C -> Path().apply { addOval(Rect(Offset(cx, cy), r)) }

    is VecShape.E -> Path().apply {
        addOval(Rect(left = cx - rx, top = cy - ry, right = cx + rx, bottom = cy + ry))
    }

    is VecShape.R -> Path().apply {
        addRoundRect(
            RoundRect(
                rect = Rect(left = x, top = y, right = x + w, bottom = y + h),
                cornerRadius = CornerRadius(rx, rx),
            ),
        )
    }
}

/**
 * path 字符串每帧重新解析太浪费，按形状列表缓存一次即可。
 * 形状本身是 immutable 的常量，用它做 remember 的 key 是安全的。
 */
@Composable
internal fun rememberVecPaths(shapes: List<VecShape>): List<Pair<Path, VecPaint>> =
    remember(shapes) { shapes.map { it.toPath() to it.paint } }

/**
 * 把一组图元画进当前 DrawScope，等比缩放到画布短边并居中。
 *
 * @param viewBox 源坐标系边长，图标是 24，插画是 100
 */
internal fun DrawScope.drawVec(
    paths: List<Pair<Path, VecPaint>>,
    viewBox: Float,
    tint: Color,
) {
    val k = size.minDimension / viewBox

    withTransform({
        translate((size.width - viewBox * k) / 2f, (size.height - viewBox * k) / 2f)
        scale(k, k, Offset.Zero)
    }) {
        paths.forEach { (path, paint) ->
            paint.fill?.let {
                drawPath(path = path, color = it.resolve(tint), alpha = paint.alpha)
            }
            paint.stroke?.let {
                drawPath(
                    path = path,
                    color = it.resolve(tint),
                    alpha = paint.alpha,
                    style = Stroke(width = paint.strokeWidth, cap = paint.cap, join = paint.join),
                )
            }
        }
    }
}
