package com.nuttynest.storage.core.designsystem.component

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.dialog
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.Dp
import com.nuttynest.storage.core.designsystem.placeholder.NutIllus
import com.nuttynest.storage.core.designsystem.theme.InkBrown
import com.nuttynest.storage.core.designsystem.theme.NutOrangeLight
import com.nuttynest.storage.core.designsystem.theme.NuttyTheme
import com.nuttynest.storage.core.designsystem.theme.NuttyType
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

enum class NutEmptyAnim { Breathe, Leaf, Sway, Sparkle }

/** Web NutEmpty.vue：200dp 插画、H2、T2、可选操作，统一 32/32/24dp 内边距。 */
@Composable
fun NutEmpty(
    illus: String,
    title: String,
    modifier: Modifier = Modifier,
    desc: String? = null,
    size: Dp = 200.dp,
    anim: NutEmptyAnim = NutEmptyAnim.Breathe,
    action: (@Composable () -> Unit)? = null,
) {
    Column(
        modifier = modifier.fillMaxWidth().padding(
            start = NuttyTheme.spacing.xxl,
            end = NuttyTheme.spacing.xxl,
            top = NuttyTheme.spacing.xxl,
            bottom = NuttyTheme.spacing.xl,
        ),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        NutIllus(illus, size = size, breathe = anim == NutEmptyAnim.Breathe)
        Spacer(Modifier.height(NuttyTheme.spacing.xl - NuttyTheme.spacing.xs))
        Text(title, style = NuttyType.h2, color = MaterialTheme.colorScheme.onSurface, textAlign = TextAlign.Center)
        if (desc != null) {
            Spacer(Modifier.height(NuttyTheme.spacing.m))
            Text(
                desc,
                style = NuttyType.t2,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.widthIn(max = 232.dp),
            )
        }
        if (action != null) {
            Spacer(Modifier.height(NuttyTheme.spacing.xl - NuttyTheme.spacing.xs))
            action()
        }
    }
}

/**
 * §6.11 确认弹窗。
 *
 * 宽度 screen - 48dp，radius-xl，surface 底。
 * 顶部 80dp 小插画（与操作语义对应），标题 H2 居中，说明 T2 居中最多 3 行。
 * 按钮上下排：主操作在上（胶囊全宽），取消在下（文字按钮）。
 * 不可逆操作：主按钮转 SoftClay，并额外一行 C1 提示。
 *
 * 刻意不用 Compose 的 Dialog —— 它会开新窗口，截图对比时抓不到同一层，
 * 而且 web 侧也是画在设备框内的绝对定位层。页面把它放在 AppScaffold 之后的 Box 里即可。
 *
 * §9.1：遮罩淡入 + 卡片 scale(0.92→1) + fadeIn，退出反向。
 * 与 NutSheet 同样使用自管 visible + AnimatedVisibility，这样退出也能播动画。
 */
@Composable
fun NutDialog(
    title: String,
    confirmText: String,
    cancelText: String,
    onConfirm: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
    illus: String? = null,
    desc: String? = null,
    destructive: Boolean = false,
    warnText: String? = null,
) {
    val scheme = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(28.dp)
    val reduced = NuttyTheme.motion.reduced
    val scope = rememberCoroutineScope()
    var visible by remember { mutableStateOf(false) }
    val enterMillis = if (reduced) 0 else 250
    val exitMillis = if (reduced) 0 else 200

    val dismiss: (action: () -> Unit) -> Unit = { action ->
        if (visible) {
            scope.launch {
                visible = false
                delay(exitMillis.toLong())
                action()
            }
        }
    }

    LaunchedEffect(Unit) { visible = true }
    BackHandler(enabled = visible) { dismiss(onCancel) }

    BoxWithConstraints(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        val dialogMaxHeight = (maxHeight - 48.dp).coerceAtLeast(200.dp)
        AnimatedVisibility(
            visible = visible,
            enter = fadeIn(tween(enterMillis)),
            exit = fadeOut(tween(exitMillis)),
        ) {
            Scrim(onClick = { dismiss(onCancel) })
        }

        AnimatedVisibility(
            visible = visible,
            enter = scaleIn(
                animationSpec = tween(enterMillis),
                initialScale = 0.92f,
            ) + fadeIn(tween(enterMillis)),
            exit = scaleOut(
                animationSpec = tween(exitMillis),
                targetScale = 0.92f,
            ) + fadeOut(tween(exitMillis)),
        ) {
            Column(
                modifier = Modifier
                    .padding(horizontal = 24.dp)
                    .shadow(
                        elevation = NuttyTheme.elevation.level2,
                        shape = shape,
                        ambientColor = NuttyTheme.elevation.shadowColor,
                        spotColor = NuttyTheme.elevation.shadowColor,
                    )
                    .clip(shape)
                    .background(scheme.surface)
                    .cardBorder(shape)
                    .heightIn(max = dialogMaxHeight)
                    .verticalScroll(rememberScrollState())
                    .padding(
                        start = NuttyTheme.spacing.l,
                        end = NuttyTheme.spacing.l,
                        top = NuttyTheme.spacing.xl,
                        bottom = NuttyTheme.spacing.l,
                    )
                    .semantics { dialog() },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(NuttyTheme.spacing.s),
            ) {
                if (illus != null) {
                    NutIllus(illus, size = 80.dp, modifier = Modifier.padding(bottom = 4.dp))
                }
                Text(
                    text = title,
                    style = NuttyType.h2,
                    color = scheme.onSurface,
                    textAlign = TextAlign.Center,
                )
                if (desc != null) {
                    Text(
                        text = desc,
                        style = NuttyType.t2,
                        color = scheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        maxLines = 5,
                        modifier = Modifier.widthIn(max = 240.dp),
                    )
                }
                if (destructive && warnText != null) {
                    Text(
                        text = warnText,
                        style = NuttyType.c1,
                        color = scheme.error,
                        textAlign = TextAlign.Center,
                    )
                }
                NutButton(
                    onClick = { dismiss(onConfirm) },
                    modifier = Modifier.padding(top = NuttyTheme.spacing.s),
                    variant = if (destructive) NutButtonVariant.Danger else NutButtonVariant.Primary,
                    block = true,
                    label = confirmText,
                )
                NutButton(
                    onClick = { dismiss(onCancel) },
                    variant = NutButtonVariant.Text,
                    block = true,
                    label = cancelText,
                )
            }
        }
    }
}

/**
 * §6.11 底部弹层。顶角 radius-xl，顶部 4×32dp 拖拽条。
 * 用于：更多操作菜单、排序选择、文件详情、解压选项。§9.1：280ms 升起 / 220ms 落下。
 */
val LocalNutSheetDismiss = staticCompositionLocalOf<() -> Unit> { {} }

@Composable
fun NutSheet(
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    title: String? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val navInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    val reduced = NuttyTheme.motion.reduced
    val scope = rememberCoroutineScope()
    var visible by remember { mutableStateOf(false) }
    val enterMillis = if (reduced) 0 else 280
    val exitMillis = if (reduced) 0 else 220
    val dismiss: () -> Unit = {
        if (visible) {
            scope.launch {
                visible = false
                delay(exitMillis.toLong())
                onClose()
            }
        }
    }

    LaunchedEffect(Unit) { visible = true }
    BackHandler(enabled = visible, onBack = dismiss)

    BoxWithConstraints(modifier.fillMaxSize()) {
        val maxSheetHeight = maxHeight * SheetMaxHeightFraction
        AnimatedVisibility(
            visible = visible,
            enter = fadeIn(tween(enterMillis)),
            exit = fadeOut(tween(exitMillis)),
        ) {
            Scrim(onClick = dismiss)
        }

        AnimatedVisibility(
            visible = visible,
            modifier = Modifier.align(Alignment.BottomCenter),
            enter = slideInVertically(
                animationSpec = NuttyTheme.motion.sheetIn(),
                initialOffsetY = { it },
            ) + fadeIn(tween(enterMillis)),
            exit = slideOutVertically(
                animationSpec = NuttyTheme.motion.sheetOut(),
                targetOffsetY = { it },
            ) + fadeOut(tween(exitMillis)),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = maxSheetHeight)
                    .cardBorder(shape)
                    .clip(shape)
                    .background(scheme.surface)
                    .padding(top = NuttyTheme.spacing.s)
                    .semantics { dialog() },
            ) {
                Box(
                    Modifier
                        .align(Alignment.CenterHorizontally)
                        .padding(bottom = NuttyTheme.spacing.m)
                        .size(width = 32.dp, height = 4.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(scheme.outline),
                )
                if (title != null) {
                    Text(
                        text = title,
                        style = NuttyType.h2,
                        color = scheme.onSurface,
                        maxLines = 2,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                        modifier = Modifier.padding(
                            start = NuttyTheme.spacing.l,
                            end = NuttyTheme.spacing.l,
                            bottom = NuttyTheme.spacing.m,
                        ),
                    )
                }
                CompositionLocalProvider(LocalNutSheetDismiss provides dismiss) {
                    Column(
                        Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
                        content = content,
                    )
                }
                // §10.3 底部弹层内部 padding 让出手势条
                Spacer(Modifier.height(navInset))
            }
        }
    }
}

private const val SheetMaxHeightFraction = 0.72f

/**
 * §6.13 Snackbar。底部浮起，距底 16dp，胶囊，InkBrown @ 92% 底，白色文字 T2。
 * 右侧文字按钮「撤回」，色 NutOrangeLight。显示 5 秒，带底部细进度条倒计时。
 * 从底部滑入 + 淡入，与 web 的出现行为一致。
 */
@Composable
fun BoxScope.NutSnackbar(
    text: String,
    modifier: Modifier = Modifier,
    actionText: String? = null,
    onAction: (() -> Unit)? = null,
    bottomOffset: androidx.compose.ui.unit.Dp = 16.dp,
    onTimeout: (() -> Unit)? = null,
) {
    val motion = NuttyTheme.motion
    val progress by animateSnackTimer(motion.reduced, onTimeout)
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { visible = true }
    val enterMillis = if (motion.reduced) 0 else 250

    AnimatedVisibility(
        visible = visible,
        modifier = modifier.align(Alignment.BottomCenter),
        enter = slideInVertically(
            animationSpec = tween(enterMillis),
            initialOffsetY = { it },
        ) + fadeIn(tween(enterMillis)),
        exit = fadeOut(tween(0)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = NuttyTheme.spacing.l)
                .padding(bottom = bottomOffset)
                .heightIn(min = 48.dp)
                .clip(CircleShape)
                .background(InkBrown.copy(alpha = 0.92f))
                .drawTimerBar(progress),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = text,
                style = NuttyType.t2,
                color = Color.White,
                modifier = Modifier.weight(1f).padding(start = 20.dp, end = NuttyTheme.spacing.m),
            )
            if (actionText != null) {
                Text(
                    text = actionText,
                    style = NuttyType.t2,
                    fontWeight = FontWeight.SemiBold,
                    color = NutOrangeLight,
                    modifier = Modifier
                        .padding(end = NuttyTheme.spacing.s)
                        .clip(CircleShape)
                        .pressClickable(enabled = onAction != null) { onAction?.invoke() }
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                )
            }
        }
    }
}

@Composable
private fun animateSnackTimer(
    reduced: Boolean,
    onTimeout: (() -> Unit)?,
): androidx.compose.runtime.State<Float> {
    val progress = animateFloatAsState(
        targetValue = if (reduced) 1f else 0f,
        animationSpec = tween(durationMillis = if (reduced) 0 else 5000, easing = LinearEase),
        label = "snack-timer",
    )
    LaunchedEffect(Unit) {
        kotlinx.coroutines.delay(5000)
        onTimeout?.invoke()
    }
    return progress
}

private val LinearEase = LinearEasing

/** 5 秒倒计时细条，2dp 高压在胶囊底边 */
private fun Modifier.drawTimerBar(progress: Float): Modifier = drawWithContent {
    drawContent()
    val barHeight = 2.dp.toPx()
    drawRect(
        color = NutOrangeLight,
        alpha = 0.65f,
        topLeft = Offset(0f, size.height - barHeight),
        size = Size(size.width * progress, barHeight),
    )
}

/** 遮罩。web 用 --c-scrim，深色下是压到极暗的褐色而非纯黑 */
@Composable
private fun Scrim(onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    Box(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.scrim)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick),
    )
}

/** 两个主题都画 1dp 卡片外沿；浅色用 cardHairline，深色用 outline。 */
@Composable
internal fun Modifier.cardBorder(shape: androidx.compose.ui.graphics.Shape): Modifier {
    val width = NuttyTheme.elevation.cardBorderWidth
    return if (width > 0.dp) {
        border(BorderStroke(width, NuttyTheme.elevation.cardBorderColor), shape)
    } else {
        this
    }
}
