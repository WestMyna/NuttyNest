package com.nuttynest.storage.feature.pantry

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.nuttynest.storage.R
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nuttynest.storage.core.designsystem.component.AppScaffold
import com.nuttynest.storage.core.designsystem.component.TopBar
import com.nuttynest.storage.core.designsystem.component.LargeTitle
import com.nuttynest.storage.core.designsystem.component.pressClickable
import com.nuttynest.storage.core.designsystem.component.biz.FeatureCard
import com.nuttynest.storage.core.designsystem.theme.NuttyTheme
import com.nuttynest.storage.core.designsystem.theme.NuttyType
import com.nuttynest.storage.core.designsystem.placeholder.NutIcon
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nuttynest.storage.core.common.currentLocale
import com.nuttynest.storage.core.common.formatSize
import com.nuttynest.storage.core.common.pluralCount
import com.nuttynest.storage.domain.model.FileCategory

/**
 * P-07 储藏室。分类入口、目录浏览、搜索，见 PRD §4.1 F1-03 / F1-04 / F1-05。
 */
@Composable
fun PantryScreen(
    onOpen: (String) -> Unit,
    onOpenCategory: (FileCategory) -> Unit,
    modifier: Modifier = Modifier,
    bottomNav: @Composable () -> Unit = {},
    viewModel: PantryViewModel = hiltViewModel(),
) {
    val storage by viewModel.storage.collectAsStateWithLifecycle()
    val locale = currentLocale()
    AppScaffold(modifier = modifier, overlayTop = true, topBar = { TopBar(title = stringResource(R.string.nav_pantry), large = true) }, bottomNav = bottomNav) {
        LargeTitle(stringResource(R.string.nav_pantry))
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(top = 2.dp, bottom = 8.dp).heightIn(min = 44.dp)
                .background(MaterialTheme.colorScheme.surfaceVariant, CircleShape).pressClickable { onOpen("P-08") }
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            NutIcon("ic_search", size = 20.dp, tint = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                stringResource(R.string.pantry_search_hint),
                style = NuttyType.t2,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Text(stringResource(R.string.pantry_home_sec_type), style = NuttyType.h2, modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp))
        Column(Modifier.fillMaxWidth().padding(top = 6.dp, bottom = NuttyTheme.spacing.m), verticalArrangement = Arrangement.spacedBy(NuttyTheme.spacing.m)) {
            listOf(
                Triple("il_func_image", R.string.cat_image, FileCategory.IMAGE),
                Triple("il_func_video", R.string.cat_video, FileCategory.VIDEO),
                Triple("il_func_audio", R.string.cat_audio, FileCategory.AUDIO),
                Triple("il_func_doc", R.string.cat_doc, FileCategory.DOCUMENT),
                Triple("il_func_archive", R.string.cat_archive, FileCategory.ARCHIVE),
                Triple("il_func_apk", R.string.cat_apk, FileCategory.APK),
            ).chunked(2).forEach { pair ->
                Row(Modifier.fillMaxWidth().padding(horizontal = NuttyTheme.spacing.l), horizontalArrangement = Arrangement.spacedBy(NuttyTheme.spacing.m, Alignment.CenterHorizontally)) {
                    pair.forEach { (illus, title, category) ->
                        val total = storage.categories.firstOrNull { it.category == category }
                        val count = total?.itemCount ?: 0
                        val bytes = total?.bytes ?: 0L
                        FeatureCard(
                            illus,
                            stringResource(title),
                            modifier = Modifier.weight(1f),
                            sub = "${formatSize(bytes, locale)} · ${pluralCount(R.plurals.common_items, count)}",
                            onClick = { onOpenCategory(category) },
                        )
                    }
                }
            }
        }
        Text(stringResource(R.string.pantry_home_sec_other), style = NuttyType.h2, modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp))
        Row(Modifier.fillMaxWidth().padding(horizontal = NuttyTheme.spacing.l), horizontalArrangement = Arrangement.spacedBy(NuttyTheme.spacing.m)) {
            FeatureCard("il_func_pantry", stringResource(R.string.pantry_home_browse), modifier = Modifier.weight(1f), sub = stringResource(R.string.common_internal_storage), onClick = { onOpen("P-07") })
            FeatureCard("il_func_archive", stringResource(R.string.pantry_home_archive), modifier = Modifier.weight(1f), sub = stringResource(R.string.pantry_archive_formats), onClick = { onOpen("P-20") })
        }
    }
}
