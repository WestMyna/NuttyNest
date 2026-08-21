package com.nuttynest.storage.core.designsystem.placeholder

import android.content.res.Configuration
import android.graphics.BitmapFactory
import androidx.annotation.DrawableRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import com.nuttynest.storage.core.designsystem.theme.NuttyTheme

/**
 * 从与应用内主题一致的 Resources 读取同名 drawable。
 *
 * 设置页允许在浅色系统中强制应用深色主题，因此不能只依赖系统 uiMode 自动选择
 * drawable-night；否则颜色已经变暗，栅格切图仍会停在浅色版。
 */
@Composable
internal fun themedRasterResource(@DrawableRes resourceId: Int): ImageBitmap {
    val context = LocalContext.current
    val currentConfiguration = LocalConfiguration.current
    val dark = NuttyTheme.isDark
    val themedConfiguration = remember(currentConfiguration, dark) {
        Configuration(currentConfiguration).apply {
            uiMode = (uiMode and Configuration.UI_MODE_NIGHT_MASK.inv()) or if (dark) {
                Configuration.UI_MODE_NIGHT_YES
            } else {
                Configuration.UI_MODE_NIGHT_NO
            }
        }
    }
    return remember(context, resourceId, themedConfiguration) {
        val themedResources = context.createConfigurationContext(themedConfiguration).resources
        requireNotNull(BitmapFactory.decodeResource(themedResources, resourceId)) {
            "Unable to decode raster resource $resourceId"
        }.asImageBitmap()
    }
}
