import { defineStore } from 'pinia'
import { computed, ref } from 'vue'

/**
 * 跨页面复用的多选状态。对应 Android 侧每个列表页 ViewModel 里的
 * selectedIds: StateFlow<Set<String>> + selectionMode: StateFlow<Boolean>。
 *
 * 原型里按 scope 分桶，避免不同页面互相污染。
 */
export const useSelectionStore = defineStore('selection', () => {
  const buckets = ref<Record<string, Set<string>>>({})
  const activeScope = ref<string | null>(null)

  function ensure(scope: string): Set<string> {
    if (!buckets.value[scope]) buckets.value[scope] = new Set()
    return buckets.value[scope]
  }

  function isSelected(scope: string, id: string): boolean {
    return buckets.value[scope]?.has(id) ?? false
  }

  function toggle(scope: string, id: string) {
    const set = ensure(scope)
    if (set.has(id)) set.delete(id)
    else set.add(id)
    // 触发 ref 的深层更新
    buckets.value = { ...buckets.value }
    activeScope.value = scope
  }

  function setMany(scope: string, ids: string[], selected: boolean) {
    const set = ensure(scope)
    for (const id of ids) {
      if (selected) set.add(id)
      else set.delete(id)
    }
    buckets.value = { ...buckets.value }
    activeScope.value = scope
  }

  function clear(scope: string) {
    buckets.value[scope] = new Set()
    buckets.value = { ...buckets.value }
  }

  function selected(scope: string): string[] {
    return [...(buckets.value[scope] ?? [])]
  }

  function count(scope: string): number {
    return buckets.value[scope]?.size ?? 0
  }

  const anySelected = computed(() => (scope: string) => count(scope) > 0)

  return { buckets, isSelected, toggle, setMany, clear, selected, count, anySelected }
})
