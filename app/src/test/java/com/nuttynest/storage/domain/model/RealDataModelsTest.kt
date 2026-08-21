package com.nuttynest.storage.domain.model

import org.junit.Assert.assertEquals
import org.junit.Test

class RealDataModelsTest {
    @Test
    fun apkGroups_followProductSafetyRules() {
        assertEquals(ApkGroup.SAFE_TO_REMOVE, archive(ApkStatus.INSTALLED_SAME).group)
        assertEquals(ApkGroup.SAFE_TO_REMOVE, archive(ApkStatus.ARCHIVE_OLDER).group)
        assertEquals(ApkGroup.REVIEW, archive(ApkStatus.ARCHIVE_NEWER).group)
        assertEquals(ApkGroup.REVIEW, archive(ApkStatus.UNKNOWN).group)
        assertEquals(ApkGroup.BROKEN, archive(ApkStatus.BROKEN).group)
    }

    @Test
    fun appUsageSegments_areDisjointWhenSummed() {
        val app = InstalledAppUsage(
            packageName = "example.app",
            label = "Example",
            iconPath = null,
            appBytes = 100,
            dataBytes = 200,
            cacheBytes = 50,
            lastUsedMillis = 0,
            firstInstalledMillis = 0,
        )
        val snapshot = AppUsageSnapshot(true, listOf(app))

        assertEquals(350, app.totalBytes)
        assertEquals(350, snapshot.totalBytes)
        assertEquals(50, snapshot.cacheBytes)
    }

    private fun archive(status: ApkStatus) = ApkArchive(
        fileId = "id",
        sourceName = "sample.apk",
        applicationLabel = "Sample",
        versionName = "1.0",
        versionCode = 1,
        sizeBytes = 1,
        status = status,
        iconPath = null,
        installable = false,
    )
}
