package com.nuttynest.storage.domain.usecase

import com.nuttynest.storage.domain.model.ApkArchive
import com.nuttynest.storage.domain.model.ApkStatus
import com.nuttynest.storage.domain.model.FileCategory
import com.nuttynest.storage.domain.model.FileFeatureSummary
import com.nuttynest.storage.domain.model.IndexedFile
import com.nuttynest.storage.domain.model.StorageOrigin
import com.nuttynest.storage.domain.model.StorageSuggestionType
import com.nuttynest.storage.domain.model.SuggestionStat
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BuildStorageSuggestionsUseCaseTest {
    private val useCase = BuildStorageSuggestionsUseCase()
    private val now = 1_800_000_000_000L

    @Test
    fun safeApks_onlyIncludesArchivesThatCanBeRemovedDirectly() {
        val suggestions = useCase(
            features = FileFeatureSummary(),
            apkItems = listOf(
                apk("safe", ApkStatus.INSTALLED_SAME, 20),
                apk("review", ApkStatus.ARCHIVE_NEWER, 40),
            ),
            downloads = emptyList(),
            emptyItems = emptyList(),
            stats = emptyList(),
            nowMillis = now,
        )

        val apk = suggestions.single()
        assertEquals(StorageSuggestionType.APK, apk.type)
        assertEquals(listOf("safe"), apk.fileIds)
        assertEquals(1.0, apk.safety, 0.0)
    }

    @Test
    fun downloadsOnlyBecomeCandidatesAfterNinetyDays() {
        val day = 24L * 60L * 60L * 1_000L
        val suggestions = useCase(
            features = FileFeatureSummary(),
            apkItems = emptyList(),
            downloads = listOf(file("recent", now - 89L * day), file("old", now - 91L * day)),
            emptyItems = emptyList(),
            stats = emptyList(),
            nowMillis = now,
        )

        assertEquals(listOf("old"), suggestions.single().fileIds)
    }

    @Test
    fun ignoredSuggestionIsHiddenUntilSnoozeExpires() {
        val stats = listOf(SuggestionStat("BIG_FILES", 1, 0, 1, now + 1_000))
        val hidden = useCase(
            FileFeatureSummary(bigFileCount = 1, bigFileBytes = 500),
            emptyList(),
            emptyList(),
            emptyList(),
            stats,
            now,
        )
        val visible = useCase(
            FileFeatureSummary(bigFileCount = 1, bigFileBytes = 500),
            emptyList(),
            emptyList(),
            emptyList(),
            stats,
            now + 1_001,
        )

        assertTrue(hidden.isEmpty())
        assertFalse(visible.isEmpty())
    }

    @Test
    fun affinityUsesSmoothedLocalAcceptanceRate() {
        assertEquals(0.5, SuggestionStat("x", 0, 0, 0, null).affinity, 0.0)
        assertTrue(SuggestionStat("x", 4, 3, 0, null).affinity > 0.8)
        assertTrue(SuggestionStat("x", 4, 0, 3, null).affinity < 0.2)
    }

    private fun apk(id: String, status: ApkStatus, bytes: Long) = ApkArchive(
        fileId = id,
        sourceName = "$id.apk",
        applicationLabel = id,
        versionName = null,
        versionCode = null,
        sizeBytes = bytes,
        status = status,
        iconPath = null,
        installable = true,
    )

    private fun file(id: String, modifiedAt: Long) = IndexedFile(
        id = id,
        path = "/Download/$id",
        displayName = id,
        parentPath = "/Download",
        sizeBytes = 100,
        mimeType = "application/octet-stream",
        category = FileCategory.OTHER,
        lastModifiedMillis = modifiedAt,
        volumeId = "primary",
        isDirectory = false,
        contentUri = null,
        origin = StorageOrigin.FILE_SYSTEM,
    )
}
