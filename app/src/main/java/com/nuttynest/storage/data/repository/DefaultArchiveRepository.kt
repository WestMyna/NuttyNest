package com.nuttynest.storage.data.repository

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import android.provider.OpenableColumns
import android.webkit.MimeTypeMap
import androidx.core.net.toUri
import androidx.documentfile.provider.DocumentFile
import com.nuttynest.storage.data.scan.FileClassifier
import com.nuttynest.storage.di.IoDispatcher
import com.nuttynest.storage.domain.model.ArchiveEntry
import com.nuttynest.storage.domain.model.ArchiveCompression
import com.nuttynest.storage.domain.model.ArchiveExtractionProgress
import com.nuttynest.storage.domain.model.ArchiveFormat
import com.nuttynest.storage.domain.model.ArchiveInspection
import com.nuttynest.storage.domain.model.ArchivePackingProgress
import com.nuttynest.storage.domain.model.FileCategory
import com.nuttynest.storage.domain.model.IndexedFile
import com.nuttynest.storage.domain.model.FileOperationFailure
import com.nuttynest.storage.domain.model.FileOperationResult
import com.nuttynest.storage.domain.model.StorageOrigin
import com.nuttynest.storage.domain.repository.ArchiveRepository
import com.nuttynest.storage.domain.repository.FileIndexRepository
import com.nuttynest.storage.domain.repository.StorageStatsRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.io.FileNotFoundException
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.IOException
import java.io.OutputStream
import java.nio.channels.FileChannel
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import net.lingala.zip4j.exception.ZipException
import net.lingala.zip4j.io.inputstream.ZipInputStream
import net.lingala.zip4j.io.outputstream.ZipOutputStream
import net.lingala.zip4j.model.ZipParameters
import net.lingala.zip4j.model.enums.AesKeyStrength
import net.lingala.zip4j.model.enums.CompressionLevel
import net.lingala.zip4j.model.enums.CompressionMethod
import net.lingala.zip4j.model.enums.EncryptionMethod
import org.apache.commons.compress.PasswordRequiredException
import org.apache.commons.compress.archivers.sevenz.SevenZArchiveEntry
import org.apache.commons.compress.archivers.sevenz.SevenZFile
import org.apache.commons.compress.archivers.sevenz.SevenZMethod
import org.apache.commons.compress.archivers.sevenz.SevenZMethodConfiguration
import org.apache.commons.compress.archivers.sevenz.SevenZOutputFile
import org.tukaani.xz.LZMA2Options

@Singleton
class DefaultArchiveRepository @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val files: FileIndexRepository,
    private val storageStats: StorageStatsRepository,
    @param:IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) : ArchiveRepository {
    override suspend fun inspect(fileId: String): ArchiveInspection = withContext(ioDispatcher) {
        val file = files.getFiles(listOf(fileId)).singleOrNull()
            ?: return@withContext unreadable(fileId, ArchiveFormat.UNKNOWN)
        val format = file.archiveFormat()
        try {
            when (format) {
                ArchiveFormat.ZIP -> file.withChannel { channel ->
                    val parsed = ZipCentralDirectoryParser.parse(channel)
                    ArchiveInspection(
                        fileId = file.id,
                        format = format,
                        entryCount = parsed.entryCount,
                        encrypted = parsed.encrypted,
                        entries = parsed.entries,
                        truncated = parsed.truncated,
                        readable = true,
                    )
                }
                ArchiveFormat.SEVEN_Z -> inspectSevenZ(file)
                else -> unreadable(fileId, format)
            }
        } catch (error: Throwable) {
            if (!file.stillExists()) files.removeFiles(listOf(file.id))
            if (format == ArchiveFormat.SEVEN_Z && error.isPasswordRequired()) {
                ArchiveInspection(
                    fileId = file.id,
                    format = format,
                    entryCount = null,
                    encrypted = true,
                    entries = emptyList(),
                    truncated = false,
                    readable = true,
                )
            } else {
                unreadable(fileId, format)
            }
        }
    }

    override suspend fun extractToNewDirectory(
        fileId: String,
        password: CharArray?,
        onProgress: (ArchiveExtractionProgress) -> Unit,
    ): FileOperationResult = withContext(ioDispatcher) {
        val archive = files.getFiles(listOf(fileId)).singleOrNull()
            ?: return@withContext FileOperationResult.Rejected(FileOperationFailure.NOT_FOUND)
        val inspection = inspect(fileId)
        if (inspection.format !in setOf(ArchiveFormat.ZIP, ArchiveFormat.SEVEN_Z) || !inspection.readable) {
            return@withContext FileOperationResult.Rejected(FileOperationFailure.UNSUPPORTED)
        }
        if (inspection.encrypted == true && (password == null || password.isEmpty())) {
            return@withContext FileOperationResult.Rejected(FileOperationFailure.PASSWORD_REQUIRED)
        }
        val entryCount = inspection.entryCount ?: 0
        if (entryCount > MAX_EXTRACTED_ENTRIES) {
            return@withContext FileOperationResult.Rejected(FileOperationFailure.UNSUPPORTED)
        }
        val expectedBytes = inspection.entries.sumOf { it.uncompressedBytes }
        val availableBytes = storageStats.currentSummary().availableBytes.coerceAtLeast(0L)
        val byteLimit = (availableBytes * 9L / 10L).coerceAtMost(MAX_EXTRACTED_BYTES)
        if (expectedBytes > byteLimit) {
            return@withContext FileOperationResult.Rejected(FileOperationFailure.INSUFFICIENT_SPACE)
        }
        val extractionPassword = password?.copyOf()
        try {
            when (archive.origin) {
                StorageOrigin.FILE_SYSTEM, StorageOrigin.APP_PRIVATE ->
                    extractToFileSystem(archive, extractionPassword, entryCount, expectedBytes, byteLimit, onProgress)
                StorageOrigin.SAF ->
                    extractToSaf(archive, extractionPassword, entryCount, expectedBytes, byteLimit, onProgress)
                StorageOrigin.MEDIA_STORE ->
                    FileOperationResult.Rejected(FileOperationFailure.PERMISSION_REQUIRED)
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Throwable) {
            FileOperationResult.Rejected(FileOperationFailure.WRITE_FAILED)
        } finally {
            extractionPassword?.fill('\u0000')
        }
    }

    override suspend fun pack(
        sourceUris: List<String>,
        destinationUri: String,
        format: ArchiveFormat,
        compression: ArchiveCompression,
        password: CharArray?,
        onProgress: (ArchivePackingProgress) -> Unit,
    ): FileOperationResult = withContext(ioDispatcher) {
        if (sourceUris.isEmpty() || sourceUris.size > MAX_EXTRACTED_ENTRIES) {
            return@withContext FileOperationResult.Rejected(FileOperationFailure.UNSUPPORTED)
        }
        if (format !in setOf(ArchiveFormat.ZIP, ArchiveFormat.SEVEN_Z)) {
            return@withContext FileOperationResult.Rejected(FileOperationFailure.UNSUPPORTED)
        }
        if (format == ArchiveFormat.SEVEN_Z && !password.isNullOrEmptyCompat()) {
            return@withContext FileOperationResult.Rejected(FileOperationFailure.UNSUPPORTED)
        }
        val sources = runCatching { resolvePackSources(sourceUris) }.getOrElse {
            return@withContext FileOperationResult.Rejected(FileOperationFailure.READ_FAILED)
        }
        val knownBytes = sources.sumOf { it.size.coerceAtLeast(0L) }
        if (knownBytes > MAX_EXTRACTED_BYTES) {
            return@withContext FileOperationResult.Rejected(FileOperationFailure.INSUFFICIENT_SPACE)
        }
        val destination = destinationUri.toUri()
        persistArchivePermission(destination)
        val packingPassword = password?.takeIf { it.isNotEmpty() }?.copyOf()
        try {
            when (format) {
                ArchiveFormat.ZIP -> packZip(sources, destination, compression, packingPassword, onProgress)
                ArchiveFormat.SEVEN_Z -> packSevenZ(sources, destination, compression, onProgress)
                else -> error("Unsupported archive format")
            }
            destination.toPackedIndexedFile(format)?.let { packed ->
                files.upsertFiles(listOf(packed), operationScanId())
            }
            FileOperationResult.Completed(sources.size)
        } catch (cancelled: CancellationException) {
            deleteDestination(destination)
            throw cancelled
        } catch (_: Throwable) {
            deleteDestination(destination)
            FileOperationResult.Rejected(FileOperationFailure.WRITE_FAILED)
        } finally {
            packingPassword?.fill('\u0000')
        }
    }

    private suspend fun packZip(
        sources: List<PackSource>,
        destination: Uri,
        compression: ArchiveCompression,
        password: CharArray?,
        onProgress: (ArchivePackingProgress) -> Unit,
    ) {
        val totalBytes = sources.sumOf { it.size.coerceAtLeast(0L) }
        val rawOutput = context.contentResolver.openOutputStream(destination, "w")
            ?: throw IOException("Cannot create ZIP")
        val zip = if (password == null) {
            ZipOutputStream(rawOutput.buffered())
        } else {
            ZipOutputStream(rawOutput.buffered(), password)
        }
        zip.use { output ->
            var completed = 0
            var readBytes = 0L
            sources.forEach { source ->
                currentCoroutineContext().ensureActive()
                val parameters = ZipParameters().apply {
                    compressionMethod = CompressionMethod.DEFLATE
                    compressionLevel = when (compression) {
                        ArchiveCompression.FAST -> CompressionLevel.FASTEST
                        ArchiveCompression.BALANCED -> CompressionLevel.NORMAL
                        ArchiveCompression.SMALLEST -> CompressionLevel.MAXIMUM
                    }
                    fileNameInZip = source.entryName
                    if (source.size >= 0L) entrySize = source.size
                    if (password != null) {
                        isEncryptFiles = true
                        encryptionMethod = EncryptionMethod.AES
                        aesKeyStrength = AesKeyStrength.KEY_STRENGTH_256
                    }
                }
                output.putNextEntry(parameters)
                context.contentResolver.openInputStream(source.uri)?.buffered()?.use { input ->
                    readBytes = copyPackSource(input, readBytes, MAX_EXTRACTED_BYTES, { copied ->
                        onProgress(ArchivePackingProgress(source.entryName, completed, sources.size, copied, totalBytes))
                    }) { buffer, count -> output.write(buffer, 0, count) }
                } ?: throw IOException("Cannot read source")
                output.closeEntry()
                completed++
                onProgress(ArchivePackingProgress(source.entryName, completed, sources.size, readBytes, totalBytes))
            }
        }
    }

    private suspend fun packSevenZ(
        sources: List<PackSource>,
        destination: Uri,
        compression: ArchiveCompression,
        onProgress: (ArchivePackingProgress) -> Unit,
    ) {
        val descriptor = context.contentResolver.openFileDescriptor(destination, "rw")
            ?: throw IOException("Cannot create 7Z")
        descriptor.use { pfd ->
            FileOutputStream(pfd.fileDescriptor).channel.use { channel ->
                channel.truncate(0L)
                SevenZOutputFile(channel).use { output ->
                    val preset = when (compression) {
                        ArchiveCompression.FAST -> 1
                        ArchiveCompression.BALANCED -> 6
                        ArchiveCompression.SMALLEST -> 9
                    }
                    output.setContentMethods(
                        listOf(SevenZMethodConfiguration(SevenZMethod.LZMA2, LZMA2Options(preset))),
                    )
                    val totalBytes = sources.sumOf { it.size.coerceAtLeast(0L) }
                    var completed = 0
                    var readBytes = 0L
                    sources.forEach { source ->
                        currentCoroutineContext().ensureActive()
                        output.putArchiveEntry(SevenZArchiveEntry().apply {
                            name = source.entryName
                            if (source.size >= 0L) size = source.size
                        })
                        context.contentResolver.openInputStream(source.uri)?.buffered()?.use { input ->
                            readBytes = copyPackSource(input, readBytes, MAX_EXTRACTED_BYTES, { copied ->
                                onProgress(ArchivePackingProgress(source.entryName, completed, sources.size, copied, totalBytes))
                            }) { buffer, count -> output.write(buffer, 0, count) }
                        } ?: throw IOException("Cannot read source")
                        output.closeArchiveEntry()
                        completed++
                        onProgress(ArchivePackingProgress(source.entryName, completed, sources.size, readBytes, totalBytes))
                    }
                }
            }
        }
    }

    private suspend fun copyPackSource(
        input: java.io.InputStream,
        initialRead: Long,
        limit: Long,
        onBytes: (Long) -> Unit,
        write: (ByteArray, Int) -> Unit,
    ): Long {
        val buffer = ByteArray(COPY_BUFFER_BYTES)
        var total = initialRead
        var lastProgressAt = 0L
        while (true) {
            currentCoroutineContext().ensureActive()
            val count = input.read(buffer)
            if (count < 0) break
            total += count
            if (total > limit) throw IOException("Archive source limit exceeded")
            write(buffer, count)
            val now = System.currentTimeMillis()
            if (now - lastProgressAt >= PROGRESS_INTERVAL_MILLIS) {
                lastProgressAt = now
                onBytes(total)
            }
        }
        return total
    }

    private fun resolvePackSources(sourceUris: List<String>): List<PackSource> {
        val usedNames = linkedSetOf<String>()
        return sourceUris.distinct().mapIndexed { index, rawUri ->
            val uri = rawUri.toUri()
            var displayName: String? = null
            var size = -1L
            context.contentResolver.query(
                uri,
                arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE),
                null,
                null,
                null,
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    val sizeIndex = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (nameIndex >= 0 && !cursor.isNull(nameIndex)) displayName = cursor.getString(nameIndex)
                    if (sizeIndex >= 0 && !cursor.isNull(sizeIndex)) size = cursor.getLong(sizeIndex)
                }
            }
            val safeName = displayName
                ?.substringAfterLast('/')
                ?.substringAfterLast('\\')
                ?.replace('\u0000', '_')
                ?.takeIf { it.isNotBlank() && it != "." && it != ".." }
                ?: "file-${index + 1}"
            val entryName = uniqueArchiveEntryName(safeName, usedNames)
            usedNames += entryName
            PackSource(uri, entryName, size)
        }
    }

    private fun uniqueArchiveEntryName(name: String, usedNames: Set<String>): String {
        if (name !in usedNames) return name
        val extension = name.substringAfterLast('.', "").takeIf { it.isNotEmpty() }
        val base = if (extension == null) name else name.removeSuffix(".$extension")
        var attempt = 2
        while (attempt <= 9999) {
            val candidate = if (extension == null) "$base ($attempt)" else "$base ($attempt).$extension"
            if (candidate !in usedNames) return candidate
            attempt++
        }
        throw IOException("Too many duplicate source names")
    }

    private fun Uri.toPackedIndexedFile(format: ArchiveFormat): IndexedFile? {
        val writableParent = resolveWritableParent() ?: return null
        var displayName = if (format == ArchiveFormat.ZIP) "NuttyNest.zip" else "NuttyNest.7z"
        var size = 0L
        context.contentResolver.query(
            this,
            arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE),
            null,
            null,
            null,
        )?.use { cursor ->
            if (cursor.moveToFirst()) {
                val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                val sizeIndex = cursor.getColumnIndex(OpenableColumns.SIZE)
                if (nameIndex >= 0 && !cursor.isNull(nameIndex)) displayName = cursor.getString(nameIndex)
                if (sizeIndex >= 0 && !cursor.isNull(sizeIndex)) size = cursor.getLong(sizeIndex)
            }
        }
        val mime = context.contentResolver.getType(this) ?: when (format) {
            ArchiveFormat.ZIP -> "application/zip"
            ArchiveFormat.SEVEN_Z -> "application/x-7z-compressed"
            else -> "application/octet-stream"
        }
        return IndexedFile(
            id = toString(),
            path = toString(),
            displayName = displayName,
            parentPath = writableParent.uri,
            sizeBytes = size,
            mimeType = mime,
            category = FileCategory.ARCHIVE,
            lastModifiedMillis = System.currentTimeMillis(),
            volumeId = writableParent.volumeId,
            isDirectory = false,
            contentUri = toString(),
            origin = StorageOrigin.SAF,
        )
    }

    /**
     * ACTION_CREATE_DOCUMENT grants the created document URI, not a synthetic
     * `content://…/document` parent. Reuse a persisted SAF tree only when it
     * actually contains the new document; otherwise the next scan will index
     * the archive instead of storing a parent URI that cannot be written to.
     */
    private fun Uri.resolveWritableParent(): WritableSafParent? {
        if (!DocumentsContract.isDocumentUri(context, this)) return null
        val destinationId = runCatching { DocumentsContract.getDocumentId(this) }.getOrNull() ?: return null
        val parentId = destinationId.substringBeforeLast('/', missingDelimiterValue = "")
        if (parentId.isEmpty()) return null
        val permission = context.contentResolver.persistedUriPermissions
            .asSequence()
            .filter { it.isReadPermission && it.isWritePermission }
            .mapNotNull { persisted ->
                val treeId = runCatching { DocumentsContract.getTreeDocumentId(persisted.uri) }.getOrNull()
                    ?: return@mapNotNull null
                if (destinationId == treeId || destinationId.startsWith("$treeId/")) {
                    persisted.uri to treeId.length
                } else {
                    null
                }
            }
            .maxByOrNull { (_, prefixLength) -> prefixLength }
            ?.first
            ?: return null
        return runCatching {
            WritableSafParent(
                uri = DocumentsContract.buildDocumentUriUsingTree(permission, parentId).toString(),
                volumeId = "saf:${permission.toString().hashCode()}",
            )
        }.getOrNull()
    }

    private fun IndexedFile.stillExists(): Boolean = when (origin) {
        StorageOrigin.FILE_SYSTEM, StorageOrigin.APP_PRIVATE -> File(path).exists()
        StorageOrigin.SAF, StorageOrigin.MEDIA_STORE -> {
            val uri = contentUri?.toUri()
            if (uri == null) false else {
                try {
                    context.contentResolver.openFileDescriptor(uri, "r")?.use { true } ?: false
                } catch (_: FileNotFoundException) {
                    false
                } catch (_: IllegalArgumentException) {
                    false
                } catch (_: SecurityException) {
                    // A revoked grant is not proof that the file itself disappeared.
                    true
                } catch (_: IOException) {
                    true
                } catch (_: RuntimeException) {
                    true
                }
            }
        }
    }

    private fun deleteDestination(uri: Uri) {
        runCatching {
            if (DocumentsContract.isDocumentUri(context, uri)) {
                DocumentsContract.deleteDocument(context.contentResolver, uri)
            } else {
                context.contentResolver.delete(uri, null, null)
            }
        }
    }

    private fun persistArchivePermission(uri: Uri) {
        if (uri.scheme != "content") return
        runCatching {
            context.contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION,
            )
        }
    }

    private suspend fun inspectSevenZ(file: IndexedFile): ArchiveInspection = file.withChannel { channel ->
        SevenZFile.builder()
            .setSeekableByteChannel(channel)
            .setMaxMemoryLimitKiB(SEVEN_Z_MEMORY_LIMIT_KIB)
            .get()
            .use { archive ->
                var count = 0
                var encrypted = false
                val preview = ArrayList<ArchiveEntry>(MAX_PREVIEW_ENTRIES)
                archive.entries.forEach { entry ->
                    count++
                    encrypted = encrypted ||
                        (entry.contentMethods?.any { it.method == SevenZMethod.AES256SHA256 } == true)
                    if (preview.size < MAX_PREVIEW_ENTRIES) {
                        preview += ArchiveEntry(
                            path = entry.name.orEmpty(),
                            uncompressedBytes = entry.size.coerceAtLeast(0L),
                            isDirectory = entry.isDirectory,
                        )
                    }
                }
                ArchiveInspection(
                    fileId = file.id,
                    format = ArchiveFormat.SEVEN_Z,
                    entryCount = count,
                    encrypted = encrypted,
                    entries = preview,
                    truncated = count > preview.size,
                    readable = true,
                )
            }
    }

    private fun unreadable(fileId: String, format: ArchiveFormat) = ArchiveInspection(
        fileId = fileId,
        format = format,
        entryCount = null,
        encrypted = null,
        entries = emptyList(),
        truncated = false,
        readable = false,
    )

    private suspend fun extractToFileSystem(
        archive: IndexedFile,
        password: CharArray?,
        totalEntries: Int,
        expectedBytes: Long,
        byteLimit: Long,
        onProgress: (ArchiveExtractionProgress) -> Unit,
    ): FileOperationResult {
        val parent = File(archive.parentPath)
        if (!parent.isDirectory || !parent.canWrite()) {
            return FileOperationResult.Rejected(FileOperationFailure.PERMISSION_REQUIRED)
        }
        val root = uniqueFile(parent, archive.displayName.archiveBaseName())
        if (!root.mkdir()) return FileOperationResult.Rejected(FileOperationFailure.WRITE_FAILED)
        val created = mutableListOf(root.toIndexedFile(archive, parent.absolutePath))
        return try {
            var completed = 0
            var written = 0L
            archive.withArchiveReader(password) { reader ->
                while (true) {
                    currentCoroutineContext().ensureActive()
                    val entry = reader.nextEntry() ?: break
                    val relative = normalizeArchiveEntryPath(entry.path)
                    if (relative.isEmpty()) continue
                    val target = File(root, relative.joinToString(File.separator))
                    val canonicalRoot = root.canonicalPath + File.separator
                    if (!target.canonicalPath.startsWith(canonicalRoot)) throw UnsafeArchivePathException()
                    if (entry.isDirectory) {
                        if (!target.mkdirs() && !target.isDirectory) throw IOException("Cannot create directory")
                    } else {
                        if (!target.parentFile.orEmptyDirectory()) throw IOException("Cannot create parent directory")
                        if (target.exists()) throw IOException("Duplicate archive entry")
                        target.outputStream().buffered().use { output ->
                            written = copyEntry(reader, output, written, byteLimit) { copied ->
                                onProgress(ArchiveExtractionProgress(entry.path, completed, totalEntries, copied, expectedBytes))
                            }
                        }
                    }
                    completed++
                    created += target.toIndexedFile(archive, target.parentFile?.absolutePath ?: root.absolutePath)
                    onProgress(ArchiveExtractionProgress(entry.path, completed, totalEntries, written, expectedBytes))
                }
            }
            files.upsertFiles(created.distinctBy(IndexedFile::id), operationScanId())
            FileOperationResult.Completed(completed)
        } catch (cancelled: CancellationException) {
            root.deleteRecursively()
            throw cancelled
        } catch (_: UnsafeArchivePathException) {
            root.deleteRecursively()
            FileOperationResult.Rejected(FileOperationFailure.UNSUPPORTED)
        } catch (error: Throwable) {
            root.deleteRecursively()
            FileOperationResult.Rejected(error.archiveFailure(password != null))
        }
    }

    private suspend fun extractToSaf(
        archive: IndexedFile,
        password: CharArray?,
        totalEntries: Int,
        expectedBytes: Long,
        byteLimit: Long,
        onProgress: (ArchiveExtractionProgress) -> Unit,
    ): FileOperationResult {
        val parent = archive.parentPath.toUri()
        val root = createUniqueSafDirectory(parent, archive.displayName.archiveBaseName())
            ?: return FileOperationResult.Rejected(FileOperationFailure.WRITE_FAILED)
        val created = mutableListOf(root.toIndexedFile(archive, archive.parentPath))
        return try {
            var completed = 0
            var written = 0L
            archive.withArchiveReader(password) { reader ->
                while (true) {
                    currentCoroutineContext().ensureActive()
                    val entry = reader.nextEntry() ?: break
                    val relative = normalizeArchiveEntryPath(entry.path)
                    if (relative.isEmpty()) continue
                    val (target, targetParentUri) = if (entry.isDirectory) {
                        val targetParent = ensureSafDirectory(root, relative.dropLast(1))
                        val name = relative.last()
                        val directory = findSafChild(targetParent, name)?.takeIf { it.isDirectory }?.uri
                            ?: DocumentsContract.createDocument(
                                context.contentResolver,
                                targetParent,
                                DocumentsContract.Document.MIME_TYPE_DIR,
                                name,
                            )
                            ?: throw IOException("Cannot create directory")
                        directory to targetParent.toString()
                    } else {
                        val targetParent = ensureSafDirectory(root, relative.dropLast(1))
                        val name = relative.last()
                        if (findSafChild(targetParent, name) != null) throw IOException("Duplicate archive entry")
                        val mime = MimeTypeMap.getSingleton().getMimeTypeFromExtension(name.substringAfterLast('.', ""))
                            ?: "application/octet-stream"
                        val document = DocumentsContract.createDocument(
                            context.contentResolver,
                            targetParent,
                            mime,
                            name,
                        ) ?: throw IOException("Cannot create file")
                        context.contentResolver.openOutputStream(document, "w")?.buffered()?.use { output ->
                            written = copyEntry(reader, output, written, byteLimit) { copied ->
                                onProgress(ArchiveExtractionProgress(entry.path, completed, totalEntries, copied, expectedBytes))
                            }
                        } ?: throw IOException("Cannot write file")
                        document to targetParent.toString()
                    }
                    completed++
                    created += target.toIndexedFile(archive, targetParentUri)
                    onProgress(ArchiveExtractionProgress(entry.path, completed, totalEntries, written, expectedBytes))
                }
            }
            files.upsertFiles(created.distinctBy(IndexedFile::id), operationScanId())
            FileOperationResult.Completed(completed)
        } catch (cancelled: CancellationException) {
            runCatching { DocumentsContract.deleteDocument(context.contentResolver, root) }
            throw cancelled
        } catch (_: UnsafeArchivePathException) {
            runCatching { DocumentsContract.deleteDocument(context.contentResolver, root) }
            FileOperationResult.Rejected(FileOperationFailure.UNSUPPORTED)
        } catch (error: Throwable) {
            runCatching { DocumentsContract.deleteDocument(context.contentResolver, root) }
            FileOperationResult.Rejected(error.archiveFailure(password != null))
        }
    }

    private suspend fun copyEntry(
        input: ArchiveReader,
        output: OutputStream,
        initialWritten: Long,
        limit: Long,
        onBytes: (Long) -> Unit,
    ): Long {
        val buffer = ByteArray(COPY_BUFFER_BYTES)
        var total = initialWritten
        var lastProgressAt = 0L
        while (true) {
            currentCoroutineContext().ensureActive()
            val read = input.read(buffer)
            if (read < 0) break
            total += read
            if (total > limit) throw IOException("Archive exceeds extraction limit")
            output.write(buffer, 0, read)
            val now = System.currentTimeMillis()
            if (now - lastProgressAt >= PROGRESS_INTERVAL_MILLIS) {
                lastProgressAt = now
                onBytes(total)
            }
        }
        return total
    }

    private suspend fun <T> IndexedFile.withArchiveReader(
        password: CharArray?,
        block: suspend (ArchiveReader) -> T,
    ): T = when (archiveFormat()) {
        ArchiveFormat.ZIP -> {
            val source = context.openIndexedFile(this).buffered()
            try {
                val zip = if (password == null) ZipInputStream(source) else ZipInputStream(source, password)
                ZipArchiveReader(zip).use { block(it) }
            } catch (error: Throwable) {
                runCatching { source.close() }
                throw error
            }
        }
        ArchiveFormat.SEVEN_Z -> withChannel { channel ->
            val builder = SevenZFile.builder()
                .setSeekableByteChannel(channel)
                .setMaxMemoryLimitKiB(SEVEN_Z_MEMORY_LIMIT_KIB)
            if (password != null) builder.setPassword(password)
            SevenZArchiveReader(builder.get()).use { block(it) }
        }
        else -> throw IOException("Unsupported archive")
    }

    private fun Throwable.archiveFailure(passwordProvided: Boolean): FileOperationFailure = when {
        isPasswordRequired() -> if (passwordProvided) {
            FileOperationFailure.WRONG_PASSWORD
        } else {
            FileOperationFailure.PASSWORD_REQUIRED
        }
        this is ZipException && type == ZipException.Type.WRONG_PASSWORD -> FileOperationFailure.WRONG_PASSWORD
        else -> FileOperationFailure.WRITE_FAILED
    }

    private fun Throwable.isPasswordRequired(): Boolean {
        var current: Throwable? = this
        while (current != null) {
            if (current is PasswordRequiredException) return true
            if (current is ZipException && current.type == ZipException.Type.WRONG_PASSWORD) return true
            val message = current.message.orEmpty().lowercase()
            if (
                "password" in message ||
                "checksum verification failed" in message ||
                "aes256" in message
            ) return true
            current = current.cause
        }
        return false
    }

    private data class ReaderEntry(
        val path: String,
        val isDirectory: Boolean,
    )

    private interface ArchiveReader : AutoCloseable {
        fun nextEntry(): ReaderEntry?
        fun read(buffer: ByteArray): Int
    }

    private class ZipArchiveReader(
        private val source: ZipInputStream,
    ) : ArchiveReader {
        override fun nextEntry(): ReaderEntry? = source.nextEntry?.let { entry ->
            ReaderEntry(entry.fileName, entry.isDirectory)
        }

        override fun read(buffer: ByteArray): Int = source.read(buffer)

        override fun close() = source.close()
    }

    private class SevenZArchiveReader(
        private val source: SevenZFile,
    ) : ArchiveReader {
        override fun nextEntry(): ReaderEntry? = source.nextEntry?.let { entry ->
            ReaderEntry(entry.name.orEmpty(), entry.isDirectory)
        }

        override fun read(buffer: ByteArray): Int = source.read(buffer)

        override fun close() = source.close()
    }

    private fun ensureSafDirectory(root: Uri, segments: List<String>): Uri =
        segments.fold(root) { parent, name ->
            findSafChild(parent, name)?.takeIf { it.isDirectory }?.uri
                ?: DocumentsContract.createDocument(
                    context.contentResolver,
                    parent,
                    DocumentsContract.Document.MIME_TYPE_DIR,
                    name,
                )
                ?: throw IOException("Cannot create directory")
        }

    private fun createUniqueSafDirectory(parent: Uri, base: String): Uri? {
        var attempt = 1
        while (attempt <= 999) {
            val name = if (attempt == 1) base else "$base ($attempt)"
            if (findSafChild(parent, name) == null) {
                return DocumentsContract.createDocument(
                    context.contentResolver,
                    parent,
                    DocumentsContract.Document.MIME_TYPE_DIR,
                    name,
                )
            }
            attempt++
        }
        return null
    }

    private fun findSafChild(parent: Uri, name: String): SafChild? {
        val parentId = DocumentsContract.getDocumentId(parent)
        val children = DocumentsContract.buildChildDocumentsUriUsingTree(parent, parentId)
        val projection = arrayOf(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME,
            DocumentsContract.Document.COLUMN_MIME_TYPE,
        )
        return context.contentResolver.query(children, projection, null, null, null)?.use { cursor ->
            val idColumn = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
            val nameColumn = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
            val mimeColumn = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_MIME_TYPE)
            while (cursor.moveToNext()) {
                if (cursor.getString(nameColumn) == name) {
                    val uri = DocumentsContract.buildDocumentUriUsingTree(parent, cursor.getString(idColumn))
                    return@use SafChild(
                        uri,
                        cursor.getString(mimeColumn) == DocumentsContract.Document.MIME_TYPE_DIR,
                    )
                }
            }
            null
        }
    }

    private fun uniqueFile(parent: File, base: String): File {
        var attempt = 1
        while (attempt <= 999) {
            val candidate = File(parent, if (attempt == 1) base else "$base ($attempt)")
            if (!candidate.exists()) return candidate
            attempt++
        }
        throw IOException("Cannot create unique directory")
    }

    private fun File?.orEmptyDirectory(): Boolean = this != null && (mkdirs() || isDirectory)

    private fun File.toIndexedFile(source: IndexedFile, parent: String) = IndexedFile(
        id = absolutePath,
        path = absolutePath,
        displayName = name,
        parentPath = parent,
        sizeBytes = if (isFile) length() else 0L,
        mimeType = null,
        category = FileClassifier.classify(name, null, isDirectory),
        lastModifiedMillis = lastModified(),
        volumeId = source.volumeId,
        isDirectory = isDirectory,
        contentUri = null,
        origin = source.origin,
    )

    private fun Uri.toIndexedFile(source: IndexedFile, parent: String): IndexedFile {
        val document = DocumentFile.fromSingleUri(context, this)
        val name = document?.name.orEmpty()
        val type = document?.type
        val directory = document?.isDirectory == true
        return IndexedFile(
            id = toString(),
            path = toString(),
            displayName = name,
            parentPath = parent,
            sizeBytes = if (document?.isFile == true) document.length() else 0L,
            mimeType = type,
            category = FileClassifier.classify(name, type, directory),
            lastModifiedMillis = document?.lastModified() ?: 0L,
            volumeId = source.volumeId,
            isDirectory = directory,
            contentUri = toString(),
            origin = StorageOrigin.SAF,
        )
    }

    private fun String.archiveBaseName(): String = substringBeforeLast('.', this).ifBlank { "NuttyNest" }

    private fun operationScanId() = "archive:${System.currentTimeMillis()}"

    private data class SafChild(val uri: Uri, val isDirectory: Boolean)
    private data class PackSource(val uri: Uri, val entryName: String, val size: Long)
    private data class WritableSafParent(val uri: String, val volumeId: String)

    private suspend fun <T> IndexedFile.withChannel(block: suspend (FileChannel) -> T): T = when (origin) {
        StorageOrigin.FILE_SYSTEM, StorageOrigin.APP_PRIVATE ->
            FileInputStream(path).use { block(it.channel) }
        StorageOrigin.MEDIA_STORE, StorageOrigin.SAF -> {
            val uri = contentUri?.toUri() ?: throw IOException("Missing archive URI")
            context.contentResolver.openFileDescriptor(uri, "r")?.use { descriptor ->
                FileInputStream(descriptor.fileDescriptor).use { block(it.channel) }
            } ?: throw IOException("Cannot open archive")
        }
    }

    private fun IndexedFile.archiveFormat(): ArchiveFormat = when (displayName.substringAfterLast('.', "").lowercase()) {
        "zip" -> ArchiveFormat.ZIP
        "7z" -> ArchiveFormat.SEVEN_Z
        "tar" -> ArchiveFormat.TAR
        "gz", "gzip", "tgz" -> ArchiveFormat.GZIP
        "rar" -> ArchiveFormat.RAR
        else -> ArchiveFormat.UNKNOWN
    }

    private companion object {
        const val MAX_EXTRACTED_ENTRIES = 10_000
        const val MAX_EXTRACTED_BYTES = 20L * 1024L * 1024L * 1024L
        const val MAX_PREVIEW_ENTRIES = 200
        const val SEVEN_Z_MEMORY_LIMIT_KIB = 64 * 1024
        const val COPY_BUFFER_BYTES = 64 * 1024
        const val PROGRESS_INTERVAL_MILLIS = 100L
    }
}

private fun CharArray?.isNullOrEmptyCompat(): Boolean = this == null || isEmpty()
