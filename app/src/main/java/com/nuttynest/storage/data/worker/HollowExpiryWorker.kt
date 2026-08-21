package com.nuttynest.storage.data.worker

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.nuttynest.storage.domain.model.FileOperationResult
import com.nuttynest.storage.domain.repository.HollowRepository
import com.nuttynest.storage.domain.repository.InsightsRepository
import com.nuttynest.storage.domain.repository.StorageStatsRepository
import java.time.LocalDate
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject

@HiltWorker
class HollowExpiryWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted parameters: WorkerParameters,
    private val hollowRepository: HollowRepository,
    private val storageStatsRepository: StorageStatsRepository,
    private val insightsRepository: InsightsRepository,
) : CoroutineWorker(context, parameters) {
    override suspend fun doWork(): Result {
        val sampled = runCatching {
            insightsRepository.captureSnapshot(storageStatsRepository.currentSummary())
            insightsRepository.pruneSnapshots(LocalDate.now().minusDays(364).toEpochDay())
        }.isSuccess
        return when (hollowRepository.purgeExpired(System.currentTimeMillis())) {
            is FileOperationResult.Completed -> if (sampled) Result.success() else Result.retry()
            is FileOperationResult.NeedsConfirmation -> Result.failure()
            is FileOperationResult.Rejected -> if (runAttemptCount < MAX_RETRIES) Result.retry() else Result.failure()
        }
    }

    private companion object {
        const val MAX_RETRIES = 3
    }
}
