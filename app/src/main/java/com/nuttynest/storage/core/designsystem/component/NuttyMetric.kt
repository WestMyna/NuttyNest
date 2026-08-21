package com.nuttynest.storage.core.designsystem.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import com.nuttynest.storage.core.designsystem.theme.NuttyType

/**
 * §4.2 的容量排版：数值与单位分开，数值走 Nunito 的 D1/D2，单位走 T1，基线对齐。
 *
 * 这是 §12.5 两个混排坑的参考实现，后面所有显示容量、数量、百分比的地方都用它：
 * - 拆成两个 Text 各自 alignByBaseline()，不要拼成一个字符串，
 *   否则 Nunito 比苹方高的 x-height 会让数字看上去往上飘
 * - 单位一侧刻意不用 Bold。Nunito ExtraBold 比中文 Bold 视觉更重，
 *   同一行里降一档才平衡
 *
 * 配合 Formatters.formatSizeParts() 使用，它负责按 locale 拆出数值与单位。
 */
@Composable
fun NuttyMetric(
    value: String,
    unit: String,
    modifier: Modifier = Modifier,
    valueStyle: TextStyle = NuttyType.d2,
    valueColor: Color = MaterialTheme.colorScheme.onSurface,
    unitColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            text = value,
            style = valueStyle,
            color = valueColor,
            modifier = Modifier.alignByBaseline(),
        )
        if (unit.isNotEmpty()) {
            Text(
                text = unit,
                style = NuttyType.t1,
                color = unitColor,
                modifier = Modifier.alignByBaseline(),
            )
        }
    }
}
