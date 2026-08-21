<script setup lang="ts">
import { computed } from 'vue'

/**
 * §7 P-07 面包屑：可点，可横向滚动。
 * 超长时中间用 … 折叠，点击展开完整路径弹层。
 * 这里的折叠规则：段数 > 4 时保留首段 + … + 末两段。
 */
const props = withDefaults(defineProps<{ segments: string[]; compact?: boolean }>(), {
  compact: false,
})

const emit = defineEmits<{ jump: [index: number]; expand: [] }>()

const display = computed(() => {
  if (props.segments.length <= 4) {
    return props.segments.map((s, i) => ({ text: s, index: i, ellipsis: false }))
  }
  return [
    { text: props.segments[0]!, index: 0, ellipsis: false },
    { text: '…', index: -1, ellipsis: true },
    ...props.segments.slice(-2).map((s, i) => ({
      text: s,
      index: props.segments.length - 2 + i,
      ellipsis: false,
    })),
  ]
})
</script>

<template>
  <div class="crumb scroll-x" :class="{ 'crumb--compact': compact }" data-spec="PathBreadcrumb">
    <template v-for="(seg, i) in display" :key="`${seg.text}-${i}`">
      <span v-if="i > 0" class="crumb__sep">/</span>
      <button
        class="crumb__seg"
        :class="{ 'crumb__seg--last': i === display.length - 1 }"
        @click="seg.ellipsis ? emit('expand') : emit('jump', seg.index)"
      >
        {{ seg.text }}
      </button>
    </template>
  </div>
</template>

<style scoped>
.crumb {
  display: flex;
  align-items: center;
  gap: 4px;
  white-space: nowrap;
}

.crumb__seg {
  flex: none;
  font-size: calc(14px * var(--fs));
  line-height: calc(22px * var(--fs));
  color: var(--c-on-surface-variant);
  padding: 2px 0;
}

.crumb__seg--last {
  color: var(--c-on-surface);
  font-weight: 600;
}

.crumb__sep {
  flex: none;
  color: var(--c-outline);
  font-size: calc(13px * var(--fs));
}

.crumb--compact .crumb__seg {
  font-size: calc(12px * var(--fs));
  line-height: calc(18px * var(--fs));
}
</style>
