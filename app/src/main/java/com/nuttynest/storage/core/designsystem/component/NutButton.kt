package com.nuttynest.storage.core.designsystem.component

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nuttynest.storage.core.common.currentLocale
import com.nuttynest.storage.core.designsystem.placeholder.NutIcon
import com.nuttynest.storage.core.designsystem.theme.NutOrangeDeep
import com.nuttynest.storage.core.designsystem.theme.NuttyTheme
import com.nuttynest.storage.core.designsystem.theme.NuttyType

/**
 * §6.1 按钮。所有按钮一律胶囊形，这是本产品的形状识别符（§5.2）。
 *
 * | 类型      | 高度 | 说明                                                        |
 * | primary   | 52dp | 填充 primary，按下缩放 0.97 + NutOrangeDeep，每屏最多 1 个    |
 * | secondary | 48dp | 1.5dp outline 描边，文字 PineBrown                           |
 * | text      | 40dp | 无底                                                        |
 * | danger    | 52dp | 填充 SoftClay，仅不可逆操作                                   |
 * | pill      | 32dp | 卡片/列表内的行内小胶囊，水平内边距 14dp                       |
 * | icon      | 44dp | 触控区 44×44，图标 24dp                                       |
 * | fab       | 56dp | 圆形，L2 阴影                                                 |
 */
enum class NutButtonVariant { Primary, Secondary, Text, Danger, Pill, Icon, Fab }

@Composable
fun NutButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    variant: NutButtonVariant = NutButtonVariant.Primary,
    /** 撑满可用宽度 */
    block: Boolean = false,
    enabled: Boolean = true,
    /** 主按钮可选带一个 20dp 的小松果前缀（§6.1） */
    nut: Boolean = false,
    /** icon / fab 变体的图标名 */
    icon: String? = null,
    label: String? = null,
    contentDescription: String? = null,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val motion = NuttyTheme.motion
    val scheme = MaterialTheme.colorScheme

    val pressScale = when (variant) {
        NutButtonVariant.Icon -> 0.90f
        NutButtonVariant.Fab -> 0.94f
        else -> 0.97f
    }
    val scale by animateFloatAsState(
        targetValue = if (pressed) pressScale else 1f,
        animationSpec = motion.micro(),
        label = "btn-scale",
    )

    val container = when (variant) {
        NutButtonVariant.Primary -> if (pressed) NutOrangeDeep else scheme.primary
        NutButtonVariant.Danger -> scheme.error
        NutButtonVariant.Fab -> scheme.primary
        else -> Color.Transparent
    }
    val animatedContainer by animateColorAsState(container, motion.micro(), label = "btn-bg")

    val content = when (variant) {
        NutButtonVariant.Primary, NutButtonVariant.Fab -> scheme.onPrimary
        NutButtonVariant.Danger -> scheme.onError
        NutButtonVariant.Secondary, NutButtonVariant.Pill -> scheme.secondary
        NutButtonVariant.Text -> scheme.primary
        NutButtonVariant.Icon -> scheme.onSurface
    }

    val border = when (variant) {
        NutButtonVariant.Secondary, NutButtonVariant.Pill ->
            BorderStroke(1.5.dp, if (pressed) scheme.primary else scheme.outline)
        else -> null
    }

    var shell = modifier
        .scale(scale)
        .alpha(if (enabled) 1f else 0.4f)

    shell = when (variant) {
        NutButtonVariant.Icon -> shell.size(44.dp)
        NutButtonVariant.Fab -> shell.size(56.dp).shadow(NuttyTheme.elevation.level2, CircleShape)
        NutButtonVariant.Primary, NutButtonVariant.Danger ->
            shell.heightIn(min = 52.dp).defaultMinSize(minWidth = 160.dp)
        NutButtonVariant.Secondary -> shell.heightIn(min = 48.dp)
        NutButtonVariant.Pill -> shell.heightIn(min = 32.dp)
        NutButtonVariant.Text -> shell.heightIn(min = 40.dp)
    }
    if (block) shell = shell.fillMaxWidth()

    shell = shell
        .clip(CircleShape)
        .background(animatedContainer)
        .let { if (border != null) it.border(border, CircleShape) else it }
        .clickable(
            interactionSource = interaction,
            indication = null,
            enabled = enabled,
            role = Role.Button,
            onClickLabel = contentDescription,
            onClick = onClick,
        )

    val horizontal = when (variant) {
        NutButtonVariant.Primary, NutButtonVariant.Danger, NutButtonVariant.Secondary ->
            NuttyTheme.spacing.xl
        NutButtonVariant.Pill -> 14.dp
        NutButtonVariant.Text -> NuttyTheme.spacing.m
        else -> 0.dp
    }
    val vertical = when (variant) {
        NutButtonVariant.Primary, NutButtonVariant.Danger -> 10.dp
        NutButtonVariant.Secondary, NutButtonVariant.Text -> 8.dp
        NutButtonVariant.Pill -> 5.dp
        else -> 0.dp
    }

    Row(
        modifier = shell.padding(horizontal = horizontal, vertical = vertical),
        horizontalArrangement = Arrangement.spacedBy(NuttyTheme.spacing.s, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CompositionLocalProvider(LocalContentColor provides content) {
            if (nut) NutIcon("ic_nut", size = 20.dp)
            if (icon != null) NutIcon(icon, size = 24.dp, contentDescription = contentDescription)
            if (label != null) ButtonLabel(label, variant, content)
        }
    }
}

/**
 * §12.4：主按钮文字超长先降到 14sp，再超则两行居中，不截断。
 * 英文本身就长一档，所以直接按语言判断，不做运行时测量。
 */
@Composable
private fun ButtonLabel(label: String, variant: NutButtonVariant, color: Color) {
    val english = currentLocale().language == "en"
    val shrink = english &&
        (variant == NutButtonVariant.Primary || variant == NutButtonVariant.Danger)

    Text(
        text = label,
        style = NuttyType.t1.copy(
            fontSize = when {
                variant == NutButtonVariant.Pill -> 13.sp
                shrink -> 14.sp
                else -> 16.sp
            },
            lineHeight = if (variant == NutButtonVariant.Pill) 18.sp else 20.sp,
        ),
        color = color,
        textAlign = TextAlign.Center,
        maxLines = 2,
    )
}

/**
 * 给没有独立 [NutButton] 包装的文字可点击区域添加按压缩放反馈（§9.1 微交互 120ms）。
 *
 * 用法：`Modifier.pressClickable(onClick = { ... })` 代替裸 `.clickable { ... }`。
 * 内部创建 [MutableInteractionSource] 并驱动 0.96 缩放，与 NutButton pill 变体一致。
 */
@Composable
fun Modifier.pressClickable(
    enabled: Boolean = true,
    onClick: () -> Unit,
): Modifier {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.96f else 1f,
        animationSpec = NuttyTheme.motion.micro(),
        label = "press-scale",
    )
    return this
        .scale(scale)
        .clickable(
            interactionSource = interaction,
            indication = null,
            enabled = enabled,
            onClick = onClick,
        )
}
