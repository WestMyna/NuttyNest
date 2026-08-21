package com.nuttynest.storage.navigation

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateList
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * 每个 Tab 一条独立回退栈，对外拍平成一条给 NavDisplay 消费。
 * 结构取自 Navigation 3 的 common-ui + multiple-backstacks 两个 recipe。
 *
 * 与 recipe 的差别：
 * - 加了 Saver，回退栈能扛住进程死亡，不只是配置变更
 * - 重复点击当前 Tab 会回到该 Tab 的根，这是用户对底部导航的普遍预期
 * - removeLast 在栈见底时不再动手，交给系统去 finish Activity
 */
@Stable
class TopLevelBackStack private constructor(
    initialStacks: LinkedHashMap<TopLevelKey, SnapshotStateList<NuttyNavKey>>,
    initialTopLevel: TopLevelKey,
) {
    constructor(startKey: TopLevelKey) : this(
        linkedMapOf(startKey to mutableStateListOf<NuttyNavKey>(startKey)),
        startKey,
    )

    private val topLevelStacks = initialStacks

    /** 当前选中的 Tab，底部导航据此高亮 */
    var topLevelKey by mutableStateOf(initialTopLevel)
        private set

    /**
     * 最近一次变更是不是切 Tab。NavDisplay 的 transitionSpec 据此选动效：
     * 平级切 Tab 用淡入淡出，Tab 内前进后退才用横向滑动。
     */
    var lastChangeWasTabSwitch = false
        private set

    /** 拍平后的回退栈，直接喂给 NavDisplay */
    val backStack: SnapshotStateList<NuttyNavKey> =
        mutableStateListOf<NuttyNavKey>().apply { addAll(flatten()) }

    private fun flatten(): List<NuttyNavKey> = topLevelStacks.flatMap { it.value }

    private fun syncBackStack() {
        backStack.clear()
        backStack.addAll(flatten())
    }

    /** 点击底部导航。已经在这个 Tab 上就回到它的根 */
    fun switchTopLevel(key: TopLevelKey) {
        val existing = topLevelStacks[key]
        when {
            existing == null -> topLevelStacks[key] = mutableStateListOf<NuttyNavKey>(key)

            key == topLevelKey -> {
                // 再点一次当前 Tab：弹回该 Tab 的根
                while (existing.size > 1) existing.removeAt(existing.lastIndex)
            }

            else -> {
                // 移到末尾，这样它成为拍平后栈顶
                topLevelStacks.remove(key)
                topLevelStacks[key] = existing
            }
        }
        topLevelKey = key
        lastChangeWasTabSwitch = true
        syncBackStack()
    }

    /** 在当前 Tab 内前进一层 */
    fun push(key: NuttyNavKey) {
        topLevelStacks[topLevelKey]?.add(key)
        lastChangeWasTabSwitch = false
        syncBackStack()
    }

    /**
     * 用目标页替换当前流程页。适用于“扫描中 → 扫描结果”这类不可回退到中间态的流程，
     * 否则结果页返回扫描页后，扫描页会因任务已完成再次自动打开结果页，形成回退循环。
     */
    fun replaceTop(key: NuttyNavKey) {
        val current = topLevelStacks[topLevelKey] ?: return
        if (current.isNotEmpty()) current.removeAt(current.lastIndex)
        current.add(key)
        lastChangeWasTabSwitch = false
        syncBackStack()
    }

    /** 完成全屏流程后重建根栈，保证系统后退不会返回引导页。 */
    fun resetTo(key: TopLevelKey) {
        topLevelStacks.clear()
        topLevelStacks[key] = mutableStateListOf<NuttyNavKey>(key)
        topLevelKey = key
        lastChangeWasTabSwitch = false
        syncBackStack()
    }

    /** 首次引导或调试直达页优先于系统恢复的旧任务栈。 */
    fun resetToDestination(destination: NuttyNavKey) {
        resetTo(destination.ownerTab)
        if (destination !is TopLevelKey) push(destination)
    }

    /**
     * 后退。返回 false 表示已经到底，应该让系统处理（退出应用）。
     */
    fun pop(): Boolean {
        val current = topLevelStacks[topLevelKey] ?: return false

        if (current.size > 1) {
            current.removeAt(current.lastIndex)
            lastChangeWasTabSwitch = false
            syncBackStack()
            return true
        }

        // 当前 Tab 只剩根了：整条栈出栈，回到上一个访问过的 Tab
        if (topLevelStacks.size <= 1) return false
        topLevelStacks.remove(topLevelKey)
        topLevelKey = topLevelStacks.keys.last()
        lastChangeWasTabSwitch = true
        syncBackStack()
        return true
    }

    /** 当前 Tab 的栈深，骨架自检面板用它验证各 Tab 互不干扰 */
    fun currentDepth(): Int = topLevelStacks[topLevelKey]?.size ?: 0

    companion object {
        /**
         * 序列化成一个字符串而不是 Bundle：多条栈嵌套成 Bundle 要手工拆装，
         * 键名一改就静默丢历史；交给 kotlinx 的封闭多态序列化更难写错。
         */
        internal fun encode(stack: TopLevelBackStack): String = Json.encodeToString(
            Snapshot(
                entries = stack.topLevelStacks.map { (tab, keys) ->
                    Entry(TopLevelKeys.indexOf(tab), keys.toList())
                },
                selected = TopLevelKeys.indexOf(stack.topLevelKey),
            ),
        )

        internal fun decode(encoded: String): TopLevelBackStack {
            val snapshot = Json.decodeFromString<Snapshot>(encoded)
            val stacks = linkedMapOf<TopLevelKey, SnapshotStateList<NuttyNavKey>>()
            snapshot.entries.forEach { entry ->
                stacks[TopLevelKeys[entry.tab]] =
                    mutableStateListOf<NuttyNavKey>().apply { addAll(entry.keys) }
            }
            if (stacks.isEmpty()) return TopLevelBackStack(NestKey)
            return TopLevelBackStack(
                stacks,
                TopLevelKeys.getOrElse(snapshot.selected) { stacks.keys.last() },
            )
        }

        val Saver: Saver<TopLevelBackStack, String> =
            Saver(save = { encode(it) }, restore = { decode(it) })
    }

    @Serializable
    private data class Snapshot(val entries: List<Entry>, val selected: Int)

    @Serializable
    private data class Entry(val tab: Int, val keys: List<NuttyNavKey>)
}

@androidx.compose.runtime.Composable
fun rememberTopLevelBackStack(startDestination: NuttyNavKey? = null): TopLevelBackStack =
    rememberSaveable(startDestination, saver = TopLevelBackStack.Saver) {
        val destination = startDestination ?: NestKey
        TopLevelBackStack(destination.ownerTab).apply {
            if (destination !is TopLevelKey) push(destination)
        }
    }
