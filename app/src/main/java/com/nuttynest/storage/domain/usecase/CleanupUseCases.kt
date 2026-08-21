package com.nuttynest.storage.domain.usecase

import com.nuttynest.storage.domain.model.IndexedFile
import com.nuttynest.storage.domain.repository.CleanupRepository
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow

class ObserveEmptyFilesUseCase @Inject constructor(private val repository: CleanupRepository) {
    operator fun invoke(): Flow<List<IndexedFile>> = repository.observeEmptyFiles()
}

class ObserveEmptyDirectoriesUseCase @Inject constructor(private val repository: CleanupRepository) {
    operator fun invoke(): Flow<List<IndexedFile>> = repository.observeEmptyDirectories()
}

class ObserveDownloadCandidatesUseCase @Inject constructor(private val repository: CleanupRepository) {
    operator fun invoke(): Flow<List<IndexedFile>> = repository.observeDownloadCandidates()
}
