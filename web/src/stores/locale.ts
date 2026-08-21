import { defineStore } from 'pinia'
import { ref, watchEffect } from 'vue'
import { readUrlFlag } from './urlFlag'

export type Locale = 'zh-CN' | 'en'

/**
 * §12.8 语言切换。真机走 AppCompatDelegate.setApplicationLocales + Activity 重建，
 * 原型里是响应式切换，效果等价。
 */
export const useLocaleStore = defineStore('locale', () => {
  const initial = readUrlFlag('lang') ?? localStorage.getItem('nn-locale')
  const locale = ref<Locale>(initial === 'en' ? 'en' : 'zh-CN')

  function toggle() {
    locale.value = locale.value === 'zh-CN' ? 'en' : 'zh-CN'
  }

  watchEffect(() => {
    document.documentElement.lang = locale.value
    localStorage.setItem('nn-locale', locale.value)
  })

  return { locale, toggle }
})
