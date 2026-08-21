package com.nuttynest.storage.data.repository

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import com.nuttynest.storage.data.local.dao.AnalysisDao
import com.nuttynest.storage.data.local.dao.FileIndexDao
import com.nuttynest.storage.data.local.entity.ImagePHashEntity
import com.nuttynest.storage.data.local.entity.AnalysisRunEntity
import com.nuttynest.storage.data.mapper.toDomain
import com.nuttynest.storage.di.DefaultDispatcher
import com.nuttynest.storage.di.IoDispatcher
import com.nuttynest.storage.domain.model.AnalysisProgress
import com.nuttynest.storage.domain.model.AnalysisKind
import com.nuttynest.storage.domain.model.IndexedFile
import com.nuttynest.storage.domain.model.SimilarGroup
import com.nuttynest.storage.domain.model.SimilarMember
import com.nuttynest.storage.domain.model.SimilarityLevel
import com.nuttynest.storage.domain.repository.SimilarImageRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sqrt
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlin.coroutines.coroutineContext
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import java.util.concurrent.atomic.AtomicInteger

@Singleton
class DefaultSimilarImageRepository @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val fileIndexDao: FileIndexDao,
    private val analysisDao: AnalysisDao,
    @param:IoDispatcher private val ioDispatcher: CoroutineDispatcher,
    @param:DefaultDispatcher private val defaultDispatcher: CoroutineDispatcher,
) : SimilarImageRepository {

    override suspend fun analyze(
        level: SimilarityLevel,
        onProgress: (AnalysisProgress) -> Unit,
    ): List<SimilarGroup> = withContext(ioDispatcher) {
        val files = fileIndexDao.imagesForAnalysis().map { it.toDomain() }
        if (files.size < 2) {
            analysisDao.deleteOrphanImageHashes()
            recordCompleted(files.size, emptyList())
            return@withContext emptyList()
        }
        val cached = analysisDao.imageHashes(files.map(IndexedFile::id)).associateBy(ImagePHashEntity::fileId)
        val limiter = Semaphore(IMAGE_WORKERS)
        val progressCounter = AtomicInteger(0)
        val computed = coroutineScope {
            files.map { file ->
                async {
                    limiter.withPermit {
                        coroutineContext.ensureActive()
                        cached[file.id]?.takeIf { it.matches(file) } ?: readSignature(file)
                    }.also {
                        onProgress(AnalysisProgress(progressCounter.incrementAndGet(), files.size))
                    }
                }
            }.awaitAll()
        }
        val signatures = files.zip(computed).mapNotNull { (file, signature) ->
            signature?.let { file.id to it }
        }.toMap(linkedMapOf())
        if (signatures.isNotEmpty()) analysisDao.upsertImageHashes(signatures.values.toList())
        analysisDao.deleteOrphanImageHashes()

        val analyzable = files.filter { it.id in signatures }
        val tree = HammingBkTree()
        val union = UnionFind(analyzable.size)
        analyzable.forEachIndexed { index, file ->
            coroutineContext.ensureActive()
            val signature = signatures.getValue(file.id)
            tree.query(signature.phash, level.hammingDistance).forEach { previous ->
                val other = signatures.getValue(analyzable[previous].id)
                if (aspectDifference(signature, other) <= level.aspectTolerance &&
                    histogramDistance(signature, other) <= level.histogramTolerance
                ) {
                    union.join(index, previous)
                }
            }
            tree.insert(signature.phash, index)
        }

        val groups = analyzable.indices.groupBy(union::root).values
            .filter { it.size > 1 }
            .flatMap { cluster -> splitByMaximumDistance(cluster, analyzable, signatures) }
            .filter { it.size > 1 }
            .map { indices ->
                val recommendedIndex = indices.maxWithOrNull(
                    compareBy<Int> { quality(signatures.getValue(analyzable[it].id)) }
                        .thenBy { analyzable[it].lastModifiedMillis },
                ) ?: indices.first()
                val newest = indices.maxOf { analyzable[it].lastModifiedMillis }
                SimilarGroup(
                    id = "similar:$newest:${indices.joinToString("-")}",
                    members = indices.sortedByDescending { analyzable[it].lastModifiedMillis }.map { index ->
                        val file = analyzable[index]
                        val signature = signatures.getValue(file.id)
                        SimilarMember(
                            file = file,
                            width = signature.width,
                            height = signature.height,
                            sharpness = signature.sharpness,
                            recommended = index == recommendedIndex,
                        )
                    },
                )
            }
            .sortedByDescending { group -> group.members.maxOf { it.file.lastModifiedMillis } }
        recordCompleted(files.size, groups)
        groups
    }

    private suspend fun recordCompleted(sourceItemCount: Int, groups: List<SimilarGroup>) {
        analysisDao.upsertRun(
            AnalysisRunEntity(
                type = AnalysisKind.SIMILAR_IMAGE.name,
                completedAtMillis = System.currentTimeMillis(),
                sourceItemCount = sourceItemCount,
                groupCount = groups.size,
                reclaimableBytes = groups.sumOf { group ->
                    group.members
                        .filterNot(SimilarMember::recommended)
                        .sumOf { it.file.sizeBytes }
                },
            ),
        )
    }

    private suspend fun readSignature(file: IndexedFile): ImagePHashEntity? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        runCatching { context.openIndexedFile(file).use { BitmapFactory.decodeStream(it, null, bounds) } }
            .getOrElse { return null }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        var sample = 1
        while (max(bounds.outWidth, bounds.outHeight) / sample > MAX_DECODE_EDGE) sample *= 2
        val bitmap = runCatching {
            context.openIndexedFile(file).use {
                BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply {
                    inSampleSize = sample
                    inPreferredConfig = Bitmap.Config.ARGB_8888
                })
            }
        }.getOrNull() ?: return null
        return try {
            val scaled = Bitmap.createScaledBitmap(bitmap, HASH_SIZE, HASH_SIZE, true)
            val pixels = IntArray(HASH_SIZE * HASH_SIZE)
            scaled.getPixels(pixels, 0, HASH_SIZE, 0, 0, HASH_SIZE, HASH_SIZE)
            if (scaled !== bitmap) scaled.recycle()
            val values = withContext(defaultDispatcher) { calculateSignature(pixels) }
            ImagePHashEntity(
                fileId = file.id,
                phash = values.phash,
                width = bounds.outWidth,
                height = bounds.outHeight,
                sharpness = values.sharpness,
                histogramSignature = values.histogram.joinToString(","),
                fileSize = file.sizeBytes,
                lastModifiedMillis = file.lastModifiedMillis,
            )
        } finally {
            bitmap.recycle()
        }
    }

    private fun calculateSignature(pixels: IntArray): SignatureValues {
        val gray = DoubleArray(pixels.size)
        val histogram = IntArray(HISTOGRAM_BINS)
        pixels.forEachIndexed { index, pixel ->
            val red = pixel shr 16 and 0xff
            val green = pixel shr 8 and 0xff
            val blue = pixel and 0xff
            val value = red * 0.299 + green * 0.587 + blue * 0.114
            gray[index] = value
            histogram[(value.toInt() * HISTOGRAM_BINS / 256).coerceIn(0, HISTOGRAM_BINS - 1)]++
        }

        val coefficients = DoubleArray(LOW_FREQUENCY_SIZE * LOW_FREQUENCY_SIZE)
        for (u in 0 until LOW_FREQUENCY_SIZE) {
            for (v in 0 until LOW_FREQUENCY_SIZE) {
                var sum = 0.0
                for (x in 0 until HASH_SIZE) {
                    for (y in 0 until HASH_SIZE) {
                        sum += gray[x * HASH_SIZE + y] * COSINE[u][x] * COSINE[v][y]
                    }
                }
                val cu = if (u == 0) INV_SQRT_TWO else 1.0
                val cv = if (v == 0) INV_SQRT_TWO else 1.0
                coefficients[u * LOW_FREQUENCY_SIZE + v] = 0.25 * cu * cv * sum
            }
        }
        val coefficientMean = coefficients.drop(1).average()
        var phash = 0L
        coefficients.forEachIndexed { bit, coefficient ->
            if (coefficient >= coefficientMean) phash = phash or (1L shl bit)
        }

        val laplacian = mutableListOf<Double>()
        for (x in 1 until HASH_SIZE - 1) for (y in 1 until HASH_SIZE - 1) {
            val center = gray[x * HASH_SIZE + y]
            laplacian += gray[(x - 1) * HASH_SIZE + y] + gray[(x + 1) * HASH_SIZE + y] +
                gray[x * HASH_SIZE + y - 1] + gray[x * HASH_SIZE + y + 1] - 4.0 * center
        }
        val mean = laplacian.average()
        val sharpness = laplacian.sumOf { (it - mean) * (it - mean) } / laplacian.size.coerceAtLeast(1)
        return SignatureValues(phash, sharpness, histogram)
    }

    private fun aspectDifference(first: ImagePHashEntity, second: ImagePHashEntity): Double {
        val firstRatio = first.width.toDouble() / first.height.coerceAtLeast(1)
        val secondRatio = second.width.toDouble() / second.height.coerceAtLeast(1)
        return abs(firstRatio - secondRatio) / max(firstRatio, secondRatio).coerceAtLeast(0.001)
    }

    private fun histogramDistance(first: ImagePHashEntity, second: ImagePHashEntity): Double {
        val left = first.histogramSignature.parseHistogram()
        val right = second.histogramSignature.parseHistogram()
        return normalizedHistogramDistance(left, right)
    }

    private fun String?.parseHistogram(): IntArray {
        val values = this?.split(',')?.mapNotNull(String::toIntOrNull).orEmpty()
        if (values.size != HISTOGRAM_BINS) return IntArray(HISTOGRAM_BINS)
        return values.toIntArray()
    }

    private fun quality(signature: ImagePHashEntity): Double =
        signature.width.toDouble() * signature.height + signature.sharpness * 1_000.0

    private fun splitByMaximumDistance(
        indices: List<Int>,
        files: List<IndexedFile>,
        signatures: Map<String, ImagePHashEntity>,
    ): List<List<Int>> {
        val bounded = mutableListOf<MutableList<Int>>()
        indices.forEach { candidate ->
            val candidateHash = signatures.getValue(files[candidate].id).phash
            val group = bounded.firstOrNull { existing ->
                existing.all { index ->
                    hammingDistance(candidateHash, signatures.getValue(files[index].id).phash) <= MAX_CLUSTER_DISTANCE
                }
            }
            if (group == null) bounded += mutableListOf(candidate) else group += candidate
        }
        return bounded
    }

    private fun ImagePHashEntity.matches(file: IndexedFile): Boolean =
        fileSize == file.sizeBytes && lastModifiedMillis == file.lastModifiedMillis

    private data class SignatureValues(val phash: Long, val sharpness: Double, val histogram: IntArray)

    private class UnionFind(size: Int) {
        private val parents = IntArray(size) { it }
        fun root(value: Int): Int {
            var current = value
            while (parents[current] != current) {
                parents[current] = parents[parents[current]]
                current = parents[current]
            }
            return current
        }
        fun join(first: Int, second: Int) {
            val firstRoot = root(first)
            val secondRoot = root(second)
            if (firstRoot != secondRoot) parents[secondRoot] = firstRoot
        }
    }

    private class HammingBkTree {
        private data class Node(val hash: Long, val index: Int, val children: MutableMap<Int, Node> = mutableMapOf())
        private var root: Node? = null

        fun insert(hash: Long, index: Int) {
            val first = root
            if (first == null) {
                root = Node(hash, index)
                return
            }
            var node: Node = first
            while (true) {
                val distance = hammingDistance(hash, node.hash)
                val child = node.children[distance]
                if (child == null) {
                    node.children[distance] = Node(hash, index)
                    return
                }
                node = child
            }
        }

        fun query(hash: Long, maximumDistance: Int): List<Int> {
            val matches = mutableListOf<Int>()
            val queue = ArrayDeque<Node>()
            root?.let(queue::add)
            while (queue.isNotEmpty()) {
                val node = queue.removeFirst()
                val distance = hammingDistance(hash, node.hash)
                if (distance <= maximumDistance) matches += node.index
                val minimum = distance - maximumDistance
                val maximum = distance + maximumDistance
                node.children.forEach { (edge, child) -> if (edge in minimum..maximum) queue.add(child) }
            }
            return matches
        }

    }

    private val SimilarityLevel.hammingDistance: Int
        get() = when (this) {
            SimilarityLevel.STRICT -> 5
            SimilarityLevel.NORMAL -> 8
            SimilarityLevel.LOOSE -> 12
        }

    private val SimilarityLevel.aspectTolerance: Double
        get() = 0.15

    private val SimilarityLevel.histogramTolerance: Double
        get() = when (this) {
            SimilarityLevel.STRICT -> 0.18
            SimilarityLevel.NORMAL -> 0.30
            SimilarityLevel.LOOSE -> 0.45
        }

    private companion object {
        const val HASH_SIZE = 32
        const val LOW_FREQUENCY_SIZE = 8
        const val HISTOGRAM_BINS = 16
        const val MAX_DECODE_EDGE = 512
        const val MAX_CLUSTER_DISTANCE = 16
        val IMAGE_WORKERS = (Runtime.getRuntime().availableProcessors() - 1).coerceIn(1, 4)
        val INV_SQRT_TWO = 1.0 / sqrt(2.0)
        val COSINE = Array(LOW_FREQUENCY_SIZE) { frequency ->
            DoubleArray(HASH_SIZE) { position ->
                cos((2 * position + 1) * frequency * PI / (2.0 * HASH_SIZE))
            }
        }
    }
}
