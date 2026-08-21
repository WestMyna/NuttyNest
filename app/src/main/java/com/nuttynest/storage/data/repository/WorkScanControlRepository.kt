package com.nuttynest.storage.data.repository

import com.nuttynest.storage.data.worker.ScanScheduler
import com.nuttynest.storage.domain.repository.ScanControlRepository
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class WorkScanControlRepository @Inject constructor(
    private val scheduler: ScanScheduler,
) : ScanControlRepository {
    override fun enqueue(sessionId: String) = scheduler.start(sessionId)

    override fun cancel() = scheduler.cancel()
}
