import { computed } from 'vue'
import { useRoute } from 'vue-router'

/**
 * 页面状态变体。有些页面在文档里定义了两种整页形态
 * （P-11 授权/未授权、P-16 有内容/空态、P-21 锁定/解锁、P-08 有结果/无结果、P-03 有结果/全整齐），
 * 用 ?v= 查询参数切换，ScreenView 顶部会渲染对应的切换控件。
 *
 * Android 侧对应的是同一个 Composable 内的 when(uiState) 分支。
 */
export function useVariant(fallback: string) {
  const route = useRoute()
  return computed(() => (route.query.v as string | undefined) ?? fallback)
}
