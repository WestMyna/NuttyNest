package com.nuttynest.storage.core.designsystem.theme

import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.nuttynest.storage.R

/**
 * §4 字体与字阶。
 *
 * 中文正文走系统字体（HarmonyOS Sans / 苹方，回落 Roboto），不内嵌中文字体。
 * 数字走 Nunito —— §4.1 原话是「圆润数字是品牌感的重要来源，务必使用」。
 *
 * 只打包 SemiBold 与 ExtraBold 两档。若后续包体吃紧，第一刀砍在这里：
 * 两档并成一档 Bold，或把 TTF 按 latin 子集裁剪（当前两个文件共约 245KB）。
 */
val NuttyNumbers = FontFamily(
    Font(R.font.nunito_semibold, FontWeight.SemiBold),
    Font(R.font.nunito_extrabold, FontWeight.ExtraBold),
)

/**
 * §12.5 有两个混排坑，写业务代码时务必记住：
 *
 * 1. 基线不齐。Nunito 的 x-height 比苹方高，「已存 82.4 GB」写成一个 Text 时数字会显得偏上。
 *    正确做法是拆成两个 Text 放进 Row(verticalAlignment = Alignment.LastBaseline)，
 *    不要拼成一个字符串。
 * 2. 字重不齐。Nunito ExtraBold 看上去比中文 Bold 更重。同一行里中文是 Bold 时，
 *    旁边的 Nunito 数字要降一档到 SemiBold。
 *
 * §4.2 还要求容量值一律「数值 + 单位」分开排版：数值用 D1/D2，单位用 T1，基线对齐。
 */
/**
 * 让一行文字的占位高度就等于 lineHeight，和 CSS 的行盒一致。
 *
 * Compose 的两个默认值都会让文字块比 CSS 高，而且高多少取决于当前字体：
 * - includeFontPadding 会按字体的 ascent/descent 额外加边，思源黑体加得比 Roboto 多，
 *   同一个 Text 换成英文就矮一截，整页往上缩 —— 中英两套截图对不上就是这么来的。
 * - 行高多出来的部分默认全加在文字上方，CSS 是上下均分。
 *
 * 一处不改就全页错位，所以八个字阶统一走这个基底。
 */
private val CssLineBox = TextStyle(
    platformStyle = PlatformTextStyle(includeFontPadding = false),
    lineHeightStyle = LineHeightStyle(
        alignment = LineHeightStyle.Alignment.Center,
        trim = LineHeightStyle.Trim.None,
        mode = LineHeightStyle.Mode.Tight,
    ),
)

/**
 * 把单行文字的占位高度钉死成字阶的行高，多出来的字形照 CSS 那样溢出、不裁切。
 *
 * [CssLineBox] 只能保证行高不被额外加高，管不住「行高比字体自然行高还小」的情况：
 * 思源黑体一个 20sp 的字，ascent + descent 就有 29sp，H2 定的 28dp 行盒装不下，
 * Compose 会把行盒撑到 29dp（`Mode.Tight` 也只是少加一层安全边距，仍不会小于自然行高）。
 * 一个 H2 多 1dp，首页三处标题累计下来整页就往下漂 4dp。
 *
 * 受影响的只有行高比小于 1.45 的 D1 / D2 / H1 / H2 四档，正文档位都有富余。
 * 只能用在确定单行的地方；会换行的标题得按实际行数另算。
 */
@Composable
fun Modifier.singleLineBox(style: TextStyle): Modifier {
    val height = with(LocalDensity.current) { style.lineHeight.toDp() }
    return height(height).wrapContentHeight(Alignment.CenterVertically, unbounded = true)
}

object NuttyType {

    /** D1 Display，容量大数字 */
    val d1 = CssLineBox.copy(
        fontFamily = NuttyNumbers,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 36.sp,
        lineHeight = 44.sp,
    )

    /** D2 Display-S */
    val d2 = CssLineBox.copy(
        fontFamily = NuttyNumbers,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 28.sp,
        lineHeight = 36.sp,
    )

    /** H1 标题 */
    val h1 = CssLineBox.copy(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        lineHeight = 30.sp,
        letterSpacing = 0.02.em,
    )

    /** H2 小标题 */
    val h2 = CssLineBox.copy(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Bold,
        fontSize = 18.sp,
        lineHeight = 26.sp,
        letterSpacing = 0.02.em,
    )

    /** T1 正文-强 */
    val t1 = CssLineBox.copy(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 24.sp,
    )

    /** T2 正文 */
    val t2 = CssLineBox.copy(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 22.sp,
    )

    /** C1 辅助 */
    val c1 = CssLineBox.copy(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 18.sp,
    )

    /** C2 微标，底部导航标签用这一档 */
    val c2 = CssLineBox.copy(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.SemiBold,
        fontSize = 10.sp,
        lineHeight = 14.sp,
    )

    /** 与 D1/D2 同尺寸但走系统字体，用于纯中文的大标题 */
    val d2Text = d2.copy(fontFamily = FontFamily.Default)
}

/**
 * 八级字阶到 M3 槽位的映射，供 Material 组件默认取用。
 * 业务代码更推荐直接写 [NuttyType].t1 这种，语义比 bodyLarge 清楚。
 */
val NuttyTypography = Typography(
    displayLarge = NuttyType.d1,
    displayMedium = NuttyType.d2,
    displaySmall = NuttyType.d2,
    headlineLarge = NuttyType.h1,
    headlineMedium = NuttyType.h1,
    headlineSmall = NuttyType.h1,
    titleLarge = NuttyType.h2,
    titleMedium = NuttyType.t1,
    titleSmall = NuttyType.t1,
    bodyLarge = NuttyType.t1,
    bodyMedium = NuttyType.t2,
    bodySmall = NuttyType.c1,
    labelLarge = NuttyType.t1,
    labelMedium = NuttyType.t2,
    labelSmall = NuttyType.c2,
)
