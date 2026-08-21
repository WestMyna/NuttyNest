@file:OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)

package com.nuttynest.storage.data.repository

import android.content.Context
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.FileProvider
import androidx.core.graphics.drawable.toBitmap
import androidx.core.net.toUri
import com.nuttynest.storage.capability.StorageAccessor
import com.nuttynest.storage.data.local.dao.FileIndexDao
import com.nuttynest.storage.data.mapper.toDomain
import com.nuttynest.storage.data.local.entity.FileIndexEntity
import com.nuttynest.storage.di.IoDispatcher
import com.nuttynest.storage.domain.model.ApkArchive
import com.nuttynest.storage.domain.model.ApkCatalog
import com.nuttynest.storage.domain.model.ApkStatus
import com.nuttynest.storage.domain.model.FileCategory
import com.nuttynest.storage.domain.model.IndexedFile
import com.nuttynest.storage.domain.model.StorageOrigin
import com.nuttynest.storage.domain.repository.ApkRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.util.zip.ZipFile
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext

@Singleton
class DefaultApkRepository @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val fileIndexDao: FileIndexDao,
    private val storageAccessor: StorageAccessor,
    @param:IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) : ApkRepository {
    private val packageManager get() = context.packageManager

    override fun observeCatalog(): Flow<ApkCatalog> =
        fileIndexDao.observeByCategory(FileCategory.APK.name).mapLatest { rows ->
            val canResolve = storageAccessor.capabilities.canResolveInstalledPackages
            val semaphore = Semaphore(PARSER_PARALLELISM)
            val parsed = coroutineScope {
                rows.map { row ->
                    async(ioDispatcher) { semaphore.withPermit { parse(row.toDomain(), canResolve) } }
                }.awaitAll()
            }
            ApkCatalog(
                items = parsed.sortedWith(
                    compareBy<ApkArchive> { it.group.ordinal }.thenByDescending { it.sizeBytes },
                ),
                canResolveInstalledPackages = canResolve,
            )
        }

    override suspend fun prepareInstaller(fileId: String): String? = withContext(ioDispatcher) {
        val file = fileIndexDao.getByIds(listOf(fileId)).firstOrNull()?.toDomain()
            ?: return@withContext null
        if (!file.displayName.endsWith(".apk", ignoreCase = true)) return@withContext null
        val installDir = File(context.cacheDir, "install").apply { mkdirs() }
        val target = File(installDir, "${file.id.hashCode().toUInt()}_${file.displayName.safeFileName()}")
        if (!target.exists() || target.length() != file.sizeBytes) copyIndexedFile(file, target)
        FileProvider.getUriForFile(context, "${context.packageName}.files", target).toString()
    }

    private fun parse(file: IndexedFile, canResolveInstalledPackages: Boolean): ApkArchive {
        val source = runCatching { materialize(file) }.getOrNull()
            ?: return broken(file)
        return try {
            val archive = if (file.displayName.endsWith(".apk", ignoreCase = true)) {
                source.file
            } else {
                extractBaseApk(source.file, file)
            }
            val info = packageManager.getPackageArchiveInfo(archive.absolutePath, PackageManager.GET_META_DATA)
                ?: return broken(file)
            info.applicationInfo?.apply {
                sourceDir = archive.absolutePath
                publicSourceDir = archive.absolutePath
            }
            val packageName = info.packageName.orEmpty()
            val archiveVersion = info.longVersionCodeCompat()
            val status = if (!canResolveInstalledPackages || packageName.isBlank()) {
                ApkStatus.UNKNOWN
            } else {
                val installed = installedPackage(packageName)
                if (installed == null) ApkStatus.NOT_INSTALLED else when {
                    archiveVersion == installed.longVersionCodeCompat() -> ApkStatus.INSTALLED_SAME
                    archiveVersion > installed.longVersionCodeCompat() -> ApkStatus.ARCHIVE_NEWER
                    else -> ApkStatus.ARCHIVE_OLDER
                }
            }
            val label = runCatching { info.applicationInfo?.loadLabel(packageManager)?.toString() }
                .getOrNull().orEmpty().ifBlank { file.displayName.substringBeforeLast('.') }
            ApkArchive(
                fileId = file.id,
                sourceName = file.displayName,
                applicationLabel = label,
                versionName = info.versionName,
                versionCode = archiveVersion,
                sizeBytes = file.sizeBytes,
                status = status,
                iconPath = cacheIcon(file, info, archive),
                installable = file.displayName.endsWith(".apk", ignoreCase = true) &&
                    status in setOf(ApkStatus.NOT_INSTALLED, ApkStatus.ARCHIVE_NEWER),
            )
        } catch (_: Exception) {
            broken(file)
        } finally {
            source.temporaryFiles.forEach(File::delete)
        }
    }

    private fun materialize(file: IndexedFile): LocalSource {
        if (file.origin in setOf(StorageOrigin.FILE_SYSTEM, StorageOrigin.APP_PRIVATE)) {
            val direct = File(file.path)
            if (direct.isFile && direct.canRead()) return LocalSource(direct, emptyList())
        }
        val target = File(context.cacheDir, "apk_parse/${file.id.hashCode().toUInt()}_${file.displayName.safeFileName()}")
        target.parentFile?.mkdirs()
        copyIndexedFile(file, target)
        return LocalSource(target, listOf(target))
    }

    private fun extractBaseApk(bundle: File, indexedFile: IndexedFile): File {
        val target = File(context.cacheDir, "apk_parse/${indexedFile.id.hashCode().toUInt()}_base.apk")
        ZipFile(bundle).use { zip ->
            val entry = zip.entries().asSequence()
                .filterNot { it.isDirectory }
                .filter { it.name.endsWith(".apk", ignoreCase = true) }
                .minByOrNull { if (it.name.substringAfterLast('/') == "base.apk") 0 else 1 }
                ?: throw IOException("Bundle contains no APK")
            if (entry.size > MAX_ARCHIVE_ENTRY_BYTES) throw IOException("APK entry is too large")
            zip.getInputStream(entry).use { input ->
                FileOutputStream(target).use { output -> input.copyTo(output, COPY_BUFFER_BYTES) }
            }
        }
        return target
    }

    private fun copyIndexedFile(file: IndexedFile, target: File) {
        target.parentFile?.mkdirs()
        val temporary = File(target.parentFile, ".${target.name}.part")
        try {
            val input = when (file.origin) {
                StorageOrigin.FILE_SYSTEM, StorageOrigin.APP_PRIVATE -> File(file.path).inputStream()
                StorageOrigin.MEDIA_STORE, StorageOrigin.SAF -> {
                    val uri = file.contentUri?.toUri() ?: throw IOException("Missing package URI")
                    context.contentResolver.openInputStream(uri) ?: throw IOException("Cannot read package")
                }
            }
            input.use { source ->
                FileOutputStream(temporary).use { output -> source.copyTo(output, COPY_BUFFER_BYTES) }
            }
            if (!temporary.renameTo(target)) throw IOException("Cannot commit package copy")
        } finally {
            temporary.delete()
        }
    }

    private fun installedPackage(packageName: String): PackageInfo? = try {
        @Suppress("DEPRECATION")
        packageManager.getPackageInfo(packageName, 0)
    } catch (_: PackageManager.NameNotFoundException) {
        null
    } catch (_: SecurityException) {
        null
    }

    private fun cacheIcon(file: IndexedFile, info: PackageInfo, archive: File): String? = runCatching {
        val directory = File(context.cacheDir, "apk_icons").apply { mkdirs() }
        val target = File(directory, "${file.id.hashCode().toUInt()}_${info.longVersionCodeCompat()}.png")
        if (!target.exists()) {
            info.applicationInfo?.apply {
                sourceDir = archive.absolutePath
                publicSourceDir = archive.absolutePath
            }
            val drawable = info.applicationInfo?.loadIcon(packageManager) ?: return@runCatching null
            FileOutputStream(target).use { output ->
                drawable.toBitmap(ICON_SIZE_PX, ICON_SIZE_PX).compress(
                    android.graphics.Bitmap.CompressFormat.PNG,
                    100,
                    output,
                )
            }
        }
        target.absolutePath
    }.getOrNull()

    private fun broken(file: IndexedFile) = ApkArchive(
        fileId = file.id,
        sourceName = file.displayName,
        applicationLabel = file.displayName.substringBeforeLast('.'),
        versionName = null,
        versionCode = null,
        sizeBytes = file.sizeBytes,
        status = ApkStatus.BROKEN,
        iconPath = null,
        installable = false,
    )

    @Suppress("DEPRECATION")
    private fun PackageInfo.longVersionCodeCompat(): Long =
        if (Build.VERSION.SDK_INT >= 28) longVersionCode else versionCode.toLong()

    private fun String.safeFileName(): String = replace(Regex("[\\\\/:*?\"<>|]"), "_").ifBlank { "package.apk" }

    private data class LocalSource(val file: File, val temporaryFiles: List<File>)

    private companion object {
        const val PARSER_PARALLELISM = 4
        const val COPY_BUFFER_BYTES = 64 * 1024
        const val ICON_SIZE_PX = 144
        const val MAX_ARCHIVE_ENTRY_BYTES = 2L * 1024L * 1024L * 1024L
    }
}
