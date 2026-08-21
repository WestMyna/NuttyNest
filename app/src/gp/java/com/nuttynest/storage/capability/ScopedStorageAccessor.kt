package com.nuttynest.storage.capability

import android.content.Context
import android.content.ContentUris
import android.content.Intent
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.webkit.MimeTypeMap
import androidx.core.net.toUri
import androidx.documentfile.provider.DocumentFile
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

/**
 * Play 版实现，PRD §6.1 / §6.2。
 *
 * 没有 MANAGE_EXTERNAL_STORAGE，能力边界是「媒体库 + 用户通过 SAF 授权的子树」：
 * - 遍历组合 MediaStore 查询与 DocumentFile
 * - 删媒体走 MediaStore.createDeleteRequest()，所以 delete 会返回 NeedsUserConfirmation
 * - Android/data 一律够不着，§6.3 要求把相关分组直接隐藏而不是留个报错的入口
 *
 * 同样先只落地能力判定，IO 留给数据层阶段。
 */
@Singleton
class ScopedStorageAccessor @Inject constructor(
    @param:ApplicationContext private val context: Context,
) : StorageAccessor {

    override val grantMode: StorageGrantMode = StorageGrantMode.DIRECTORY_TREE

    override val hasExtendedAccess: Boolean
        get() = grantedTreeUris().isNotEmpty()

    override fun createGrantIntent(): Intent = buildTreeGrantIntent()

    override fun persistGrantResult(resultData: Intent?) {
        val uri = resultData?.data ?: return
        if (resultData.flags and Intent.FLAG_GRANT_WRITE_URI_PERMISSION != 0) {
            context.contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION,
            )
        } else {
            context.contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION,
            )
        }
    }

    override val capabilities: CapabilityFlags
        get() = CapabilityFlags(
            canListArbitraryDirectory = false,
            canReadAndroidData = false,
            canDeleteWithoutSystemDialog = false,
            // 只有 <queries> 里精确声明过的才查得到，判不了任意包的安装状态
            canResolveInstalledPackages = false,
        )

    /** 已经拿到持久化读写授权的 SAF 子树 */
    fun grantedTreeUris(): List<String> =
        context.contentResolver.persistedUriPermissions
            .filter { it.isReadPermission }
            .map { it.uri.toString() }

    override suspend fun listDirectory(path: String): AccessResult<List<FileEntry>> {
        if (grantedTreeUris().isEmpty()) {
            // §6.4：引导授权但不强制，所以这里给出建议目录交给上层展示 P-22
            return AccessResult.NotPermitted(
                suggestedGrantPath = Environment.getExternalStorageDirectory().absolutePath,
            )
        }
        return runCatching {
            val directory = DocumentFile.fromTreeUri(context, path.toUri())
                ?: DocumentFile.fromSingleUri(context, path.toUri())
                ?: error("The granted directory is no longer available")
            if (!directory.isDirectory) error("Path is not a directory")
            val volumeId = "saf:${path.hashCode()}"
            directory.listFiles()
                .sortedWith(compareByDescending<DocumentFile> { it.isDirectory }.thenBy { it.name.orEmpty().lowercase() })
                .map { it.toEntry(parentPath = path, volumeId = volumeId) }
        }.fold(
            onSuccess = { AccessResult.Success(it) },
            onFailure = { AccessResult.Failure(it) },
        )
    }

    override fun scanEntries(): Flow<AccessResult<FileEntry>> = flow {
        emitMediaStoreEntries()
        grantedTreeUris().forEach { tree -> emitSafTree(tree) }
    }

    private suspend fun kotlinx.coroutines.flow.FlowCollector<AccessResult<FileEntry>>.emitMediaStoreEntries() {
        val collection = MediaStore.Files.getContentUri(MediaStore.VOLUME_EXTERNAL)
        val projection = buildList {
            add(MediaStore.Files.FileColumns._ID)
            add(MediaStore.Files.FileColumns.DISPLAY_NAME)
            add(MediaStore.Files.FileColumns.SIZE)
            add(MediaStore.Files.FileColumns.MIME_TYPE)
            add(MediaStore.Files.FileColumns.DATE_MODIFIED)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                add(MediaStore.Files.FileColumns.RELATIVE_PATH)
                add(MediaStore.Files.FileColumns.VOLUME_NAME)
            } else {
                @Suppress("DEPRECATION")
                add(MediaStore.Files.FileColumns.DATA)
            }
        }.toTypedArray()

        val cursor = try {
            context.contentResolver.query(
                collection,
                projection,
                "${MediaStore.Files.FileColumns.SIZE} >= 0",
                null,
                "${MediaStore.Files.FileColumns.DATE_MODIFIED} DESC",
            )
        } catch (error: SecurityException) {
            emit(AccessResult.NotPermitted(null))
            return
        } catch (error: RuntimeException) {
            emit(AccessResult.Failure(error))
            return
        } ?: return

        cursor.use {
            val emittedDirectories = hashSetOf<String>()
            val idColumn = it.getColumnIndexOrThrow(MediaStore.Files.FileColumns._ID)
            val nameColumn = it.getColumnIndexOrThrow(MediaStore.Files.FileColumns.DISPLAY_NAME)
            val sizeColumn = it.getColumnIndexOrThrow(MediaStore.Files.FileColumns.SIZE)
            val mimeColumn = it.getColumnIndexOrThrow(MediaStore.Files.FileColumns.MIME_TYPE)
            val modifiedColumn = it.getColumnIndexOrThrow(MediaStore.Files.FileColumns.DATE_MODIFIED)
            val relativeColumn = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                it.getColumnIndexOrThrow(MediaStore.Files.FileColumns.RELATIVE_PATH)
            } else -1
            val volumeColumn = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                it.getColumnIndexOrThrow(MediaStore.Files.FileColumns.VOLUME_NAME)
            } else -1
            @Suppress("DEPRECATION")
            val dataColumn = if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
                it.getColumnIndexOrThrow(MediaStore.Files.FileColumns.DATA)
            } else -1

            while (it.moveToNext()) {
                coroutineContext.ensureActive()
                val id = it.getLong(idColumn)
                val name = it.getString(nameColumn).orEmpty().ifBlank { id.toString() }
                val volume = if (volumeColumn >= 0) it.getString(volumeColumn).orEmpty() else "external"
                val safeVolume = volume.ifBlank { "external" }
                val itemCollection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && volume.isNotBlank()) {
                    MediaStore.Files.getContentUri(volume)
                } else collection
                val uri = ContentUris.withAppendedId(itemCollection, id)
                val relative = when {
                    relativeColumn >= 0 -> it.getString(relativeColumn).orEmpty().trimEnd('/')
                    dataColumn >= 0 -> it.getString(dataColumn).orEmpty().substringBeforeLast('/', "")
                    else -> ""
                }
                var directoryParent = "/$safeVolume"
                relative.trim('/').split('/').filter { segment -> segment.isNotBlank() }.forEach { segment ->
                    val directoryPath = "$directoryParent/$segment"
                    if (emittedDirectories.add(directoryPath)) {
                        emit(
                            AccessResult.Success(
                                FileEntry(
                                    id = "mediastore-dir:$directoryPath",
                                    path = directoryPath,
                                    name = segment,
                                    parentPath = directoryParent,
                                    isDirectory = true,
                                    sizeBytes = 0,
                                    lastModified = 0,
                                    mimeType = null,
                                    volumeId = safeVolume,
                                    origin = EntryOrigin.MEDIA_STORE,
                                ),
                            ),
                        )
                    }
                    directoryParent = directoryPath
                }
                val logicalPath = "$directoryParent/$name"
                emit(
                    AccessResult.Success(
                        FileEntry(
                            id = uri.toString(),
                            path = logicalPath,
                            name = name,
                            parentPath = directoryParent,
                            isDirectory = false,
                            sizeBytes = it.getLong(sizeColumn).coerceAtLeast(0L),
                            lastModified = it.getLong(modifiedColumn).coerceAtLeast(0L) * 1_000L,
                            mimeType = it.getString(mimeColumn),
                            volumeId = safeVolume,
                            contentUri = uri.toString(),
                            origin = EntryOrigin.MEDIA_STORE,
                        ),
                    ),
                )
            }
        }
    }

    private suspend fun kotlinx.coroutines.flow.FlowCollector<AccessResult<FileEntry>>.emitSafTree(
        treeUri: String,
    ) {
        val root = runCatching { DocumentFile.fromTreeUri(context, treeUri.toUri()) }.getOrNull()
            ?: return
        val volumeId = "saf:${treeUri.hashCode()}"
        val queue = ArrayDeque<DocumentFile>()
        queue.add(root)
        while (queue.isNotEmpty()) {
            coroutineContext.ensureActive()
            val directory = queue.removeFirst()
            val children = try {
                directory.listFiles()
            } catch (error: SecurityException) {
                emit(AccessResult.Failure(error))
                continue
            }
            children.forEach { child ->
                coroutineContext.ensureActive()
                emit(AccessResult.Success(child.toEntry(directory.uri.toString(), volumeId)))
                if (child.isDirectory) queue.addLast(child)
            }
        }
    }

    private fun DocumentFile.toEntry(parentPath: String, volumeId: String): FileEntry {
        val displayName = name.orEmpty().ifBlank { uri.lastPathSegment.orEmpty() }
        val resolvedMime = type ?: if (isFile) {
            val extension = displayName.substringAfterLast('.', "").lowercase()
            MimeTypeMap.getSingleton().getMimeTypeFromExtension(extension)
        } else null
        return FileEntry(
            id = uri.toString(),
            path = uri.toString(),
            name = displayName,
            parentPath = parentPath,
            isDirectory = isDirectory,
            sizeBytes = if (isFile) length().coerceAtLeast(0L) else 0L,
            lastModified = lastModified().coerceAtLeast(0L),
            mimeType = resolvedMime,
            volumeId = volumeId,
            contentUri = uri.toString(),
            origin = EntryOrigin.SAF,
        )
    }

    /** 拉起 SAF 目录授权，由 Activity 用 ActivityResultLauncher 发起 */
    fun buildTreeGrantIntent(): Intent =
        Intent(Intent.ACTION_OPEN_DOCUMENT_TREE).apply {
            addFlags(
                Intent.FLAG_GRANT_READ_URI_PERMISSION or
                    Intent.FLAG_GRANT_WRITE_URI_PERMISSION or
                    Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION,
            )
        }
}

@Module
@InstallIn(SingletonComponent::class)
abstract class StorageAccessorModule {
    @Binds
    abstract fun bindStorageAccessor(impl: ScopedStorageAccessor): StorageAccessor
}
