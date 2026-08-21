<script setup lang="ts">
/**
 * §6.7 筛选 Chip。
 * 高 34dp，胶囊，水平内边距 14dp，文字 T2。
 * 未选：CreamSunk 底 + onSurfaceVariant 文字。
 * 选中：NutOrangeLight 底 + InkBrown 文字 + 1.5dp primary 描边。
 * §12.4：Chip 内容自适应宽度，横向滚动，不做等宽。
 */
withDefaults(defineProps<{ selected?: boolean }>(), { selected: false })
</script>

<template>
  <button class="chip" :class="{ 'chip--on': selected }" :aria-pressed="selected" data-spec="NutChip 34dp">
    <slot />
  </button>
</template>

<style scoped>
.chip {
  flex: none;
  display: inline-flex;
  align-items: center;
  gap: var(--sp-xs);
  height: 34px;
  padding: 0 14px;
  border-radius: var(--r-full);
  border: 1.5px solid transparent;
  background: var(--c-surface-variant);
  color: var(--c-on-surface-variant);
  font-size: calc(14px * var(--fs));
  line-height: calc(22px * var(--fs));
  font-weight: 400;
  white-space: nowrap;
  transition:
    background-color var(--mo-micro),
    border-color var(--mo-micro),
    color var(--mo-micro),
    transform var(--mo-micro);
}

.chip:active {
  transform: scale(0.96);
}

.chip--on {
  background: var(--b-nut-orange-light);
  border-color: var(--c-primary);
  color: var(--b-ink-brown);
  font-weight: 600;
}
[data-theme='dark'] .chip--on {
  background: var(--c-primary-container);
  color: var(--c-on-primary-container);
}
</style>
