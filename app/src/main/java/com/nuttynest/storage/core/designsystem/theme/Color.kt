package com.nuttynest.storage.core.designsystem.theme

import androidx.compose.ui.graphics.Color

/**
 * 色板，逐项抄自 docs/UI_DESIGN.md §3.1 品牌色与 §3.3 分类色。
 *
 * 这里只放原始色值常量。M3 role 的映射在 [NuttyNestTheme] 的
 * lightColorScheme / darkColorScheme 里，分类色的深浅两套在 CategoryColors.kt。
 *
 * 任何 Composable 都不允许硬编码 Color(0xFF...)，一律从主题取。
 */

/* ---------- §3.1 品牌色板 ---------- */

/** 主色，按钮、选中态、进度、强调 */
val NutOrange = Color(0xFFF0913F)

/** 按下态；深色模式的主色映射基准 */
val NutOrangeDeep = Color(0xFFD4762A)

/** 主色容器，选中的 chip 底 */
val NutOrangeLight = Color(0xFFFFD9AE)

/** 次强调、图标描边、强调文字 */
val PineBrown = Color(0xFF8B5E3C)

/** 插画描边、深色文字 */
val InkBrown = Color(0xFF5B3B26)

/** 页面底色 */
val CreamBase = Color(0xFFFFF8EE)

/** 分组、下沉区域 */
val CreamSunk = Color(0xFFF6EADA)

/** 次要功能、背包色、信息态 */
val SkyBlue = Color(0xFF7EC2E8)

/** 蓝色容器，首页顶部渐变上端 */
val SkyBlueLight = Color(0xFFDCF0FA)

/** 点缀、爱心、女性向强调 */
val BlushPink = Color(0xFFF6A9A0)

/** 成功、可安全删除 */
val SproutGreen = Color(0xFF8FC98A)

/** 提醒、角标、背包扣 */
val HoneyYellow = Color(0xFFF6C453)

/** 危险与不可逆操作。是柔化过的陶土红，不是纯红 */
val SoftClay = Color(0xFFE38071)

/* ---------- §3.4 Light M3 role ---------- */

internal val LightPrimary = NutOrange
internal val LightOnPrimary = Color(0xFFFFFFFF)
internal val LightPrimaryContainer = NutOrangeLight
internal val LightOnPrimaryContainer = InkBrown
internal val LightSecondary = PineBrown
internal val LightOnSecondary = Color(0xFFFFFFFF)
internal val LightSecondaryContainer = Color(0xFFF0E0CE)
internal val LightOnSecondaryContainer = Color(0xFF4A3223)
internal val LightTertiary = SkyBlue
internal val LightOnTertiary = Color(0xFFFFFFFF)
internal val LightTertiaryContainer = SkyBlueLight
internal val LightOnTertiaryContainer = Color(0xFF22506A)
internal val LightError = SoftClay
internal val LightOnError = Color(0xFFFFFFFF)
internal val LightErrorContainer = Color(0xFFFBE0DB)
internal val LightOnErrorContainer = Color(0xFF7A3327)
internal val LightBackground = CreamBase
internal val LightOnBackground = Color(0xFF3D2B1E)
internal val LightSurface = Color(0xFFFFFDF8)
internal val LightOnSurface = Color(0xFF3D2B1E)
internal val LightSurfaceVariant = CreamSunk
internal val LightOnSurfaceVariant = Color(0xFF7A6551)
internal val LightOutline = Color(0xFFE4D6C3)
internal val LightOutlineVariant = Color(0xFFF1E7DA)
internal val LightCardHairline = Color(0xFFF0E3D2)
internal val LightScrim = Color(0x663D2B1E)

/* ---------- §3.5 Dark M3 role ---------- */
/*
 * 底色是暖褐而非纯黑，保持「夜晚树洞」的温暖感，牺牲一点 OLED 省电换品牌感。
 *
 * 这套值不是浅色的反色，三条硬约束（推导见 UI_DESIGN §3.5）：
 *   1. 正文对比度锁在 10-11:1。14:1 以上在暗底会产生光晕，字看着发亮抖动。
 *   2. 彩色饱和度一律低于浅色对应色，不得高于 70%。高饱和色在暗底上会视觉振动。
 *   3. 中性色色相走 20 而不是 26，带一点玫瑰灰，比纯棕更贴受众。
 * 改这里的任何一个值都要重算对比度，且必须同步 web/src/styles/tokens.css。
 */

internal val DarkPrimary = Color(0xFFE3A46D)
internal val DarkOnPrimary = Color(0xFF412610)
internal val DarkPrimaryContainer = Color(0xFF6C4E37)
internal val DarkOnPrimaryContainer = Color(0xFFEAD1B8)
internal val DarkSecondary = Color(0xFFCDB6A2)
internal val DarkOnSecondary = Color(0xFF3A2C22)
internal val DarkSecondaryContainer = Color(0xFF635245)
internal val DarkOnSecondaryContainer = Color(0xFFEADCCE)
internal val DarkTertiary = Color(0xFF92BDD3)
internal val DarkOnTertiary = Color(0xFF1B333F)
internal val DarkTertiaryContainer = Color(0xFF3C5967)
internal val DarkOnTertiaryContainer = Color(0xFFD6E8F1)
internal val DarkError = Color(0xFFD39288)
internal val DarkOnError = Color(0xFF4A211B)
internal val DarkErrorContainer = Color(0xFF68413B)
internal val DarkOnErrorContainer = Color(0xFFF5DAD4)
internal val DarkBackground = Color(0xFF2C2421)
internal val DarkOnBackground = Color(0xFFDFD5CD)
internal val DarkSurface = Color(0xFF38302B)
internal val DarkOnSurface = Color(0xFFDFD5CD)
internal val DarkSurfaceVariant = Color(0xFF473D38)
internal val DarkOnSurfaceVariant = Color(0xFFB9ABA2)
internal val DarkOutline = Color(0xFF70635C)
internal val DarkOutlineVariant = Color(0xFF4F4540)
internal val DarkCardHairline = DarkOutline

/** 暖色遮罩。纯黑遮罩在整套暖色里会显脏，用压到极暗的褐色 @58% */
internal val DarkScrim = Color(0x941A100B)
