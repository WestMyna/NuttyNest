package com.nuttynest.storage.data.repository

import android.content.ContentValues
import android.content.Context
import android.os.Build
import android.os.SystemClock
import android.provider.DocumentsContract
import android.provider.MediaStore
import androidx.core.content.FileProvider
import androidx.core.net.toUri
import androidx.documentfile.provider.DocumentFile
import androidx.room.withTransaction
import com.nuttynest.storage.data.local.NuttyNestDatabase
import com.nuttynest.storage.data.local.dao.FileIndexDao
import com.nuttynest.storage.data.mapper.toDomain
import com.nuttynest.storage.data.mapper.toEntity
import com.nuttynest.storage.di.IoDispatcher
import com.nuttynest.storage.domain.model.ConflictPolicy
import com.nuttynest.storage.domain.model.ExternalFileAction
import com.nuttynest.storage.domain.model.ExternalFileResult
import com.nuttynest.storage.domain.model.FileOperationFailure
import com.nuttynest.storage.domain.model.FileOperationResult
import com.nuttynest.storage.domain.model.IndexedFile
import com.nuttynest.storage.domain.model.StorageOrigin
import com.nuttynest.storage.domain.model.TransferMode
import com.nuttynest.storage.domain.model.TransferProgress
import com.nuttynest.storage.domain.model.TransferResult
import com.nuttynest.storage.domain.repository.FileOperationsRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlin.coroutines.coroutineContext

@Singleton
class DefaultFileOperationsRepository @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val database: NuttyNestDatabase,
    private val fileIndexDao: FileIndexDao,
    @param:IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) : FileOperationsRepository {

    private val pendingMutex = Mutex()
    private val pendingTransfers = mutableMapOf<String, PendingTransferConfirmation>()
    private val pendingRenames = mutableMapOf<String, PendingRename>()

    override suspend fun prepareExternalAction(fileIds: Collection<String>): ExternalFileResult =
        withContext(ioDispatcher) {
            val files = fileIndexDao.getByIds(fileIds.distinct()).map { it.toDomain() }
                .filterNot(IndexedFile::isDirectory)
            if (files.isEmpty()) return@withContext ExternalFileResult.Rejected(FileOperationFailure.NOT_FOUND)
            val uris = runCatching { files.map(::externalUri) }.getOrElse {
                return@withContext ExternalFileResult.Rejected(FileOperationFailure.READ_FAILED)
            }
            ExternalFileResult.Ready(ExternalFileAction(uris, commonMimeType(files)))
        }

    override suspend fun rename(fileId: String, newName: String): FileOperationResult =
        withContext(ioDispatcher) {
            val safeName = newName.validatedName()
                ?: return@withContext FileOperationResult.Rejected(FileOperationFailure.INVALID_NAME)
            val source = fileIndexDao.getById(fileId)?.toDomain()
                ?: return@withContext FileOperationResult.Rejected(FileOperationFailure.NOT_FOUND)
            if (safeName == source.displayName) return@withContext FileOperationResult.Completed(1)
            val sibling = fileIndexDao.getChildren(source.parentPath)
                .firstOrNull { it.id != source.id && it.displayName.equals(safeName, ignoreCase = true) }
            if (sibling != null) return@withContext FileOperationResult.Rejected(FileOperationFailure.NAME_CONFLICT)

            val renamed = try {
                renameSource(source, safeName)
            } catch (_: SecurityException) {
                if (source.origin != StorageOrigin.MEDIA_STORE || Build.VERSION.SDK_INT < 30) {
                    return@withContext FileOperationResult.Rejected(FileOperationFailure.PERMISSION_REQUIRED)
                }
                val uri = source.contentUri
                    ?: return@withContext FileOperationResult.Rejected(FileOperationFailure.NOT_FOUND)
                val operationId = UUID.randomUUID().toString()
                pendingMutex.withLock { pendingRenames[operationId] = PendingRename(source.id, safeName) }
                return@withContext FileOperationResult.NeedsConfirmation(operationId, listOf(uri), 0)
            } catch (_: IOException) {
                return@withContext FileOperationResult.Rejected(FileOperationFailure.WRITE_FAILED)
            }
            replaceIndex(source.id, renamed)
            FileOperationResult.Completed(1)
        }

    override suspend fun resolveMutationConfirmation(
        operationId: String,
        approved: Boolean,
    ): FileOperationResult = withContext(ioDispatcher) {
        val pending = pendingMutex.withLock { pendingRenames.remove(operationId) }
            ?: return@withContext FileOperationResult.Rejected(FileOperationFailure.NOT_FOUND)
        if (!approved) return@withContext FileOperationResult.Rejected(FileOperationFailure.PERMISSION_REQUIRED)
        rename(pending.fileId, pending.newName)
    }

    override suspend fun createDirectory(parentId: String, name: String): FileOperationResult =
        withContext(ioDispatcher) {
            val safeName = name.validatedName()
                ?: return@withContext FileOperationResult.Rejected(FileOperationFailure.INVALID_NAME)
            val parent = fileIndexDao.getById(parentId)?.toDomain()?.takeIf(IndexedFile::isDirectory)
                ?: return@withContext FileOperationResult.Rejected(FileOperationFailure.NOT_FOUND)
            if (fileIndexDao.getChildren(parent.path).any { it.displayName.equals(safeName, true) }) {
                return@withContext FileOperationResult.Rejected(FileOperationFailure.NAME_CONFLICT)
            }
            val directory = runCatching { createDirectoryIn(parent, safeName) }.getOrNull()
                ?: return@withContext FileOperationResult.Rejected(
                    if (parent.origin == StorageOrigin.MEDIA_STORE) FileOperationFailure.UNSUPPORTED
                    else FileOperationFailure.WRITE_FAILED,
                )
            fileIndexDao.upsertAll(listOf(directory.toEntity(operationScanId())))
            FileOperationResult.Completed(1)
        }

    override suspend fun transfer(
        fileIds: Collection<String>,
        destinationId: String,
        mode: TransferMode,
        conflictPolicy: ConflictPolicy?,
        onProgress: (TransferProgress) -> Unit,
    ): TransferResult = withContext(ioDispatcher) {
        val sources = fileIndexDao.getByIds(fileIds.distinct()).map { it.toDomain() }
        val destination = fileIndexDao.getById(destinationId)?.toDomain()?.takeIf(IndexedFile::isDirectory)
        if (sources.isEmpty() || destination == null) {
            return@withContext TransferResult.Rejected(FileOperationFailure.NOT_FOUND)
        }
        if (sources.any { destination.path == it.path || destination.path.startsWith("${it.path}/") }) {
            return@withContext TransferResult.Rejected(FileOperationFailure.UNSUPPORTED)
        }

        val children = fileIndexDao.getChildren(destination.path).map { it.toDomain() }
        val conflicts = sources.mapNotNull { source ->
            children.firstOrNull {
                it.id != source.id && it.displayName.equals(source.displayName, ignoreCase = true)
            }?.let { source.displayName }
                ?: source.displayName.takeIf {
                    mode == TransferMode.COPY && source.parentPath == destination.path
                }
        }.distinct()
        if (conflicts.isNotEmpty() && conflictPolicy == null) return@withContext TransferResult.Conflicts(conflicts)

        if (conflictPolicy == ConflictPolicy.REPLACE && Build.VERSION.SDK_INT >= 30) {
            val protectedTargets = sources.mapNotNull { source ->
                children.firstOrNull {
                    it.id != source.id &&
                        it.origin == StorageOrigin.MEDIA_STORE &&
                        it.displayName.equals(source.displayName, ignoreCase = true) &&
                        it.contentUri != null
                }
            }.distinctBy(IndexedFile::id)
            if (protectedTargets.isNotEmpty()) {
                val operationId = UUID.randomUUID().toString()
                pendingMutex.withLock {
                    pendingTransfers[operationId] = PendingTransferConfirmation.ReplaceConflicts(
                        request = PendingTransferRequest(sources.map(IndexedFile::id), destination.id, mode),
                        targetIds = protectedTargets.map(IndexedFile::id),
                    )
                }
                return@withContext TransferResult.NeedsConfirmation(
                    operationId,
                    protectedTargets.mapNotNull(IndexedFile::contentUri),
                    alreadyCompleted = 0,
                )
            }
        }

        val created = mutableListOf<IndexedFile>()
        val pendingMedia = mutableListOf<IndexedFile>()
        var skipped = 0
        var failed = 0
        var completed = 0
        var processed = 0
        var copiedBytes = 0L
        var lastProgressAt = 0L
        val totalBytes = sources.sumOf { it.sizeBytes.coerceAtLeast(0L) }

        sources.forEach { source ->
            coroutineContext.ensureActive()
            fun report(force: Boolean = false) {
                val now = SystemClock.elapsedRealtime()
                if (!force && now - lastProgressAt < PROGRESS_UPDATE_INTERVAL_MS) return
                lastProgressAt = now
                onProgress(
                    TransferProgress(
                        currentFileName = source.displayName,
                        processedItems = processed,
                        totalItems = sources.size,
                        copiedBytes = copiedBytes,
                        totalBytes = totalBytes,
                    ),
                )
            }
            report(force = true)
            val sameDirectory = source.parentPath == destination.path
            if (sameDirectory && mode == TransferMode.MOVE) {
                skipped++
                processed++
                report(force = true)
                return@forEach
            }
            val existing = children.firstOrNull {
                it.id != source.id && it.displayName.equals(source.displayName, true)
            }
            val copyingOntoSelf = sameDirectory && mode == TransferMode.COPY
            val shouldSkipConflict = existing != null && conflictPolicy == ConflictPolicy.SKIP
            val shouldProtectSource = copyingOntoSelf &&
                conflictPolicy in setOf(ConflictPolicy.SKIP, ConflictPolicy.REPLACE)
            if (shouldSkipConflict || shouldProtectSource) {
                skipped++
                processed++
                report(force = true)
                return@forEach
            }
            if (existing != null && conflictPolicy == ConflictPolicy.REPLACE && !deleteImmediately(existing)) {
                failed++
                processed++
                report(force = true)
                return@forEach
            }
            if (existing != null && conflictPolicy == ConflictPolicy.REPLACE) {
                fileIndexDao.deleteByIds(listOf(existing.id))
            }
            val targetName = if ((existing != null || copyingOntoSelf) && conflictPolicy == ConflictPolicy.KEEP_BOTH) {
                keepBothName(source.displayName) { candidate ->
                    children.any { it.displayName.equals(candidate, true) } ||
                        created.any { it.displayName.equals(candidate, true) }
                }
            } else source.displayName

            val directMove = mode == TransferMode.MOVE &&
                source.origin in setOf(StorageOrigin.FILE_SYSTEM, StorageOrigin.APP_PRIVATE) &&
                destination.origin in setOf(StorageOrigin.FILE_SYSTEM, StorageOrigin.APP_PRIVATE) &&
                source.volumeId == destination.volumeId
            val target = runCatching {
                if (directMove) moveWithinFileSystem(source, destination, targetName)
                else copyInto(source, destination, targetName) { count ->
                    copiedBytes += count
                    report()
                }
            }.getOrNull()
            if (target == null) {
                failed++
                processed++
                report(force = true)
                return@forEach
            }
            created += target
            fileIndexDao.upsertAll(listOf(target.toEntity(operationScanId())))
            if (mode == TransferMode.COPY) {
                completed++
            } else if (directMove) {
                fileIndexDao.deleteByIds(listOf(source.id))
                completed++
            } else if (source.origin == StorageOrigin.MEDIA_STORE && Build.VERSION.SDK_INT >= 30) {
                pendingMedia += source
            } else if (deleteImmediately(source)) {
                fileIndexDao.deleteByIds(listOf(source.id))
                completed++
            } else {
                failed++
            }
            processed++
            report(force = true)
        }

        if (pendingMedia.isNotEmpty()) {
            val operationId = UUID.randomUUID().toString()
            pendingMutex.withLock {
                pendingTransfers[operationId] = PendingTransferConfirmation.RemoveSources(
                    fileIds = pendingMedia.map(IndexedFile::id),
                    alreadyCompleted = completed,
                    failed = failed,
                )
            }
            return@withContext TransferResult.NeedsConfirmation(
                operationId = operationId,
                contentUris = pendingMedia.mapNotNull(IndexedFile::contentUri),
                alreadyCompleted = completed,
            )
        }
        if (completed > 0 || skipped > 0) TransferResult.Completed(completed, skipped, failed)
        else TransferResult.Rejected(FileOperationFailure.WRITE_FAILED)
    }

    override suspend fun resolveTransferConfirmation(
        operationId: String,
        approved: Boolean,
    ): TransferResult = withContext(ioDispatcher) {
        val pending = pendingMutex.withLock { pendingTransfers.remove(operationId) }
            ?: return@withContext TransferResult.Rejected(FileOperationFailure.NOT_FOUND)
        if (!approved) {
            return@withContext when (pending) {
                is PendingTransferConfirmation.RemoveSources -> TransferResult.Completed(
                    succeeded = pending.alreadyCompleted,
                    failed = pending.failed + pending.fileIds.size,
                )
                is PendingTransferConfirmation.ReplaceConflicts ->
                    TransferResult.Rejected(FileOperationFailure.PERMISSION_REQUIRED)
            }
        }
        when (pending) {
            is PendingTransferConfirmation.RemoveSources -> {
                fileIndexDao.deleteByIds(pending.fileIds)
                TransferResult.Completed(
                    succeeded = pending.alreadyCompleted + pending.fileIds.size,
                    failed = pending.failed,
                )
            }
            is PendingTransferConfirmation.ReplaceConflicts -> {
                fileIndexDao.deleteByIds(pending.targetIds)
                transfer(
                    pending.request.fileIds,
                    pending.request.destinationId,
                    pending.request.mode,
                    ConflictPolicy.REPLACE,
                    {},
                )
            }
        }
    }

    private fun externalUri(file: IndexedFile): String = file.contentUri ?: FileProvider.getUriForFile(
        context,
        "${context.packageName}.files",
        File(file.path),
    ).toString()

    private fun commonMimeType(files: List<IndexedFile>): String {
        val values = files.map { it.mimeType ?: "application/octet-stream" }.distinct()
        if (values.size == 1) return values.single()
        val topLevels = values.map { it.substringBefore('/') }.distinct()
        return if (topLevels.size == 1) "${topLevels.single()}/*" else "*/*"
    }

    private fun renameSource(source: IndexedFile, newName: String): IndexedFile = when (source.origin) {
        StorageOrigin.FILE_SYSTEM, StorageOrigin.APP_PRIVATE -> {
            val old = File(source.path)
            val target = File(old.parentFile, newName)
            if (!old.renameTo(target)) throw IOException("Rename failed")
            source.copy(
                id = target.absolutePath,
                path = target.absolutePath,
                displayName = newName,
                parentPath = target.parentFile?.absolutePath.orEmpty(),
                lastModifiedMillis = target.lastModified(),
            )
        }
        StorageOrigin.MEDIA_STORE -> {
            val uri = source.contentUri?.toUri() ?: throw IOException("Missing URI")
            val values = ContentValues().apply { put(MediaStore.MediaColumns.DISPLAY_NAME, newName) }
            if (context.contentResolver.update(uri, values, null, null) <= 0) throw IOException("Rename failed")
            source.copy(displayName = newName, path = "${source.parentPath}/$newName")
        }
        StorageOrigin.SAF -> {
            val uri = source.contentUri?.toUri() ?: throw IOException("Missing URI")
            val renamedUri = DocumentsContract.renameDocument(context.contentResolver, uri, newName)
                ?: throw IOException("Rename failed")
            source.copy(id = renamedUri.toString(), path = renamedUri.toString(), displayName = newName, contentUri = renamedUri.toString())
        }
    }

    private suspend fun replaceIndex(oldId: String, renamed: IndexedFile) {
        database.withTransaction {
            if (oldId != renamed.id) fileIndexDao.deleteByIds(listOf(oldId))
            fileIndexDao.upsertAll(listOf(renamed.toEntity(operationScanId())))
        }
    }

    private fun createDirectoryIn(parent: IndexedFile, name: String): IndexedFile = when (parent.origin) {
        StorageOrigin.FILE_SYSTEM, StorageOrigin.APP_PRIVATE -> {
            val directory = File(parent.path, name)
            if (!directory.mkdir()) throw IOException("Cannot create directory")
            parent.copy(
                id = directory.absolutePath,
                path = directory.absolutePath,
                displayName = name,
                parentPath = parent.path,
                sizeBytes = 0,
                mimeType = null,
                lastModifiedMillis = directory.lastModified(),
                isDirectory = true,
                contentUri = null,
            )
        }
        StorageOrigin.SAF -> {
            val parentUri = parent.contentUri?.toUri() ?: parent.path.toUri()
            val document = DocumentFile.fromSingleUri(context, parentUri)
                ?: DocumentFile.fromTreeUri(context, parentUri)
                ?: throw IOException("Missing parent")
            val created = document.createDirectory(name) ?: throw IOException("Cannot create directory")
            parent.copy(
                id = created.uri.toString(),
                path = created.uri.toString(),
                displayName = name,
                parentPath = parent.path,
                sizeBytes = 0,
                mimeType = null,
                lastModifiedMillis = created.lastModified(),
                isDirectory = true,
                contentUri = created.uri.toString(),
            )
        }
        StorageOrigin.MEDIA_STORE -> throw IOException("MediaStore cannot represent empty directories")
    }

    private suspend fun copyInto(
        source: IndexedFile,
        destination: IndexedFile,
        targetName: String,
        onBytes: (Long) -> Unit,
    ): IndexedFile =
        when (destination.origin) {
            StorageOrigin.FILE_SYSTEM, StorageOrigin.APP_PRIVATE ->
                copyToFileSystem(source, destination, targetName, onBytes)
            StorageOrigin.SAF -> copyToSaf(source, destination, targetName, onBytes)
            StorageOrigin.MEDIA_STORE -> copyToMediaStore(source, destination, targetName, onBytes)
        }

    private fun moveWithinFileSystem(
        source: IndexedFile,
        destination: IndexedFile,
        targetName: String,
    ): IndexedFile {
        val sourceFile = File(source.path)
        val target = File(destination.path, targetName)
        if (!sourceFile.renameTo(target)) throw IOException("Atomic move failed")
        return source.copy(
            id = target.absolutePath,
            path = target.absolutePath,
            displayName = targetName,
            parentPath = destination.path,
            lastModifiedMillis = target.lastModified(),
            volumeId = destination.volumeId,
            contentUri = null,
            origin = destination.origin,
        )
    }

    private suspend fun copyToFileSystem(
        source: IndexedFile,
        destination: IndexedFile,
        targetName: String,
        onBytes: (Long) -> Unit,
    ): IndexedFile {
        val target = File(destination.path, targetName)
        if (source.isDirectory) {
            if (source.origin !in setOf(StorageOrigin.FILE_SYSTEM, StorageOrigin.APP_PRIVATE)) {
                throw IOException("Cross-provider directory copy is unsupported")
            }
            try {
                copyDirectory(File(source.path), target, onBytes)
            } catch (error: Throwable) {
                target.deleteRecursively()
                throw error
            }
        } else {
            val temporary = File(target.parentFile, ".${target.name}.${UUID.randomUUID()}.part")
            try {
                openSource(source).use { input ->
                    FileOutputStream(temporary).use { output ->
                        copyCancellable(input, output, onBytes)
                        output.fd.sync()
                    }
                }
                if (temporary.length() != source.sizeBytes || !temporary.renameTo(target)) {
                    throw IOException("Copy verification failed")
                }
            } finally {
                temporary.delete()
            }
        }
        return source.copy(
            id = target.absolutePath,
            path = target.absolutePath,
            displayName = targetName,
            parentPath = destination.path,
            lastModifiedMillis = target.lastModified(),
            volumeId = destination.volumeId,
            contentUri = null,
            origin = destination.origin,
        )
    }

    private suspend fun copyDirectory(source: File, target: File, onBytes: (Long) -> Unit) {
        if (!target.mkdir()) throw IOException("Cannot create target directory")
        source.listFiles()?.forEach { child ->
            coroutineContext.ensureActive()
            val childTarget = File(target, child.name)
            if (child.isDirectory) copyDirectory(child, childTarget, onBytes)
            else child.inputStream().use { input ->
                FileOutputStream(childTarget).use { output ->
                    copyCancellable(input, output, onBytes)
                    output.fd.sync()
                }
                if (child.length() != childTarget.length()) throw IOException("Copy verification failed")
            }
        }
    }

    private suspend fun copyToSaf(
        source: IndexedFile,
        destination: IndexedFile,
        targetName: String,
        onBytes: (Long) -> Unit,
    ): IndexedFile {
        if (source.isDirectory) throw IOException("Cross-provider directory copy is unsupported")
        val parentUri = destination.contentUri?.toUri() ?: destination.path.toUri()
        val parent = DocumentFile.fromSingleUri(context, parentUri)
            ?: DocumentFile.fromTreeUri(context, parentUri)
            ?: throw IOException("Missing parent")
        val target = parent.createFile(source.mimeType ?: "application/octet-stream", targetName)
            ?: throw IOException("Cannot create file")
        val written = try {
            context.contentResolver.openOutputStream(target.uri, "w")?.use { output ->
                openSource(source).use { input -> copyCancellable(input, output, onBytes) }
            } ?: throw IOException("Cannot write target")
        } catch (error: Throwable) {
            target.delete()
            throw error
        }
        if (source.sizeBytes > 0 && written != source.sizeBytes) {
            target.delete()
            throw IOException("Copy verification failed")
        }
        return source.copy(
            id = target.uri.toString(),
            path = target.uri.toString(),
            displayName = targetName,
            parentPath = destination.path,
            lastModifiedMillis = target.lastModified(),
            volumeId = destination.volumeId,
            contentUri = target.uri.toString(),
            origin = StorageOrigin.SAF,
        )
    }

    private suspend fun copyToMediaStore(
        source: IndexedFile,
        destination: IndexedFile,
        targetName: String,
        onBytes: (Long) -> Unit,
    ): IndexedFile {
        if (source.isDirectory || Build.VERSION.SDK_INT < 29) throw IOException("Unsupported target")
        val collection = MediaStore.Files.getContentUri(destination.volumeId.ifBlank { MediaStore.VOLUME_EXTERNAL })
        val relative = destination.path.removePrefix("/${destination.volumeId}/").trim('/')
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, targetName)
            put(MediaStore.MediaColumns.MIME_TYPE, source.mimeType)
            if (relative.isNotBlank()) put(MediaStore.MediaColumns.RELATIVE_PATH, "$relative/")
            put(MediaStore.MediaColumns.IS_PENDING, 1)
        }
        val uri = context.contentResolver.insert(collection, values) ?: throw IOException("Cannot create media")
        try {
            val written = context.contentResolver.openOutputStream(uri, "w")?.use { output ->
                openSource(source).use { input -> copyCancellable(input, output, onBytes) }
            } ?: throw IOException("Cannot write media")
            if (source.sizeBytes > 0 && written != source.sizeBytes) throw IOException("Copy verification failed")
            values.clear()
            values.put(MediaStore.MediaColumns.IS_PENDING, 0)
            context.contentResolver.update(uri, values, null, null)
        } catch (error: Throwable) {
            context.contentResolver.delete(uri, null, null)
            throw error
        }
        return source.copy(
            id = uri.toString(),
            path = "${destination.path}/$targetName",
            displayName = targetName,
            parentPath = destination.path,
            lastModifiedMillis = System.currentTimeMillis(),
            volumeId = destination.volumeId,
            contentUri = uri.toString(),
            origin = StorageOrigin.MEDIA_STORE,
        )
    }

    private fun openSource(source: IndexedFile): InputStream = when (source.origin) {
        StorageOrigin.FILE_SYSTEM, StorageOrigin.APP_PRIVATE -> FileInputStream(source.path)
        StorageOrigin.MEDIA_STORE, StorageOrigin.SAF -> {
            val uri = source.contentUri?.toUri() ?: throw IOException("Missing URI")
            context.contentResolver.openInputStream(uri) ?: throw IOException("Cannot read source")
        }
    }

    private suspend fun copyCancellable(
        input: InputStream,
        output: OutputStream,
        onBytes: (Long) -> Unit,
    ): Long {
        val buffer = ByteArray(BUFFER_SIZE)
        var total = 0L
        while (true) {
            coroutineContext.ensureActive()
            val count = input.read(buffer)
            if (count < 0) break
            output.write(buffer, 0, count)
            total += count
            onBytes(count.toLong())
        }
        return total
    }

    private fun deleteImmediately(source: IndexedFile): Boolean = runCatching {
        when (source.origin) {
            StorageOrigin.FILE_SYSTEM, StorageOrigin.APP_PRIVATE -> File(source.path).deleteRecursively()
            StorageOrigin.SAF -> {
                val uri = source.contentUri?.toUri() ?: return false
                DocumentsContract.deleteDocument(context.contentResolver, uri)
            }
            StorageOrigin.MEDIA_STORE -> {
                if (Build.VERSION.SDK_INT >= 30) return false
                val uri = source.contentUri?.toUri() ?: return false
                context.contentResolver.delete(uri, null, null) > 0
            }
        }
    }.getOrDefault(false)

    private fun String.validatedName(): String? {
        val value = trim()
        return value.takeIf {
            it.isNotEmpty() && it != "." && it != ".." &&
                it.none { character -> character in INVALID_NAME_CHARS || character.code < 32 }
        }
    }

    private fun operationScanId(): String = "operation:${System.currentTimeMillis()}"

    private sealed interface PendingTransferConfirmation {
        data class RemoveSources(
            val fileIds: List<String>,
            val alreadyCompleted: Int,
            val failed: Int,
        ) : PendingTransferConfirmation

        data class ReplaceConflicts(
            val request: PendingTransferRequest,
            val targetIds: List<String>,
        ) : PendingTransferConfirmation
    }

    private data class PendingTransferRequest(
        val fileIds: List<String>,
        val destinationId: String,
        val mode: TransferMode,
    )

    private data class PendingRename(val fileId: String, val newName: String)

    private companion object {
        const val BUFFER_SIZE = 64 * 1024
        const val PROGRESS_UPDATE_INTERVAL_MS = 166L
        val INVALID_NAME_CHARS = setOf('/', '\\', ':', '*', '?', '"', '<', '>', '|')
    }
}
