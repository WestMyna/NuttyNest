package com.nuttynest.storage.capability

import android.content.Intent
import kotlinx.coroutines.flow.Flow

/**
 * PRD §6.1 的文件访问抽象。两个 flavor 各自提供实现：
 * cn 是 [FullFileAccessor]，gp 是 ScopedStorageAccessor。
 *
 * 上层只依赖这个接口和 [CapabilityFlags]，不允许出现 `if (BuildConfig.FLAVOR == "cn")`。
 * §6.3 的 Play 版降级 UI 必须是「查询能力后决定展示什么」，
 * 这样将来国内 ROM 收紧权限时，同一套降级逻辑能直接复用。
 */
interface StorageAccessor {

    val capabilities: CapabilityFlags

    val grantMode: StorageGrantMode

    /** 当前发行形态是否已经具备一次完整扫描所需的用户授权。 */
    val hasExtendedAccess: Boolean

    /** 由界面通过 Activity Result API 启动，具体 Intent 由 flavor 实现。 */
    fun createGrantIntent(): Intent

    /** Android 10 及以下的传统运行时权限；新系统和 GP 版返回空。 */
    fun requiredRuntimePermissions(): Array<String> = emptyArray()

    /** SAF 需要持久化返回的 URI；系统设置型授权实现可以忽略返回值。 */
    fun persistGrantResult(resultData: Intent?) = Unit

    /**
     * 列目录。Play 版只能列已通过 SAF 授权的子树，越界时返回 [AccessResult.NotPermitted]，
     * 由上层引导用户去授权，而不是抛异常。
     */
    suspend fun listDirectory(path: String): AccessResult<List<FileEntry>>

    /**
     * 以流的方式枚举当前包形态真正可见的文件，避免把 10 万条结果一次性放进内存。
     * cn 从文件系统发现；gp 组合 MediaStore 与持久化 SAF 树。
     * 删除不属于本接口：所有破坏性操作必须统一经过 HollowRepository，
     * 以保证回收、恢复和系统确认策略不会被绕过。
     */
    fun scanEntries(): Flow<AccessResult<FileEntry>>
}

enum class StorageGrantMode {
    ALL_FILES,
    DIRECTORY_TREE,
}

/**
 * §6.3 能力矩阵的运行时形态。注意这几个值不是编译期常量：
 * 国内版没拿到 MANAGE_EXTERNAL_STORAGE 授权时，[canListArbitraryDirectory] 同样是 false。
 */
data class CapabilityFlags(
    /** 能否浏览任意目录，而不只是媒体库与已授权子树 */
    val canListArbitraryDirectory: Boolean,
    /** 能否读 Android/data。各家 ROM 差异很大，需要目录级探测 */
    val canReadAndroidData: Boolean,
    /** 删除是否无需系统确认弹窗 */
    val canDeleteWithoutSystemDialog: Boolean,
    /** 能否判定 APK 的安装状态，依赖 QUERY_ALL_PACKAGES */
    val canResolveInstalledPackages: Boolean,
)

/** 一个文件或目录的最小描述，索引层的 file_index 表由它填充 */
data class FileEntry(
    val id: String,
    val path: String,
    val name: String,
    val parentPath: String,
    val isDirectory: Boolean,
    val sizeBytes: Long,
    val lastModified: Long,
    val mimeType: String?,
    val volumeId: String,
    val contentUri: String? = null,
    val origin: EntryOrigin,
)

enum class EntryOrigin {
    FILE_SYSTEM,
    MEDIA_STORE,
    SAF,
    APP_PRIVATE,
}

sealed interface AccessResult<out T> {
    data class Success<T>(val value: T) : AccessResult<T>

    /**
     * 当前能力够不着这个路径。[suggestedGrantPath] 是建议引导用户授权的目录，
     * 为空表示这个包形态下彻底做不到，应该隐藏入口。
     */
    data class NotPermitted(val suggestedGrantPath: String?) : AccessResult<Nothing>

    /** 需要拉起系统确认，Play 版删媒体走这条 */
    data class NeedsUserConfirmation(val pendingUris: List<String>) : AccessResult<Nothing>

    data class Failure(val cause: Throwable) : AccessResult<Nothing>
}
