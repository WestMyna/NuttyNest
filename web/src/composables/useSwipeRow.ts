import { onBeforeUnmount, ref } from 'vue'

/** 快捷块宽度，与 §6.4 的 72dp 一致 */
export const SWIPE_WIDTH = 72
/** 松手吸附阈值：拖过一半就当他想打开 */
export const SWIPE_THRESHOLD = 36
/** 判定手势方向前的死区，小于它不抢滚动 */
const AXIS_LOCK = 8

/**
 * 同一时刻只允许一行是打开的。上一行的关闭函数存在这里 ——
 * 两行同时露着快捷块，点错的概率很高。
 */
let openedElsewhere: (() => void) | null = null

/**
 * §6.4 左滑露出快捷操作。
 *
 * 手指横向拖动把行推到 [-72, 0]，松手超过 36dp 吸附打开、否则 220ms 弹回。
 * 竖向优先：先判定方向，判成竖向就把这次手势整个交回列表滚动。
 *
 * Android 侧对应 `Modifier.anchoredDraggable`（锚点 0 / -72dp）。
 */
export function useSwipeRow() {
  const offset = ref(0)
  const dragging = ref(false)
  const opened = ref(false)

  let startX = 0
  let startY = 0
  let base = 0
  let axis: 'undecided' | 'x' | 'y' = 'undecided'

  function close() {
    offset.value = 0
    opened.value = false
    if (openedElsewhere === close) openedElsewhere = null
  }

  function open() {
    if (openedElsewhere && openedElsewhere !== close) openedElsewhere()
    offset.value = -SWIPE_WIDTH
    opened.value = true
    openedElsewhere = close
  }

  function onPointerdown(e: PointerEvent) {
    startX = e.clientX
    startY = e.clientY
    base = offset.value
    axis = 'undecided'
  }

  function onPointermove(e: PointerEvent) {
    const dx = e.clientX - startX
    const dy = e.clientY - startY

    if (axis === 'undecided') {
      if (Math.abs(dx) < AXIS_LOCK && Math.abs(dy) < AXIS_LOCK) return
      axis = Math.abs(dx) > Math.abs(dy) ? 'x' : 'y'
      if (axis === 'x') dragging.value = true
    }
    if (axis !== 'x') return

    offset.value = Math.min(0, Math.max(-SWIPE_WIDTH, base + dx))
  }

  function onPointerup() {
    if (axis === 'x') {
      if (-offset.value >= SWIPE_THRESHOLD) open()
      else close()
    }
    dragging.value = false
    axis = 'undecided'
  }

  onBeforeUnmount(() => {
    if (openedElsewhere === close) openedElsewhere = null
  })

  return {
    offset,
    dragging,
    opened,
    open,
    close,
    handlers: {
      onPointerdown,
      onPointermove,
      onPointerup,
      onPointercancel: onPointerup,
    },
  }
}
