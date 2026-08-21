package com.nuttynest.storage.data.repository

import android.content.Context
import com.nuttynest.storage.data.local.dao.AnalysisDao
import com.nuttynest.storage.data.local.dao.FileIndexDao
import com.nuttynest.storage.data.local.entity.FileHashEntity
import com.nuttynest.storage.data.local.entity.AnalysisRunEntity
import com.nuttynest.storage.data.mapper.toDomain
import com.nuttynest.storage.di.IoDispatcher
import com.nuttynest.storage.domain.model.AnalysisProgress
import com.nuttynest.storage.domain.model.AnalysisKind
import com.nuttynest.storage.domain.model.DuplicateGroup
import com.nuttynest.storage.domain.model.DuplicateMember
import com.nuttynest.storage.domain.model.FileCategory
import com.nuttynest.storage.domain.model.IndexedFile
import com.nuttynest.storage.domain.repository.DuplicateAnalysisRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import java.security.MessageDigest
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import java.util.concurrent.atomic.AtomicInteger
import kotlin.coroutines.coroutineContext

@Singleton
class DefaultDuplicateAnalysisRepository @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val fileIndexDao: FileIndexDao,
    private val analysisDao: AnalysisDao,
    @param:IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) : DuplicateAnalysisRepository {

    override suspend fun analyze(
        categories: Set<FileCategory>,
        onProgress: (AnalysisProgress) -> Unit,
    ): List<DuplicateGroup> = withContext(ioDispatcher) {
        if (categories.isEmpty()) return@withContext emptyList()
        val files = fileIndexDao.filesForDuplicateAnalysis(categories.map { it.name }).map { it.toDomain() }
        val candidates = files.groupBy(IndexedFile::sizeBytes).values.filter { it.size > 1 }.flatten()
        if (candidates.isEmpty()) {
            analysisDao.deleteOrphanHashes()
            recordCompleted(categories, files.size, emptyList())
            return@withContext emptyList()
        }

        val cached = analysisDao.hashes(candidates.map(IndexedFile::id)).associateBy(FileHashEntity::fileId)
        val progressCounter = AtomicInteger(0)
        val limiter = Semaphore(HASH_WORKERS)
        val computedRows = coroutineScope {
            candidates.map { file ->
                async {
                    limiter.withPermit {
                        coroutineContext.ensureActive()
                        cached[file.id]?.takeIf { it.matches(file) } ?: FileHashEntity(
                            fileId = file.id,
                            sampleHash = sampleHash(file),
                            fullHash = null,
                            fileSize = file.sizeBytes,
                            lastModifiedMillis = file.lastModifiedMillis,
                            computedAtMillis = System.currentTimeMillis(),
                        )
                    }.also {
                        onProgress(AnalysisProgress(progressCounter.incrementAndGet(), candidates.size * 2))
                    }
                }
            }.awaitAll()
        }
        val rows = computedRows.associateByTo(linkedMapOf(), FileHashEntity::fileId)
        analysisDao.upsertHashes(rows.values.toList())

        val byId = candidates.associateBy(IndexedFile::id)
        val sampleGroups = rows.values.groupBy { it.fileSize to it.sampleHash }.values.filter { it.size > 1 }
        val fullRows = coroutineScope {
            sampleGroups.flatten().map { row ->
                async {
                    limiter.withPermit {
                        coroutineContext.ensureActive()
                        if (row.fullHash != null) row else row.copy(
                            fullHash = fullHash(byId.getValue(row.fileId)),
                            computedAtMillis = System.currentTimeMillis(),
                        )
                    }.also {
                        onProgress(
                            AnalysisProgress(
                                progressCounter.incrementAndGet().coerceAtMost(candidates.size * 2),
                                candidates.size * 2,
                            ),
                        )
                    }
                }
            }.awaitAll()
        }
        fullRows.forEach { rows[it.fileId] = it }
        analysisDao.upsertHashes(sampleGroups.flatten().mapNotNull { rows[it.fileId] })
        analysisDao.deleteOrphanHashes()

        val confirmedGroups = mutableListOf<List<IndexedFile>>()
        rows.values.asSequence()
            .filter { it.fullHash != null }
            .groupBy { it.fileSize to it.fullHash }
            .values
            .filter { it.size > 1 }
            .forEach { hashGroup ->
                confirmedGroups += confirmByteEquality(hashGroup.map { byId.getValue(it.fileId) })
                    .filter { it.size > 1 }
            }
        val groups = confirmedGroups
            .asSequence()
            .map { group ->
                val keep = group.minWithOrNull(
                    compareBy<IndexedFile> { it.preferredDirectoryRank() }
                        .thenBy { it.copyNameRank() }
                        .thenBy { it.lastModifiedMillis }
                        .thenBy { it.path.length },
                ) ?: group.first()
                val hash = rows.getValue(group.first().id).fullHash.orEmpty()
                DuplicateGroup(
                    id = "${group.first().sizeBytes}:$hash",
                    members = group.sortedByDescending(IndexedFile::lastModifiedMillis).map {
                        DuplicateMember(it, recommended = it.id == keep.id)
                    },
                    eachBytes = group.first().sizeBytes,
                )
            }
            .sortedByDescending(DuplicateGroup::savableBytes)
            .toList()
        recordCompleted(categories, files.size, groups)
        groups
    }

    private suspend fun recordCompleted(
        categories: Set<FileCategory>,
        sourceItemCount: Int,
        groups: List<DuplicateGroup>,
    ) {
        val kind = when (categories) {
            setOf(FileCategory.IMAGE) -> AnalysisKind.DUPLICATE_IMAGE
            setOf(FileCategory.VIDEO) -> AnalysisKind.DUPLICATE_VIDEO
            else -> AnalysisKind.DUPLICATE_FILE
        }
        analysisDao.upsertRun(
            AnalysisRunEntity(
                type = kind.name,
                completedAtMillis = System.currentTimeMillis(),
                sourceItemCount = sourceItemCount,
                groupCount = groups.size,
                reclaimableBytes = groups.sumOf(DuplicateGroup::savableBytes),
            ),
        )
    }

    private suspend fun sampleHash(file: IndexedFile): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val positions = listOf(
            0L,
            (file.sizeBytes / 2L - SAMPLE_BYTES / 2L).coerceAtLeast(0L),
            (file.sizeBytes - SAMPLE_BYTES).coerceAtLeast(0L),
        ).distinct()
        positions.forEach { position ->
            context.openIndexedFile(file).use { input ->
                input.skipFully(position)
                val buffer = ByteArray(minOf(SAMPLE_BYTES.toLong(), file.sizeBytes - position).toInt())
                var offset = 0
                while (offset < buffer.size) {
                    val read = input.read(buffer, offset, buffer.size - offset)
                    if (read < 0) break
                    offset += read
                }
                digest.update(position.toString().toByteArray())
                digest.update(buffer, 0, offset)
            }
        }
        return digest.digest().toHex()
    }

    private suspend fun fullHash(file: IndexedFile): String {
        val digest = MessageDigest.getInstance("SHA-256")
        context.openIndexedFile(file).use { input ->
            val buffer = ByteArray(BUFFER_SIZE)
            while (true) {
                coroutineContext.ensureActive()
                val count = input.read(buffer)
                if (count < 0) break
                digest.update(buffer, 0, count)
            }
        }
        return digest.digest().toHex()
    }

    private suspend fun confirmByteEquality(files: List<IndexedFile>): List<List<IndexedFile>> {
        val partitions = mutableListOf<MutableList<IndexedFile>>()
        files.forEach { candidate ->
            var matching: MutableList<IndexedFile>? = null
            for (partition in partitions) {
                if (filesEqual(partition.first(), candidate)) {
                    matching = partition
                    break
                }
            }
            if (matching == null) partitions += mutableListOf(candidate) else matching += candidate
        }
        return partitions
    }

    private suspend fun filesEqual(first: IndexedFile, second: IndexedFile): Boolean {
        if (first.sizeBytes != second.sizeBytes) return false
        context.openIndexedFile(first).use { left ->
            context.openIndexedFile(second).use { right ->
                val leftBuffer = ByteArray(BUFFER_SIZE)
                val rightBuffer = ByteArray(BUFFER_SIZE)
                while (true) {
                    coroutineContext.ensureActive()
                    val leftCount = left.read(leftBuffer)
                    val rightCount = right.read(rightBuffer)
                    if (leftCount != rightCount) return false
                    if (leftCount < 0) return true
                    if (!leftBuffer.regionMatches(0, rightBuffer, 0, leftCount)) return false
                }
            }
        }
    }

    private fun ByteArray.regionMatches(
        thisOffset: Int,
        other: ByteArray,
        otherOffset: Int,
        length: Int,
    ): Boolean {
        for (index in 0 until length) if (this[thisOffset + index] != other[otherOffset + index]) return false
        return true
    }

    private fun FileHashEntity.matches(file: IndexedFile): Boolean =
        fileSize == file.sizeBytes && lastModifiedMillis == file.lastModifiedMillis

    private fun IndexedFile.preferredDirectoryRank(): Int {
        val normalized = path.lowercase()
        return if (normalized.contains("/dcim/") || normalized.contains("/pictures/")) 0 else 1
    }

    private fun IndexedFile.copyNameRank(): Int = if (
        displayName.lowercase().contains("copy") ||
        displayName.contains("副本") ||
        Regex("\\(\\d+\\)(?=\\.[^.]+$|$)").containsMatchIn(displayName)
    ) 1 else 0

    private fun ByteArray.toHex(): String = joinToString("") { "%02x".format(it.toInt() and 0xff) }

    private companion object {
        const val SAMPLE_BYTES = 1024
        const val BUFFER_SIZE = 64 * 1024
        val HASH_WORKERS = (Runtime.getRuntime().availableProcessors() - 1).coerceIn(1, 4)
    }
}
