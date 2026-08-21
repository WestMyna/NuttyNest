package com.nuttynest.storage.core.designsystem.component

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.nuttynest.storage.core.designsystem.theme.NuttyDimens
import com.nuttynest.storage.core.designsystem.theme.NuttyTheme
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.collectLatest

@Immutable
data class AppScrollInfo(
    val offsetPx: Int = 0,
    val collapsed: Boolean = false,
    val scrolled: Boolean = false,
    val scrolling: Boolean = false,
    val direction: Int = 0,
    val scrollToTop: () -> Unit = {},
)

val LocalAppScrollInfo = staticCompositionLocalOf { AppScrollInfo() }

/**
 * 页面骨架，对应 web 的 AppScaffold.vue。
 *
 * 四个槽位与 web 一一对应：
 * - [topBar] 吸顶，滚动超过 8dp 后底部渐显 1dp 分割线（§6.6）
 * - [content] 可滚动内容
 * - [bottom] 吸底区（主按钮或普通批量操作栏），与 [bottomNav] 同时存在时排在导航上方
 * - [bottomNav] 底部导航，绝对定位浮在内容之上
 *
 * 弹窗与 Snackbar 不进这里，页面自己用 Box 包一层放在 AppScaffold 之后即可。
 *
 * @param scrolled 传 null 时骨架自己接管垂直滚动并计算；页面用 LazyColumn 时自己算好传进来
 * @param insetTop 内容顶部是否让出状态栏。首页渐变要延伸到状态栏后方，传 false
 * @param insetBottom 无底部导航时，内容底部仍需让出手势条
 */
@Composable
fun AppScaffold(
    modifier: Modifier = Modifier,
    background: Brush? = null,
    insetTop: Boolean = true,
    insetBottom: Boolean = true,
    /** 顶栏覆盖在内容上方且不占布局高度；用于四个 Tab 落地页的大标题。 */
    overlayTop: Boolean = false,
    scrolled: Boolean? = null,
    topBar: (@Composable () -> Unit)? = null,
    bottom: (@Composable () -> Unit)? = null,
    bottomNav: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val density = LocalDensity.current
    val reducedMotion = NuttyTheme.motion.reduced
    val statusBarHeight = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    val ownScroll = rememberScrollState()
    val scope = rememberCoroutineScope()
    var direction by remember { mutableIntStateOf(0) }
    var previousOffset by remember { mutableIntStateOf(0) }
    LaunchedEffect(ownScroll) {
        snapshotFlow { ownScroll.value }.collectLatest { value ->
            direction = value.compareTo(previousOffset)
            previousOffset = value
        }
    }
    val autoScrolled by remember(density) {
        derivedStateOf { ownScroll.value > with(density) { 8.dp.roundToPx() } }
    }
    val showDivider = scrolled ?: autoScrolled
    val collapsed by remember(density) {
        derivedStateOf { ownScroll.value > with(density) { 24.dp.roundToPx() } }
    }
    val scrollInfo = AppScrollInfo(
        offsetPx = ownScroll.value,
        collapsed = collapsed,
        scrolled = showDivider,
        scrolling = ownScroll.isScrollInProgress,
        direction = direction,
        scrollToTop = {
            scope.launch {
                if (reducedMotion) ownScroll.scrollTo(0) else ownScroll.animateScrollTo(0)
            }
        },
    )
    val dividerColor = MaterialTheme.colorScheme.outlineVariant

    val topSlot: @Composable () -> Unit = {
        if (topBar != null) {
            Column(
                Modifier
                    .then(if (overlayTop && showDivider) Modifier.background(MaterialTheme.colorScheme.background) else Modifier)
                    .drawBehind {
                    if (showDivider) {
                        drawRect(
                            color = dividerColor,
                            topLeft = androidx.compose.ui.geometry.Offset(0f, size.height - 1f),
                            size = androidx.compose.ui.geometry.Size(size.width, 1f),
                        )
                    }
                },
            ) {
                if (insetTop) Spacer(Modifier.height(statusBarHeight))
                topBar()
            }
        }
    }

    val bodySlot: @Composable () -> Unit = {
        Column(
            Modifier
                .fillMaxSize()
                // LazyColumn/普通 Column 都不得越过自己的可用高度绘制到底部操作区后面。
                // 这也是吸底按钮不会盖住最后一项的统一保证。
                .clipToBounds()
                .then(if (scrolled == null) Modifier.verticalScroll(ownScroll) else Modifier)
                // 导航是浮层，列表得自己让出高度：§10.3 要求 nav + inset + 16dp
                .padding(
                    bottom = if (bottomNav != null) {
                        NuttyDimens.bottomNavHeight + navInset + NuttyTheme.spacing.l
                    } else {
                        0.dp
                    },
                ),
        ) {
            if (insetTop && (topBar == null || overlayTop)) Spacer(Modifier.height(statusBarHeight))
            content()
            if (insetBottom && bottomNav == null && bottom == null) {
                Spacer(Modifier.height(navInset + NuttyTheme.spacing.l))
            }
        }
    }

    val bottomSlot: @Composable () -> Unit = {
        if (bottom != null) {
            Column {
                bottom()
                // 无应用内导航时，由脚手架统一让出系统导航区。页面不再各自猜 32/44dp。
                if (insetBottom && bottomNav == null) Spacer(Modifier.height(navInset))
            }
        }
    }

    val fill = background ?: SolidColor(MaterialTheme.colorScheme.background)

    CompositionLocalProvider(LocalAppScrollInfo provides scrollInfo) {
        ScaffoldLayout(
            modifier = modifier.fillMaxSize().background(fill),
            topBar = topSlot,
            body = bodySlot,
            bottomNav = bottomNav ?: {},
            bottom = bottomSlot,
            overlayTop = overlayTop,
        )
    }
}

/**
 * 自己排一遍而不是用嵌套 Column + Box，是为了拿到 web 那个层级关系：
 * 导航浮在内容之上，普通吸底操作区排在导航上方，同时真实占掉内容高度。
 * 需要独占底部的显式多选页由页面传入 bottomNav = null，而不是根据有没有数据猜测。
 *
 * 用 Layout(contents = ...) 而不是 SubcomposeLayout，测量只走一遍，没有额外的子组合开销。
 */
@Composable
private fun ScaffoldLayout(
    modifier: Modifier,
    topBar: @Composable () -> Unit,
    body: @Composable () -> Unit,
    bottomNav: @Composable () -> Unit,
    bottom: @Composable () -> Unit,
    overlayTop: Boolean,
) {
    Layout(
        contents = listOf(topBar, body, bottomNav, bottom),
        modifier = modifier,
    ) { (topM, bodyM, navM, bottomM), constraints ->
        val w = constraints.maxWidth
        val h = constraints.maxHeight
        val loose = Constraints(maxWidth = w, minWidth = w)

        val topP = topM.map { it.measure(loose) }
        val bottomP = bottomM.map { it.measure(loose) }
        val navP = navM.map { it.measure(loose) }

        val topH = topP.maxOfOrNull { it.height } ?: 0
        val bottomH = bottomP.maxOfOrNull { it.height } ?: 0
        val navH = navP.maxOfOrNull { it.height } ?: 0
        val bodyH = (h - (if (overlayTop) 0 else topH) - bottomH).coerceAtLeast(0)
        val bodyP = bodyM.map { it.measure(Constraints.fixed(w, bodyH)) }

        layout(w, h) {
            // 摆放顺序即 z 序：内容 → 导航浮层 → 导航上方的吸底区 → 顶栏
            bodyP.forEach { it.place(0, if (overlayTop) 0 else topH) }
            navP.forEach { it.place(0, h - it.height) }
            bottomP.forEach { it.place(0, h - navH - it.height) }
            topP.forEach { it.place(0, 0) }
        }
    }
}

/** 页面左右统一 16dp 边距（§5.1） */
fun Modifier.pageHorizontal(): Modifier = padding(horizontal = NuttyDimens.pageHorizontal)

/**
 * 二级页的标准吸底操作区：16dp 水平、8dp 垂直留白，无投影。
 * 系统手势区由 [AppScaffold] 统一处理，调用页不应再追加固定 bottom padding。
 *
 * @param surface true 时才画 `colorScheme.surface` 底 + 顶部 1dp 分割线。
 *   普通单按钮操作区默认使用页面 background（不是白色 surface），与页面融为一体，
 *   同时遮住其后方仍在滚动的卡片；只有确实表达独立面板层级时才显式传 true。
 */
@Composable
fun BottomActionArea(
    modifier: Modifier = Modifier,
    surface: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    val divider = MaterialTheme.colorScheme.outlineVariant
    Column(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (surface) Modifier
                    .background(MaterialTheme.colorScheme.surface)
                    .drawBehind { drawRect(divider, size = androidx.compose.ui.geometry.Size(size.width, 1f)) }
                else Modifier.background(MaterialTheme.colorScheme.background),
            )
            .padding(horizontal = NuttyDimens.pageHorizontal, vertical = NuttyTheme.spacing.s),
        verticalArrangement = Arrangement.spacedBy(NuttyTheme.spacing.s),
        content = content,
    )
}

/**
 * 二级页唯一的常驻吸底主操作出口。
 *
 * 页面只提供动作、文案和可用状态；52dp 高度、16sp T1 字号、16dp 横向边界、
 * 8dp 上下留白及无白色托底均由设计系统统一，避免各页自行组合后产生规格漂移。
 */
@Composable
fun BottomPrimaryAction(
    onClick: () -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    nut: Boolean = false,
    icon: String? = null,
) {
    BottomActionArea(modifier = modifier) {
        NutButton(
            onClick = onClick,
            block = true,
            enabled = enabled,
            nut = nut,
            icon = icon,
            label = label,
        )
    }
}

internal val ScrollDividerThreshold: Dp = 8.dp

/** LazyColumn 页面判断顶栏分割线的统一口径，与骨架自管滚动时保持一致 */
fun androidx.compose.foundation.lazy.LazyListState.isScrolledPastTop(): Boolean =
    firstVisibleItemIndex > 0 || firstVisibleItemScrollOffset > 8

/** 供 Column 滚动的页面复用 */
fun ScrollState.isScrolledPastTop(): Boolean = value > 8
