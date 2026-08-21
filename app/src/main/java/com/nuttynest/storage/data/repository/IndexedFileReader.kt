package com.nuttynest.storage.data.repository

import android.content.Context
import androidx.core.net.toUri
import com.nuttynest.storage.domain.model.IndexedFile
import com.nuttynest.storage.domain.model.StorageOrigin
import java.io.FileInputStream
import java.io.IOException
import java.io.InputStream

internal fun Context.openIndexedFile(file: IndexedFile): InputStream = when (file.origin) {
    StorageOrigin.FILE_SYSTEM, StorageOrigin.APP_PRIVATE -> FileInputStream(file.path)
    StorageOrigin.MEDIA_STORE, StorageOrigin.SAF -> {
        val uri = file.contentUri?.toUri() ?: throw IOException("Missing content URI")
        contentResolver.openInputStream(uri) ?: throw IOException("Cannot read indexed file")
    }
}

internal fun InputStream.skipFully(byteCount: Long) {
    var remaining = byteCount.coerceAtLeast(0L)
    val scratch = ByteArray(8 * 1024)
    while (remaining > 0) {
        val skipped = skip(remaining)
        if (skipped > 0) {
            remaining -= skipped
        } else {
            val read = read(scratch, 0, minOf(scratch.size.toLong(), remaining).toInt())
            if (read < 0) throw IOException("Unexpected end of file")
            remaining -= read
        }
    }
}
