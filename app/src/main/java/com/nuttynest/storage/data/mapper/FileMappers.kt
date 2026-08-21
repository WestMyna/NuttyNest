package com.nuttynest.storage.data.mapper

import com.nuttynest.storage.data.local.entity.FileIndexEntity
import com.nuttynest.storage.data.local.entity.ScanSessionEntity
import com.nuttynest.storage.domain.model.FileCategory
import com.nuttynest.storage.domain.model.IndexedFile
import com.nuttynest.storage.domain.model.ScanSession
import com.nuttynest.storage.domain.model.ScanState
import com.nuttynest.storage.domain.model.StorageOrigin

internal fun IndexedFile.toEntity(scanSessionId: String) = FileIndexEntity(
    id = id,
    path = path,
    displayName = displayName,
    parentPath = parentPath,
    sizeBytes = sizeBytes,
    mimeType = mimeType,
    category = category.name,
    lastModifiedMillis = lastModifiedMillis,
    volumeId = volumeId,
    isDirectory = isDirectory,
    contentUri = contentUri,
    origin = origin.name,
    lastSeenScanId = scanSessionId,
)

internal fun FileIndexEntity.toDomain() = IndexedFile(
    id = id,
    path = path,
    displayName = displayName,
    parentPath = parentPath,
    sizeBytes = sizeBytes,
    mimeType = mimeType,
    category = enumValueOrDefault(category, FileCategory.OTHER),
    lastModifiedMillis = lastModifiedMillis,
    volumeId = volumeId,
    isDirectory = isDirectory,
    contentUri = contentUri,
    origin = enumValueOrDefault(origin, StorageOrigin.FILE_SYSTEM),
)

internal fun ScanSession.toEntity() = ScanSessionEntity(
    id = id,
    state = state.name,
    startedAtMillis = startedAtMillis,
    updatedAtMillis = updatedAtMillis,
    discoveredCount = discoveredCount,
    indexedCount = indexedCount,
    currentLocation = currentLocation,
    errorMessage = errorMessage,
)

internal fun ScanSessionEntity.toDomain() = ScanSession(
    id = id,
    state = enumValueOrDefault(state, ScanState.FAILED),
    startedAtMillis = startedAtMillis,
    updatedAtMillis = updatedAtMillis,
    discoveredCount = discoveredCount,
    indexedCount = indexedCount,
    currentLocation = currentLocation,
    errorMessage = errorMessage,
)

private inline fun <reified T : Enum<T>> enumValueOrDefault(value: String, default: T): T =
    enumValues<T>().firstOrNull { it.name == value } ?: default
