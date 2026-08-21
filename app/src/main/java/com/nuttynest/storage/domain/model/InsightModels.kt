package com.nuttynest.storage.domain.model

data class StorageSnapshot(
    val epochDay: Long,
    val totalBytes: Long,
    val usedBytes: Long,
    val categoryBytes: Map<FileCategory, Long>,
    val capturedAtMillis: Long,
)

data class SuggestionStat(
    val type: String,
    val shownCount: Int,
    val acceptedCount: Int,
    val ignoredCount: Int,
    val snoozedUntilMillis: Long?,
) {
    val affinity: Double
        get() = (acceptedCount + 0.5) / (acceptedCount + ignoredCount + 1.0)
}

enum class SuggestionAction { SHOWN, ACCEPTED, IGNORED }

enum class StorageSuggestionType {
    APK,
    OLD_DOWNLOADS,
    EMPTY_ITEMS,
    BIG_FILES,
}

data class StorageSuggestion(
    val type: StorageSuggestionType,
    val count: Int,
    val bytes: Long,
    val safety: Double,
    val score: Double,
    val fileIds: List<String>,
)
