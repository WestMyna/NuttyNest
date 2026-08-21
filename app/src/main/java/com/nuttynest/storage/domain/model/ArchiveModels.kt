package com.nuttynest.storage.domain.model

enum class ArchiveFormat { ZIP, SEVEN_Z, TAR, GZIP, RAR, UNKNOWN }

enum class ArchiveCompression { FAST, BALANCED, SMALLEST }

data class ArchiveEntry(
    val path: String,
    val uncompressedBytes: Long,
    val isDirectory: Boolean,
)

data class ArchiveInspection(
    val fileId: String,
    val format: ArchiveFormat,
    val entryCount: Int?,
    val encrypted: Boolean?,
    val entries: List<ArchiveEntry>,
    val truncated: Boolean,
    val readable: Boolean,
)

data class ArchiveExtractionProgress(
    val currentPath: String,
    val completedEntries: Int,
    val totalEntries: Int,
    val writtenBytes: Long,
    val expectedBytes: Long,
)

data class ArchivePackingProgress(
    val currentName: String,
    val completedItems: Int,
    val totalItems: Int,
    val readBytes: Long,
    val totalBytes: Long,
)
