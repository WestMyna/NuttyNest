package com.nuttynest.storage.core.designsystem.theme

import android.os.PowerManager
import android.provider.Settings
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.getSystemService

/**
 * §3.4 / §3.5 的 M3 role 映射，逐字段对齐文档，不做任何推导。
 *
 * 刻意不接 dynamicColor。§1.3 明确「不要用系统默认 Material 蓝紫配色」，
 * 整套色板是手工调的品牌色，跟随壁纸取色会直接毁掉品牌识别。
 */
private val NuttyLightColorScheme: ColorScheme = lightColorScheme(
    primary = LightPrimary,
    onPrimary = LightOnPrimary,
    primaryContainer = LightPrimaryContainer,
    onPrimaryContainer = LightOnPrimaryContainer,
    secondary = LightSecondary,
    onSecondary = LightOnSecondary,
    secondaryContainer = LightSecondaryContainer,
    onSecondaryContainer = LightOnSecondaryContainer,
    tertiary = LightTertiary,
    onTertiary = LightOnTertiary,
    tertiaryContainer = LightTertiaryContainer,
    onTertiaryContainer = LightOnTertiaryContainer,
    error = LightError,
    onError = LightOnError,
    errorContainer = LightErrorContainer,
    onErrorContainer = LightOnErrorContainer,
    background = LightBackground,
    onBackground = LightOnBackground,
    surface = LightSurface,
    onSurface = LightOnSurface,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightOnSurfaceVariant,
    outline = LightOutline,
    outlineVariant = LightOutlineVariant,
    scrim = LightScrim,
)

private val NuttyDarkColorScheme: ColorScheme = darkColorScheme(
    primary = DarkPrimary,
    onPrimary = DarkOnPrimary,
    primaryContainer = DarkPrimaryContainer,
    onPrimaryContainer = DarkOnPrimaryContainer,
    secondary = DarkSecondary,
    onSecondary = DarkOnSecondary,
    secondaryContainer = DarkSecondaryContainer,
    onSecondaryContainer = DarkOnSecondaryContainer,
    tertiary = DarkTertiary,
    onTertiary = DarkOnTertiary,
    tertiaryContainer = DarkTertiaryContainer,
    onTertiaryContainer = DarkOnTertiaryContainer,
    error = DarkError,
    onError = DarkOnError,
    errorContainer = DarkErrorContainer,
    onErrorContainer = DarkOnErrorContainer,
    background = DarkBackground,
    onBackground = DarkOnBackground,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceVariant,
    outline = DarkOutline,
    outlineVariant = DarkOutlineVariant,
    scrim = DarkScrim,
)

@Composable
fun NuttyNestTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    /** 设置页的「减弱动效」开关，与系统级判断取或 */
    reduceMotion: Boolean = false,
    content: @Composable () -> Unit,
) {
    val systemReducesMotion = rememberSystemReducesMotion()

    CompositionLocalProvider(
        LocalDarkTheme provides darkTheme,
        LocalSpacing provides Spacing(),
        LocalElevation provides if (darkTheme) DarkElevation else LightElevation,
        LocalCategoryColors provides if (darkTheme) DarkCategoryColors else LightCategoryColors,
        LocalMotion provides NuttyMotion(reduced = reduceMotion || systemReducesMotion),
    ) {
        MaterialTheme(
            colorScheme = if (darkTheme) NuttyDarkColorScheme else NuttyLightColorScheme,
            typography = NuttyTypography,
            shapes = NuttyShapes,
            content = content,
        )
    }
}

/**
 * §9.3：系统把动画时长调成 0（开发者选项或无障碍设置）或开着省电模式时，
 * 装饰性动效整体关掉。
 */
@Composable
private fun rememberSystemReducesMotion(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        val animatorScale = Settings.Global.getFloat(
            context.contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            1f,
        )
        val powerSaving = context.getSystemService<PowerManager>()?.isPowerSaveMode == true
        animatorScale == 0f || powerSaving
    }
}

/**
 * M3 没有间距、暖色投影、动效这三类 token，补在这里。
 * 用法与 MaterialTheme 一致：NuttyTheme.spacing.l、NuttyTheme.motion.bouncy()。
 */
/**
 * 深浅色不能用 isSystemInDarkTheme() 判断 —— 设置页可以强制指定主题，
 * 那种情况下系统值和实际生效的值会不一致。组件一律读这个。
 */
val LocalDarkTheme = staticCompositionLocalOf { false }

object NuttyTheme {
    val isDark: Boolean
        @Composable @ReadOnlyComposable get() = LocalDarkTheme.current

    val spacing: Spacing
        @Composable @ReadOnlyComposable get() = LocalSpacing.current

    val elevation: NuttyElevation
        @Composable @ReadOnlyComposable get() = LocalElevation.current

    val category: CategoryColors
        @Composable @ReadOnlyComposable get() = LocalCategoryColors.current

    val motion: NuttyMotion
        @Composable @ReadOnlyComposable get() = LocalMotion.current
}
