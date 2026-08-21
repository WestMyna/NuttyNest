package com.nuttynest.storage.feature.common

import androidx.core.net.toUri
import com.nuttynest.storage.core.media.ApkIconModel
import com.nuttynest.storage.core.designsystem.component.biz.FileRowData
import com.nuttynest.storage.core.designsystem.theme.CategoryKey
import com.nuttynest.storage.domain.model.FileCategory
import com.nuttynest.storage.domain.model.IndexedFile
import java.io.File
import java.net.URLDecoder

fun IndexedFile.toFileRowData(): FileRowData = FileRowData(
    id = id,
    name = displayName,
    bytes = sizeBytes,
    lastModifiedMillis = lastModifiedMillis,
    path = displayParentPath(),
    category = category.toCategoryKey(),
    thumbnailModel = thumbnailModel(),
)

/** SAF 索引保存的是可操作的 content Uri；展示层只露出用户认识的目录路径。 */
fun IndexedFile.displayParentPath(): String {
    if (!parentPath.startsWith("content://")) return parentPath
    val decoded = URLDecoder.decode(parentPath, Charsets.UTF_8.name())
    val documentId = when {
        "/document/" in decoded -> decoded.substringAfterLast("/document/")
        "/tree/" in decoded -> decoded.substringAfterLast("/tree/")
        else -> return parentPath
    }
    val relative = documentId.substringAfter(':', documentId).trim('/')
    return if (relative.isBlank()) "/" else "/$relative"
}

fun IndexedFile.thumbnailModel(): Any? = when (category) {
    FileCategory.IMAGE, FileCategory.VIDEO -> contentUri?.toUri() ?: File(path)
    FileCategory.APK -> ApkIconModel(
        stableKey = "$id:$sizeBytes:$lastModifiedMillis",
        displayName = displayName,
        path = path,
        contentUri = contentUri,
        sizeBytes = sizeBytes,
    )
    else -> null
}

fun FileCategory.toCategoryKey(): CategoryKey = when (this) {
    FileCategory.IMAGE -> CategoryKey.IMAGE
    FileCategory.VIDEO -> CategoryKey.VIDEO
    FileCategory.AUDIO -> CategoryKey.AUDIO
    FileCategory.DOCUMENT -> CategoryKey.DOC
    FileCategory.APK -> CategoryKey.APK
    FileCategory.ARCHIVE -> CategoryKey.ARCHIVE
    FileCategory.APP -> CategoryKey.APP
    FileCategory.OTHER -> CategoryKey.OTHER
}

fun categoryKeyFor(name: String, mimeType: String?): CategoryKey {
    val mime = mimeType.orEmpty().lowercase()
    val extension = name.substringAfterLast('.', "").lowercase()
    return when {
        mime.startsWith("image/") || extension in setOf("jpg", "jpeg", "png", "webp", "heic", "gif") -> CategoryKey.IMAGE
        mime.startsWith("video/") || extension in setOf("mp4", "mkv", "mov", "avi", "webm") -> CategoryKey.VIDEO
        mime.startsWith("audio/") || extension in setOf("mp3", "aac", "flac", "wav", "m4a", "ogg") -> CategoryKey.AUDIO
        extension in setOf("apk", "apks", "xapk") -> CategoryKey.APK
        extension in setOf("zip", "7z", "rar", "tar", "gz") -> CategoryKey.ARCHIVE
        extension in setOf("pdf", "doc", "docx", "xls", "xlsx", "ppt", "pptx", "txt", "md") -> CategoryKey.DOC
        else -> CategoryKey.OTHER
    }
}
