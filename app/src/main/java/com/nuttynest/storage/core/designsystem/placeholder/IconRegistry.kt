package com.nuttynest.storage.core.designsystem.placeholder

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin

/**
 * 40 个图标的登记表，名称与 docs/ASSET_SPEC.md §6.1 / §6.2 / §6.3 完全一致。
 *
 * 几何数据逐条抄自 web 原型的 src/components/asset/iconRegistry.ts，两端必须保持同步 ——
 * 改了一边不改另一边，截图比对就会失败。
 *
 * 这是临时占位，见本包 VectorPlaceholder.kt 顶部说明。
 */
@Immutable
data class IconDef(
    val shapes: List<VecShape>,
    /** 固定色图标（分类色、徽标）在此声明，未声明则跟随调用方 tint */
    val color: Color? = null,
    /** 选中态填充图标，深色模式下不做额外处理（UI_DESIGN §10.1） */
    val filled: Boolean = false,
)

/* ---------- 画笔简写，与 web 侧的 S / SF 两个常量一一对应 ---------- */

/** `stroke="currentColor" stroke-width="2.2" 圆头圆角 fill="none"` */
private val S = VecPaint()

/** SVG 省略 linecap/linejoin 时的默认值：平头 + 尖角 */
private fun st(width: Float = 2.2f, ink: Ink = Ink.Current) =
    VecPaint(stroke = ink, strokeWidth = width, cap = StrokeCap.Butt, join = StrokeJoin.Miter)

/** 只填充，不描边 */
private fun fl(ink: Ink = Ink.Current, alpha: Float = 1f) =
    VecPaint(fill = ink, stroke = null, alpha = alpha)

/** 选中态导航图标的填充 + 描边，对应 web 的 SF（stroke-width 2、圆头圆角） */
private fun sf(fill: Color?, stroke: Color) = VecPaint(
    fill = fill?.let(Ink::Fixed),
    stroke = Ink.Fixed(stroke),
    strokeWidth = 2f,
)

private val Ink26 = Color(0xFF5B3B26)
private val Cream = Color(0xFFFFF1DD)
private val OrangeLight = Color(0xFFFFD9AE)
private val Orange = Color(0xFFF0913F)
private val Brown = Color(0xFF8B5E3C)
private val Honey = Color(0xFFF6C453)

val icons: Map<String, IconDef> = mapOf(

    /* ---------- §6.1 底部导航，未选中 outline / 选中 filled 严格同形 ---------- */

    // N-01 树洞造型的小屋，屋顶两侧有松鼠耳朵轮廓
    "ic_nav_nest" to IconDef(
        listOf(
            VecShape.P("M3.4 11.2 12 4.2l8.6 7", S),
            VecShape.P("M5.4 10.2V19a1.4 1.4 0 0 0 1.4 1.4h10.4A1.4 1.4 0 0 0 18.6 19v-8.8", S),
            VecShape.P("M12 20.4v-4.1a2.1 2.1 0 1 1 4.2 0v4.1", S),
            VecShape.P("M6.2 7.4c-.9-1.5-.6-2.9.5-3.2 1-.3 2 .5 2.3 1.9", S),
            VecShape.P("M17.8 7.4c.9-1.5.6-2.9-.5-3.2-1-.3-2 .5-2.3 1.9", S),
        ),
    ),
    "ic_nav_nest_filled" to IconDef(
        filled = true,
        shapes = listOf(
            VecShape.P("M6.2 7.4c-.9-1.5-.6-2.9.5-3.2 1-.3 2 .5 2.3 1.9", sf(OrangeLight, Ink26)),
            VecShape.P("M17.8 7.4c.9-1.5.6-2.9-.5-3.2-1-.3-2 .5-2.3 1.9", sf(OrangeLight, Ink26)),
            VecShape.P(
                "M5.4 10.6 12 4.2l6.6 6.4V19a1.4 1.4 0 0 1-1.4 1.4H6.8A1.4 1.4 0 0 1 5.4 19Z",
                sf(Cream, Ink26),
            ),
            VecShape.P("M3.4 11.2 12 4.2l8.6 7", sf(null, Ink26)),
            VecShape.P("M12 20.4v-4.1a2.1 2.1 0 1 1 4.2 0v4.1Z", sf(Orange, Ink26)),
        ),
    ),

    // N-02 一把小扫帚 + 一片落叶
    "ic_nav_tidy" to IconDef(
        listOf(
            VecShape.P("M14.6 3.6 9.2 9", S),
            VecShape.P("m11.6 6.6-6 6a3 3 0 0 0-.7 3l.5 1.7 6.7-6.7Z", S),
            VecShape.P("m5.4 17.3 5.6-2.4", S),
            VecShape.P("M15.4 15.6c2 0 3.6 1.6 3.6 3.6-2 0-3.6-1.6-3.6-3.6Z", S),
            VecShape.P("M19 19.2c-1.6 1-3.4 1.2-5.2.6", S),
        ),
    ),
    "ic_nav_tidy_filled" to IconDef(
        filled = true,
        shapes = listOf(
            VecShape.P("M14.6 3.6 9.2 9", sf(null, Brown)),
            VecShape.P("m11.6 6.6-6 6a3 3 0 0 0-.7 3l.5 1.7 6.7-6.7Z", sf(Honey, Ink26)),
            VecShape.P("m5.4 17.3 5.6-2.4", sf(null, Ink26)),
            VecShape.P("M15.4 15.6c2 0 3.6 1.6 3.6 3.6-2 0-3.6-1.6-3.6-3.6Z", sf(Orange, Ink26)),
            VecShape.P("M19 19.2c-1.6 1-3.4 1.2-5.2.6", sf(null, Ink26)),
        ),
    ),

    // N-03 三格储物柜，中间一格微微拉开
    "ic_nav_pantry" to IconDef(
        listOf(
            VecShape.R(3.6f, 3.6f, 16.8f, 16.8f, 3f, S),
            VecShape.P("M3.6 9h16.8M3.6 15h16.8", S),
            VecShape.P("M10 6.3h4M10 17.7h4", S),
            VecShape.P("M9.4 12h5.2", S),
        ),
    ),
    "ic_nav_pantry_filled" to IconDef(
        filled = true,
        shapes = listOf(
            VecShape.R(3.6f, 3.6f, 16.8f, 16.8f, 3f, sf(Cream, Ink26)),
            VecShape.P("M3.6 9.2h16.8v5.6H3.6Z", fl(Ink.Fixed(Orange))),
            VecShape.P("M3.6 9h16.8M3.6 15h16.8", sf(null, Ink26)),
            VecShape.P("M10 6.3h4M10 17.7h4", sf(null, Ink26)),
            VecShape.P("M9.4 12h5.2", sf(null, Ink26)),
        ),
    ),

    // N-04 松鼠头部正面剪影（带簇毛耳）
    "ic_nav_burrow" to IconDef(
        listOf(
            VecShape.P("M7.6 7.4C6.4 5.6 6.7 3.7 8 3.3c1.2-.4 2.4.7 2.8 2.3", S),
            VecShape.P("M16.4 7.4c1.2-1.8.9-3.7-.4-4.1-1.2-.4-2.4.7-2.8 2.3", S),
            VecShape.P("M12 20.4c-3.9 0-6.6-2.7-6.6-6.6S8.1 5.6 12 5.6s6.6 2.3 6.6 8.2-2.7 6.6-6.6 6.6Z", S),
            VecShape.P("M9.8 12.4h.01M14.2 12.4h.01", S),
            VecShape.P("M12 15.4c-.7 0-1.2.4-1.2.9s.5.9 1.2.9 1.2-.4 1.2-.9-.5-.9-1.2-.9Z", S),
        ),
    ),
    "ic_nav_burrow_filled" to IconDef(
        filled = true,
        shapes = listOf(
            VecShape.P("M7.6 7.4C6.4 5.6 6.7 3.7 8 3.3c1.2-.4 2.4.7 2.8 2.3", sf(Cream, Ink26)),
            VecShape.P("M16.4 7.4c1.2-1.8.9-3.7-.4-4.1-1.2-.4-2.4.7-2.8 2.3", sf(Cream, Ink26)),
            VecShape.P(
                "M12 20.4c-3.9 0-6.6-2.7-6.6-6.6S8.1 5.6 12 5.6s6.6 2.3 6.6 8.2-2.7 6.6-6.6 6.6Z",
                sf(Orange, Ink26),
            ),
            VecShape.C(9.8f, 12.4f, 1.05f, fl(Ink.Fixed(Ink26))),
            VecShape.C(14.2f, 12.4f, 1.05f, fl(Ink.Fixed(Ink26))),
            VecShape.P(
                "M12 15.2c-.8 0-1.4.5-1.4 1.1s.6 1.1 1.4 1.1 1.4-.5 1.4-1.1-.6-1.1-1.4-1.1Z",
                fl(Ink.Fixed(Ink26)),
            ),
        ),
    ),

    /* ---------- §6.2 通用 UI 图标 U-01 ~ U-20 ---------- */

    "ic_back" to IconDef(listOf(VecShape.P("M15 4.5 7.5 12l7.5 7.5", S))),
    "ic_close" to IconDef(listOf(VecShape.P("M6 6l12 12M18 6 6 18", S))),

    // U-03 放大镜，木柄感：柄比常规粗且带一点弧
    "ic_search" to IconDef(
        listOf(
            VecShape.C(10.6f, 10.6f, 6f, S),
            VecShape.P("m15.2 15.4 4.2 4.2", VecPaint(strokeWidth = 3f, join = StrokeJoin.Miter)),
        ),
    ),
    "ic_sort" to IconDef(
        listOf(VecShape.P("M7 4.6v14M7 4.6 4.2 7.6M7 4.6l2.8 3M17 19.4v-14M17 19.4l2.8-3M17 19.4l-2.8-3", S)),
    ),
    "ic_filter" to IconDef(
        listOf(VecShape.P("M3.8 5.4h16.4l-6.4 7.3v6l-3.6 1.9v-7.9Z", S)),
    ),

    // U-06 三个点直径必须够大，ASSET_SPEC §4.2 特别提示这个最容易糊
    "ic_more_vert" to IconDef(
        listOf(
            VecShape.C(12f, 5.2f, 1.9f, fl()),
            VecShape.C(12f, 12f, 1.9f, fl()),
            VecShape.C(12f, 18.8f, 1.9f, fl()),
        ),
    ),
    "ic_grid" to IconDef(
        listOf(
            VecShape.R(3.8f, 3.8f, 7f, 7f, 2f, S),
            VecShape.R(13.2f, 3.8f, 7f, 7f, 2f, S),
            VecShape.R(3.8f, 13.2f, 7f, 7f, 2f, S),
            VecShape.R(13.2f, 13.2f, 7f, 7f, 2f, S),
        ),
    ),
    "ic_list" to IconDef(
        listOf(
            VecShape.P("M8.6 6h11.6M8.6 12h11.6M8.6 18h11.6", S),
            VecShape.C(4.4f, 6f, 1.5f, fl()),
            VecShape.C(4.4f, 12f, 1.5f, fl()),
            VecShape.C(4.4f, 18f, 1.5f, fl()),
        ),
    ),
    "ic_check" to IconDef(
        listOf(VecShape.P("m4.8 12.6 4.8 4.8 9.6-10.8", VecPaint(strokeWidth = 2.8f))),
    ),
    "ic_chevron_right" to IconDef(listOf(VecShape.P("m9 4.8 7.2 7.2L9 19.2", S))),
    "ic_expand" to IconDef(listOf(VecShape.P("m4.8 9 7.2 7.2L19.2 9", S))),

    // U-12 木质抽屉感，非标准文件夹
    "ic_folder" to IconDef(
        listOf(
            VecShape.P(
                "M3.6 7.4a2 2 0 0 1 2-2h3.3l2 2.4h7.5a2 2 0 0 1 2 2v8.8a2 2 0 0 1-2 2H5.6a2 2 0 0 1-2-2Z",
                S,
            ),
            VecShape.P("M9.6 14.6h4.8", S),
        ),
    ),
    "ic_folder_add" to IconDef(
        listOf(
            VecShape.P(
                "M3.6 7.4a2 2 0 0 1 2-2h3.3l2 2.4h7.5a2 2 0 0 1 2 2v8.8a2 2 0 0 1-2 2H5.6a2 2 0 0 1-2-2Z",
                S,
            ),
            VecShape.P("M12 10.8v5.6M9.2 13.6h5.6", S),
        ),
    ),
    "ic_folder_lock" to IconDef(
        listOf(
            VecShape.P(
                "M3.6 7.4a2 2 0 0 1 2-2h3.3l2 2.4h7.5a2 2 0 0 1 2 2v8.8a2 2 0 0 1-2 2H5.6a2 2 0 0 1-2-2Z",
                S,
            ),
            VecShape.R(9.4f, 13.4f, 5.2f, 4.2f, 1.2f, S),
            VecShape.P("M10.6 13.4v-1.2a1.4 1.4 0 0 1 2.8 0v1.2", S),
        ),
    ),

    // U-15 树洞口造型，全局不出现垃圾桶
    "ic_hollow" to IconDef(
        listOf(
            VecShape.P("M4.4 19.6c0-6.6 3.4-11.4 7.6-11.4s7.6 4.8 7.6 11.4Z", S),
            VecShape.E(12f, 16.4f, 3.2f, 3.2f, S),
            VecShape.P("M12 8.2V4.4", S),
            VecShape.P("M12 6.4c1.6-1.6 3.4-1.8 4.4-1.2-.4 1.4-1.8 2.6-4.4 2.6", S),
        ),
    ),

    // U-16 小推车
    "ic_move" to IconDef(
        listOf(
            VecShape.P("M3.4 4.6h2.4l2.6 9.6h8.8", S),
            VecShape.P("M6.9 7.4h12.7l-1.6 5.2", S),
            VecShape.C(9.6f, 18.4f, 1.8f, S),
            VecShape.C(16.6f, 18.4f, 1.8f, S),
        ),
    ),

    // U-17 两颗重叠松果，不用纸张，强化品牌
    "ic_copy" to IconDef(
        listOf(
            VecShape.P("M9.4 3.6c2.2 0 3.6 2.2 3.6 5.2s-1.4 5.2-3.6 5.2-3.6-2.2-3.6-5.2S7.2 3.6 9.4 3.6Z", S),
            VecShape.P("M6.6 7.4h5.6M6 10.4h6.8", S),
            VecShape.P("M14.6 9.8c2.2 0 3.6 2.2 3.6 5.2s-1.4 5.2-3.6 5.2S11 18 11 15s1.4-5.2 3.6-5.2Z", S),
            VecShape.P("M11.8 13.6h5.6M11.2 16.6H18", S),
        ),
    ),
    "ic_share" to IconDef(
        listOf(
            VecShape.C(17.6f, 5.8f, 2.6f, S),
            VecShape.C(6.4f, 12f, 2.6f, S),
            VecShape.C(17.6f, 18.2f, 2.6f, S),
            VecShape.P("m8.8 10.7 6.4-3.6M8.8 13.3l6.4 3.6", S),
        ),
    ),
    "ic_info" to IconDef(
        listOf(
            VecShape.C(12f, 12f, 8.4f, S),
            VecShape.P("M12 11v5.2", S),
            VecShape.C(12f, 7.9f, 1.3f, fl()),
        ),
    ),
    "ic_refresh" to IconDef(
        listOf(
            VecShape.P("M19.4 12a7.4 7.4 0 1 1-2.4-5.5", S),
            VecShape.P("M19.6 4.4v4.4h-4.4", S),
        ),
    ),

    /* ---------- §6.3 分类与徽标图标 C-01 ~ C-12，各带固定色 ---------- */

    "ic_cat_image" to IconDef(
        color = Color(0xFFF6A9A0),
        shapes = listOf(
            VecShape.R(3.4f, 4.8f, 17.2f, 14.4f, 3.2f, st()),
            VecShape.C(8.6f, 9.8f, 1.8f, fl()),
            VecShape.P("M4.4 17.4 9.6 12l4 4 2.8-2.6 3.4 3.4", S),
        ),
    ),
    "ic_cat_video" to IconDef(
        color = Color(0xFF7EC2E8),
        shapes = listOf(
            VecShape.R(3.4f, 4.8f, 17.2f, 14.4f, 3.6f, st()),
            VecShape.P(
                "M10.2 9.4 15 12l-4.8 2.6Z",
                VecPaint(fill = Ink.Current, strokeWidth = 1.6f, cap = StrokeCap.Butt),
            ),
        ),
    ),
    "ic_cat_audio" to IconDef(
        color = Color(0xFFB9A7E0),
        shapes = listOf(
            VecShape.P("M9.4 16.6V6.2l8-1.6v10.2", S),
            VecShape.E(7.2f, 17f, 2.8f, 2.4f, fl()),
            VecShape.E(15.2f, 15.2f, 2.6f, 2.2f, fl()),
        ),
    ),
    "ic_cat_doc" to IconDef(
        color = Color(0xFF8FC98A),
        shapes = listOf(
            VecShape.P(
                "M5.8 4.6a1.8 1.8 0 0 1 1.8-1.8h5.8l4.8 4.8v11.8a1.8 1.8 0 0 1-1.8 1.8H7.6a1.8 1.8 0 0 1-1.8-1.8Z",
                VecPaint(cap = StrokeCap.Butt),
            ),
            VecShape.P("M13 2.8v5h5", VecPaint(cap = StrokeCap.Butt)),
            VecShape.P("M9 13h6M9 16.4h4", VecPaint(join = StrokeJoin.Miter)),
        ),
    ),
    "ic_cat_apk" to IconDef(
        color = Color(0xFFF6C453),
        shapes = listOf(
            VecShape.R(3.6f, 8.6f, 16.8f, 11.4f, 2.4f, st()),
            VecShape.P("M3.6 13.4h16.8M12 8.6V20", st()),
            VecShape.P(
                "M12 8.6C10.4 6 8.8 4.4 7.4 5.2S7.8 8.6 12 8.6Zm0 0c1.6-2.6 3.2-4.2 4.6-3.4S16.2 8.6 12 8.6Z",
                VecPaint(cap = StrokeCap.Butt),
            ),
        ),
    ),
    "ic_cat_archive" to IconDef(
        color = Color(0xFFEFA26A),
        shapes = listOf(
            VecShape.P(
                "M7 8.4h10l2 6.4a5.6 5.6 0 0 1-5.4 6.2h-3.2A5.6 5.6 0 0 1 5 14.8Z",
                VecPaint(cap = StrokeCap.Butt),
            ),
            VecShape.P("M5.8 8.4c2-1.6 10.4-1.6 12.4 0", VecPaint(join = StrokeJoin.Miter)),
            VecShape.P("M9 5.6c1.6 1.4 4.4 1.4 6 0", VecPaint(join = StrokeJoin.Miter)),
        ),
    ),
    "ic_cat_app" to IconDef(
        color = Color(0xFFB98A63),
        shapes = listOf(
            VecShape.R(4f, 4f, 16f, 16f, 4.6f, st()),
            VecShape.C(9.4f, 10f, 1.5f, fl()),
            VecShape.C(14.6f, 10f, 1.5f, fl()),
            VecShape.P("M9.6 14.6c1.4 1.2 3.4 1.2 4.8 0", VecPaint(join = StrokeJoin.Miter)),
        ),
    ),
    "ic_cat_other" to IconDef(
        color = Color(0xFFD8CBBA),
        shapes = listOf(
            VecShape.C(12f, 12f, 8.4f, st()),
            VecShape.P("M9.6 9.6a2.5 2.5 0 1 1 3.4 2.3c-.7.3-1 .9-1 1.7", VecPaint(join = StrokeJoin.Miter)),
            VecShape.C(12f, 16.6f, 1.3f, fl()),
        ),
    ),
    "ic_badge_crown" to IconDef(
        color = Honey,
        shapes = listOf(
            VecShape.P(
                "M3.6 17.4 5 6.6l4.4 4L12 4.4l2.6 6.2 4.4-4 1.4 10.8Z",
                VecPaint(fill = Ink.Current, stroke = Ink.Fixed(Ink26), strokeWidth = 1.6f, cap = StrokeCap.Butt),
            ),
            VecShape.P(
                "M3.6 17.4h16.8",
                VecPaint(stroke = Ink.Fixed(Ink26), strokeWidth = 1.8f, join = StrokeJoin.Miter),
            ),
        ),
    ),
    "ic_badge_sleep" to IconDef(
        color = Color(0xFFB9A7E0),
        shapes = listOf(
            VecShape.P(
                "M4.4 19.6c0-4.6 3.4-8.2 7.6-8.2s7.6 3.6 7.6 8.2Z",
                VecPaint(fill = Ink.Current, stroke = Ink.Fixed(Ink26), strokeWidth = 1.6f, cap = StrokeCap.Butt),
            ),
            VecShape.P(
                "M12 11.4c1.4-3.4 4-5.4 6.2-4.8",
                VecPaint(stroke = Ink.Fixed(Ink26), strokeWidth = 1.8f, join = StrokeJoin.Miter),
            ),
            VecShape.C(
                18.8f, 6.2f, 1.6f,
                VecPaint(fill = Ink.Current, stroke = Ink.Fixed(Ink26), strokeWidth = 1.4f, cap = StrokeCap.Butt, join = StrokeJoin.Miter),
            ),
        ),
    ),
    "ic_badge_safe" to IconDef(
        color = Color(0xFF8FC98A),
        shapes = listOf(
            VecShape.C(12f, 12f, 9f, fl()),
            VecShape.P("m7.6 12.4 3 3 5.8-6.6", VecPaint(stroke = Ink.Fixed(Color.White), strokeWidth = 2.6f)),
        ),
    ),

    // C-12 松果，通用品牌符号，用于按钮前缀与进度条末端
    "ic_nut" to IconDef(
        color = Brown,
        shapes = listOf(
            VecShape.P(
                "M12 2.8c3.4 0 5.6 3.8 5.6 9.2S15.4 21.2 12 21.2 6.4 17.4 6.4 12 8.6 2.8 12 2.8Z",
                VecPaint(
                    fill = Ink.Fixed(Color(0xFFD9A05B)),
                    stroke = Ink.Current,
                    strokeWidth = 1.8f,
                    cap = StrokeCap.Butt,
                ),
            ),
            VecShape.P(
                "M7 8.6h10M6.5 12h11M7 15.4h10M12 3v18",
                VecPaint(strokeWidth = 1.6f, join = StrokeJoin.Miter),
            ),
        ),
    ),
)

val iconNames: List<String> = icons.keys.toList()
