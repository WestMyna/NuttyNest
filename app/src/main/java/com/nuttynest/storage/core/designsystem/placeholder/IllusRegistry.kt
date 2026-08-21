package com.nuttynest.storage.core.designsystem.placeholder

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap

/**
 * 36 张插画的登记表，与 docs/UI_DESIGN.md §8「功能与松鼠情景映射表」逐行对应。
 *
 * [scene] 就是「小松在做什么」，占位块会用它做无障碍描述，
 * 这样即使真图没到位，也知道这个位置该出现什么画面。
 *
 * 数据抄自 web 原型的 src/components/asset/illusRegistry.ts，两端保持同步。
 */
@Immutable
data class IllusDef(
    /** §8 表里的「小松在做什么」 */
    val scene: String,
    val sceneEn: String,
    /** 占位底色，取自品牌色或分类色，让不同功能一眼可分 */
    val tint: Color,
    /** 道具提示，取 [icons] 里的图标名 */
    val prop: String = "ic_nut",
)

private fun illus(scene: String, sceneEn: String, tint: Long, prop: String = "ic_nut") =
    IllusDef(scene, sceneEn, Color(tint), prop)

val illustrations: Map<String, IllusDef> = mapOf(

    /* ---------- 功能情景插画 F-01 ~ F-21 ---------- */
    "il_func_bigfile" to illus("抱起比自己还大的巨型松果，腿在抖", "Hauling a nut bigger than himself", 0xFFFFD9AE, "ic_nut"),
    "il_func_image" to illus("抱着拍立得，相纸从下方吐出", "Hugging an instant camera", 0xFFF6A9A0, "ic_cat_image"),
    "il_func_video" to illus("抱爆米花桶，戴 3D 眼镜看小屏幕", "Popcorn bucket and 3D glasses", 0xFF7EC2E8, "ic_cat_video"),
    "il_func_audio" to illus("戴大耳机闭眼摇头哼歌", "Humming in big headphones", 0xFFB9A7E0, "ic_cat_audio"),
    "il_func_doc" to illus("戴圆框眼镜，抱着一摞书", "Round glasses and a stack of books", 0xFF8FC98A, "ic_cat_doc"),
    "il_func_pantry" to illus("打开一格木抽屉探头往里看", "Peeking into a wooden drawer", 0xFFEFA26A, "ic_folder"),
    "il_func_search" to illus("一手放大镜一手展开地图", "Magnifier in one paw, map in the other", 0xFF7EC2E8, "ic_search"),
    "il_func_delete" to illus("拿扫帚把落叶扫进树洞口", "Sweeping leaves into the hollow", 0xFFF6C453, "ic_hollow"),
    "il_func_delete_v2" to illus("拿扫帚把落叶扫进树洞口", "Sweeping leaves into the hollow", 0xFFF6C453, "ic_hollow"),
    "il_func_move" to illus("推着装满松果的小推车", "Pushing a cart full of nuts", 0xFFFFD9AE, "ic_move"),
    "il_func_copy" to illus("举起松果，旁边变出第二颗", "One nut becomes two", 0xFFFFD9AE, "ic_copy"),
    "il_func_apk" to illus("抱着系蝴蝶结的礼物盒好奇张望", "Holding a ribboned gift box", 0xFFF6C453, "ic_cat_apk"),
    "il_func_hibernate" to illus("裹着被子在树叶床上睡觉", "Asleep under a leaf blanket", 0xFFB9A7E0, "ic_badge_sleep"),
    "il_func_duplicate" to illus("两手各举一颗一模一样的松果，挠头", "Two identical nuts, one puzzled squirrel", 0xFFDCF0FA, "ic_copy"),
    "il_func_duplicate_v2" to illus("两手各举一颗一模一样的松果，挠头", "Two identical nuts, one puzzled squirrel", 0xFFDCF0FA, "ic_copy"),
    "il_func_apk_opened_v3" to illus("探头查看已经拆开的蓝色礼物盒", "Peeking into an opened blue gift box", 0xFFFFD9AE, "ic_cat_apk"),
    "il_func_similar" to illus("用放大镜对比两颗几乎一样的松果", "Comparing two near-identical nuts", 0xFFF6A9A0, "ic_search"),
    "il_func_empty" to illus("摇晃空壳松果，掉出几缕灰尘", "Shaking a hollow shell", 0xFFD8CBBA, "ic_nut"),
    "il_func_download" to illus("站在堆成小山的快递纸箱前叉腰", "Standing before a pile of parcels", 0xFFEFA26A, "ic_cat_apk"),
    "il_func_hollow" to illus("趴在树洞口往里探头，尾巴翘在外面", "Peering into the tree hollow", 0xFFB98A63, "ic_hollow"),
    "il_func_suggest" to illus("戴尖顶魔法帽，举起亮着的小灯泡", "Wizard hat and a glowing bulb", 0xFFF6C453, "ic_badge_crown"),
    "il_func_suggest_v2" to illus("戴尖顶魔法帽，举起亮着的小灯泡", "Wizard hat and a glowing bulb", 0xFFF6C453, "ic_badge_crown"),
    "il_func_trend" to illus("站在上升的折线图末端举小旗", "Flag planted atop a rising chart", 0xFF8FC98A, "ic_sort"),
    "il_func_appusage" to illus("指着一块切开的圆形蛋糕（饼图）", "Pointing at a sliced pie", 0xFFB98A63, "ic_cat_app"),
    "il_func_archive" to illus("把松果塞进束口袋并拉紧绳子", "Cinching a sack full of nuts", 0xFFEFA26A, "ic_cat_archive"),

    /* ---------- 场景插画 S-01 ~ S-04 ---------- */
    "il_scene_scan" to illus("举着放大镜踮脚四处张望", "Tiptoeing around with a magnifier", 0xFFDCF0FA, "ic_search"),
    "il_scene_granary" to illus("站在装满松果的粮仓前清点", "Counting nuts at the granary", 0xFFFFD9AE, "ic_nut"),
    "il_scene_secret" to illus("站在挂锁树洞前，食指比在嘴前嘘", "Shushing before a locked hollow", 0xFF8B5E3C, "ic_folder_lock"),
    "il_scene_permission" to illus("站在关着的门前礼貌地敲门", "Politely knocking on a door", 0xFFF0E0CE, "ic_folder_lock"),

    /* ---------- 空态插画 E-01 ~ E-07 ---------- */
    "il_empty_search" to illus("举着放大镜看一张空白地图，头顶问号", "A magnifier over a blank map", 0xFFDCF0FA, "ic_search"),
    "il_empty_folder" to illus("拉开一个空抽屉，里面只有一片落叶", "An empty drawer with one leaf", 0xFFF6EADA, "ic_folder"),
    "il_empty_all_clean" to illus("双手叉腰站在整齐的小窝里，闪光", "Hands on hips in a tidy nest", 0xFF8FC98A, "ic_badge_safe"),
    "il_empty_hollow" to illus("探头看空空的树洞，耸肩", "Shrugging at an empty hollow", 0xFFB98A63, "ic_hollow"),
    "il_empty_error" to illus("摔了个屁股蹲，头顶转圈星星", "Fallen over, stars spinning", 0xFFF6A9A0, "ic_refresh"),
    "il_empty_nut" to illus("摊开双手，掌心只有一颗小得可怜的松果", "One tiny nut in open paws", 0xFFFFD9AE, "ic_nut"),
    "il_empty_box" to illus("坐在叠好的空纸箱里挠头", "Sitting in stacked empty boxes", 0xFFEFA26A, "ic_cat_apk"),

    /* ---------- 大插画与引导 B-01 ~ B-04 ---------- */
    "il_scene_celebrate" to illus("在干净的小窝里躺着打滚，飘落叶与星星", "Rolling happily in a clean nest", 0xFFFFD9AE, "ic_badge_safe"),
    "il_onboard_1" to illus("站在树屋小窝门口挥手打招呼", "Waving at the treehouse door", 0xFFDCF0FA, "ic_nav_nest_filled"),
    "il_onboard_2" to illus("把不同松果分别放进有标签的抽屉", "Sorting nuts into labelled drawers", 0xFFFFD9AE, "ic_nav_pantry_filled"),
    "il_onboard_3" to illus("抱着一堆分类好的松果满足地笑", "Beaming with an armful of nuts", 0xFFF6A9A0, "ic_nut"),
)

val illusNames: List<String> = illustrations.keys.toList()

/**
 * 小松剪影，viewBox 0 0 100 100，逐条抄自 web NutIllus.vue 的内联 SVG。
 *
 * 毛色四个变量在浅深两套主题下取值不同，见 [NuttySkin]。
 */
internal fun nuttySilhouette(skin: NuttySkin): List<VecShape> = listOf(
    // 尾巴：大而蓬松，占画面右侧，§2.2 一致性红线要求尾巴始终可见
    VecShape.P(
        "M74 78c14-4 20-18 16-32C86 32 74 26 64 30c-8 3-11 11-8 17 2 5 8 7 12 4",
        VecPaint(fill = Ink.Fixed(skin.furLight), stroke = Ink.Fixed(skin.ink), strokeWidth = 4f),
    ),
    // 身体
    VecShape.P(
        "M50 88c-14 0-23-9-23-22 0-12 9-21 23-21s23 9 23 21c0 13-9 22-23 22Z",
        VecPaint(fill = Ink.Fixed(skin.fur), stroke = Ink.Fixed(skin.ink), strokeWidth = 4f, cap = StrokeCap.Butt),
    ),
    // 肚皮
    VecShape.E(50f, 72f, 12f, 13f, VecPaint(fill = Ink.Fixed(skin.belly), stroke = null)),
    // 耳朵簇毛
    VecShape.P(
        "M34 26c-4-7-3-13 1-14 4-1 8 3 9 9M66 26c4-7 3-13-1-14-4-1-8 3-9 9",
        VecPaint(fill = Ink.Fixed(skin.fur), stroke = Ink.Fixed(skin.ink), strokeWidth = 4f),
    ),
    // 头
    VecShape.P(
        "M50 52c-12 0-20-8-20-19s8-19 20-19 20 8 20 19-8 19-20 19Z",
        VecPaint(fill = Ink.Fixed(skin.fur), stroke = Ink.Fixed(skin.ink), strokeWidth = 4f, cap = StrokeCap.Butt),
    ),
    // 眼睛与鼻子，E-01 开心表情
    VecShape.C(42f, 31f, 3.4f, VecPaint(fill = Ink.Fixed(skin.ink), stroke = null)),
    VecShape.C(58f, 31f, 3.4f, VecPaint(fill = Ink.Fixed(skin.ink), stroke = null)),
    VecShape.C(43.2f, 29.8f, 1.2f, VecPaint(fill = Ink.Fixed(Color.White), stroke = null)),
    VecShape.C(59.2f, 29.8f, 1.2f, VecPaint(fill = Ink.Fixed(Color.White), stroke = null)),
    VecShape.P(
        "M50 37.5a2.6 2.6 0 0 1-2.6-2.6h5.2A2.6 2.6 0 0 1 50 37.5Z",
        VecPaint(fill = Ink.Fixed(skin.ink), stroke = null),
    ),
    // 腮红
    VecShape.E(35f, 37f, 4f, 2.6f, VecPaint(fill = Ink.Fixed(Color(0xFFF6A9A0)), stroke = null, alpha = 0.75f)),
    VecShape.E(65f, 37f, 4f, 2.6f, VecPaint(fill = Ink.Fixed(Color(0xFFF6A9A0)), stroke = null, alpha = 0.75f)),
)

/**
 * 剪影的四个配色变量。深色版不是反色，而是按 ASSET_SPEC §4.3 的
 * 「饱和度 ×0.74、亮度 ×0.96」派生，注意是降亮度不是提亮。
 */
@Immutable
internal data class NuttySkin(
    val fur: Color,
    val furLight: Color,
    val belly: Color,
    val ink: Color,
)

internal val LightSkin = NuttySkin(
    fur = Color(0xFFE8A35C),
    furLight = Color(0xFFF6C68F),
    belly = Color(0xFFFFF1DD),
    ink = Color(0xFF5B3B26),
)

internal val DarkSkin = NuttySkin(
    fur = Color(0xFFD39C64),
    furLight = Color(0xFFE6BE90),
    belly = Color(0xFFF8E8D1),
    ink = Color(0xFFDFD5CD),
)

internal const val ILLUS_VIEW_BOX = 100f
