package com.nuttynest.storage.feature.common

import com.nuttynest.storage.core.media.ApkIconModel
import com.nuttynest.storage.domain.model.FileCategory
import com.nuttynest.storage.domain.model.IndexedFile
import com.nuttynest.storage.domain.model.StorageOrigin
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FilePresentationTest {
    @Test
    fun `SAF parent uri is presented as a readable storage path`() {
        val file = IndexedFile(
            id = "doc",
            path = "content://example/document/primary%3ADownload%2FFolder%2Ffile.pdf",
            displayName = "file.pdf",
            parentPath = "content://example/tree/primary%3ADownload%2FFolder/document/primary%3ADownload%2FFolder",
            sizeBytes = 42L,
            mimeType = "application/pdf",
            category = FileCategory.DOCUMENT,
            lastModifiedMillis = 0L,
            volumeId = "primary",
            isDirectory = false,
            contentUri = null,
            origin = StorageOrigin.SAF,
        )

        assertEquals("/Download/Folder", file.displayParentPath())
    }

    @Test
    fun `filesystem parent path is left untouched`() {
        val file = IndexedFile(
            id = "doc",
            path = "/storage/emulated/0/Documents/file.pdf",
            displayName = "file.pdf",
            parentPath = "/storage/emulated/0/Documents",
            sizeBytes = 42L,
            mimeType = "application/pdf",
            category = FileCategory.DOCUMENT,
            lastModifiedMillis = 0L,
            volumeId = "primary",
            isDirectory = false,
            contentUri = null,
            origin = StorageOrigin.FILE_SYSTEM,
        )

        assertEquals("/storage/emulated/0/Documents", file.displayParentPath())
    }

    @Test
    fun `APK thumbnail model keeps the real source for package icon parsing`() {
        val file = indexedFile(
            id = "apk-7",
            name = "Nutty.apk",
            category = FileCategory.APK,
            path = "/storage/emulated/0/Download/Nutty.apk",
        )

        val model = file.thumbnailModel()

        assertTrue(model is ApkIconModel)
        model as ApkIconModel
        assertEquals("Nutty.apk", model.displayName)
        assertEquals(file.path, model.path)
        assertEquals("apk-7:42:123", model.stableKey)
    }

    @Test
    fun `image and video use media source while ordinary documents keep the type icon`() {
        val image = indexedFile("image", "photo.jpg", FileCategory.IMAGE, "/DCIM/photo.jpg")
        val video = indexedFile("video", "clip.mp4", FileCategory.VIDEO, "/Movies/clip.mp4")
        val document = indexedFile("doc", "note.txt", FileCategory.DOCUMENT, "/Documents/note.txt")

        assertEquals(image.path, (image.thumbnailModel() as java.io.File).path)
        assertEquals(video.path, (video.thumbnailModel() as java.io.File).path)
        assertNull(document.thumbnailModel())
    }

    private fun indexedFile(
        id: String,
        name: String,
        category: FileCategory,
        path: String,
    ) = IndexedFile(
        id = id,
        path = path,
        displayName = name,
        parentPath = path.substringBeforeLast('/'),
        sizeBytes = 42L,
        mimeType = null,
        category = category,
        lastModifiedMillis = 123L,
        volumeId = "primary",
        isDirectory = false,
        contentUri = null,
        origin = StorageOrigin.FILE_SYSTEM,
    )
}
