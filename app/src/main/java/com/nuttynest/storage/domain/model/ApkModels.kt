package com.nuttynest.storage.domain.model

enum class ApkStatus {
    INSTALLED_SAME,
    ARCHIVE_NEWER,
    ARCHIVE_OLDER,
    NOT_INSTALLED,
    BROKEN,
    UNKNOWN,
}

enum class ApkGroup {
    SAFE_TO_REMOVE,
    REVIEW,
    BROKEN,
}

data class ApkArchive(
    val fileId: String,
    val sourceName: String,
    val applicationLabel: String,
    val versionName: String?,
    val versionCode: Long?,
    val sizeBytes: Long,
    val status: ApkStatus,
    val iconPath: String?,
    val installable: Boolean,
) {
    val group: ApkGroup
        get() = when (status) {
            ApkStatus.INSTALLED_SAME, ApkStatus.ARCHIVE_OLDER -> ApkGroup.SAFE_TO_REMOVE
            ApkStatus.BROKEN -> ApkGroup.BROKEN
            ApkStatus.ARCHIVE_NEWER, ApkStatus.NOT_INSTALLED, ApkStatus.UNKNOWN -> ApkGroup.REVIEW
        }
}

data class ApkCatalog(
    val items: List<ApkArchive>,
    val canResolveInstalledPackages: Boolean,
) {
    val totalBytes: Long get() = items.sumOf { it.sizeBytes }
    val safeCount: Int get() = items.count { it.group == ApkGroup.SAFE_TO_REMOVE }
}
