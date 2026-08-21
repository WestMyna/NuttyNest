package com.nuttynest.storage.data.repository

import android.content.Context
import android.os.StatFs
import com.nuttynest.storage.data.local.dao.CategoryAggregateRow
import com.nuttynest.storage.data.local.dao.FileIndexDao
import com.nuttynest.storage.domain.model.CategoryTotal
import com.nuttynest.storage.domain.model.FileCategory
import com.nuttynest.storage.domain.model.StorageSummary
import com.nuttynest.storage.domain.repository.StorageStatsRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.max

@Singleton
class DefaultStorageStatsRepository @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val fileIndexDao: FileIndexDao,
) : StorageStatsRepository {

    override fun observeSummary(): Flow<StorageSummary> =
        fileIndexDao.observeCategoryAggregates().map(::summaryFrom)

    override suspend fun currentSummary(): StorageSummary =
        summaryFrom(fileIndexDao.categoryAggregates())

    private fun summaryFrom(rows: List<CategoryAggregateRow>): StorageSummary {
        val stat = StatFs(context.filesDir.absolutePath)
        return buildStorageSummary(
            totalBytes = stat.totalBytes,
            availableBytes = stat.availableBytes,
            rows = rows,
        )
    }
}

internal fun buildStorageSummary(
    totalBytes: Long,
    availableBytes: Long,
    rows: List<CategoryAggregateRow>,
): StorageSummary {
    val safeTotal = max(0L, totalBytes)
    val safeAvailable = availableBytes.coerceIn(0L, safeTotal)
    val used = safeTotal - safeAvailable
    val categories = rows.mapNotNull { row ->
        val category = FileCategory.entries.firstOrNull { it.name == row.category }
            ?: return@mapNotNull null
        CategoryTotal(
            category = category,
            bytes = max(0L, row.bytes),
            itemCount = max(0, row.itemCount),
        )
    }.sortedBy { it.category.ordinal }
    val indexed = categories.sumOf { it.bytes }.coerceAtMost(used)
    return StorageSummary(
        totalBytes = safeTotal,
        usedBytes = used,
        availableBytes = safeAvailable,
        indexedBytes = indexed,
        unreachableBytes = used - indexed,
        categories = categories,
    )
}
