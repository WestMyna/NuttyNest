import { defineStore } from 'pinia'
import { computed, ref, watchEffect } from 'vue'
import { readUrlFlag } from './urlFlag'
import { fontScales, type FontLevel } from '@/design/tokens'

export type { FontLevel }

export const FONT_LEVELS = ['small', 'standard', 'large'] as const

function parse(raw: string | null): FontLevel {
  return raw === 'small' || raw === 'large' ? raw : 'standard'
}

/**
 * §4.3 应用内字号档位。入口在 P-26「字体大小」。
 *
 * 倍率写在 <html> 的 --fs 上，typography.css 的字阶全部是 calc(标准值 * var(--fs))，
 * 所以只改这一个变量就能整体缩放。真机上是 DataStore + Compose 的 fontScale，
 * 与系统字体缩放叠乘，合计倍率 clamp 1.3（§10.2 承诺 1.3 倍不破版）。
 */
export const useFontScaleStore = defineStore('fontScale', () => {
  const level = ref<FontLevel>(parse(readUrlFlag('fs') ?? localStorage.getItem('nn-font-scale')))
  const scale = computed(() => fontScales[level.value])

  watchEffect(() => {
    const root = document.documentElement
    root.style.setProperty('--fs', String(scale.value))
    root.dataset.fontScale = level.value
    localStorage.setItem('nn-font-scale', level.value)
  })

  return { level, scale }
})
