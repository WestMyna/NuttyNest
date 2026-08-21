package com.nuttynest.storage.core.designsystem.component.biz

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.nuttynest.storage.R
import com.nuttynest.storage.core.designsystem.component.NutCheckbox
import com.nuttynest.storage.core.designsystem.placeholder.NutIcon
import com.nuttynest.storage.core.designsystem.theme.NuttyTheme
import com.nuttynest.storage.core.designsystem.theme.NuttyType
import coil3.compose.AsyncImage
import kotlin.math.roundToInt

data class PhotoCell(val id: String, val hue: Float? = null, val model: Any? = null)

/** Web PhotoGrid.vue 对应组件：正方形密排、2dp 间距、长按进入与多选标记。 */
@Composable
fun PhotoGrid(
    photos: List<PhotoCell>,
    modifier: Modifier = Modifier,
    columns: Int = 3,
    selectable: Boolean = false,
    selectMode: Boolean = false,
    selectedIds: Set<String> = emptySet(),
    onOpen: (String) -> Unit = {},
    onLongPress: (String) -> Unit = {},
    onToggle: (String) -> Unit = {},
) {
    val haptic = LocalHapticFeedback.current
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        photos.chunked(columns).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                row.forEach { photo ->
                    val selected = photo.id in selectedIds
                    val interaction = remember(photo.id) { MutableInteractionSource() }
                    val pressed by interaction.collectIsPressedAsState()
                    val scale by animateFloatAsState(
                        targetValue = when {
                            selected -> 0.92f
                            pressed -> 0.98f
                            else -> 1f
                        },
                        animationSpec = NuttyTheme.motion.micro(),
                        label = "photo-press",
                    )
                    val hue = photo.hue
                    val cellBrush = if (hue != null) {
                        photoBrush(hue)
                    } else {
                        androidx.compose.ui.graphics.SolidColor(MaterialTheme.colorScheme.surfaceVariant)
                    }
                    Box(
                        Modifier.weight(1f).aspectRatio(1f).scale(scale)
                            .then(if (selected) Modifier.border(2.dp, MaterialTheme.colorScheme.primary) else Modifier)
                            .background(cellBrush)
                            .combinedClickable(
                                interactionSource = interaction,
                                indication = null,
                                onClick = { if (selectable && selectMode) onToggle(photo.id) else onOpen(photo.id) },
                                onLongClick = {
                                    if (selectable && !selectMode) {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        onLongPress(photo.id)
                                    }
                                },
                            ),
                    ) {
                        if (photo.model != null) {
                            AsyncImage(
                                model = photo.model,
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                        if (selectable && selectMode) {
                            NutCheckbox(
                                checked = selected,
                                onCheckedChange = { onToggle(photo.id) },
                                size = 22.dp,
                                modifier = Modifier.align(Alignment.TopEnd).padding(4.dp),
                            )
                        }
                    }
                }
                repeat(columns - row.size) { Box(Modifier.weight(1f).aspectRatio(1f)) }
            }
        }
    }
}

enum class SwipeAction { Hollow, Restore }

/** Web SwipeRow.vue：左滑最多 72dp，36dp 阈值吸附，释放后回弹。 */
@Composable
fun SwipeRow(
    onAction: () -> Unit,
    modifier: Modifier = Modifier,
    action: SwipeAction = SwipeAction.Hollow,
    disabled: Boolean = false,
    preopened: Boolean = false,
    content: @Composable () -> Unit,
) {
    val actionInteraction = remember { MutableInteractionSource() }
    val actionPressed by actionInteraction.collectIsPressedAsState()
    val actionScale by animateFloatAsState(
        if (actionPressed) 0.96f else 1f,
        NuttyTheme.motion.micro(),
        label = "swipe-action-scale",
    )
    val maxPx = with(LocalDensity.current) { 72.dp.toPx() }
    var target by remember(preopened) { mutableFloatStateOf(if (preopened) -maxPx else 0f) }
    var drag by remember { mutableFloatStateOf(target) }
    val animated by animateFloatAsState(target, NuttyTheme.motion.enter(), label = "swipe-row")
    val offset = if (disabled) 0f else if (drag != target) drag else animated

    Box(modifier.fillMaxWidth().clip(RoundedCornerShape(0.dp))) {
        Column(
            Modifier.align(Alignment.CenterEnd).size(width = 72.dp, height = 72.dp)
                .scale(actionScale)
                .clip(RoundedCornerShape(topStart = 16.dp, bottomStart = 16.dp))
                .background(if (action == SwipeAction.Hollow) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary)
                .combinedClickable(
                    interactionSource = actionInteraction,
                    indication = null,
                    onClick = onAction,
                ),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            NutIcon(if (action == SwipeAction.Hollow) "ic_hollow" else "ic_refresh", size = 22.dp, tint = MaterialTheme.colorScheme.onPrimary)
            Text(
                stringResource(if (action == SwipeAction.Hollow) R.string.common_delete else R.string.common_restore),
                style = NuttyType.c2,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onPrimary,
            )
        }
        Box(
            Modifier.fillMaxWidth().offset { IntOffset(offset.roundToInt(), 0) }
                .background(MaterialTheme.colorScheme.surface)
                .pointerInput(disabled) {
                    if (!disabled) detectHorizontalDragGestures(
                        onHorizontalDrag = { change, amount -> change.consume(); drag = (drag + amount).coerceIn(-maxPx, 0f) },
                        onDragEnd = { target = if (drag <= -maxPx / 2f) -maxPx else 0f; drag = target },
                        onDragCancel = { drag = target },
                    )
                },
        ) { content() }
    }
}

@Composable
private fun photoBrush(hue: Float): Brush {
    val dark = NuttyTheme.isDark
    return remember(hue, dark) {
        val normalizedHue = ((hue % 360f) + 360f) % 360f
        Brush.linearGradient(
            if (dark) listOf(Color.hsl(normalizedHue, .34f, .46f), Color.hsl((normalizedHue + 24f) % 360f, .30f, .38f))
            else listOf(Color.hsl(normalizedHue, .58f, .84f), Color.hsl((normalizedHue + 24f) % 360f, .52f, .74f)),
        )
    }
}
