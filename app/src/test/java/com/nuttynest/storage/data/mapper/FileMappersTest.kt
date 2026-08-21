package com.nuttynest.storage.data.mapper

import com.nuttynest.storage.domain.model.FileCategory
import com.nuttynest.storage.domain.model.IndexedFile
import com.nuttynest.storage.domain.model.StorageOrigin
import org.junit.Assert.assertEquals
import org.junit.Test

class FileMappersTest {
    @Test
    fun indexedFile_roundTripsWithoutLosingOperationIdentity() {
        val file = IndexedFile(
            id = "content://media/external/file/42",
            path = "/storage/emulated/0/Download/report.pdf",
            displayName = "report.pdf",
            parentPath = "/storage/emulated/0/Download",
            sizeBytes = 12_345L,
            mimeType = "application/pdf",
            category = FileCategory.DOCUMENT,
            lastModifiedMillis = 1_700_000_000_000L,
            volumeId = "external_primary",
            isDirectory = false,
            contentUri = "content://media/external/file/42",
            origin = StorageOrigin.MEDIA_STORE,
        )

        val entity = file.toEntity(scanSessionId = "scan-1")

        assertEquals("scan-1", entity.lastSeenScanId)
        assertEquals(file, entity.toDomain())
    }
}
