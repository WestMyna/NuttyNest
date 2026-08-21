<script setup lang="ts">
import { computed } from 'vue'
import { useCountUp } from '@/composables/useCountUp'

/**
 * P-19 App 占用分析的环形图。
 * 与 GranaryRing 同构但更小、无中心文案插槽以外的装饰，
 * 段间同样留 2dp 间隙，保持与粮仓环一致的视觉语言。
 */
const props = withDefaults(
  defineProps<{
    segments: { key: string; color: string; value: number }[]
    size?: number
    stroke?: number
  }>(),
  { size: 120, stroke: 16 },
)

const grow = useCountUp(() => 1, 800)

const total = computed(() => props.segments.reduce((s, x) => s + x.value, 0) || 1)
const radius = computed(() => (props.size - props.stroke) / 2)
const circumference = computed(() => 2 * Math.PI * radius.value)

const GAP = 2

const arcs = computed(() => {
  const c = circumference.value
  let offset = 0
  return props.segments
    .filter((s) => s.value > 0)
    .map((s) => {
      const full = (s.value / total.value) * c * grow.value
      const len = Math.max(0, full - GAP)
      const arc = { ...s, dash: `${len} ${c - len}`, offset }
      offset += full
      return arc
    })
})
</script>

<template>
  <div class="donut" :style="{ width: size + 'px', height: size + 'px' }" data-spec="DonutChart">
    <svg :width="size" :height="size" :viewBox="`0 0 ${size} ${size}`" aria-hidden="true">
      <g :transform="`rotate(-90 ${size / 2} ${size / 2})`">
        <circle
          :cx="size / 2"
          :cy="size / 2"
          :r="radius"
          fill="none"
          :stroke-width="stroke"
          class="donut__track"
        />
        <circle
          v-for="a in arcs"
          :key="a.key"
          :cx="size / 2"
          :cy="size / 2"
          :r="radius"
          fill="none"
          :stroke="a.color"
          :stroke-width="stroke"
          stroke-linecap="round"
          :stroke-dasharray="a.dash"
          :stroke-dashoffset="-a.offset"
        />
      </g>
    </svg>
    <div class="donut__center"><slot /></div>
  </div>
</template>

<style scoped>
.donut {
  position: relative;
  flex: none;
}

.donut__track {
  stroke: var(--c-surface-variant);
}

.donut__center {
  position: absolute;
  inset: 0;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  text-align: center;
}
</style>
