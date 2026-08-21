package com.nuttynest.storage.data.repository

import androidx.room.withTransaction
import com.nuttynest.storage.data.local.NuttyNestDatabase
import com.nuttynest.storage.data.local.dao.InsightsDao
import com.nuttynest.storage.data.local.entity.StorageSnapshotEntity
import com.nuttynest.storage.data.local.entity.SuggestionStatEntity
import com.nuttynest.storage.domain.model.FileCategory
import com.nuttynest.storage.domain.model.StorageSnapshot
import com.nuttynest.storage.domain.model.StorageSummary
import com.nuttynest.storage.domain.model.SuggestionAction
import com.nuttynest.storage.domain.model.SuggestionStat
import com.nuttynest.storage.domain.repository.InsightsRepository
import java.time.Instant
import java.time.ZoneId
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Singleton
class RoomInsightsRepository @Inject constructor(
    private val database: NuttyNestDatabase,
    private val dao: InsightsDao,
) : InsightsRepository {
    override fun observeSnapshots(fromEpochDay: Long): Flow<List<StorageSnapshot>> =
        dao.observeSnapshots(fromEpochDay).map { rows -> rows.map { it.toDomain() } }

    override suspend fun captureSnapshot(summary: StorageSummary, nowMillis: Long) {
        val epochDay = Instant.ofEpochMilli(nowMillis).atZone(ZoneId.systemDefault()).toLocalDate().toEpochDay()
        dao.upsertSnapshot(
            StorageSnapshotEntity(
                epochDay = epochDay,
                totalBytes = summary.totalBytes,
                usedBytes = summary.usedBytes,
                categoryJson = Json.encodeToString(
                    summary.categories.associate { it.category.name to it.bytes },
                ),
                capturedAtMillis = nowMillis,
            ),
        )
    }

    override suspend fun pruneSnapshots(oldestEpochDay: Long) {
        dao.deleteSnapshotsBefore(oldestEpochDay)
    }

    override fun observeSuggestionStats(): Flow<List<SuggestionStat>> =
        dao.observeSuggestionStats().map { rows -> rows.map { it.toDomain() } }

    override suspend fun recordSuggestion(type: String, action: SuggestionAction, nowMillis: Long) {
        database.withTransaction {
            val current = dao.suggestionStat(type) ?: SuggestionStatEntity(type, 0, 0, 0, null)
            dao.upsertSuggestionStat(
                when (action) {
                    SuggestionAction.SHOWN -> current.copy(shownCount = current.shownCount + 1)
                    SuggestionAction.ACCEPTED -> current.copy(
                        acceptedCount = current.acceptedCount + 1,
                        snoozedUntilMillis = null,
                    )
                    SuggestionAction.IGNORED -> current.copy(
                        ignoredCount = current.ignoredCount + 1,
                        snoozedUntilMillis = nowMillis + SNOOZE_MILLIS,
                    )
                },
            )
        }
    }

    private fun StorageSnapshotEntity.toDomain(): StorageSnapshot {
        val stored = runCatching { Json.decodeFromString<Map<String, Long>>(categoryJson) }.getOrDefault(emptyMap())
        return StorageSnapshot(
            epochDay = epochDay,
            totalBytes = totalBytes,
            usedBytes = usedBytes,
            categoryBytes = stored.mapNotNull { (name, bytes) ->
                FileCategory.entries.firstOrNull { it.name == name }?.let { it to bytes }
            }.toMap(),
            capturedAtMillis = capturedAtMillis,
        )
    }

    private fun SuggestionStatEntity.toDomain() = SuggestionStat(
        type, shownCount, acceptedCount, ignoredCount, snoozedUntilMillis,
    )

    private companion object {
        const val SNOOZE_MILLIS = 7L * 24L * 60L * 60L * 1_000L
    }
}
