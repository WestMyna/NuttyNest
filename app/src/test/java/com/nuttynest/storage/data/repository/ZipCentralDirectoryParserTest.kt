package com.nuttynest.storage.data.repository

import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.ByteArrayInputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import net.lingala.zip4j.ZipFile
import net.lingala.zip4j.model.ZipParameters
import net.lingala.zip4j.model.enums.AesKeyStrength
import net.lingala.zip4j.model.enums.EncryptionMethod

class ZipCentralDirectoryParserTest {
    @Test
    fun readsCentralDirectoryWithoutInflatingPayloads() {
        val archive = createZip(
            "folder/" to byteArrayOf(),
            "folder/松果.txt" to "real content".encodeToByteArray(),
        )

        val parsed = FileInputStream(archive).use { ZipCentralDirectoryParser.parse(it.channel) }

        assertEquals(2, parsed.entryCount)
        assertFalse(parsed.encrypted)
        assertFalse(parsed.truncated)
        assertTrue(parsed.entries.first().isDirectory)
        assertEquals("folder/松果.txt", parsed.entries.last().path)
        assertEquals(12L, parsed.entries.last().uncompressedBytes)
        archive.delete()
    }

    @Test(expected = java.io.IOException::class)
    fun rejectsFilesThatAreNotZipArchives() {
        val invalid = File.createTempFile("not-a-zip", ".zip").apply { writeText("hello") }
        try {
            FileInputStream(invalid).use { ZipCentralDirectoryParser.parse(it.channel) }
        } finally {
            invalid.delete()
        }
    }

    @Test
    fun detectsAesEncryptedZipWithoutReadingItsPayload() {
        val archive = File.createTempFile("nutty-encrypted", ".zip")
        val password = "Acorn-2468".toCharArray()
        try {
            ZipFile(archive, password).addStream(
                ByteArrayInputStream("secret".encodeToByteArray()),
                ZipParameters().apply {
                    fileNameInZip = "secret.txt"
                    isEncryptFiles = true
                    encryptionMethod = EncryptionMethod.AES
                    aesKeyStrength = AesKeyStrength.KEY_STRENGTH_256
                },
            )

            val parsed = FileInputStream(archive).use { ZipCentralDirectoryParser.parse(it.channel) }

            assertEquals(1, parsed.entryCount)
            assertTrue(parsed.encrypted)
            assertEquals("secret.txt", parsed.entries.single().path)
        } finally {
            password.fill('\u0000')
            archive.delete()
        }
    }

    private fun createZip(vararg entries: Pair<String, ByteArray>): File =
        File.createTempFile("nutty-archive", ".zip").also { file ->
            ZipOutputStream(FileOutputStream(file)).use { output ->
                entries.forEach { (name, bytes) ->
                    output.putNextEntry(ZipEntry(name))
                    output.write(bytes)
                    output.closeEntry()
                }
            }
        }
}
