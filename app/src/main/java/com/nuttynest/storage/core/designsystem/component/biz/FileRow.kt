package com.nuttynest.storage.core.designsystem.component.biz

import androidx.compose.foundation.layout.Row
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nuttynest.storage.core.common.currentLocale
import com.nuttynest.storage.core.common.formatSize
import com.nuttynest.storage.core.common.Formatters
import com.nuttynest.storage.core.designsystem.component.NutListHeight
import com.nuttynest.storage.core.designsystem.component.NutListItem
import com.nuttynest.storage.core.designsystem.theme.NuttyType
import com.nuttynest.storage.core.designsystem.theme.CategoryKey

data class FileRowData(
    val id: String,
    val name: String,
    val bytes: Long,
    val lastModifiedMillis: Long,
    val path: String,
    val category: CategoryKey,
    val thumbnailModel: Any? = null,
)

/**
 * §6.4 标准文件列表项（80dp 带缩略图）。
 * 主文本文件名 T1、副文本「大小 · 相对时间」C1、第三行路径 C1。
 *
 * §12.4 文件名要保住扩展名，所以拆成「主干 + 扩展名」两段：
 * 主干可收缩并省略，扩展名固定不缩。Compose 没有 middleEllipsize，这是等效做法。
 */
@Composable
fun FileRow(
    file: FileRowData,
    modifier: Modifier = Modifier,
    selectable: Boolean = false,
    selected: Boolean = false,
    showMore: Boolean = false,
    /** 分组卡里的最后一行要传 false，web 靠 `:last-child` 自动隐藏，Compose 得调用方数 */
    divider: Boolean = true,
    onToggle: (() -> Unit)? = null,
    onMore: (() -> Unit)? = null,
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
) {
    val scheme = MaterialTheme.colorScheme
    val locale = currentLocale()
    val dot = file.name.lastIndexOf('.')
    val stem = if (dot > 0) file.name.substring(0, dot) else file.name
    val ext = if (dot > 0) file.name.substring(dot) else ""

    NutListItem(
        modifier = modifier,
        height = NutListHeight.Thumb,
        divider = divider,
        selectable = selectable,
        selected = selected,
        onToggle = onToggle,
        onMore = if (showMore) onMore else null,
        onClick = onClick,
        onLongClick = onLongClick,
        leading = {
            NutThumb(
                size = 56.dp,
                category = file.category,
                model = file.thumbnailModel,
                selected = selected,
            )
        },
    ) {
        Row {
            Text(
                text = stem,
                style = NuttyType.t1,
                color = scheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false),
            )
            if (ext.isNotEmpty()) {
                Text(text = ext, style = NuttyType.t1, color = scheme.onSurface, maxLines = 1)
            }
        }
        Text(
            text = "${formatSize(file.bytes, locale)} · ${Formatters.relativeTime(file.lastModifiedMillis)}",
            style = NuttyType.c1,
            color = scheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = file.path,
            style = NuttyType.c1,
            color = scheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
