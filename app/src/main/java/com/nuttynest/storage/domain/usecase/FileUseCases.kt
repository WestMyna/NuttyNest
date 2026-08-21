package com.nuttynest.storage.domain.usecase

import androidx.paging.PagingData
import com.nuttynest.storage.domain.model.FileFeatureSummary
import com.nuttynest.storage.domain.model.FileQuery
import com.nuttynest.storage.domain.model.IndexedFile
import com.nuttynest.storage.domain.model.ScanSession
import com.nuttynest.storage.domain.model.ScanState
import com.nuttynest.storage.domain.repository.FileIndexRepository
import com.nuttynest.storage.domain.repository.ScanControlRepository
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow

class ObserveFilesUseCase @Inject constructor(
    private val repository: FileIndexRepository,
) {
    operator fun invoke(query: FileQuery): Flow<PagingData<IndexedFile>> =
        repository.observeFiles(query)
}

class ObserveCategoryFilesUseCase @Inject constructor(
    private val repository: FileIndexRepository,
) {
    operator fun invoke(category: com.nuttynest.storage.domain.model.FileCategory): Flow<List<IndexedFile>> =
        repository.observeCategoryFiles(category)
}

class GetFilesUseCase @Inject constructor(
    private val repository: FileIndexRepository,
) {
    suspend operator fun invoke(ids: Collection<String>): List<IndexedFile> =
        repository.getFiles(ids)
}

class FindDirectoryUseCase @Inject constructor(
    private val repository: FileIndexRepository,
) {
    suspend operator fun invoke(nameHint: String): IndexedFile? =
        repository.findDirectory(nameHint)
}

class ObserveFileFeatureSummaryUseCase @Inject constructor(
    private val repository: FileIndexRepository,
) {
    operator fun invoke(): Flow<FileFeatureSummary> = repository.observeFeatureSummary()
}

class ObserveLatestScanUseCase @Inject constructor(
    private val repository: FileIndexRepository,
) {
    operator fun invoke(): Flow<ScanSession?> = repository.observeLatestScanSession()
}

class StartScanUseCase @Inject constructor(
    private val fileIndexRepository: FileIndexRepository,
    private val scanControlRepository: ScanControlRepository,
) {
    suspend operator fun invoke(): String {
        val now = System.currentTimeMillis()
        val sessionId = UUID.randomUUID().toString()
        fileIndexRepository.saveScanSession(
            ScanSession(
                id = sessionId,
                state = ScanState.QUEUED,
                startedAtMillis = now,
                updatedAtMillis = now,
                discoveredCount = 0,
                indexedCount = 0,
                currentLocation = null,
                errorMessage = null,
            ),
        )
        scanControlRepository.enqueue(sessionId)
        return sessionId
    }
}

class CancelScanUseCase @Inject constructor(
    private val fileIndexRepository: FileIndexRepository,
    private val scanControlRepository: ScanControlRepository,
) {
    suspend operator fun invoke(session: ScanSession?) {
        scanControlRepository.cancel()
        if (session == null || session.state !in ACTIVE_STATES) return
        fileIndexRepository.saveScanSession(
            session.copy(
                state = ScanState.CANCELLED,
                updatedAtMillis = System.currentTimeMillis(),
            ),
        )
    }

    private companion object {
        val ACTIVE_STATES = setOf(ScanState.QUEUED, ScanState.RUNNING, ScanState.PAUSED)
    }
}
