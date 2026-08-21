import { onMounted, onUnmounted, ref, watch, type Ref } from 'vue'

/**
 * §9.2 数字滚动：800ms，FastOutSlowIn，逐位滚动。
 * 对应 Compose 的 animateFloatAsState + Text(formatted)。
 */
export function useCountUp(target: Ref<number> | (() => number), duration = 800): Ref<number> {
  const read = typeof target === 'function' ? target : () => target.value
  const current = ref(0)
  let raf = 0

  function run(to: number) {
    cancelAnimationFrame(raf)
    const from = current.value
    const start = performance.now()
    const tick = (now: number) => {
      const p = Math.min(1, (now - start) / duration)
      // FastOutSlowIn 的近似
      const eased = p < 0.5 ? 4 * p * p * p : 1 - Math.pow(-2 * p + 2, 3) / 2
      current.value = from + (to - from) * eased
      if (p < 1) raf = requestAnimationFrame(tick)
    }
    raf = requestAnimationFrame(tick)
  }

  onMounted(() => run(read()))
  watch(read, (v) => run(v))
  onUnmounted(() => cancelAnimationFrame(raf))

  return current
}
