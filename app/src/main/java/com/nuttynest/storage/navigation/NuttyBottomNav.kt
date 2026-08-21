package com.nuttynest.storage.navigation

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.keyframes
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.nuttynest.storage.core.designsystem.placeholder.NutIcon
import com.nuttynest.storage.core.designsystem.theme.NuttyDimens
import com.nuttynest.storage.core.designsystem.theme.NuttyTheme
import com.nuttynest.storage.core.designsystem.theme.NuttyType

/**
 * §6.5 底部导航。
 *
 * 没有用 M3 的 NavigationBar：它固定 80dp 高，且自带药丸形选中指示器，
 * 与文档要求的 64dp + 橙色小圆点冲突，改默认值的成本高于手写。
 * 语义（Role.Tab、selected 状态）手动补齐，TalkBack 表现与 NavigationBar 一致。
 *
 * 高度 64dp + 系统导航栏 inset。它是 [com.nuttynest.storage.core.designsystem.component.AppScaffold]
 * 的浮层槽位，不占内容的流式高度，这样批量操作栏升起时能直接盖住它（§6.8）。
 */
@Composable
fun NuttyBottomNav(
    selected: TopLevelKey,
    onSelect: (TopLevelKey) -> Unit,
    modifier: Modifier = Modifier,
) {
    val navInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    Column(modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface)) {
        HorizontalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outlineVariant)
        Row(Modifier.fillMaxWidth().height(NuttyDimens.bottomNavHeight)) {
            TopLevelKeys.forEach { key ->
                NavItem(
                    key = key,
                    selected = key == selected,
                    onClick = { onSelect(key) },
                    modifier = Modifier.weight(1f),
                )
            }
        }
        Spacer(Modifier.height(navInset))
    }
}

@Composable
private fun NavItem(
    key: TopLevelKey,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val motion = NuttyTheme.motion
    val scheme = MaterialTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val tint by animateColorAsState(
        targetValue = if (selected) scheme.primary else scheme.onSurfaceVariant,
        animationSpec = motion.micro(),
        label = "nav-tint",
    )

    // 选中时图标弹跳 y: 0 → -4dp → 0，与 web 的 @keyframes bnav-hop 对齐
    val hop = remember { Animatable(0f) }
    LaunchedEffect(selected, motion.reduced) {
        hop.snapTo(0f)
        if (selected && !motion.reduced) {
            hop.animateTo(
                targetValue = 0f,
                animationSpec = keyframes {
                    durationMillis = motion.bouncyMs
                    0f at 0
                    -4f at (motion.bouncyMs * 0.4f).toInt()
                    0f at motion.bouncyMs
                },
            )
        }
    }
    val hopPx = with(LocalDensity.current) { hop.value.dp.toPx() }
    val dotScale by animateFloatAsState(
        targetValue = if (selected) 1f else 0.4f,
        animationSpec = motion.bouncy(),
        label = "nav-dot",
    )
    val itemScale by animateFloatAsState(
        targetValue = if (pressed) 0.94f else 1f,
        animationSpec = motion.micro(),
        label = "nav-press",
    )

    Box(
        modifier = modifier
            .fillMaxHeight()
            .selectable(
                selected = selected,
                role = Role.Tab,
                interactionSource = interaction,
                indication = null,
                onClick = onClick,
            ),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().fillMaxHeight().scale(itemScale),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            NutIcon(
                name = if (selected) "${key.iconName}_filled" else key.iconName,
                size = NuttyDimens.bottomNavIcon,
                tint = tint,
                // 标签始终可见，图标再给一遍描述会重复播报
                contentDescription = null,
                modifier = Modifier.graphicsLayer { translationY = hopPx },
            )
            Spacer(Modifier.height(2.dp))
            Text(text = stringResource(key.labelRes), style = NuttyType.c2, color = tint)
        }

        // 选中态下方 4dp 橙点。绝对定位在距底 6dp，不参与上面那列的居中计算，
        // 否则未选中时图标会往上跳一格
        if (selected) {
            Box(
                Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 6.dp)
                    .scale(dotScale)
                    .size(4.dp)
                    .background(scheme.primary, CircleShape),
            )
        }
    }
}
