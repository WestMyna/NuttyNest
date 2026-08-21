package com.nuttynest.storage.data.repository

import org.junit.Assert.assertEquals
import org.junit.Test

class ArchivePathSafetyTest {
    @Test
    fun acceptsAndNormalizesRelativeEntryPaths() {
        assertEquals(listOf("photos", "one.jpg"), normalizeArchiveEntryPath("photos/./one.jpg"))
        assertEquals(listOf("docs", "readme.txt"), normalizeArchiveEntryPath("docs\\readme.txt"))
    }

    @Test(expected = UnsafeArchivePathException::class)
    fun rejectsParentTraversal() {
        normalizeArchiveEntryPath("folder/../../outside.txt")
    }

    @Test(expected = UnsafeArchivePathException::class)
    fun rejectsAbsoluteUnixPaths() {
        normalizeArchiveEntryPath("/outside.txt")
    }

    @Test(expected = UnsafeArchivePathException::class)
    fun rejectsAbsoluteWindowsPaths() {
        normalizeArchiveEntryPath("C:\\outside.txt")
    }
}
