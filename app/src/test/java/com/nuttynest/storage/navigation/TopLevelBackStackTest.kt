package com.nuttynest.storage.navigation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 四 Tab 各自回退栈是外壳里唯一有分支的逻辑，装机走查只能覆盖顺手点到的路径，
 * 边界情况放在这里跑。
 */
class TopLevelBackStackTest {

    @Test
    fun `初始只有起始 Tab 的根`() {
        val stack = TopLevelBackStack(NestKey)

        assertEquals(listOf<NuttyNavKey>(NestKey), stack.backStack.toList())
        assertEquals(NestKey, stack.topLevelKey)
        assertEquals(1, stack.currentDepth())
    }

    @Test
    fun `切 Tab 保留各自历史`() {
        val stack = TopLevelBackStack(NestKey)

        stack.switchTopLevel(TidyKey)
        stack.push(BigFilesKey)
        assertEquals(2, stack.currentDepth())

        stack.switchTopLevel(NestKey)
        assertEquals(1, stack.currentDepth())

        stack.switchTopLevel(TidyKey)
        assertEquals(2, stack.currentDepth())
        assertEquals(BigFilesKey, stack.backStack.last())
    }

    @Test
    fun `重复点当前 Tab 回到该 Tab 的根`() {
        val stack = TopLevelBackStack(NestKey)
        stack.push(GranaryKey)
        stack.push(BigFilesKey)

        stack.switchTopLevel(NestKey)

        assertEquals(1, stack.currentDepth())
        assertEquals(NestKey, stack.backStack.single())
    }

    @Test
    fun `后退先出当前 Tab 的明细页 再回到上一个 Tab`() {
        val stack = TopLevelBackStack(NestKey)
        stack.switchTopLevel(BurrowKey)
        stack.push(GranaryKey)

        assertTrue(stack.pop())
        assertEquals(BurrowKey, stack.topLevelKey)

        assertTrue(stack.pop())
        assertEquals(NestKey, stack.topLevelKey)
    }

    @Test
    fun `明细页归属它自己的 Tab 而不是进来时那个`() {
        // 从小窝点进巨型松果，底部导航要高亮「整理」
        assertEquals(TidyKey, BigFilesKey.ownerTab)
        assertEquals(TidyKey, DuplicateKey.ownerTab)
        assertEquals(NestKey, GranaryKey.ownerTab)
        assertEquals(PantryKey, PantryKey.ownerTab)
    }

    @Test
    fun `只剩起始 Tab 的根时不再出栈 交给系统退出应用`() {
        val stack = TopLevelBackStack(NestKey)

        assertFalse(stack.pop())
        assertEquals(listOf<NuttyNavKey>(NestKey), stack.backStack.toList())
    }

    @Test
    fun `完成全屏引导后只保留首页根`() {
        val stack = TopLevelBackStack(NestKey)
        stack.push(OnboardKey)

        stack.resetTo(NestKey)

        assertEquals(listOf<NuttyNavKey>(NestKey), stack.backStack.toList())
        assertEquals(1, stack.currentDepth())
        assertFalse(stack.pop())
    }

    @Test
    fun `扫描结果替换流程页后 返回直接回到来源页`() {
        val stack = TopLevelBackStack(NestKey)
        stack.push(ScanningKey)

        stack.replaceTop(ResultKey)

        assertEquals(listOf<NuttyNavKey>(NestKey, ResultKey), stack.backStack.toList())
        assertTrue(stack.pop())
        assertEquals(NestKey, stack.backStack.last())
    }

    @Test
    fun `首次引导权限页的流程标记可以随回退栈保存`() {
        val original = TopLevelBackStack(NestKey)
        original.push(OnboardKey)
        original.push(PermissionKey(onboarding = true))

        val restored = TopLevelBackStack.decode(TopLevelBackStack.encode(original))

        assertEquals(PermissionKey(onboarding = true), restored.backStack.last())
        assertEquals(NestKey, restored.backStack.last().ownerTab)
    }

    @Test
    fun `明确目的地覆盖旧的恢复栈`() {
        val stack = TopLevelBackStack(NestKey)
        stack.switchTopLevel(TidyKey)
        stack.push(BigFilesKey)

        stack.resetToDestination(OnboardKey)

        assertEquals(listOf<NuttyNavKey>(NestKey, OnboardKey), stack.backStack.toList())
        assertEquals(OnboardKey, stack.backStack.last())
    }

    @Test
    fun `存档还原后 每个 Tab 的栈与选中项都不变`() {
        val original = TopLevelBackStack(NestKey)
        original.push(GranaryKey)
        original.switchTopLevel(PantryKey)
        original.push(BigFilesKey)
        original.push(DuplicateKey)

        val restored = TopLevelBackStack.decode(TopLevelBackStack.encode(original))

        assertEquals(original.backStack.toList(), restored.backStack.toList())
        assertEquals(PantryKey, restored.topLevelKey)
        assertEquals(3, restored.currentDepth())

        // 还原出来的栈要能继续正常出栈，而不是只对得上一个快照
        assertTrue(restored.pop())
        assertEquals(2, restored.currentDepth())
    }
}
