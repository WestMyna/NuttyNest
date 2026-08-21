package com.nuttynest.storage.data.repository

import java.io.IOException

internal fun normalizeArchiveEntryPath(raw: String): List<String> {
    if (raw.indexOf('\u0000') >= 0 || raw.startsWith('/') || DrivePrefix.matches(raw.take(3))) {
        throw UnsafeArchivePathException()
    }
    return raw.replace('\\', '/').split('/').filter { segment ->
        when (segment) {
            "", "." -> false
            ".." -> throw UnsafeArchivePathException()
            else -> true
        }
    }
}

internal class UnsafeArchivePathException : IOException()

private val DrivePrefix = Regex("^[A-Za-z]:[/\\\\]")
