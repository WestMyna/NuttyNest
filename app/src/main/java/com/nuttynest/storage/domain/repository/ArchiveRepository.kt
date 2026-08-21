package com.nuttynest.storage.domain.repository

import com.nuttynest.storage.domain.model.ArchiveInspection
import com.nuttynest.storage.domain.model.ArchiveExtractionProgress
import com.nuttynest.storage.domain.model.ArchiveCompression
import com.nuttynest.storage.domain.model.ArchiveFormat
import com.nuttynest.storage.domain.model.ArchivePackingProgress
import com.nuttynest.storage.domain.model.FileOperationResult

interface ArchiveRepository {
    suspend fun inspect(fileId: String): ArchiveInspection

    suspend fun extractToNewDirectory(
        fileId: String,
        password: CharArray? = null,
        onProgress: (ArchiveExtractionProgress) -> Unit = {},
    ): FileOperationResult

    suspend fun pack(
        sourceUris: List<String>,
        destinationUri: String,
        format: ArchiveFormat,
        compression: ArchiveCompression,
        password: CharArray? = null,
        onProgress: (ArchivePackingProgress) -> Unit = {},
    ): FileOperationResult
}
