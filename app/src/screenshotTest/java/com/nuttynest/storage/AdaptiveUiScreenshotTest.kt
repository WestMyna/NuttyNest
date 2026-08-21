package com.nuttynest.storage

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.android.tools.screenshot.PreviewTest
import com.nuttynest.storage.core.designsystem.component.NutListHeight
import com.nuttynest.storage.core.designsystem.component.NutListItem
import com.nuttynest.storage.core.designsystem.component.biz.BulkActionBar
import com.nuttynest.storage.core.designsystem.component.biz.PageIntro
import com.nuttynest.storage.core.designsystem.component.biz.SuggestCard
import com.nuttynest.storage.core.designsystem.component.chart.TrendChart
import com.nuttynest.storage.core.designsystem.theme.NuttyNestTheme
import com.nuttynest.storage.core.designsystem.theme.NuttyType
import androidx.compose.material3.Text

@PreviewTest
@Preview(
    name = "320dp English 1.3x",
    widthDp = 320,
    heightDp = 720,
    fontScale = 1.3f,
    locale = "en",
    showBackground = true,
)
@Composable
fun NarrowLongTextBoundaryPreview() {
    NuttyNestTheme(darkTheme = false, reduceMotion = true) {
        Column(
            Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            PageIntro(
                illus = "il_func_suggest",
                title = "A carefully selected suggestion with a very long localized title",
                sub = "Long supporting copy must wrap without being clipped.",
            )
            SuggestCard(
                illus = "il_func_apk",
                title = "Unused installation packages are taking up space",
                desc = "Review them safely before cleaning.",
                primaryText = "Review now",
                secondaryText = "Storage details",
                onPrimary = {},
                onSecondary = {},
                modifier = Modifier.padding(horizontal = 16.dp),
            )
            NutListItem(
                height = NutListHeight.Thumb,
                selectable = true,
                selected = true,
                onToggle = {},
            ) {
                Text(
                    "A very long application or document name that must remain readable.zip",
                    style = NuttyType.t1,
                )
                Text("1.28 GB · Internal storage / Download", style = NuttyType.c1)
            }
            BulkActionBar(
                count = 24,
                sizeText = "12.8 GB",
                onSelectAll = {},
                onDelete = {},
                onMove = {},
                onCopy = {},
                onMore = {},
            )
        }
    }
}

@PreviewTest
@Preview(
    name = "360dp Chinese chart",
    widthDp = 360,
    heightDp = 640,
    fontScale = 1.3f,
    locale = "zh-rCN",
    showBackground = true,
)
@Composable
fun ChartAndWrappingBoundaryPreview() {
    NuttyNestTheme(darkTheme = false, reduceMotion = true) {
        Column(
            Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text("近三个月的储存空间变化趋势", style = NuttyType.h2)
            TrendChart(
                values = listOf(46f, 51f, 49f, 58f, 66f, 73f),
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.primary,
            )
            PageIntro(
                illus = "il_func_appusage",
                title = "应用占用、数据与缓存信息在大字号下完整展示",
                sub = "图例、数值和辅助说明不得互相遮挡。",
            )
        }
    }
}

@PreviewTest
@Preview(
    name = "360dp short suggestion card",
    widthDp = 360,
    heightDp = 300,
    locale = "zh-rCN",
    showBackground = true,
)
@Composable
fun ShortSuggestionCardBoundaryPreview() {
    NuttyNestTheme(darkTheme = false, reduceMotion = true) {
        Column(
            Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)
                .padding(vertical = 16.dp),
        ) {
            SuggestCard(
                illus = "il_func_apk",
                title = "发现安装包",
                desc = "可以安全整理",
                primaryText = "去看看",
                secondaryText = "储藏室",
                onPrimary = {},
                onSecondary = {},
                modifier = Modifier.padding(horizontal = 16.dp),
            )
        }
    }
}

@PreviewTest
@Preview(
    name = "360dp English suggestion 1.15x",
    widthDp = 360,
    heightDp = 440,
    fontScale = 1.15f,
    locale = "en",
    showBackground = true,
)
@Composable
fun LargeSuggestionCardBoundaryPreview() {
    NuttyNestTheme(darkTheme = false, reduceMotion = true) {
        Column(
            Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)
                .padding(vertical = 16.dp),
        ) {
            SuggestCard(
                illus = "il_func_apk",
                title = "Found downloaded installer packages",
                desc = "Review every package before tidying it up.",
                primaryText = "I'll look first",
                secondaryText = "Storage details",
                onPrimary = {},
                onSecondary = {},
                modifier = Modifier.padding(horizontal = 16.dp),
            )
        }
    }
}
