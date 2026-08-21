package com.nuttynest.storage.data.settings

/**
 * §10.1 深色模式与 §12.8 语言切换的用户偏好。
 *
 * 语言不存 [UserSettings]，而是交给 AppCompatDelegate 的 per-app locale
 * 自己持久化（13+ 落到系统，13 以下落到 AppCompat 的存储），
 * 否则会出现两份状态互相打架。
 */
data class UserSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val fontScale: AppFontScale = AppFontScale.STANDARD,
    /** §9.3 的用户级开关，与系统动画时长为 0 取或 */
    val reduceMotion: Boolean = false,
)

enum class AppFontScale(val factor: Float) {
    SMALL(0.90f),
    STANDARD(1.00f),
    LARGE(1.15f);

    companion object {
        fun fromName(name: String?): AppFontScale =
            entries.firstOrNull { it.name == name } ?: STANDARD
    }
}

enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK;

    companion object {
        fun fromName(name: String?): ThemeMode =
            entries.firstOrNull { it.name == name } ?: SYSTEM
    }
}
