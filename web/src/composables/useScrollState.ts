import { inject, provide, readonly, ref, type InjectionKey, type Ref } from 'vue'

/**
 * 页面滚动状态，由 AppScaffold 提供，页面与组件按需消费。
 *
 * 对应 Android 的 `LazyListState` + `TopAppBarScrollBehavior.state`：
 * 折叠顶栏读 offset，回到顶部按钮读 offset，FAB 读方向，
 * 「滚动中暂停循环动画」（UI_DESIGN §9.3）读 scrolling。
 */
export interface ScrollState {
  /** 当前滚动距离，px（1dp = 1px） */
  offset: Readonly<Ref<number>>
  /** 最近一次滚动的方向，静止时保持上一次的值 */
  direction: Readonly<Ref<'up' | 'down'>>
  /** 正在滚动：末次滚动事件后 120ms 内为 true */
  scrolling: Readonly<Ref<boolean>>
  /** 平滑滚回顶部 */
  scrollToTop: () => void
}

const KEY: InjectionKey<ScrollState> = Symbol('nn-scroll')

export function provideScrollState(state: ScrollState): void {
  provide(KEY, state)
}

/**
 * 取当前页的滚动状态。
 *
 * 组件可能被放在 AppScaffold 之外（画廊里的独立预览），
 * 所以拿不到时给一份恒为 0 的空实现，而不是抛错。
 */
export function useScrollState(): ScrollState {
  return (
    inject(KEY, null) ?? {
      offset: readonly(ref(0)),
      direction: readonly(ref<'up' | 'down'>('down')),
      scrolling: readonly(ref(false)),
      scrollToTop: () => {},
    }
  )
}
