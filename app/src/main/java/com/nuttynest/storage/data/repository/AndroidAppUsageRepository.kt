package com.nuttynest.storage.data.repository

import android.app.AppOpsManager
import android.app.usage.StorageStatsManager
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.os.Process
import android.os.Build
import android.os.storage.StorageManager
import androidx.annotation.RequiresApi
import androidx.core.graphics.drawable.toBitmap
import com.nuttynest.storage.capability.StorageAccessor
import com.nuttynest.storage.di.IoDispatcher
import com.nuttynest.storage.domain.model.AppUsageSnapshot
import com.nuttynest.storage.domain.model.InstalledAppUsage
import com.nuttynest.storage.domain.repository.AppUsageRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.io.FileOutputStream
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext

@Singleton
class AndroidAppUsageRepository @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val storageAccessor: StorageAccessor,
    @param:IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) : AppUsageRepository {
    private val packageManager get() = context.packageManager

    override suspend fun loadSnapshot(): AppUsageSnapshot = withContext(ioDispatcher) {
        if (!hasUsageAccess()) return@withContext AppUsageSnapshot(false, emptyList())

        val now = System.currentTimeMillis()
        val usageByPackage = context.getSystemService(UsageStatsManager::class.java)
            .queryAndAggregateUsageStats(now - USAGE_LOOKBACK_MILLIS, now)
        val apps = visibleApplications().mapNotNull { application ->
            if (!application.enabled || application.packageName == context.packageName || application.isSystemApp()) {
                return@mapNotNull null
            }
            val storage = loadStorage(application) ?: return@mapNotNull null
            val packageInfo = runCatching {
                @Suppress("DEPRECATION")
                packageManager.getPackageInfo(application.packageName, 0)
            }.getOrNull()
            InstalledAppUsage(
                packageName = application.packageName,
                label = runCatching { application.loadLabel(packageManager).toString() }
                    .getOrDefault(application.packageName),
                iconPath = cacheIcon(application),
                appBytes = storage.appBytes,
                dataBytes = storage.dataBytes,
                cacheBytes = storage.cacheBytes,
                lastUsedMillis = usageByPackage[application.packageName]?.lastTimeUsed?.coerceAtLeast(0L) ?: 0L,
                firstInstalledMillis = packageInfo?.firstInstallTime?.coerceAtLeast(0L) ?: 0L,
            )
        }.sortedByDescending(InstalledAppUsage::totalBytes)
        AppUsageSnapshot(true, apps)
    }

    private fun hasUsageAccess(): Boolean {
        val appOps = context.getSystemService(AppOpsManager::class.java)
        @Suppress("DEPRECATION")
        val mode = if (Build.VERSION.SDK_INT >= 29) {
            appOps.unsafeCheckOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.packageName,
            )
        } else {
            appOps.checkOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.packageName,
            )
        }
        return mode == AppOpsManager.MODE_ALLOWED
    }

    private fun loadStorage(application: ApplicationInfo): StorageSegments? =
        if (Build.VERSION.SDK_INT >= 26) {
            loadStorageApi26(application)
        } else {
            // StorageStats does not exist on API 24–25. Keep the feature useful with the
            // installed APK size and truthfully report unavailable data/cache segments as zero.
            StorageSegments(File(application.sourceDir).length().coerceAtLeast(0L), 0L, 0L)
        }

    @RequiresApi(26)
    private fun loadStorageApi26(application: ApplicationInfo): StorageSegments? {
        val manager = context.getSystemService(StorageStatsManager::class.java)
        val stats = runCatching {
            manager.queryStatsForPackage(
                application.storageUuid ?: StorageManager.UUID_DEFAULT,
                application.packageName,
                Process.myUserHandle(),
            )
        }.getOrNull() ?: return null
        return StorageSegments(
            appBytes = stats.appBytes.coerceAtLeast(0L),
            // Android reports cache as part of dataBytes; the UI needs three disjoint segments.
            dataBytes = (stats.dataBytes - stats.cacheBytes).coerceAtLeast(0L),
            cacheBytes = stats.cacheBytes.coerceAtLeast(0L),
        )
    }

    private fun visibleApplications(): List<ApplicationInfo> {
        if (storageAccessor.capabilities.canResolveInstalledPackages) {
            @Suppress("DEPRECATION")
            return packageManager.getInstalledApplications(PackageManager.GET_META_DATA)
        }
        val launcherIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        @Suppress("DEPRECATION")
        return packageManager.queryIntentActivities(launcherIntent, 0)
            .map { it.activityInfo.applicationInfo }
            .distinctBy(ApplicationInfo::packageName)
    }

    private fun ApplicationInfo.isSystemApp(): Boolean =
        flags and ApplicationInfo.FLAG_SYSTEM != 0 || flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP != 0

    private fun cacheIcon(application: ApplicationInfo): String? = runCatching {
        val directory = File(context.cacheDir, "app_icons").apply { mkdirs() }
        val target = File(directory, "${application.packageName.hashCode().toUInt()}.png")
        if (!target.exists()) {
            val drawable = application.loadIcon(packageManager)
            FileOutputStream(target).use { output ->
                drawable.toBitmap(ICON_SIZE_PX, ICON_SIZE_PX).compress(
                    android.graphics.Bitmap.CompressFormat.PNG,
                    100,
                    output,
                )
            }
        }
        target.absolutePath
    }.getOrNull()

    private companion object {
        const val ICON_SIZE_PX = 144
        const val USAGE_LOOKBACK_MILLIS = 365L * 24L * 60L * 60L * 1_000L
    }

    private data class StorageSegments(
        val appBytes: Long,
        val dataBytes: Long,
        val cacheBytes: Long,
    )
}
