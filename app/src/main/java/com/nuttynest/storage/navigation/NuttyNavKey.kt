package com.nuttynest.storage.navigation

import androidx.annotation.StringRes
import androidx.navigation3.runtime.NavKey
import com.nuttynest.storage.R
import kotlinx.serialization.Serializable

/**
 * 导航目的地。用 @Serializable 是 rememberNavBackStack 的硬要求，
 * 这样回退栈能扛住配置变更与进程死亡。
 *
 * 页面编号沿用 PRD §3.2 的 P-xx，改名时两边要一起改。
 */
@Serializable
sealed interface NuttyNavKey : NavKey

/**
 * §3.1 的四个常驻 Tab。每个 Tab 有自己的回退栈，切 Tab 保留各自历史。
 *
 * [iconName] 指向 ASSET_SPEC §6.1 的资产名，选中态是同名加 `_filled`。
 * 现在由占位层的 Compose 绘制顶着，真图（ic_nav_nest.webp 这类栅格位图）到位后
 * 渲染改成 Image(painterResource(...))，绝对不能用 Icon(tint = ...) ——
 * 那会把彩色松鼠压成单色。深浅两套靠 res/drawable-night-* 同名解析，代码里不判主题。
 */
@Serializable
sealed interface TopLevelKey : NuttyNavKey {
    @get:StringRes
    val labelRes: Int
    val iconName: String
}

/** 小窝 Nest：粮仓总览、一键巡视、小松的建议（P-01） */
@Serializable
data object NestKey : TopLevelKey {
    override val labelRes = R.string.nav_nest
    override val iconName = "ic_nav_nest"
}

/** 整理 Tidy：大文件、重复、相似、APK、不常用 App */
@Serializable
data object TidyKey : TopLevelKey {
    override val labelRes = R.string.nav_tidy
    override val iconName = "ic_nav_tidy"
}

/** 储藏室 Pantry：分类、目录浏览、搜索 */
@Serializable
data object PantryKey : TopLevelKey {
    override val labelRes = R.string.nav_pantry
    override val iconName = "ic_nav_pantry"
}

/** 松鼠洞 Burrow：回收站、隐私空间、趋势、设置 */
@Serializable
data object BurrowKey : TopLevelKey {
    override val labelRes = R.string.nav_burrow
    override val iconName = "ic_nav_burrow"
}

val TopLevelKeys: List<TopLevelKey> = listOf(NestKey, TidyKey, PantryKey, BurrowKey)

/** P-04 存储空间分析 */
@Serializable
data object GranaryKey : NuttyNavKey

/** P-05 巨型松果（大文件） */
@Serializable
data object BigFilesKey : NuttyNavKey

/** P-12 双胞胎松果（重复文件） */
@Serializable
data object DuplicateKey : NuttyNavKey

@Serializable data object ScanningKey : NuttyNavKey
@Serializable data object ResultKey : NuttyNavKey
@Serializable data class CategoryKey(val category: String = "IMAGE") : NuttyNavKey
@Serializable data object BrowseKey : NuttyNavKey
@Serializable data object SearchKey : NuttyNavKey
@Serializable data class MoveTargetKey(
    val sourceIds: List<String> = emptyList(),
    val mode: String = "MOVE",
) : NuttyNavKey
@Serializable data object ApkKey : NuttyNavKey
@Serializable data object HibernateKey : NuttyNavKey
@Serializable data object SimilarKey : NuttyNavKey
@Serializable data object EmptyKey : NuttyNavKey
@Serializable data object DownloadKey : NuttyNavKey
@Serializable data object HollowKey : NuttyNavKey
@Serializable data object PicksKey : NuttyNavKey
@Serializable data object TrendKey : NuttyNavKey
@Serializable data object AppUsageKey : NuttyNavKey
@Serializable data object ArchiveKey : NuttyNavKey
@Serializable data object SecretKey : NuttyNavKey
@Serializable data class PermissionKey(val onboarding: Boolean = false) : NuttyNavKey
@Serializable data object OnboardKey : NuttyNavKey

/**
 * 按 PRD 的页面编号取目的地，给 tools/compare_screens.py 直达某一屏用。
 *
 * 只在 debug 包里被调用（见 MainActivity 的启动参数处理）。放在这里而不是 debug 源集，
 * 是为了让新增页面时能一眼看到编号映射，不至于加了页面忘了登记。
 */
fun navKeyForScreenId(id: String): NuttyNavKey? = when (id.uppercase()) {
    "P-01" -> NestKey
    "P-02" -> ScanningKey
    "P-03" -> ResultKey
    "P-04" -> GranaryKey
    "P-05" -> BigFilesKey
    "P-06" -> CategoryKey()
    "P-07" -> BrowseKey
    "P-08" -> SearchKey
    "P-09" -> MoveTargetKey()
    "P-10" -> ApkKey
    "P-11" -> HibernateKey
    "P-12" -> DuplicateKey
    "P-13" -> SimilarKey
    "P-14" -> EmptyKey
    "P-15" -> DownloadKey
    "P-16" -> HollowKey
    "P-17" -> PicksKey
    "P-18" -> TrendKey
    "P-19" -> AppUsageKey
    "P-20" -> ArchiveKey
    "P-21" -> SecretKey
    "P-22" -> PermissionKey()
    "P-23" -> OnboardKey
    "P-24" -> TidyKey
    "P-25" -> PantryKey
    "P-26" -> BurrowKey
    else -> null
}

/**
 * 明细页归属哪个 Tab。决定底部导航高亮哪一项 ——
 * 从首页点进巨型松果，高亮的仍应是「整理」，与 web 原型逐屏写死的 active 一致。
 */
val NuttyNavKey.ownerTab: TopLevelKey
    get() = when (this) {
        is TopLevelKey -> this
        ScanningKey, ResultKey, GranaryKey, PicksKey -> NestKey
        BigFilesKey, ApkKey, HibernateKey, DuplicateKey, SimilarKey, EmptyKey,
        DownloadKey, AppUsageKey -> TidyKey
        is CategoryKey, BrowseKey, SearchKey, is MoveTargetKey, ArchiveKey -> PantryKey
        HollowKey, TrendKey, SecretKey -> BurrowKey
        is PermissionKey -> if (onboarding) NestKey else BurrowKey
        OnboardKey -> NestKey
    }
