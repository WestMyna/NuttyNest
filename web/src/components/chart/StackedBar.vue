<script setup lang="ts">
import { computed } from 'vue'
import { useCountUp } from '@/composables/useCountUp'

/**
 * P-04 顶部的堆叠横条，高 20dp。
 * 分段配色统一走 §3.3 分类色，与 GranaryRing 是同一份数据的两种表达。
 * 未占用部分留白为 surfaceVariant。
 */
const props = withDefaults(
  defineProps<{
    segments: { key: string; color: string; bytes: number }[]
    totalBytes: number
    height?: number
  }>(),
  { height: 20 },
)

const grow = useCountUp(() => 1, 800)

const usedBytes = computed(() => props.segments.reduce((sum, segment) => sum + segment.bytes, 0))
const filledPct = computed(() =>
  Math.min(100, (usedBytes.value / Math.max(1, props.totalBytes)) * 100 * grow.value),
)
const parts = computed(() =>
  props.segments
    .filter((s) => s.bytes > 0)
    .map((s) => ({ ...s, pct: (s.bytes / Math.max(1, usedBytes.value)) * 100 })),
)
</script>

<template>
  <div class="sbar" :style="{ height: height + 'px' }" data-spec="StackedBar 20dp">
    <div class="sbar__fill" :style="{ width: filledPct + '%' }">
      <span
        v-for="p in parts"
        :key="p.key"
        class="sbar__seg"
        :style="{ width: p.pct + '%', background: p.color }"
      />
    </div>
  </div>
</template>

<style scoped>
.sbar {
  display: flex;
  width: 100%;
  border-radius: var(--r-full);
  background: var(--c-surface-variant);
}

/* 已用部分自己形成完整圆头，极小分类不会再把轨道左端切出缺口。 */
.sbar__fill {
  display: flex;
  height: 100%;
  overflow: hidden;
  border-radius: var(--r-full);
}

.sbar__seg {
  height: 100%;
  flex: none;
}

/* 分段之间留 1dp 缝，避免相邻色相糊在一起 */
.sbar__seg + .sbar__seg {
  box-shadow: inset 1px 0 0 var(--c-surface);
}
</style>
