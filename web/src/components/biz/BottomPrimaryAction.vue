<script setup lang="ts">
import NutButton from '../base/NutButton.vue'

/**
 * 二级页常驻吸底主按钮的唯一出口。
 * 52px 高度、16px 字号、16px 横向边界和 8px 上下留白由这里统一。
 */
withDefaults(defineProps<{ disabled?: boolean; withNav?: boolean }>(), {
  disabled: false,
  withNav: true,
})

const emit = defineEmits<{ click: [] }>()
</script>

<template>
  <div class="bottom-primary" :class="{ 'bottom-primary--standalone': !withNav }">
    <NutButton block :disabled="disabled" @click="emit('click')">
      <slot />
    </NutButton>
  </div>
</template>

<style scoped>
.bottom-primary {
  padding: var(--sp-s) var(--sp-l)
    calc(var(--dev-nav) + var(--dev-nav-inset) + var(--sp-s));
  background: var(--c-background);
}

.bottom-primary--standalone {
  padding-bottom: calc(var(--dev-nav-inset) + var(--sp-s));
}
</style>
