package com.nuttynest.storage.data.repository

import com.nuttynest.storage.domain.model.ArchiveEntry
import java.io.EOFException
import java.io.IOException
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.channels.FileChannel
import java.nio.charset.Charset

internal data class ParsedZipDirectory(
    val entryCount: Int,
    val encrypted: Boolean,
    val entries: List<ArchiveEntry>,
    val truncated: Boolean,
)

/** Reads ZIP metadata only; entry payloads are never inflated just to render P-20. */
internal object ZipCentralDirectoryParser {
    private const val EOCD_SIGNATURE = 0x06054B50
    private const val CENTRAL_SIGNATURE = 0x02014B50
    private const val EOCD_MIN_BYTES = 22
    private const val MAX_COMMENT_BYTES = 65_535
    private const val MAX_VISIBLE_ENTRIES = 500

    fun parse(channel: FileChannel): ParsedZipDirectory {
        val size = channel.size()
        if (size < EOCD_MIN_BYTES) throw IOException("ZIP is too short")
        val tailSize = minOf(size, (EOCD_MIN_BYTES + MAX_COMMENT_BYTES).toLong()).toInt()
        val tail = ByteBuffer.allocate(tailSize)
        channel.position(size - tailSize)
        readFully(channel, tail)
        val bytes = tail.array()
        val eocd = (tailSize - EOCD_MIN_BYTES downTo 0).firstOrNull {
            littleInt(bytes, it) == EOCD_SIGNATURE
        } ?: throw IOException("ZIP end record is missing")

        val entryCount = littleShort(bytes, eocd + 10)
        val centralOffset = littleUnsignedInt(bytes, eocd + 16)
        if (entryCount == 0xFFFF || centralOffset == 0xFFFF_FFFFL) {
            throw IOException("ZIP64 metadata is not supported yet")
        }

        channel.position(centralOffset)
        val entries = ArrayList<ArchiveEntry>(minOf(entryCount, MAX_VISIBLE_ENTRIES))
        var encrypted = false
        repeat(entryCount) {
            val header = ByteBuffer.allocate(46).order(ByteOrder.LITTLE_ENDIAN)
            readFully(channel, header)
            header.flip()
            if (header.int != CENTRAL_SIGNATURE) throw IOException("Invalid ZIP central directory")
            header.position(8)
            val flags = header.short.toInt() and 0xFFFF
            encrypted = encrypted || flags and 0x1 != 0
            header.position(24)
            val uncompressed = header.int.toLong() and 0xFFFF_FFFFL
            val nameLength = header.short.toInt() and 0xFFFF
            val extraLength = header.short.toInt() and 0xFFFF
            val commentLength = header.short.toInt() and 0xFFFF
            val nameBytes = ByteBuffer.allocate(nameLength)
            readFully(channel, nameBytes)
            val charset = if (flags and 0x800 != 0) Charsets.UTF_8 else Charset.forName("Cp437")
            val name = charset.decode(ByteBuffer.wrap(nameBytes.array())).toString().replace('\\', '/')
            if (entries.size < MAX_VISIBLE_ENTRIES) {
                entries += ArchiveEntry(name, uncompressed, name.endsWith('/'))
            }
            channel.position(channel.position() + extraLength + commentLength)
        }
        return ParsedZipDirectory(entryCount, encrypted, entries, entryCount > entries.size)
    }

    private fun readFully(channel: FileChannel, buffer: ByteBuffer) {
        while (buffer.hasRemaining()) if (channel.read(buffer) < 0) throw EOFException()
    }

    private fun littleShort(bytes: ByteArray, offset: Int): Int =
        (bytes[offset].toInt() and 0xFF) or ((bytes[offset + 1].toInt() and 0xFF) shl 8)

    private fun littleInt(bytes: ByteArray, offset: Int): Int =
        littleUnsignedInt(bytes, offset).toInt()

    private fun littleUnsignedInt(bytes: ByteArray, offset: Int): Long =
        (bytes[offset].toLong() and 0xFF) or
            ((bytes[offset + 1].toLong() and 0xFF) shl 8) or
            ((bytes[offset + 2].toLong() and 0xFF) shl 16) or
            ((bytes[offset + 3].toLong() and 0xFF) shl 24)
}
