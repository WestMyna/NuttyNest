package com.nuttynest.storage.core.designsystem.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/**
 * §3.3 分类色。存储分析、粮仓环、堆叠条、所有图表统一用这一套，
 * 保证同一个分类在任何页面都是同一个颜色。
 *
 * 深色版是手调的，不走公式派生。曾经的「饱和度 −12%、亮度 +8%」规则方向是错的：
 * 暗底上抬亮度只会更晃眼，且同一个公式套在饱和度 36.8% 的 doc 和 82.7% 的 image 上，
 * 一个偏灰一个发光。分类色在图表里靠色相区分就够，不需要高饱和度。理由见 UI_DESIGN §10.1。
 *
 * 数值与 web 原型 styles/tokens.css 逐项对齐。
 *
 * 通过 CompositionLocal 提供，调用处不要自己判断 isSystemInDarkTheme()。
 */
@Immutable
data class CategoryColors(
    val image: Color,
    val video: Color,
    val audio: Color,
    val doc: Color,
    val apk: Color,
    val archive: Color,
    val app: Color,
    /** 「够不着的部分」也用这个色，见 §7 P-04 */
    val other: Color,
) {
    fun of(key: CategoryKey): Color = when (key) {
        CategoryKey.IMAGE -> image
        CategoryKey.VIDEO -> video
        CategoryKey.AUDIO -> audio
        CategoryKey.DOC -> doc
        CategoryKey.APK -> apk
        CategoryKey.ARCHIVE -> archive
        CategoryKey.APP -> app
        CategoryKey.OTHER -> other
    }
}

enum class CategoryKey { IMAGE, VIDEO, AUDIO, DOC, APK, ARCHIVE, APP, OTHER }

/** Asset-registry name for the category icon. */
val CategoryKey.iconName: String
    get() = "ic_cat_" + name.lowercase()

internal val LightCategoryColors = CategoryColors(
    image = Color(0xFFF6A9A0),
    video = Color(0xFF7EC2E8),
    audio = Color(0xFFB9A7E0),
    doc = Color(0xFF8FC98A),
    apk = Color(0xFFF6C453),
    archive = Color(0xFFEFA26A),
    app = Color(0xFFB98A63),
    other = Color(0xFFD8CBBA),
)

/* 色相与浅色版完全一致，只收饱和度（16-55%）与亮度（60-72%），对 surface 落在 4.7-6.4:1 */
internal val DarkCategoryColors = CategoryColors(
    image = Color(0xFFDA938B),
    video = Color(0xFF89B8D1),
    audio = Color(0xFFAE9ED1),
    doc = Color(0xFF8CBF88),
    apk = Color(0xFFD3B369),
    archive = Color(0xFFD5A17B),
    app = Color(0xFFB8967A),
    other = Color(0xFFB2A595),
)

val LocalCategoryColors = staticCompositionLocalOf { LightCategoryColors }
