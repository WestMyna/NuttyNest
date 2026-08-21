package com.nuttynest.storage

import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.core.os.LocaleListCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nuttynest.storage.core.designsystem.theme.NuttyNestTheme
import com.nuttynest.storage.data.settings.ThemeMode
import com.nuttynest.storage.navigation.NuttyAppShell
import com.nuttynest.storage.navigation.NuttyNavKey
import com.nuttynest.storage.navigation.OnboardKey
import com.nuttynest.storage.navigation.navKeyForScreenId
import dagger.hilt.android.AndroidEntryPoint

/**
 * UI 是纯 Compose，这里继承 AppCompatActivity 只有一个原因：§12.8 的应用内语言切换。
 * AppCompatDelegate 的 per-app locale 要求 delegate 至少被创建过一次，
 * 否则 setApplicationLocales 在任何版本上都是静默空操作。
 * 不要因此在界面里引入任何 AppCompat 视图。
 */
@AndroidEntryPoint
class MainActivity : AppCompatActivity() {

    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        val overrides = ScreenshotOverrides.from(intent)

        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        // 必须在 super.onCreate 之后：AppCompat 要先建出 delegate，
        // 否则 setApplicationLocales 拿不到 context，静默什么都不做
        overrides.applyLocale()

        // §10.3：底部导航自己画到屏幕最底，系统再叠一层半透明保护色会脏掉那条边
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isNavigationBarContrastEnforced = false
        }

        setContent {
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            val darkTheme = overrides.dark ?: when (uiState.settings.themeMode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }
            val systemDensity = LocalDensity.current
            val appDensity = Density(
                density = systemDensity.density,
                fontScale = overrides.fontScale
                    ?: (systemDensity.fontScale * uiState.settings.fontScale.factor).coerceAtMost(1.3f),
            )

            // enableEdgeToEdge() 只在 onCreate 按系统深浅色定了一次系统栏图标颜色。
            // 用户在应用内手动选了与系统相反的主题时要重设，否则状态栏图标会看不见。
            DisposableEffect(darkTheme) {
                enableEdgeToEdge(
                    statusBarStyle = SystemBarStyle.auto(
                        lightScrim = android.graphics.Color.TRANSPARENT,
                        darkScrim = android.graphics.Color.TRANSPARENT,
                    ) { darkTheme },
                    navigationBarStyle = SystemBarStyle.auto(
                        lightScrim = android.graphics.Color.TRANSPARENT,
                        darkScrim = android.graphics.Color.TRANSPARENT,
                    ) { darkTheme },
                )
                onDispose {}
            }

            CompositionLocalProvider(LocalDensity provides appDensity) {
                NuttyNestTheme(
                    darkTheme = darkTheme,
                    reduceMotion = overrides.reduceMotion || uiState.settings.reduceMotion,
                ) {
                    if (uiState.onboardingResolved) {
                        NuttyAppShell(
                            startDestination = overrides.startDestination
                                ?: OnboardKey.takeUnless { uiState.onboardingCompleted },
                            screenshotVariant = overrides.variant,
                        )
                    } else {
                        // DataStore 给出首次启动状态前不创建首页导航栈，避免首页闪现一帧。
                        Surface(
                            modifier = Modifier.fillMaxSize(),
                            color = androidx.compose.material3.MaterialTheme.colorScheme.background,
                        ) {}
                    }
                }
            }
        }
    }
}

/**
 * debug 包的启动参数，只服务于 tools/compare_screens.py：
 * 它要在一次冷启动里锁定「哪一屏 × 深浅 × 语言 × 关动效」，靠点界面既慢又不稳。
 *
 * ```
 * adb shell am start -n com.nuttynest.storage.cn.debug/com.nuttynest.storage.MainActivity \
 *   --es nn_screen P-05 --es nn_theme dark --es nn_lang en \
 *   --es nn_font_scale 1.3 --ez nn_reduce_motion true
 * ```
 *
 * release 包里 [from] 恒返回空值，参数会被完全忽略。
 */
private class ScreenshotOverrides(
    val startDestination: NuttyNavKey?,
    val dark: Boolean?,
    val locale: String?,
    val reduceMotion: Boolean,
    val variant: String?,
    val fontScale: Float?,
) {
    /**
     * 语言必须在 setContent 之前落地。setApplicationLocales 会触发 Activity 重建，
     * 已经是目标语言时就不再写，否则冷启动会陷进重建循环。
     */
    fun applyLocale() {
        val tag = locale ?: return
        if (AppCompatDelegate.getApplicationLocales().toLanguageTags() == tag) return
        AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(tag))
    }

    companion object {
        private val Empty = ScreenshotOverrides(null, null, null, false, null, null)

        fun from(intent: Intent?): ScreenshotOverrides {
            if (!BuildConfig.DEBUG || intent == null) return Empty
            return ScreenshotOverrides(
                startDestination = intent.getStringExtra("nn_screen")?.let(::navKeyForScreenId),
                dark = when (intent.getStringExtra("nn_theme")) {
                    "dark" -> true
                    "light" -> false
                    else -> null
                },
                locale = intent.getStringExtra("nn_lang"),
                reduceMotion = intent.getBooleanExtra("nn_reduce_motion", false),
                variant = intent.getStringExtra("nn_variant"),
                fontScale = intent.getStringExtra("nn_font_scale")
                    ?.toFloatOrNull()
                    ?.coerceIn(0.85f, 1.3f),
            )
        }
    }
}
