package com.nuttynest.storage.navigation

import android.content.Intent
import android.provider.Settings
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntOffset
import androidx.lifecycle.compose.dropUnlessResumed
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.ui.NavDisplay
import com.nuttynest.storage.core.designsystem.theme.NuttyTheme
import com.nuttynest.storage.feature.burrow.BurrowScreen
import com.nuttynest.storage.feature.burrow.HollowScreen
import com.nuttynest.storage.feature.nest.GranaryScreen
import com.nuttynest.storage.feature.nest.NestScreen
import com.nuttynest.storage.feature.pantry.PantryScreen
import com.nuttynest.storage.feature.pantry.CategoryScreen
import com.nuttynest.storage.feature.pantry.BrowseScreen
import com.nuttynest.storage.feature.pantry.SearchScreen
import com.nuttynest.storage.feature.pantry.MoveTargetScreen
import com.nuttynest.storage.feature.prototype.PrototypeScreen
import com.nuttynest.storage.feature.nest.ScanningScreen
import com.nuttynest.storage.feature.nest.ResultScreen
import com.nuttynest.storage.feature.tidy.BigFilesScreen
import com.nuttynest.storage.feature.tidy.DuplicateScreen
import com.nuttynest.storage.feature.tidy.TidyScreen
import com.nuttynest.storage.feature.tidy.ApkScreen
import com.nuttynest.storage.feature.tidy.HibernateScreen
import com.nuttynest.storage.feature.tidy.EmptyShellScreen
import com.nuttynest.storage.feature.tidy.DownloadScreen
import com.nuttynest.storage.feature.tidy.SimilarScreen
import com.nuttynest.storage.feature.insights.PicksScreen
import com.nuttynest.storage.feature.insights.TrendScreen
import com.nuttynest.storage.feature.insights.AppUsageScreen
import com.nuttynest.storage.feature.insights.ArchiveScreen
import com.nuttynest.storage.feature.burrow.SecretScreen
import com.nuttynest.storage.feature.burrow.PermissionScreen
import com.nuttynest.storage.feature.burrow.OnboardScreen
import com.nuttynest.storage.domain.model.FileCategory
import com.nuttynest.storage.domain.model.TransferMode
import com.nuttynest.storage.core.designsystem.theme.CategoryKey as UiCategoryKey

/**
 * 应用外壳：NavDisplay 渲染当前 Tab 的栈顶，底部导航由各页面自己经
 * [com.nuttynest.storage.core.designsystem.component.AppScaffold] 的 bottomNav 槽渲染。
 *
 * 导航栏刻意不放在外壳这一层。§6.8 要求批量操作栏升起时导航被盖住，
 * 放外面就永远盖不住；而且明细页（P-05 / P-12 进入多选前）与顶层页要不要显示导航
 * 本来就不一样，交给页面判断最直接。
 */
@Composable
fun NuttyAppShell(
    modifier: Modifier = Modifier,
    /** 截图脚本用的直达目的地，正常启动传 null，见 [navKeyForScreenId] */
    startDestination: NuttyNavKey? = null,
    screenshotVariant: String? = null,
) {
    val backStack = rememberTopLevelBackStack(startDestination)

    LaunchedEffect(startDestination) {
        val destination = startDestination ?: return@LaunchedEffect
        if (backStack.backStack.lastOrNull() != destination) {
            backStack.resetToDestination(destination)
        }
    }

    Surface(modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        NuttyNavDisplay(backStack, screenshotVariant)
    }
}

@Composable
private fun NuttyNavDisplay(backStack: TopLevelBackStack, screenshotVariant: String?) {
    val context = LocalContext.current
    val motion = NuttyTheme.motion
    // §9.1 页面转场 320ms FastOutSlowIn：前进右滑入 + 淡入，后退反向
    val transitionMillis = if (motion.reduced) 0 else motion.transitionMs
    val spec = tween<Float>(transitionMillis, easing = FastOutSlowInEasing)
    val offsetSpec = tween<IntOffset>(transitionMillis, easing = FastOutSlowInEasing)

    // 高亮取栈顶页面的归属 Tab，不是当前 Tab：从首页点进巨型松果时，
    // 高亮的仍应是「整理」，与 web 原型逐屏写死的 active 一致
    val nav: @Composable () -> Unit = {
        NuttyBottomNav(
            selected = backStack.backStack.last().ownerTab,
            onSelect = { backStack.switchTopLevel(it) },
        )
    }
    val open: (String) -> Unit = { id -> navKeyForScreenId(id)?.let(backStack::push) }

    NavDisplay(
        backStack = backStack.backStack,
        onBack = {
            // 首次引导必须显式“跳过/完成”后持久化，系统返回不能绕过它。
            if (backStack.backStack.lastOrNull() != OnboardKey) backStack.pop()
        },
        transitionSpec = {
            // 切 Tab 只做淡入淡出。横向滑动是「进入下一层」的语义，
            // 用在平级的 Tab 切换上会让人误以为有层级关系
            if (backStack.lastChangeWasTabSwitch) {
                fadeIn(spec) togetherWith fadeOut(spec)
            } else {
                (slideInHorizontally(offsetSpec) { it } + fadeIn(spec)) togetherWith
                    (slideOutHorizontally(offsetSpec) { -it / 4 } + fadeOut(spec))
            }
        },
        popTransitionSpec = {
            if (backStack.lastChangeWasTabSwitch) {
                fadeIn(spec) togetherWith fadeOut(spec)
            } else {
                (slideInHorizontally(offsetSpec) { -it / 4 } + fadeIn(spec)) togetherWith
                    (slideOutHorizontally(offsetSpec) { it } + fadeOut(spec))
            }
        },
        predictivePopTransitionSpec = {
            (slideInHorizontally(offsetSpec) { -it / 4 } + fadeIn(spec)) togetherWith
                (slideOutHorizontally(offsetSpec) { it } + fadeOut(spec))
        },
        entryProvider = entryProvider {
            entry<NestKey> {
                NestScreen(
                    onOpenGranary = dropUnlessResumed { backStack.push(GranaryKey) },
                    onOpenBigFiles = dropUnlessResumed { backStack.push(BigFilesKey) },
                    onOpenDuplicate = dropUnlessResumed { backStack.push(DuplicateKey) },
                    onOpenSimilar = dropUnlessResumed { backStack.push(SimilarKey) },
                    onOpenHibernate = dropUnlessResumed { backStack.push(HibernateKey) },
                    onOpenApk = dropUnlessResumed { backStack.push(ApkKey) },
                    onOpenDownload = dropUnlessResumed { backStack.push(DownloadKey) },
                    onOpenScanning = dropUnlessResumed { backStack.push(ScanningKey) },
                    onOpenPermission = dropUnlessResumed { backStack.push(PermissionKey()) },
                    bottomNav = nav,
                )
            }
            entry<TidyKey> {
                TidyScreen(
                    onOpenBigFiles = dropUnlessResumed { backStack.push(BigFilesKey) },
                    onOpenDuplicate = dropUnlessResumed { backStack.push(DuplicateKey) },
                    onOpen = open,
                    bottomNav = nav,
                )
            }
            entry<PantryKey> {
                PantryScreen(
                    onOpen = open,
                    onOpenCategory = { category -> backStack.push(CategoryKey(category.name)) },
                    bottomNav = nav,
                )
            }
            entry<BurrowKey> { BurrowScreen(onOpen = open, bottomNav = nav) }

            entry<GranaryKey> {
                GranaryScreen(
                    onBack = dropUnlessResumed { backStack.pop() },
                    onScan = dropUnlessResumed { backStack.push(ScanningKey) },
                    onOpenCategory = { category ->
                        backStack.push(
                            CategoryKey(
                                when (category) {
                                    UiCategoryKey.DOC -> FileCategory.DOCUMENT.name
                                    else -> category.name
                                },
                            ),
                        )
                    },
                    bottomNav = nav,
                )
            }
            entry<BigFilesKey> {
                BigFilesScreen(
                    onBack = dropUnlessResumed { backStack.pop() },
                    bottomNav = nav,
                    variant = screenshotVariant,
                    onMove = { backStack.push(MoveTargetKey(it, TransferMode.MOVE.name)) },
                    onCopy = { backStack.push(MoveTargetKey(it, TransferMode.COPY.name)) },
                )
            }
            entry<DuplicateKey> {
                DuplicateScreen(onBack = dropUnlessResumed { backStack.pop() }, variant = screenshotVariant, bottomNav = nav)
            }

            entry<ScanningKey> {
                ScanningScreen(
                    onBack = { backStack.pop() },
                    onDone = { backStack.replaceTop(ResultKey) },
                    variant = screenshotVariant,
                )
            }
            entry<ResultKey> { ResultScreen({ backStack.pop() }, screenshotVariant) }
            entry<CategoryKey> { key ->
                CategoryScreen(
                    onBack = { backStack.pop() },
                    category = FileCategory.entries.firstOrNull { it.name == key.category }
                        ?: FileCategory.IMAGE,
                    variant = screenshotVariant,
                    bottomNav = nav,
                    onMove = { backStack.push(MoveTargetKey(it, TransferMode.MOVE.name)) },
                    onCopy = { backStack.push(MoveTargetKey(it, TransferMode.COPY.name)) },
                )
            }
            entry<BrowseKey> {
                BrowseScreen(
                    { backStack.pop() },
                    variant = screenshotVariant,
                    bottomNav = nav,
                    onMove = { backStack.push(MoveTargetKey(it, TransferMode.MOVE.name)) },
                    onCopy = { backStack.push(MoveTargetKey(it, TransferMode.COPY.name)) },
                )
            }
            entry<SearchKey> {
                SearchScreen(
                    { backStack.pop() },
                    variant = screenshotVariant,
                    bottomNav = nav,
                    onMove = { backStack.push(MoveTargetKey(it, TransferMode.MOVE.name)) },
                    onCopy = { backStack.push(MoveTargetKey(it, TransferMode.COPY.name)) },
                )
            }
            entry<MoveTargetKey> { key ->
                MoveTargetScreen(
                    onBack = { backStack.pop() },
                    sourceIds = key.sourceIds,
                    mode = TransferMode.entries.firstOrNull { it.name == key.mode } ?: TransferMode.MOVE,
                    onFinished = { backStack.pop() },
                    variant = screenshotVariant,
                )
            }
            entry<ApkKey> { ApkScreen({ backStack.pop() }, variant = screenshotVariant, bottomNav = nav) }
            entry<HibernateKey> {
                HibernateScreen(
                    onBack = { backStack.pop() },
                    onOpenPermission = {
                        context.startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
                    },
                    variant = screenshotVariant,
                    bottomNav = nav,
                )
            }
            entry<SimilarKey> { SimilarScreen({ backStack.pop() }, variant = screenshotVariant, bottomNav = nav) }
            entry<EmptyKey> { EmptyShellScreen({ backStack.pop() }, variant = screenshotVariant, bottomNav = nav) }
            entry<DownloadKey> { DownloadScreen({ backStack.pop() }, variant = screenshotVariant, bottomNav = nav) }
            entry<HollowKey> { HollowScreen({ backStack.pop() }, variant = screenshotVariant, bottomNav = nav) }
            entry<PicksKey> {
                PicksScreen(
                    onBack = { backStack.pop() },
                    onOpen = open,
                    variant = screenshotVariant,
                    bottomNav = nav,
                )
            }
            entry<TrendKey> { TrendScreen({ backStack.pop() }, bottomNav = nav) }
            entry<AppUsageKey> { AppUsageScreen({ backStack.pop() }, variant = screenshotVariant, bottomNav = nav) }
            entry<ArchiveKey> { ArchiveScreen({ backStack.pop() }, variant = screenshotVariant, bottomNav = nav) }
            entry<SecretKey> { SecretScreen({ backStack.pop() }, variant = screenshotVariant) }
            entry<PermissionKey> { key ->
                PermissionScreen(
                    onBack = { backStack.pop() },
                    variant = screenshotVariant,
                    onboarding = key.onboarding,
                    onOnboardingDone = { backStack.resetTo(NestKey) },
                )
            }
            entry<OnboardKey> {
                OnboardScreen(
                    onDone = { backStack.resetTo(NestKey) },
                    onRequestPermission = { backStack.push(PermissionKey(onboarding = true)) },
                    forceVisible = screenshotVariant != null,
                )
            }
        },
    )
}
