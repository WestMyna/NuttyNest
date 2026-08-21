package com.nuttynest.storage.domain.usecase

import com.nuttynest.storage.domain.repository.ArchiveRepository
import javax.inject.Inject

class InspectArchiveUseCase @Inject constructor(
    private val repository: ArchiveRepository,
) {
    suspend operator fun invoke(fileId: String) = repository.inspect(fileId)
}

class ExtractArchiveUseCase @Inject constructor(
    private val repository: ArchiveRepository,
) {
    suspend operator fun invoke(
        fileId: String,
        password: CharArray? = null,
        onProgress: (com.nuttynest.storage.domain.model.ArchiveExtractionProgress) -> Unit = {},
    ) = repository.extractToNewDirectory(fileId, password, onProgress)
}

class PackArchiveUseCase @Inject constructor(
    private val repository: ArchiveRepository,
) {
    suspend operator fun invoke(
        sourceUris: List<String>,
        destinationUri: String,
        format: com.nuttynest.storage.domain.model.ArchiveFormat,
        compression: com.nuttynest.storage.domain.model.ArchiveCompression,
        password: CharArray? = null,
        onProgress: (com.nuttynest.storage.domain.model.ArchivePackingProgress) -> Unit = {},
    ) = repository.pack(sourceUris, destinationUri, format, compression, password, onProgress)
}
