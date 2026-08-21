package com.nuttynest.storage.core.media

import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.core.graphics.drawable.toBitmap
import androidx.core.net.toUri
import coil3.ImageLoader
import coil3.asImage
import coil3.decode.DataSource
import coil3.fetch.FetchResult
import coil3.fetch.Fetcher
import coil3.fetch.ImageFetchResult
import coil3.key.Keyer
import coil3.request.Options
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.security.MessageDigest
import java.util.zip.ZipFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Coil 的 APK 图标请求模型。
 *
 * 文件列表只描述“要展示哪个文件”，解析、临时物化和缓存均留在媒体管线，
 * 避免在 Composable 或 ViewModel 中调用 PackageManager、阻塞主线程。
 */
data class ApkIconModel(
    val stableKey: String,
    val displayName: String,
    val path: String,
    val contentUri: String?,
    val sizeBytes: Long,
)

class ApkIconKeyer : Keyer<ApkIconModel> {
    override fun key(data: ApkIconModel, options: Options): String = "apk-icon:${data.stableKey}"
}

/** 按需解析当前可见 APK/APKS/XAPK 的真实应用图标，并交给 Coil 内存缓存。 */
class ApkIconFetcher private constructor(
    private val context: Context,
    private val data: ApkIconModel,
) : Fetcher {

    override suspend fun fetch(): FetchResult? = withContext(Dispatchers.IO) {
        val iconFile = iconCacheFile()
        BitmapFactory.decodeFile(iconFile.absolutePath)?.let(::imageResult)?.let { return@withContext it }

        val temporaryFiles = mutableListOf<File>()
        try {
            runCatching {
                val source = materializeSource(temporaryFiles)
                val archive = resolveBaseApk(source, temporaryFiles)
                val packageManager = context.packageManager
                @Suppress("DEPRECATION")
                val packageInfo = packageManager.getPackageArchiveInfo(
                    archive.absolutePath,
                    PackageManager.GET_META_DATA,
                ) ?: return@runCatching null
                val applicationInfo = packageInfo.applicationInfo ?: return@runCatching null
                applicationInfo.sourceDir = archive.absolutePath
                applicationInfo.publicSourceDir = archive.absolutePath
                val bitmap = applicationInfo.loadIcon(packageManager)
                    .toBitmap(ICON_SIZE_PX, ICON_SIZE_PX)
                cacheIcon(bitmap, iconFile)
                imageResult(bitmap)
            }.getOrNull()
        } finally {
            temporaryFiles.distinct().forEach(File::delete)
        }
    }

    private fun materializeSource(temporaryFiles: MutableList<File>): File {
        val direct = File(data.path)
        if (direct.isFile && direct.canRead()) return direct

        val uri = data.contentUri?.toUri() ?: throw IOException("APK has no readable source")
        val extension = data.displayName.substringAfterLast('.', "apk").lowercase()
            .takeIf { it in SUPPORTED_EXTENSIONS } ?: "apk"
        val target = File.createTempFile("apk_thumb_", ".$extension", context.cacheDir)
        temporaryFiles += target
        context.contentResolver.openInputStream(uri)?.use { input ->
            FileOutputStream(target).use { output -> input.copyTo(output, COPY_BUFFER_BYTES) }
        } ?: throw IOException("Cannot read APK content URI")
        return target
    }

    private fun resolveBaseApk(source: File, temporaryFiles: MutableList<File>): File {
        if (data.displayName.endsWith(".apk", ignoreCase = true)) return source

        val target = File.createTempFile("apk_thumb_base_", ".apk", context.cacheDir)
        temporaryFiles += target

        ZipFile(source).use { zip ->
            val entry = zip.entries().asSequence()
                .filterNot { it.isDirectory }
                .filter { it.name.endsWith(".apk", ignoreCase = true) }
                .minByOrNull { if (it.name.substringAfterLast('/') == "base.apk") 0 else 1 }
                ?: throw IOException("Bundle contains no APK")
            if (entry.size !in 1..MAX_ENTRY_BYTES) throw IOException("APK entry is invalid")
            zip.getInputStream(entry).use { input ->
                FileOutputStream(target).use { output -> input.copyTo(output, COPY_BUFFER_BYTES) }
            }
        }
        return target
    }

    private fun iconCacheFile(): File {
        val directory = File(context.cacheDir, ICON_CACHE_DIR).apply { mkdirs() }
        return File(directory, "${data.stableKey.cacheFileKey()}.png")
    }

    private fun cacheIcon(bitmap: Bitmap, target: File) {
        if (target.isFile && target.length() > 0L) return
        val partial = File(target.parentFile, ".${target.name}.part")
        try {
            FileOutputStream(partial).use { output ->
                if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, output)) {
                    throw IOException("Cannot encode APK icon")
                }
            }
            if (!partial.renameTo(target) && !target.exists()) {
                throw IOException("Cannot commit APK icon")
            }
        } finally {
            partial.delete()
        }
    }

    private fun imageResult(bitmap: Bitmap) = ImageFetchResult(
        image = bitmap.asImage(),
        isSampled = true,
        dataSource = DataSource.DISK,
    )

    private fun String.cacheFileKey(): String {
        return MessageDigest.getInstance("SHA-256")
            .digest(toByteArray())
            .joinToString("") { byte -> "%02x".format(byte.toInt() and 0xff) }
    }

    class Factory(context: Context) : Fetcher.Factory<ApkIconModel> {
        private val appContext = context.applicationContext

        override fun create(
            data: ApkIconModel,
            options: Options,
            imageLoader: ImageLoader,
        ): Fetcher = ApkIconFetcher(appContext, data)
    }

    private companion object {
        const val ICON_SIZE_PX = 144
        const val COPY_BUFFER_BYTES = 64 * 1024
        const val MAX_ENTRY_BYTES = 2L * 1024L * 1024L * 1024L
        const val ICON_CACHE_DIR = "thumbnail_icons/apk"
        val SUPPORTED_EXTENSIONS = setOf("apk", "apks", "xapk")
    }
}
