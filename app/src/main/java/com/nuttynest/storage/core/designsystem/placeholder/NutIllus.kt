package com.nuttynest.storage.core.designsystem.placeholder

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nuttynest.storage.R
import com.nuttynest.storage.core.common.currentLocale
import com.nuttynest.storage.core.designsystem.theme.NuttyTheme

/**
 * 插画渲染器，对应 web 的 NutIllus.vue。
 *
 * 真图未到位时画一只小松剪影 + 道具徽章 + 资产名，保证尺寸精确、构图重心正确，
 * 真图落地时可以直接照这个位置摆进去。
 *
 * §8.1：同一张插画在 40dp 到 280dp 之间复用，所以占位在 40dp 下也要可辨识，
 * 小尺寸时自动隐藏道具徽章与文字标签，只留剪影。
 *
 * @param breathe §9.2 空态插画上下浮动 3dp，3s 循环
 */
@Composable
fun NutIllus(
    name: String,
    modifier: Modifier = Modifier,
    size: Dp = 96.dp,
    breathe: Boolean = false,
) {
    val def = illustrations[name]

    val raster = when (name) {
        "il_func_suggest_v2" -> R.drawable.il_func_suggest_v2
        "il_func_suggest" -> R.drawable.il_func_suggest_v2
        "il_func_apk_opened_v3" -> R.drawable.il_func_apk_opened_v3
        "il_func_delete_v2" -> R.drawable.il_func_delete_v2
        "il_func_delete" -> R.drawable.il_func_delete_v2
        "il_func_duplicate_v2" -> R.drawable.il_func_duplicate_v2
        "il_func_duplicate" -> R.drawable.il_func_duplicate_v2
        "il_func_similar" -> R.drawable.il_func_similar
        "il_func_hibernate" -> R.drawable.il_func_hibernate
        "il_func_apk" -> R.drawable.il_func_apk
        "il_scene_granary" -> R.drawable.il_scene_granary
        "il_func_bigfile" -> R.drawable.il_func_bigfile
        "il_func_image" -> R.drawable.il_func_image
        "il_func_video" -> R.drawable.il_func_video
        "il_func_audio" -> R.drawable.il_func_audio
        "il_func_doc" -> R.drawable.il_func_doc
        "il_func_pantry" -> R.drawable.il_func_pantry
        "il_func_search" -> R.drawable.il_func_search
        "il_func_move" -> R.drawable.il_func_move
        "il_func_copy" -> R.drawable.il_func_copy
        "il_func_hollow" -> R.drawable.il_func_hollow
        "il_func_trend" -> R.drawable.il_func_trend
        "il_func_appusage" -> R.drawable.il_func_appusage
        "il_scene_scan" -> R.drawable.il_scene_scan
        "il_scene_secret" -> R.drawable.il_scene_secret
        "il_scene_permission" -> R.drawable.il_scene_permission
        "il_scene_celebrate" -> R.drawable.il_scene_celebrate
        "il_onboard_1" -> R.drawable.il_onboard_1
        "il_onboard_2" -> R.drawable.il_onboard_2
        "il_onboard_3" -> R.drawable.il_onboard_3
        "il_empty_search" -> R.drawable.il_empty_search
        "il_empty_folder" -> R.drawable.il_empty_folder
        "il_empty_all_clean" -> R.drawable.il_empty_all_clean
        "il_empty_hollow" -> R.drawable.il_empty_hollow
        "il_empty_error" -> R.drawable.il_empty_error
        "il_empty_nut" -> R.drawable.il_empty_nut
        "il_empty_box" -> R.drawable.il_empty_box
        "il_func_download" -> R.drawable.il_func_download
        "il_func_empty" -> R.drawable.il_func_empty
        "il_func_archive" -> R.drawable.il_func_archive
        else -> null
    }
    if (raster != null) {
        val breatheY by rememberBreatheOffset(breathe)
        Image(
            bitmap = themedRasterResource(raster),
            contentDescription = if (currentLocale().language == "en") def?.sceneEn else def?.scene,
            contentScale = ContentScale.Fit,
            modifier = modifier.size(size).graphicsLayer { translationY = breatheY.dp.toPx() },
        )
        return
    }

    if (def == null) {
        MissingAsset(name = name, size = size, corner = 12.dp, fontSize = 9f, modifier = modifier)
        return
    }

    val dark = NuttyTheme.isDark
    val skin = if (dark) DarkSkin else LightSkin
    val surface = MaterialTheme.colorScheme.surface
    val english = currentLocale().language == "en"
    val scene = if (english) def.sceneEn else def.scene

    // 深色下底色渐变不能照搬浅色那套「往白色提亮」，否则占位块在暗底上是一片刺眼亮斑，
    // 改成往 surface 沉，保住色相识别度但压回暗底的亮度区间（与 web tokens.css 同策略）。
    val inner = if (dark) lerp(surface, def.tint, 0.50f) else lerp(def.tint, Color.White, 0.62f)
    val outer = if (dark) lerp(surface, def.tint, 0.32f) else def.tint

    val breatheY by rememberBreatheOffset(breathe)
    val paths = rememberVecPaths(remember(skin) { nuttySilhouette(skin) })

    Box(
        modifier = modifier
            .size(size)
            .graphicsLayer { translationY = breatheY.dp.toPx() }
            .clip(RoundedCornerShape(percent = 24))
            .drawBehind {
                // CSS 是 radial-gradient(circle at 50% 42%, inner 0%, outer 100%)，
                // 默认 farthest-corner，正方形下半径约等于 0.766 倍边长
                drawRect(
                    Brush.radialGradient(
                        colors = listOf(inner, outer),
                        center = Offset(this.size.width * 0.5f, this.size.height * 0.42f),
                        radius = this.size.maxDimension * 0.766f,
                    ),
                )
            }
            .clearAndSetSemantics { contentDescription = scene },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.size(size * 0.78f)) {
            drawVec(paths = paths, viewBox = ILLUS_VIEW_BOX, tint = skin.ink)
        }

        if (size >= 56.dp) PropBadge(prop = def.prop, illusSize = size, dark = dark)
        if (size >= 120.dp) AssetNameLabel(name = name, dark = dark)
    }
}

@Composable
private fun BoxScope.PropBadge(prop: String, illusSize: Dp, dark: Boolean) {
    Box(
        modifier = Modifier
            .align(Alignment.BottomEnd)
            .padding(end = illusSize * 0.06f, bottom = illusSize * 0.08f)
            .clip(CircleShape)
            .background(
                if (dark) Color(0xFF38302B).copy(alpha = 0.85f)
                else Color.White.copy(alpha = 0.82f),
            )
            .padding(illusSize * 0.05f),
        contentAlignment = Alignment.Center,
    ) {
        NutIcon(name = prop, size = illusSize * 0.2f)
    }
}

/** 资产名只在大尺寸下露出，提示这是占位而非终稿 */
@Composable
private fun BoxScope.AssetNameLabel(name: String, dark: Boolean) {
    Text(
        text = name,
        modifier = Modifier
            .align(Alignment.BottomCenter)
            .fillMaxWidth()
            .background(
                if (dark) Color(0xFF2C2421).copy(alpha = 0.60f)
                else Color.White.copy(alpha = 0.66f),
            )
            .padding(top = 2.dp, bottom = 3.dp),
        color = if (dark) Color(0xFFDFD5CD) else Color(0xFF5B3B26),
        fontFamily = FontFamily.Monospace,
        fontSize = 9.sp,
        lineHeight = 12.sp,
        textAlign = TextAlign.Center,
    )
}

/** 返回值单位是 dp，0 表示不浮动 */
@Composable
private fun rememberBreatheOffset(enabled: Boolean): androidx.compose.runtime.State<Float> {
    if (!enabled || NuttyTheme.motion.reduced) {
        return remember { androidx.compose.runtime.mutableFloatStateOf(0f) }
    }
    val transition = rememberInfiniteTransition(label = "illus-breathe")
    return transition.animateFloat(
        initialValue = 0f,
        targetValue = -3f,
        // web 是 3s 一个完整来回，Reverse 模式下单程取一半
        animationSpec = infiniteRepeatable(tween(1500), RepeatMode.Reverse),
        label = "illus-breathe-y",
    )
}
