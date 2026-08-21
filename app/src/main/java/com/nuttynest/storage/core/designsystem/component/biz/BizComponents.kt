package com.nuttynest.storage.core.designsystem.component.biz

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalDensity
import com.nuttynest.storage.core.common.currentLocale
import com.nuttynest.storage.core.designsystem.component.NutCardVariant
import com.nuttynest.storage.core.designsystem.component.NutChip
import com.nuttynest.storage.core.designsystem.component.NuttyCard
import com.nuttynest.storage.core.designsystem.placeholder.NutIcon
import com.nuttynest.storage.core.designsystem.placeholder.NutIllus
import com.nuttynest.storage.core.designsystem.theme.NuttyTheme
import com.nuttynest.storage.core.designsystem.theme.NuttyType
import com.nuttynest.storage.core.designsystem.theme.CategoryKey
import com.nuttynest.storage.core.designsystem.theme.iconName
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.video.VideoFrameDecoder

/** §6.7 Chip 横向滚动排，左右边距 16dp，间距 8dp */
@Composable
fun <T> ChipRow(
    options: List<T>,
    selected: T,
    label: @Composable (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = NuttyTheme.spacing.l),
        horizontalArrangement = Arrangement.spacedBy(NuttyTheme.spacing.s),
    ) {
        options.forEach { option ->
            NutChip(
                label = label(option),
                selected = option == selected,
                onClick = { onSelect(option) },
            )
        }
    }
}

/**
 * 功能页顶部的小松导语，§8.1：功能页顶部插画 48-56dp。
 * 插画 + 主句 T1 + 可选副句 C1，构成「小松在跟你说话」的一致开场。
 */
@Composable
fun PageIntro(
    illus: String,
    title: String,
    modifier: Modifier = Modifier,
    sub: String? = null,
    size: Dp = 48.dp,
    topPadding: Dp = NuttyTheme.spacing.s,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(
                start = NuttyTheme.spacing.l,
                end = NuttyTheme.spacing.l,
                top = topPadding,
                bottom = NuttyTheme.spacing.l,
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(NuttyTheme.spacing.m),
    ) {
        NutIllus(illus, size = size)
        Column(Modifier.weight(1f)) {
            Text(
                title,
                style = NuttyType.t1,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (sub != null) {
                Text(
                    text = sub,
                    style = NuttyType.c1,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/**
 * 缩略图占位。§6.4：缩略图圆角 radius-s，加载中显示下沉底 + 类型图标。
 *
 * 真实文件通过 [model] 进入统一媒体管线；Web/Preview 没有真实媒体时可传 [hue]
 * 绘制柔和占位色块。加载中或解码失败始终保留分类图标，不出现空白缩略图。
 */
@Composable
fun NutThumb(
    modifier: Modifier = Modifier,
    size: Dp = 56.dp,
    hue: Float? = null,
    category: CategoryKey = CategoryKey.IMAGE,
    shape: Shape = RoundedCornerShape(12.dp),
    selected: Boolean = false,
    model: Any? = null,
) {
    val dark = NuttyTheme.isDark
    val scale by animateFloatAsState(
        targetValue = if (selected) 0.92f else 1f,
        animationSpec = NuttyTheme.motion.micro(),
        label = "thumb-scale",
    )

    var box = modifier.scale(scale).size(size)
    if (selected) box = box.border(2.dp, MaterialTheme.colorScheme.primary, shape)
    box = box.clip(shape)

    if (model != null || hue == null) {
        NutMediaPreview(
            model = model,
            category = category,
            modifier = box,
            iconSize = size * 0.45f,
        )
    } else {
        val brush = remember(hue, dark) {
            Brush.linearGradient(
                if (dark) {
                    listOf(hsl(hue, 0.34f, 0.46f), hsl(hue + 24f, 0.30f, 0.38f))
                } else {
                    listOf(hsl(hue, 0.58f, 0.84f), hsl(hue + 24f, 0.52f, 0.74f))
                },
            )
        }
        Box(box.background(brush))
    }
}

/**
 * 文件媒体的统一展示入口。真实内容加载前或失败时保留分类图标：
 * 图片显示采样缩略图，视频强制走首帧解码器，APK 由共享 Fetcher 返回真实应用图标。
 */
@Composable
fun NutMediaPreview(
    model: Any?,
    category: CategoryKey,
    modifier: Modifier = Modifier,
    iconSize: Dp = 28.dp,
    contentDescription: String? = null,
) {
    val context = LocalContext.current
    val imageModel = remember(context, model, category) {
        if (model != null && category == CategoryKey.VIDEO) {
            ImageRequest.Builder(context)
                .data(model)
                // SAF/MediaStore Uri 未必带扩展名，显式指定解码器才能稳定抽到首帧。
                .decoderFactory(VideoFrameDecoder.Factory())
                .build()
        } else {
            model
        }
    }
    Box(
        modifier = modifier.background(MaterialTheme.colorScheme.surfaceVariant),
        contentAlignment = Alignment.Center,
    ) {
        NutIcon(category.iconName, size = iconSize)
        if (imageModel != null) {
            AsyncImage(
                model = imageModel,
                contentDescription = contentDescription,
                contentScale = if (category in setOf(CategoryKey.APK, CategoryKey.APP)) {
                    ContentScale.Fit
                } else {
                    ContentScale.Crop
                },
                modifier = Modifier.matchParentSize(),
            )
        }
    }
}

/** CSS 的 hsl()。Compose 没有现成的，自己转一次 */
internal fun hsl(hueDeg: Float, s: Float, l: Float): Color =
    Color.hsl(((hueDeg % 360f) + 360f) % 360f, s, l)

/**
 * §6.2 建议卡片：暖杏到柔粉的轻渐变、异形插画底座、右侧文案与纵向操作。
 * 卡内按钮 32dp 高，不占用主按钮那 52dp 的配额。
 */
@Composable
fun SuggestCard(
    illus: String,
    title: String,
    desc: String,
    primaryText: String,
    secondaryText: String,
    onPrimary: () -> Unit,
    onSecondary: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    NuttyCard(
        modifier = modifier.fillMaxWidth().heightIn(min = 148.dp),
        variant = NutCardVariant.Suggest,
        contentPadding = 0.dp,
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                // 116dp 插画 + 四边 16dp = 148dp。内容不足时四边留量完全一致，
                // 大字号或长文案超过该高度时仍由内容自然撑开。
                .heightIn(min = 148.dp)
                .background(
                    Brush.linearGradient(
                        if (NuttyTheme.isDark) listOf(scheme.primaryContainer.copy(alpha = .34f), scheme.surface, scheme.tertiaryContainer.copy(alpha = .22f))
                        else listOf(Color(0xFFFFE8D3), scheme.surface, Color(0xFFFFF0EE)),
                    ),
                ),
            // Center any smaller compact layout inside the minimum card height.
            contentAlignment = Alignment.Center,
        ) {
            // The app's Large setting is exactly 1.15x. Switch at the boundary so
            // the illustration yields more room to localized text.
            val compact = maxWidth < 320.dp || LocalDensity.current.fontScale >= 1.15f
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(NuttyTheme.spacing.l),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(if (compact) NuttyTheme.spacing.m else NuttyTheme.spacing.l),
            ) {
            Box(
                modifier = Modifier
                    .width(if (compact) 84.dp else 108.dp)
                    .then(
                        if (compact) {
                            Modifier.height(96.dp)
                        } else {
                            Modifier.height(116.dp)
                        },
                    )
                    .clip(RoundedCornerShape(topStart = 38.dp, topEnd = 38.dp, bottomEnd = 30.dp, bottomStart = 42.dp))
                    .background(
                        Brush.linearGradient(
                            if (NuttyTheme.isDark) listOf(scheme.tertiaryContainer, scheme.primaryContainer.copy(alpha = .66f))
                            else listOf(Color(0xFFDCF0FA), Color(0xFFFFF3DE)),
                        ),
                    ),
                contentAlignment = Alignment.Center,
            ) {
                NutIllus(illus, size = if (compact) 78.dp else 96.dp)
                Text("✦", color = Color(0xFFF6C453), fontSize = 16.sp, modifier = Modifier.align(Alignment.TopEnd).padding(8.dp))
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(NuttyTheme.spacing.xs),
            ) {
                Text(
                    text = title,
                    style = NuttyType.t1,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = desc,
                    style = NuttyType.c1,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                // 两个动作始终独占右栏整行。典型手机上原先并排后每个按钮只有约
                // 80dp，切到“帮我转一圈看看”等状态或英文时必然换行。
                Column(
                    modifier = Modifier.fillMaxWidth().padding(top = NuttyTheme.spacing.s),
                    verticalArrangement = Arrangement.spacedBy(NuttyTheme.spacing.s),
                ) {
                    CompactPill(
                        primaryText,
                        filled = true,
                        modifier = Modifier.fillMaxWidth(),
                        onClick = onPrimary,
                    )
                    CompactPill(
                        secondaryText,
                        filled = false,
                        modifier = Modifier.fillMaxWidth(),
                        onClick = onSecondary,
                    )
                }
            }
            }
        }
    }
}

/** 卡内 / 批量栏里的紧凑胶囊按钮，32dp 高 */
@Composable
private fun CompactPill(
    text: String,
    filled: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.96f else 1f,
        animationSpec = NuttyTheme.motion.micro(),
        label = "pill-scale",
    )

    Box(
        modifier = modifier
            .scale(scale)
            .heightIn(min = 32.dp)
            .clip(CircleShape)
            .then(
                if (filled) {
                    Modifier.background(scheme.primary)
                } else {
                    Modifier.border(1.5.dp, scheme.outline, CircleShape)
                },
            )
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 5.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = NuttyType.c1,
            fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold,
            color = if (filled) scheme.onPrimary else scheme.secondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
        )
    }
}

/**
 * §6.2 功能入口卡片：半宽、高 132dp，左上插画 56dp，下方标题 T1 + 副标题 C1。
 * 宽度由外层 Row 的两个 weight(1f) 等分，组件本身不写死宽度。
 */
@Composable
fun FeatureCard(
    illus: String,
    title: String,
    modifier: Modifier = Modifier,
    sub: String? = null,
    onClick: (() -> Unit)? = null,
) {
    NuttyCard(
        modifier = modifier.fillMaxWidth(),
        variant = NutCardVariant.Entry,
        onClick = onClick,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().weight(1f),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            NutIllus(illus, size = 56.dp)
            Column {
                Text(
                    text = title,
                    style = NuttyType.t1,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (sub != null) {
                    Text(
                        text = sub,
                        style = NuttyType.c1,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}
