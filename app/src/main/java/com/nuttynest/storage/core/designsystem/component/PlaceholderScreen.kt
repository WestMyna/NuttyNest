package com.nuttynest.storage.core.designsystem.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import com.nuttynest.storage.core.designsystem.theme.NuttyDimens
import com.nuttynest.storage.core.designsystem.theme.NuttyTheme
import com.nuttynest.storage.core.designsystem.theme.NuttyType

/**
 * 还没落地的 Tab 占位页。对应功能页做完就替换掉，最终这个文件应该被删掉。
 *
 * 滚动与边到边 inset 都交给 [AppScaffold]，这里只管内容。
 */
@Composable
fun PlaceholderScreen(
    title: String,
    description: String,
    modifier: Modifier = Modifier,
    bottomNav: @Composable () -> Unit = {},
    extra: @Composable () -> Unit = {},
) {
    val spacing = NuttyTheme.spacing
    AppScaffold(modifier = modifier, bottomNav = bottomNav) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = NuttyDimens.pageHorizontal, vertical = spacing.xxl),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(spacing.s),
        ) {
            Text(
                text = title,
                style = NuttyType.h1,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center,
            )
            Text(
                text = description,
                style = NuttyType.t2,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            extra()
        }
    }
}
