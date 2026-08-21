package com.nuttynest.storage.domain.usecase

import com.nuttynest.storage.domain.model.ApkArchive
import com.nuttynest.storage.domain.model.ApkGroup
import com.nuttynest.storage.domain.model.FileFeatureSummary
import com.nuttynest.storage.domain.model.IndexedFile
import com.nuttynest.storage.domain.model.StorageSummary
import com.nuttynest.storage.domain.model.StorageSuggestion
import com.nuttynest.storage.domain.model.StorageSuggestionType
import com.nuttynest.storage.domain.model.SuggestionAction
import com.nuttynest.storage.domain.model.SuggestionStat
import com.nuttynest.storage.domain.repository.InsightsRepository
import java.time.LocalDate
import javax.inject.Inject
import kotlin.math.ln

class ObserveStorageSnapshotsUseCase @Inject constructor(
    private val repository: InsightsRepository,
) {
    operator fun invoke(days: Long = 365) = repository.observeSnapshots(
        LocalDate.now().minusDays((days - 1).coerceAtLeast(0)).toEpochDay(),
    )
}

class CaptureStorageSnapshotUseCase @Inject constructor(
    private val repository: InsightsRepository,
) {
    suspend operator fun invoke(summary: StorageSummary) = repository.captureSnapshot(summary)
}

class ObserveSuggestionStatsUseCase @Inject constructor(
    private val repository: InsightsRepository,
) {
    operator fun invoke() = repository.observeSuggestionStats()
}

class RecordSuggestionActionUseCase @Inject constructor(
    private val repository: InsightsRepository,
) {
    suspend operator fun invoke(type: String, action: SuggestionAction) =
        repository.recordSuggestion(type, action)
}

/** Pure domain rule from PRD F3-01. It is intentionally Android/UI independent and unit-testable. */
class BuildStorageSuggestionsUseCase @Inject constructor() {
    operator fun invoke(
        features: FileFeatureSummary,
        apkItems: List<ApkArchive>,
        downloads: List<IndexedFile>,
        emptyItems: List<IndexedFile>,
        stats: List<SuggestionStat>,
        nowMillis: Long = System.currentTimeMillis(),
    ): List<StorageSuggestion> {
        val raw = buildList {
            val oldDownloads = downloads.filter { nowMillis - it.lastModifiedMillis >= OLD_DOWNLOAD_MILLIS }
            val safeApks = apkItems.filter { it.group == ApkGroup.SAFE_TO_REMOVE }
            if (safeApks.isNotEmpty()) add(
                RawSuggestion(
                    StorageSuggestionType.APK,
                    safeApks.size,
                    safeApks.sumOf(ApkArchive::sizeBytes),
                    1.0,
                    0.8,
                    safeApks.map(ApkArchive::fileId),
                ),
            ) else if (apkItems.isNotEmpty()) add(
                RawSuggestion(
                    StorageSuggestionType.APK,
                    apkItems.size,
                    apkItems.sumOf(ApkArchive::sizeBytes),
                    0.4,
                    0.5,
                    emptyList(),
                ),
            )
            if (oldDownloads.isNotEmpty()) add(
                RawSuggestion(
                    StorageSuggestionType.OLD_DOWNLOADS,
                    oldDownloads.size,
                    oldDownloads.sumOf(IndexedFile::sizeBytes),
                    0.7,
                    oldDownloads.averageStaleness(nowMillis),
                    oldDownloads.map(IndexedFile::id),
                ),
            )
            if (emptyItems.isNotEmpty()) add(
                RawSuggestion(
                    StorageSuggestionType.EMPTY_ITEMS,
                    emptyItems.size,
                    0L,
                    1.0,
                    emptyItems.averageStaleness(nowMillis),
                    emptyItems.map(IndexedFile::id),
                ),
            )
            if (features.bigFileCount > 0) add(
                RawSuggestion(
                    StorageSuggestionType.BIG_FILES,
                    features.bigFileCount,
                    features.bigFileBytes,
                    0.4,
                    0.5,
                    emptyList(),
                ),
            )
        }
        val byType = stats.associateBy(SuggestionStat::type)
        val visible = raw.filter { suggestion ->
            byType[suggestion.type.name]?.snoozedUntilMillis?.let { it <= nowMillis } ?: true
        }
        val maxBytes = visible.maxOfOrNull(RawSuggestion::bytes)?.coerceAtLeast(1L) ?: 1L
        return visible.map { suggestion ->
            val affinity = byType[suggestion.type.name]?.affinity ?: 0.5
            val benefit = ln(1.0 + suggestion.bytes) / ln(1.0 + maxBytes)
            StorageSuggestion(
                type = suggestion.type,
                count = suggestion.count,
                bytes = suggestion.bytes,
                safety = suggestion.safety,
                score = 0.4 * benefit + 0.3 * suggestion.safety + 0.2 * suggestion.staleness + 0.1 * affinity,
                fileIds = suggestion.fileIds,
            )
        }.sortedByDescending(StorageSuggestion::score).take(MAX_VISIBLE)
    }

    private fun List<IndexedFile>.averageStaleness(nowMillis: Long): Double =
        map {
            ((nowMillis - it.lastModifiedMillis).coerceAtLeast(0L).toDouble() / YEAR_MILLIS)
                .coerceIn(0.0, 1.0)
        }.average().takeUnless(Double::isNaN) ?: 0.0

    private data class RawSuggestion(
        val type: StorageSuggestionType,
        val count: Int,
        val bytes: Long,
        val safety: Double,
        val staleness: Double,
        val fileIds: List<String>,
    )

    private companion object {
        const val MAX_VISIBLE = 5
        const val OLD_DOWNLOAD_MILLIS = 90L * 24L * 60L * 60L * 1_000L
        const val YEAR_MILLIS = 365L * 24L * 60L * 60L * 1_000L
    }
}
