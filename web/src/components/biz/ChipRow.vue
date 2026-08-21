<script setup lang="ts">
import NutChip from '../base/NutChip.vue'

/**
 * §6.7 Chip 横向滚动排，左右边距 16dp，间距 8dp。
 * §12.4：Chip 内容自适应宽度，不做等宽。
 *
 * `sticky`（§6.15）：筛选行贴在顶栏下沿不随列表滚走 —— 列表越长越需要随时换筛子。
 * 吸顶时自带 8dp 上下留白（整行 50dp）与页面底色，页面不要再叠外边距。
 */
withDefaults(
  defineProps<{
    options: { key: string; label: string }[]
    modelValue: string
    sticky?: boolean
  }>(),
  { sticky: false },
)

const emit = defineEmits<{ 'update:modelValue': [key: string] }>()
</script>

<template>
  <div class="chiprow scroll-x" :class="{ 'chiprow--sticky': sticky }" data-spec="ChipRow">
    <NutChip
      v-for="o in options"
      :key="o.key"
      :selected="o.key === modelValue"
      @click="emit('update:modelValue', o.key)"
    >
      {{ o.label }}
    </NutChip>
  </div>
</template>

<style scoped>
.chiprow {
  display: flex;
  gap: var(--sp-s);
  padding: 0 var(--sp-l);
}

/* 34dp 的 Chip + 上下 8dp = 50dp，与 SectionHeader 用的 --stick-y 对得上 */
.chiprow--sticky {
  position: sticky;
  top: 0;
  z-index: 12;
  padding: var(--sp-s) var(--sp-l);
  background: var(--c-background);
}
</style>
