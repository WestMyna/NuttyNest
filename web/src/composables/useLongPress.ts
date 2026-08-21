import { onBeforeUnmount } from 'vue'

/**
 * §6.4 长按进入多选。
 *
 * 500ms 计时，手指移动超过 10dp 或提前抬手就取消（列表要能正常滚动）。
 * 触发时给一次 10ms 的轻震，对应 §6.14 触感表里的 LONG_PRESS。
 *
 * Android 侧对应 `Modifier.combinedClickable(onLongClick = ...)`，
 * 时长与触感都由平台给，不用自己数。
 */
export interface LongPressHandlers {
  onPointerdown: (e: PointerEvent) => void
  onPointermove: (e: PointerEvent) => void
  onPointerup: () => void
  onPointercancel: () => void
}

export function useLongPress(
  trigger: () => void,
  options: { delay?: number; tolerance?: number } = {},
): { handlers: LongPressHandlers; fired: () => boolean } {
  const delay = options.delay ?? 500
  const tolerance = options.tolerance ?? 10

  let timer = 0
  let startX = 0
  let startY = 0
  let didFire = false

  function cancel() {
    window.clearTimeout(timer)
    timer = 0
  }

  const handlers: LongPressHandlers = {
    onPointerdown(e) {
      didFire = false
      startX = e.clientX
      startY = e.clientY
      cancel()
      timer = window.setTimeout(() => {
        didFire = true
        navigator.vibrate?.(10)
        trigger()
      }, delay)
    },
    onPointermove(e) {
      if (!timer) return
      if (Math.abs(e.clientX - startX) > tolerance || Math.abs(e.clientY - startY) > tolerance) {
        cancel()
      }
    },
    onPointerup: cancel,
    onPointercancel: cancel,
  }

  onBeforeUnmount(cancel)

  /** 长按已经触发过：紧随其后的 click 要吞掉，否则会顺手打开这一项 */
  return { handlers, fired: () => didFire }
}
