package com.nuttynest.storage.data.scan

import com.nuttynest.storage.capability.AccessResult
import com.nuttynest.storage.capability.StorageAccessor
import com.nuttynest.storage.di.IoDispatcher
import com.nuttynest.storage.domain.model.ScanSession
import com.nuttynest.storage.domain.model.ScanState
import com.nuttynest.storage.domain.repository.FileIndexRepository
import com.nuttynest.storage.domain.repository.InsightsRepository
import com.nuttynest.storage.domain.repository.StorageStatsRepository
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.withContext

data class ScanOutcome(
    val sessionId: String,
    val indexedCount: Long,
    val completed: Boolean,
    val permissionMissing: Boolean,
    val recoverableFailureCount: Int,
)

/**
 * 统一扫描编排层。Accessor 只发现当前 flavor 可见的条目；分类、批量写库、
 * 状态与陈旧索引清理全部在这里完成，UI 和 Worker 共用同一入口。
 */
@Singleton
class ScanEngine @Inject constructor(
    private val storageAccessor: StorageAccessor,
    private val repository: FileIndexRepository,
    private val storageStatsRepository: StorageStatsRepository,
    private val insightsRepository: InsightsRepository,
    @param:IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) {
    suspend fun scan(sessionId: String = UUID.randomUUID().toString()): ScanOutcome =
        withContext(ioDispatcher) {
            val startedAt = System.currentTimeMillis()
            var discovered = 0L
            var indexed = 0L
            var permissionMissing = false
            var recoverableFailures = 0
            var currentLocation: String? = null
            val completedVolumes = linkedSetOf<String>()
            val batch = ArrayList<com.nuttynest.storage.domain.model.IndexedFile>(BATCH_SIZE)

            suspend fun saveState(state: ScanState, error: String? = null) {
                repository.saveScanSession(
                    ScanSession(
                        id = sessionId,
                        state = state,
                        startedAtMillis = startedAt,
                        updatedAtMillis = System.currentTimeMillis(),
                        discoveredCount = discovered,
                        indexedCount = indexed,
                        currentLocation = currentLocation,
                        errorMessage = error,
                    ),
                )
            }

            suspend fun flush() {
                if (batch.isEmpty()) return
                repository.upsertFiles(batch.toList(), sessionId)
                indexed += batch.size
                batch.clear()
                saveState(ScanState.RUNNING)
            }

            saveState(ScanState.RUNNING)
            try {
                storageAccessor.scanEntries().collect { result ->
                    currentCoroutineContext().ensureActive()
                    when (result) {
                        is AccessResult.Success -> {
                            val entry = result.value
                            discovered++
                            currentLocation = entry.parentPath
                            completedVolumes += entry.volumeId
                            batch += entry.toIndexedFile()
                            if (batch.size >= BATCH_SIZE) flush()
                        }
                        is AccessResult.NotPermitted -> permissionMissing = true
                        is AccessResult.Failure -> recoverableFailures++
                        is AccessResult.NeedsUserConfirmation -> Unit
                    }
                }
                flush()

                val completed = indexed > 0L || (!permissionMissing && recoverableFailures == 0)
                if (completed && recoverableFailures == 0) {
                    completedVolumes.forEach { volumeId ->
                        repository.finishVolumeScan(volumeId, sessionId)
                    }
                }
                saveState(
                    state = if (completed) ScanState.COMPLETED else ScanState.FAILED,
                    error = when {
                        permissionMissing && indexed == 0L -> "permission_required"
                        recoverableFailures > 0 -> "partial_failures:$recoverableFailures"
                        else -> null
                    },
                )
                if (completed) {
                    // 趋势采样失败不应把已经完成的文件扫描改成失败。
                    runCatching {
                        insightsRepository.captureSnapshot(storageStatsRepository.currentSummary())
                    }
                }
                ScanOutcome(
                    sessionId = sessionId,
                    indexedCount = indexed,
                    completed = completed,
                    permissionMissing = permissionMissing,
                    recoverableFailureCount = recoverableFailures,
                )
            } catch (cancelled: CancellationException) {
                saveState(ScanState.CANCELLED)
                throw cancelled
            } catch (error: Throwable) {
                saveState(ScanState.FAILED, error.javaClass.simpleName)
                ScanOutcome(
                    sessionId = sessionId,
                    indexedCount = indexed,
                    completed = false,
                    permissionMissing = permissionMissing,
                    recoverableFailureCount = recoverableFailures + 1,
                )
            }
        }

    private companion object {
        const val BATCH_SIZE = 250
    }
}
