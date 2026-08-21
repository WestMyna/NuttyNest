package com.nuttynest.storage.domain.model

data class InstalledAppUsage(
    val packageName: String,
    val label: String,
    val iconPath: String?,
    val appBytes: Long,
    val dataBytes: Long,
    val cacheBytes: Long,
    val lastUsedMillis: Long,
    val firstInstalledMillis: Long,
) {
    val totalBytes: Long get() = appBytes + dataBytes + cacheBytes
}

data class AppUsageSnapshot(
    val hasUsageAccess: Boolean,
    val apps: List<InstalledAppUsage>,
) {
    val totalBytes: Long get() = apps.sumOf { it.totalBytes }
    val appBytes: Long get() = apps.sumOf { it.appBytes }
    val dataBytes: Long get() = apps.sumOf { it.dataBytes }
    val cacheBytes: Long get() = apps.sumOf { it.cacheBytes }
}
