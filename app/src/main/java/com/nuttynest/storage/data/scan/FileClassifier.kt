package com.nuttynest.storage.data.scan

import com.nuttynest.storage.capability.EntryOrigin
import com.nuttynest.storage.capability.FileEntry
import com.nuttynest.storage.domain.model.FileCategory
import com.nuttynest.storage.domain.model.IndexedFile
import com.nuttynest.storage.domain.model.StorageOrigin

internal object FileClassifier {
    private val documentExtensions = setOf(
        "pdf", "doc", "docx", "xls", "xlsx", "ppt", "pptx", "txt", "rtf",
        "epub", "mobi", "md", "csv", "odt", "ods", "odp",
    )
    private val archiveExtensions = setOf(
        "zip", "7z", "rar", "tar", "gz", "tgz", "bz2", "xz",
    )
    private val apkExtensions = setOf("apk", "apks", "xapk")
    private val imageExtensions = setOf("jpg", "jpeg", "png", "webp", "heic", "heif", "gif", "bmp")
    private val videoExtensions = setOf("mp4", "mkv", "mov", "avi", "3gp", "webm", "m4v")
    private val audioExtensions = setOf("mp3", "aac", "flac", "wav", "m4a", "ogg", "amr", "m4b")

    fun classify(name: String, mimeType: String?, isDirectory: Boolean): FileCategory {
        if (isDirectory) return FileCategory.OTHER
        val mime = mimeType.orEmpty().lowercase()
        val extension = name.substringAfterLast('.', "").lowercase()
        return when {
            mime.startsWith("image/") || extension in imageExtensions -> FileCategory.IMAGE
            mime.startsWith("video/") || extension in videoExtensions -> FileCategory.VIDEO
            mime.startsWith("audio/") || extension in audioExtensions -> FileCategory.AUDIO
            extension in apkExtensions || mime == "application/vnd.android.package-archive" -> FileCategory.APK
            extension in archiveExtensions || mime in archiveMimeTypes -> FileCategory.ARCHIVE
            extension in documentExtensions || mime in documentMimeTypes || mime.startsWith("text/") -> FileCategory.DOCUMENT
            else -> FileCategory.OTHER
        }
    }

    private val archiveMimeTypes = setOf(
        "application/zip",
        "application/x-7z-compressed",
        "application/vnd.rar",
        "application/x-tar",
        "application/gzip",
    )
    private val documentMimeTypes = setOf(
        "application/pdf",
        "application/msword",
        "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
        "application/vnd.ms-excel",
        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
        "application/vnd.ms-powerpoint",
        "application/vnd.openxmlformats-officedocument.presentationml.presentation",
        "application/epub+zip",
    )
}

internal fun FileEntry.toIndexedFile(): IndexedFile = IndexedFile(
    id = id,
    path = path,
    displayName = name,
    parentPath = parentPath,
    sizeBytes = sizeBytes,
    mimeType = mimeType,
    category = FileClassifier.classify(name, mimeType, isDirectory),
    lastModifiedMillis = lastModified,
    volumeId = volumeId,
    isDirectory = isDirectory,
    contentUri = contentUri,
    origin = when (origin) {
        EntryOrigin.FILE_SYSTEM -> StorageOrigin.FILE_SYSTEM
        EntryOrigin.MEDIA_STORE -> StorageOrigin.MEDIA_STORE
        EntryOrigin.SAF -> StorageOrigin.SAF
        EntryOrigin.APP_PRIVATE -> StorageOrigin.APP_PRIVATE
    },
)
