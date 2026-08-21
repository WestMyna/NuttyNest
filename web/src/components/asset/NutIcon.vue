<script setup lang="ts">
import { computed } from 'vue'
import { icons } from './iconRegistry'
import { iconUrl } from './assetUrls'
import { useThemeStore } from '@/stores/theme'

/**
 * 图标渲染器。三级回落：真实 WebP → 内联 SVG 临时替身 → 带名占位块。
 *
 * Android 对应写法（§10.1）：
 *   Image(painterResource(R.drawable.ic_xxx), contentDescription = ...)
 * 绝对不要用 Icon(tint = ...)，栅格彩色图会被涂成单色。
 * 因此本组件默认也不接受任意染色，只有明确声明 tintable 的图标才跟随文字色。
 */
const props = withDefaults(
  defineProps<{
    name: string
    /** dp，默认 24dp */
    size?: number
    /** 无障碍描述；装饰性图标传空字符串 */
    label?: string
  }>(),
  { size: 24, label: '' },
)

const theme = useThemeStore()
const real = computed(() => iconUrl(props.name, theme.mode === 'dark'))
const def = computed(() => icons[props.name])
</script>

<template>
  <img
    v-if="real"
    class="nicon"
    :src="real"
    :width="size"
    :height="size"
    :alt="label"
    :aria-hidden="label ? undefined : 'true'"
  />
  <svg
    v-else-if="def"
    class="nicon"
    :width="size"
    :height="size"
    viewBox="0 0 24 24"
    :style="def.color ? { color: def.color } : undefined"
    :role="label ? 'img' : undefined"
    :aria-label="label || undefined"
    :aria-hidden="label ? undefined : 'true'"
    v-html="def.body"
  />
  <span v-else class="nicon nicon--missing" :style="{ width: size + 'px', height: size + 'px' }">
    {{ name }}
  </span>
</template>

<style scoped>
.nicon {
  flex: none;
  display: block;
}

.nicon--missing {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  overflow: hidden;
  border-radius: 4px;
  border: 1px dashed var(--c-error);
  color: var(--c-error);
  font-size: 6px;
  line-height: 7px;
  text-align: center;
  word-break: break-all;
}
</style>
