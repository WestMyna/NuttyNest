import { computed, ref } from 'vue'
import { readUrlFlag } from '@/stores/urlFlag'

/**
 * §6.4「长按进入」这一类页面的多选态。
 *
 * 页面只管把「当前可选的 id 列表」给进来，进入 / 退出 / 勾选 / 全选 / 划选都在这里。
 * 进入多选时把长按那一项先勾上 —— 用户长按的那一下就是他想选的第一项。
 *
 * 原型工具位：`?sel=1` 直接进多选态并预勾两项，方便截图。
 *
 * Android 侧对应 ViewModel 里的 `selectionMode: Boolean` + `selectedIds: Set<String>`，
 * 返回键拦截（`BackHandler`）先退多选再退页面。
 */
export function useSelectMode(allIds: () => string[]) {
  const forced = readUrlFlag('sel') === '1' || readUrlFlag('v') === 'selected'
  const on = ref(forced)
  const selected = ref<Set<string>>(forced ? new Set(allIds().slice(0, 2)) : new Set())

  function enter(id?: string) {
    on.value = true
    if (id) selected.value = new Set([id])
  }

  function exit() {
    on.value = false
    selected.value = new Set()
  }

  function toggle(id: string) {
    const next = new Set(selected.value)
    if (next.has(id)) next.delete(id)
    else next.add(id)
    selected.value = next
  }

  /** 划选：只加不减，手指擦回去不会把已点亮的又灭掉 */
  function add(ids: string[]) {
    selected.value = new Set([...selected.value, ...ids])
  }

  function selectAll() {
    const ids = allIds()
    selected.value = selected.value.size === ids.length ? new Set() : new Set(ids)
  }

  const count = computed(() => selected.value.size)
  const allSelected = computed(() => count.value > 0 && count.value === allIds().length)
  const has = (id: string) => selected.value.has(id)

  return { on, selected, count, allSelected, has, enter, exit, toggle, add, selectAll }
}
