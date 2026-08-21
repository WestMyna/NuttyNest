package com.nuttynest.storage.domain.repository

/** Boundary around background scan scheduling; Domain never depends on WorkManager. */
interface ScanControlRepository {
    fun enqueue(sessionId: String)
    fun cancel()
}
