package com.nuttynest.storage.data.repository

import android.content.ContentValues
import android.content.Context
import android.os.Build
import android.os.StatFs
import android.provider.DocumentsContract
import android.provider.MediaStore
import androidx.core.net.toUri
import androidx.documentfile.provider.DocumentFile
import androidx.room.withTransaction
import com.nuttynest.storage.data.local.NuttyNestDatabase
import com.nuttynest.storage.data.local.dao.FileIndexDao
import com.nuttynest.storage.data.local.dao.HollowDao
import com.nuttynest.storage.data.local.entity.HollowItemEntity
import com.nuttynest.storage.di.IoDispatcher
import com.nuttynest.storage.domain.model.FileOperationFailure
import com.nuttynest.storage.domain.model.FileOperationResult
import com.nuttynest.storage.domain.model.HollowItem
import com.nuttynest.storage.domain.model.IndexedFile
import com.nuttynest.storage.domain.model.StorageOrigin
import com.nuttynest.storage.domain.repository.FileIndexRepository
import com.nuttynest.storage.domain.repository.HollowRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.IOException
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

@Singleton
class DefaultHollowRepository @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val database: NuttyNestDatabase,
    private val hollowDao: HollowDao,
    private val fileIndexDao: FileIndexDao,
    private val fileIndexRepository: FileIndexRepository,
    @param:IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) : HollowRepository {

    override fun observeItems(): Flow<List<HollowItem>> =
        hollowDao.observeAll().map { rows -> rows.map { it.toDomain() } }

    override suspend fun moveToHollow(
        fileIds: Collection<String>,
        sourceFeature: String,
    ): FileOperationResult = withContext(ioDispatcher) {
        val files = fileIndexRepository.getFiles(fileIds.distinct())
        if (files.isEmpty()) return@withContext FileOperationResult.Rejected(FileOperationFailure.NOT_FOUND)

        val requiredBytes = files.sumOf { it.sizeBytes.coerceAtLeast(0L) }
        val hollowDirectory = hollowDirectory()
        val currentBytes = hollowDao.totalSize()
        if (currentBytes + requiredBytes > HOLLOW_CAPACITY_BYTES) {
            return@withContext FileOperationResult.Rejected(FileOperationFailure.HOLLOW_FULL)
        }
        if (StatFs(hollowDirectory.absolutePath).availableBytes < requiredBytes + COPY_HEADROOM_BYTES) {
            return@withContext FileOperationResult.Rejected(FileOperationFailure.INSUFFICIENT_SPACE)
        }

        val operationId = UUID.randomUUID().toString()
        val pendingUris = mutableListOf<String>()
        var completed = 0
        var failed = 0

        files.forEach { file ->
            val hollowId = UUID.randomUUID().toString()
            val target = File(hollowDirectory, "${hollowId}_${file.displayName.safeFileName()}")
            val copied = runCatching { copyToHollow(file, target) }.isSuccess
            if (!copied) {
                failed++
                target.deleteRecursively()
                return@forEach
            }

            val pending = file.origin == StorageOrigin.MEDIA_STORE && Build.VERSION.SDK_INT >= 30
            val entity = file.toHollowEntity(
                id = hollowId,
                hollowPath = target.absolutePath,
                sourceFeature = sourceFeature,
                state = if (pending) STATE_PENDING_CONFIRMATION else STATE_STAGED,
                operationId = if (pending) operationId else null,
            )
            hollowDao.upsert(listOf(entity))

            if (pending) {
                file.contentUri?.let(pendingUris::add)
                if (file.contentUri == null) {
                    target.deleteRecursively()
                    hollowDao.delete(listOf(hollowId))
                    failed++
                }
            } else if (deleteOriginal(file)) {
                database.withTransaction {
                    hollowDao.upsert(listOf(entity.copy(state = STATE_READY)))
                    fileIndexDao.deleteByIds(listOf(file.id))
                }
                completed++
            } else {
                target.deleteRecursively()
                hollowDao.delete(listOf(hollowId))
                failed++
            }
        }

        when {
            pendingUris.isNotEmpty() -> FileOperationResult.NeedsConfirmation(
                operationId = operationId,
                contentUris = pendingUris,
                alreadyCompleted = completed,
            )
            completed > 0 -> FileOperationResult.Completed(completed, failed)
            else -> FileOperationResult.Rejected(FileOperationFailure.DELETE_FAILED)
        }
    }

    override suspend fun resolveConfirmation(
        operationId: String,
        approved: Boolean,
    ): FileOperationResult = withContext(ioDispatcher) {
        val items = hollowDao.getByOperation(operationId)
        if (items.isEmpty()) return@withContext FileOperationResult.Rejected(FileOperationFailure.NOT_FOUND)
        if (!approved) {
            items.forEach { File(it.hollowPath).deleteRecursively() }
            hollowDao.delete(items.map { it.id })
            return@withContext FileOperationResult.Completed(0, items.size)
        }
        database.withTransaction {
            hollowDao.resolveOperation(operationId, STATE_READY)
            fileIndexDao.deleteByIds(items.map { it.originalFileId })
        }
        FileOperationResult.Completed(items.size)
    }

    override suspend fun restore(ids: Collection<String>): FileOperationResult =
        withContext(ioDispatcher) {
            val items = hollowDao.get(ids.distinct())
            if (items.isEmpty()) return@withContext FileOperationResult.Rejected(FileOperationFailure.NOT_FOUND)
            var restored = 0
            var failed = 0
            items.forEach { item ->
                val source = File(item.hollowPath)
                val success = source.exists() && runCatching { restoreItem(item, source) }.getOrDefault(false)
                if (success) {
                    source.deleteRecursively()
                    hollowDao.delete(listOf(item.id))
                    restored++
                } else {
                    failed++
                }
            }
            if (restored > 0) FileOperationResult.Completed(restored, failed)
            else FileOperationResult.Rejected(FileOperationFailure.RESTORE_FAILED)
        }

    override suspend fun purge(ids: Collection<String>): FileOperationResult =
        withContext(ioDispatcher) { purgeEntities(hollowDao.get(ids.distinct())) }

    override suspend fun purgeAll(): FileOperationResult =
        withContext(ioDispatcher) { purgeEntities(hollowDao.all()) }

    override suspend fun purgeExpired(nowMillis: Long): FileOperationResult =
        withContext(ioDispatcher) { purgeEntities(hollowDao.expired(nowMillis)) }

    private suspend fun purgeEntities(items: List<HollowItemEntity>): FileOperationResult {
        if (items.isEmpty()) return FileOperationResult.Completed(0)
        val deleted = items.filter { File(it.hollowPath).deleteRecursively() || !File(it.hollowPath).exists() }
        hollowDao.delete(deleted.map { it.id })
        return FileOperationResult.Completed(deleted.size, items.size - deleted.size)
    }

    private fun hollowDirectory(): File {
        val base = context.getExternalFilesDir(null) ?: context.filesDir
        return File(base, "hollow").apply {
            if (!exists() && !mkdirs()) throw IOException("Cannot create hollow directory")
        }
    }

    private fun copyToHollow(file: IndexedFile, target: File) {
        if (file.isDirectory) {
            when (file.origin) {
                StorageOrigin.FILE_SYSTEM, StorageOrigin.APP_PRIVATE -> {
                    val source = File(file.path)
                    if (!source.isDirectory || source.listFiles()?.isNotEmpty() == true) {
                        throw IOException("Only empty directories can enter the hollow")
                    }
                }
                StorageOrigin.SAF -> {
                    val uri = file.contentUri?.toUri() ?: throw IOException("Missing directory URI")
                    val source = DocumentFile.fromSingleUri(context, uri)
                        ?: DocumentFile.fromTreeUri(context, uri)
                        ?: throw IOException("Directory is unavailable")
                    if (!source.isDirectory || source.listFiles().isNotEmpty()) {
                        throw IOException("Only empty directories can enter the hollow")
                    }
                }
                StorageOrigin.MEDIA_STORE -> throw IOException("MediaStore does not expose directories")
            }
            if (!target.mkdir()) throw IOException("Cannot create hollow directory marker")
            return
        }

        val temporary = File(target.parentFile, ".${target.name}.part")
        try {
            openSource(file).use { input ->
                FileOutputStream(temporary).use { output ->
                    input.copyTo(output, COPY_BUFFER_BYTES)
                    output.fd.sync()
                }
            }
            if (!temporary.renameTo(target)) throw IOException("Cannot commit hollow copy")
        } finally {
            if (temporary.exists()) temporary.delete()
        }
    }

    private fun openSource(file: IndexedFile) = when (file.origin) {
        StorageOrigin.FILE_SYSTEM, StorageOrigin.APP_PRIVATE -> FileInputStream(file.path)
        StorageOrigin.MEDIA_STORE, StorageOrigin.SAF -> {
            val uri = file.contentUri?.toUri() ?: throw IOException("Missing content URI")
            context.contentResolver.openInputStream(uri) ?: throw IOException("Cannot open source")
        }
    }

    private fun deleteOriginal(file: IndexedFile): Boolean = runCatching {
        when (file.origin) {
            StorageOrigin.FILE_SYSTEM, StorageOrigin.APP_PRIVATE -> File(file.path).delete()
            StorageOrigin.SAF -> {
                val uri = file.contentUri?.toUri() ?: return false
                DocumentsContract.deleteDocument(context.contentResolver, uri)
            }
            StorageOrigin.MEDIA_STORE -> {
                if (Build.VERSION.SDK_INT >= 30) return false
                val uri = file.contentUri?.toUri() ?: return false
                context.contentResolver.delete(uri, null, null) > 0
            }
        }
    }.getOrDefault(false)

    private fun restoreItem(item: HollowItemEntity, source: File): Boolean = when (
        StorageOrigin.valueOf(item.origin)
    ) {
        StorageOrigin.FILE_SYSTEM, StorageOrigin.APP_PRIVATE -> restoreToFileSystem(item, source)
        StorageOrigin.SAF -> restoreToSaf(item, source)
        StorageOrigin.MEDIA_STORE -> restoreToMediaStore(item, source)
    }

    private fun restoreToFileSystem(item: HollowItemEntity, source: File): Boolean {
        val desired = File(item.originalPath)
        val target = desired.nonConflicting()
        target.parentFile?.let { parent -> if (!parent.exists() && !parent.mkdirs()) return false }
        if (item.isDirectory) return target.mkdir()
        source.inputStream().use { input ->
            FileOutputStream(target).use { output ->
                input.copyTo(output, COPY_BUFFER_BYTES)
                output.fd.sync()
            }
        }
        return target.length() == item.sizeBytes
    }

    private fun restoreToSaf(item: HollowItemEntity, source: File): Boolean {
        val parentUri = item.originalParentPath.toUri()
        val parent = DocumentFile.fromSingleUri(context, parentUri)
            ?: DocumentFile.fromTreeUri(context, parentUri)
            ?: return false
        if (item.isDirectory) return parent.createDirectory(item.displayName) != null
        val target = parent.createFile(item.mimeType ?: "application/octet-stream", item.displayName)
            ?: return false
        context.contentResolver.openOutputStream(target.uri, "w")?.use { output ->
            source.inputStream().use { input -> input.copyTo(output, COPY_BUFFER_BYTES) }
        } ?: return false
        return true
    }

    private fun restoreToMediaStore(item: HollowItemEntity, source: File): Boolean {
        if (Build.VERSION.SDK_INT < 29) return restoreToFileSystem(item, source)
        val collection = MediaStore.Files.getContentUri(item.volumeId.ifBlank { MediaStore.VOLUME_EXTERNAL })
        val volumePrefix = "/${item.volumeId}/"
        val relative = item.originalParentPath.removePrefix(volumePrefix).trim('/')
        val values = ContentValues().apply {
            put(MediaStore.Files.FileColumns.DISPLAY_NAME, item.displayName)
            put(MediaStore.Files.FileColumns.MIME_TYPE, item.mimeType)
            if (relative.isNotBlank()) put(MediaStore.Files.FileColumns.RELATIVE_PATH, "$relative/")
            put(MediaStore.Files.FileColumns.IS_PENDING, 1)
        }
        val uri = context.contentResolver.insert(collection, values) ?: return false
        val copied = runCatching {
            context.contentResolver.openOutputStream(uri, "w")?.use { output ->
                source.inputStream().use { input -> input.copyTo(output, COPY_BUFFER_BYTES) }
            } ?: throw IOException("Cannot open restored media")
            values.clear()
            values.put(MediaStore.Files.FileColumns.IS_PENDING, 0)
            context.contentResolver.update(uri, values, null, null)
            true
        }.getOrDefault(false)
        if (!copied) context.contentResolver.delete(uri, null, null)
        return copied
    }

    private fun IndexedFile.toHollowEntity(
        id: String,
        hollowPath: String,
        sourceFeature: String,
        state: String,
        operationId: String?,
    ): HollowItemEntity {
        val now = System.currentTimeMillis()
        return HollowItemEntity(
            id = id,
            originalFileId = this.id,
            originalPath = path,
            originalParentPath = parentPath,
            originalContentUri = contentUri,
            origin = origin.name,
            volumeId = volumeId,
            hollowPath = hollowPath,
            displayName = displayName,
            sizeBytes = sizeBytes,
            mimeType = mimeType,
            isDirectory = isDirectory,
            deletedAtMillis = now,
            expireAtMillis = now + DEFAULT_RETENTION_MILLIS,
            sourceFeature = sourceFeature,
            state = state,
            operationId = operationId,
        )
    }

    private fun HollowItemEntity.toDomain() = HollowItem(
        id = id,
        originalFileId = originalFileId,
        originalPath = originalPath,
        originalParentPath = originalParentPath,
        originalContentUri = originalContentUri,
        origin = StorageOrigin.valueOf(origin),
        volumeId = volumeId,
        hollowPath = hollowPath,
        displayName = displayName,
        sizeBytes = sizeBytes,
        mimeType = mimeType,
        isDirectory = isDirectory,
        deletedAtMillis = deletedAtMillis,
        expireAtMillis = expireAtMillis,
        sourceFeature = sourceFeature,
    )

    private fun File.nonConflicting(): File {
        if (!exists()) return this
        val extension = extension.takeIf { it.isNotBlank() }?.let { ".$it" }.orEmpty()
        val base = name.removeSuffix(extension)
        var index = 1
        while (true) {
            val candidate = File(parentFile, "$base ($index)$extension")
            if (!candidate.exists()) return candidate
            index++
        }
    }

    private fun String.safeFileName(): String = replace(Regex("[\\\\/:*?\"<>|]"), "_").ifBlank { "item" }

    private companion object {
        const val STATE_STAGED = "STAGED"
        const val STATE_PENDING_CONFIRMATION = "PENDING_CONFIRMATION"
        const val STATE_READY = "READY"
        const val COPY_BUFFER_BYTES = 64 * 1024
        const val COPY_HEADROOM_BYTES = 16L * 1024L * 1024L
        const val HOLLOW_CAPACITY_BYTES = 5L * 1024L * 1024L * 1024L
        const val DEFAULT_RETENTION_MILLIS = 30L * 24L * 60L * 60L * 1_000L
    }
}
