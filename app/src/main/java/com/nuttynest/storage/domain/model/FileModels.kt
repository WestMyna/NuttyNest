package com.nuttynest.storage.domain.model

/**
 * 业务层文件分类。不能复用 design-system 的 CategoryKey：Domain 不依赖 UI。
 */
enum class FileCategory {
    IMAGE,
    VIDEO,
    AUDIO,
    DOCUMENT,
    APK,
    ARCHIVE,
    APP,
    OTHER,
}

/** 文件来自哪一种访问通道，决定后续打开、删除和移动时使用 File 还是 Uri。 */
enum class StorageOrigin {
    FILE_SYSTEM,
    MEDIA_STORE,
    SAF,
    APP_PRIVATE,
}

data class IndexedFile(
    val id: String,
    val path: String,
    val displayName: String,
    val parentPath: String,
    val sizeBytes: Long,
    val mimeType: String?,
    val category: FileCategory,
    val lastModifiedMillis: Long,
    val volumeId: String,
    val isDirectory: Boolean,
    val contentUri: String?,
    val origin: StorageOrigin,
)

data class CategoryTotal(
    val category: FileCategory,
    val bytes: Long,
    val itemCount: Int,
)

data class StorageSummary(
    val totalBytes: Long,
    val usedBytes: Long,
    val availableBytes: Long,
    val indexedBytes: Long,
    val unreachableBytes: Long,
    val categories: List<CategoryTotal>,
)

data class FileFeatureSummary(
    val bigFileCount: Int = 0,
    val bigFileBytes: Long = 0,
    val apkCount: Int = 0,
    val apkBytes: Long = 0,
    val downloadCount: Int = 0,
    val downloadBytes: Long = 0,
)

sealed interface FileQuery {
    data class Category(
        val category: FileCategory,
        val pathHint: String? = null,
    ) : FileQuery
    data class Root(val directoriesOnly: Boolean = false) : FileQuery
    data class Directory(
        val parentPath: String,
        val directoriesOnly: Boolean = false,
    ) : FileQuery
    data class Search(
        val text: String,
        val category: FileCategory? = null,
    ) : FileQuery
    data class Large(val minimumBytes: Long) : FileQuery
}

enum class ScanState {
    QUEUED,
    RUNNING,
    PAUSED,
    COMPLETED,
    FAILED,
    CANCELLED,
}

data class ScanSession(
    val id: String,
    val state: ScanState,
    val startedAtMillis: Long,
    val updatedAtMillis: Long,
    val discoveredCount: Long,
    val indexedCount: Long,
    val currentLocation: String?,
    val errorMessage: String?,
)
