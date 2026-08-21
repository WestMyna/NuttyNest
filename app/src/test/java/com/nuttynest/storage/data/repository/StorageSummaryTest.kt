package com.nuttynest.storage.data.repository

import com.nuttynest.storage.data.local.dao.CategoryAggregateRow
import com.nuttynest.storage.domain.model.FileCategory
import org.junit.Assert.assertEquals
import org.junit.Test

class StorageSummaryTest {
    @Test
    fun unindexedUsedSpace_isReportedAsUnreachable() {
        val summary = buildStorageSummary(
            totalBytes = 1_000L,
            availableBytes = 300L,
            rows = listOf(
                CategoryAggregateRow(FileCategory.IMAGE.name, bytes = 200L, itemCount = 2),
                CategoryAggregateRow(FileCategory.VIDEO.name, bytes = 250L, itemCount = 1),
            ),
        )

        assertEquals(700L, summary.usedBytes)
        assertEquals(450L, summary.indexedBytes)
        assertEquals(250L, summary.unreachableBytes)
    }

    @Test
    fun corruptedAggregate_cannotExceedPhysicalUsedSpace() {
        val summary = buildStorageSummary(
            totalBytes = 1_000L,
            availableBytes = 900L,
            rows = listOf(
                CategoryAggregateRow(FileCategory.OTHER.name, bytes = 9_999L, itemCount = 3),
            ),
        )

        assertEquals(100L, summary.usedBytes)
        assertEquals(100L, summary.indexedBytes)
        assertEquals(0L, summary.unreachableBytes)
    }
}
