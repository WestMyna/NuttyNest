package com.nuttynest.storage.capability

import android.content.Context
import android.content.Intent
import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.Settings
import androidx.core.content.ContextCompat
import java.io.File
import java.io.IOException
import java.net.URLConnection
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlin.coroutines.coroutineContext
import androidx.core.net.toUri
import kotlinx.coroutines.currentCoroutineContext

/**
 * 国内版实现，PRD §6.1。拿到 MANAGE_EXTERNAL_STORAGE 后可以全盘遍历、静默删除。
 *
 * 目前只落地能力判定，IO 部分留给数据层阶段：
 * §7.2 要求遍历是可中断的 File.walkTopDown 变体 + 目录黑名单，
 * 单协程发现、N 个协程算哈希，用 Channel 背压连接，这些要和 ScanEngine 一起写。
 */
@Singleton
class FullFileAccessor @Inject constructor(
    @param:ApplicationContext private val context: Context,
) : StorageAccessor {

    override val grantMode: StorageGrantMode = StorageGrantMode.ALL_FILES

    override val hasExtendedAccess: Boolean
        get() = hasAllFilesAccess()

    override fun createGrantIntent(): Intent =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Intent(
                Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
                "package:${context.packageName}".toUri(),
            )
        } else {
            Intent(
                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                "package:${context.packageName}".toUri(),
            )
        }

    override fun requiredRuntimePermissions(): Array<String> =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            emptyArray()
        } else {
            buildList {
                add(Manifest.permission.READ_EXTERNAL_STORAGE)
                if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.P) {
                    add(Manifest.permission.WRITE_EXTERNAL_STORAGE)
                }
            }.toTypedArray()
        }

    override val capabilities: CapabilityFlags
        get() {
            val hasAllFiles = hasAllFilesAccess()
            return CapabilityFlags(
                canListArbitraryDirectory = hasAllFiles,
                // Android 11+ 即便有全文件权限，部分 ROM 仍然锁 Android/data，
                // 真实判定要做目录级探测，这里先按版本保守估计
                canReadAndroidData = hasAllFiles && Build.VERSION.SDK_INT < Build.VERSION_CODES.R,
                canDeleteWithoutSystemDialog = hasAllFiles,
                canResolveInstalledPackages = true,
            )
        }

    private fun hasAllFilesAccess(): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Environment.isExternalStorageManager()
        } else ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_EXTERNAL_STORAGE,
        ) == PackageManager.PERMISSION_GRANTED

    override suspend fun listDirectory(path: String): AccessResult<List<FileEntry>> {
        if (!hasAllFilesAccess()) return AccessResult.NotPermitted(path)
        val directory = File(path)
        if (!directory.exists()) return AccessResult.Failure(IOException("Directory does not exist"))
        if (!directory.isDirectory) return AccessResult.Failure(IOException("Path is not a directory"))
        return runCatching {
            directory.listFiles()
                ?.sortedWith(compareByDescending<File> { it.isDirectory }.thenBy { it.name.lowercase() })
                ?.map { it.toEntry(volumeIdFor(it)) }
                ?: throw IOException("Directory cannot be read")
        }.fold(
            onSuccess = { AccessResult.Success(it) },
            onFailure = { AccessResult.Failure(it) },
        )
    }

    override fun scanEntries(): Flow<AccessResult<FileEntry>> = flow {
        if (!hasAllFilesAccess()) {
            emit(AccessResult.NotPermitted(Environment.getExternalStorageDirectory().absolutePath))
            return@flow
        }

        val visited = hashSetOf<String>()
        scanRoots().forEach { (root, volumeId) ->
            val queue = ArrayDeque<File>()
            queue.add(root)
            while (queue.isNotEmpty()) {
                currentCoroutineContext().ensureActive()
                val directory = queue.removeFirst()
                val canonical = runCatching { directory.canonicalPath }.getOrElse { directory.absolutePath }
                if (!visited.add(canonical) || shouldSkip(directory, root)) continue

                val children = try {
                    directory.listFiles()
                } catch (error: SecurityException) {
                    emit(AccessResult.Failure(error))
                    null
                } ?: continue

                children.forEach { child ->
                    currentCoroutineContext().ensureActive()
                    if (shouldSkip(child, root)) return@forEach
                    emit(AccessResult.Success(child.toEntry(volumeId)))
                    if (child.isDirectory) queue.addLast(child)
                }
            }
        }
    }

    private fun scanRoots(): List<Pair<File, String>> {
        val roots = linkedMapOf<String, File>()
        context.getExternalFilesDirs(null).filterNotNull().forEach { appDir ->
            val marker = "${File.separator}Android${File.separator}data${File.separator}"
            val rootPath = appDir.absolutePath.substringBefore(marker, missingDelimiterValue = "")
            if (rootPath.isNotBlank()) roots[rootPath] = File(rootPath)
        }
        val primary = Environment.getExternalStorageDirectory()
        roots.putIfAbsent(primary.absolutePath, primary)
        return roots.values.filter { it.exists() && it.isDirectory }.map { root ->
            root to volumeIdFor(root)
        }
    }

    private fun shouldSkip(file: File, root: File): Boolean {
        val relative = runCatching { file.relativeTo(root).invariantSeparatorsPath.lowercase() }
            .getOrDefault(file.name.lowercase())
        return relative == "android/obb" ||
            relative.startsWith("android/obb/") ||
            relative == ".thumbnails" ||
            relative.contains("/.thumbnails/") ||
            relative == "android/data/${context.packageName}" ||
            relative.startsWith("android/data/${context.packageName}/")
    }

    private fun volumeIdFor(file: File): String {
        val primary = Environment.getExternalStorageDirectory().absolutePath
        return if (file.absolutePath.startsWith(primary)) {
            "external_primary"
        } else {
            "external_${file.absolutePath.substringAfter("/storage/", "secondary").substringBefore('/') }"
        }
    }

    private fun File.toEntry(volumeId: String): FileEntry = FileEntry(
        id = absolutePath,
        path = absolutePath,
        name = name.ifBlank { absolutePath },
        parentPath = parentFile?.absolutePath.orEmpty(),
        isDirectory = isDirectory,
        sizeBytes = if (isFile) length().coerceAtLeast(0L) else 0L,
        lastModified = lastModified().coerceAtLeast(0L),
        mimeType = if (isFile) URLConnection.guessContentTypeFromName(name) else null,
        volumeId = volumeId,
        origin = EntryOrigin.FILE_SYSTEM,
    )
}

@Module
@InstallIn(SingletonComponent::class)
abstract class StorageAccessorModule {
    @Binds
    abstract fun bindStorageAccessor(impl: FullFileAccessor): StorageAccessor
}
