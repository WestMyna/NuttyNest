package com.nuttynest.storage.core.designsystem.placeholder

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nuttynest.storage.R

/**
 * 图标渲染器，对应 web 的 NutIcon.vue。
 *
 * 三级兜底：真实位图 → 内联几何 → 缺失块。已经到位的栅格资产优先使用
 * [Image]，尚未切图的图标继续由 [Canvas] 临时承接。
 *
 * 注意：栅格真图不能用 tint 换色（会把整张彩图涂成单色），所以调用处**不要**依赖 tint
 * 来做分类色，分类图标的颜色已经写在 [IconDef.color] 里了。tint 只用于跟随文字色的
 * 通用 UI 图标。
 *
 * @param tint 仅对未声明固定色的图标生效，默认跟随 LocalContentColor
 * @param contentDescription 传 null 表示纯装饰，读屏会跳过
 */
@Composable
fun NutIcon(
    name: String,
    modifier: Modifier = Modifier,
    size: Dp = 24.dp,
    tint: Color? = null,
    contentDescription: String? = null,
) {
    val rasterRes = rasterIconResource(name)
    if (rasterRes != null) {
        Image(
            bitmap = themedRasterResource(rasterRes),
            contentDescription = contentDescription,
            modifier = modifier.size(size),
        )
        return
    }

    val def = icons[name]

    if (def == null) {
        MissingAsset(name = name, size = size, corner = 4.dp, fontSize = 6f, modifier = modifier)
        return
    }

    val resolved = def.color ?: tint ?: LocalContentColor.current
    val paths = rememberVecPaths(def.shapes)

    val semantics = if (contentDescription != null) {
        Modifier.clearAndSetSemantics { this.contentDescription = contentDescription }
    } else {
        Modifier.clearAndSetSemantics { }
    }

    Canvas(modifier.size(size).then(semantics)) {
        drawVec(paths = paths, viewBox = ICON_VIEW_BOX, tint = resolved)
    }
}

private fun rasterIconResource(name: String): Int? = when (name) {
    "ic_nav_nest" -> R.drawable.ic_nav_nest
    "ic_nav_nest_filled" -> R.drawable.ic_nav_nest_filled
    "ic_nav_tidy" -> R.drawable.ic_nav_tidy
    "ic_nav_tidy_filled" -> R.drawable.ic_nav_tidy_filled
    "ic_nav_pantry" -> R.drawable.ic_nav_pantry
    "ic_nav_pantry_filled" -> R.drawable.ic_nav_pantry_filled
    "ic_nav_burrow" -> R.drawable.ic_nav_burrow
    "ic_nav_burrow_filled" -> R.drawable.ic_nav_burrow_filled
    "ic_back" -> R.drawable.ic_back
    "ic_close" -> R.drawable.ic_close
    "ic_search" -> R.drawable.ic_search
    "ic_sort" -> R.drawable.ic_sort
    "ic_filter" -> R.drawable.ic_filter
    "ic_more_vert" -> R.drawable.ic_more_vert
    "ic_grid" -> R.drawable.ic_grid
    "ic_list" -> R.drawable.ic_list
    "ic_check" -> R.drawable.ic_check
    "ic_chevron_right" -> R.drawable.ic_chevron_right
    "ic_expand" -> R.drawable.ic_expand
    "ic_folder" -> R.drawable.ic_folder
    "ic_folder_add" -> R.drawable.ic_folder_add
    "ic_folder_lock" -> R.drawable.ic_folder_lock
    "ic_hollow" -> R.drawable.ic_hollow
    "ic_move" -> R.drawable.ic_move
    "ic_copy" -> R.drawable.ic_copy
    "ic_share" -> R.drawable.ic_share
    "ic_info" -> R.drawable.ic_info
    "ic_refresh" -> R.drawable.ic_refresh
    "ic_cat_image" -> R.drawable.ic_cat_image
    "ic_cat_video" -> R.drawable.ic_cat_video
    "ic_cat_audio" -> R.drawable.ic_cat_audio
    "ic_cat_doc" -> R.drawable.ic_cat_doc
    "ic_cat_apk" -> R.drawable.ic_cat_apk
    "ic_cat_archive" -> R.drawable.ic_cat_archive
    "ic_cat_app" -> R.drawable.ic_cat_app
    "ic_cat_other" -> R.drawable.ic_cat_other
    "ic_badge_crown" -> R.drawable.ic_badge_crown
    "ic_badge_sleep" -> R.drawable.ic_badge_sleep
    "ic_badge_safe" -> R.drawable.ic_badge_safe
    "ic_nut" -> R.drawable.ic_nut
    else -> null
}

internal const val ICON_VIEW_BOX = 24f

/**
 * 三级兜底的最后一级：资源名没登记时画一个红色虚线块并把名字写出来，
 * 开发阶段一眼就能发现拼错的资源名。
 */
@Composable
internal fun MissingAsset(
    name: String,
    size: Dp,
    corner: Dp,
    fontSize: Float,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .size(size)
            .border(1.dp, MaterialTheme.colorScheme.error, RoundedCornerShape(corner)),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = name,
            color = MaterialTheme.colorScheme.error,
            fontSize = fontSize.sp,
            lineHeight = (fontSize + 1f).sp,
            textAlign = TextAlign.Center,
        )
    }
}
