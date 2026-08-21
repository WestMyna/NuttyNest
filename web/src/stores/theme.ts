import { defineStore } from 'pinia'
import { ref, watchEffect } from 'vue'
import { readUrlFlag } from './urlFlag'

export type ThemeMode = 'light' | 'dark'

/**
 * §10.1 深色模式。真机上是「跟随系统 + 手动覆盖」并存 DataStore，
 * 原型里只保留手动覆盖，方便逐屏对照两套配色。
 */
export const useThemeStore = defineStore('theme', () => {
  const initial = readUrlFlag('theme') ?? localStorage.getItem('nn-theme')
  const mode = ref<ThemeMode>(initial === 'dark' ? 'dark' : 'light')

  function toggle() {
    mode.value = mode.value === 'light' ? 'dark' : 'light'
  }

  watchEffect(() => {
    document.documentElement.dataset.theme = mode.value
    localStorage.setItem('nn-theme', mode.value)
  })

  return { mode, toggle }
})
