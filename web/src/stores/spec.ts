import { defineStore } from 'pinia'
import { ref, watchEffect } from 'vue'
import { readUrlFlag } from './urlFlag'

/** 标注模式开关。仅原型使用，Android 端无对应实现。 */
export const useSpecStore = defineStore('spec', () => {
  const initial = readUrlFlag('spec') ?? localStorage.getItem('nn-spec')
  const on = ref(initial === 'on')

  function toggle() {
    on.value = !on.value
  }

  watchEffect(() => {
    document.documentElement.dataset.spec = on.value ? 'on' : 'off'
    localStorage.setItem('nn-spec', on.value ? 'on' : 'off')
  })

  return { on, toggle }
})
