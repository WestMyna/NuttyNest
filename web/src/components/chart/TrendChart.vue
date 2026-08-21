<script setup lang="ts">
import { computed } from 'vue'
import { useI18n } from '@/i18n'

/**
 * P-18 存储趋势折线。
 * 品牌化处理：不用尖锐折线，改用平滑曲线 + 面积渐变，末端一颗小圆点。
 * 颜色只用 primary，不引入图表配色，避免与 §3.3 分类色冲突。
 */
const props = withDefaults(
  defineProps<{
    /** 从早到晚的占用字节序列 */
    points: number[]
    labels: string[]
    width?: number
    height?: number
  }>(),
  { width: 296, height: 132 },
)

const { formatSize } = useI18n()

const PAD = 8

const geometry = computed(() => {
  const min = Math.min(...props.points)
  const max = Math.max(...props.points)
  const span = max - min || 1
  // 上下各留 12% 余量，曲线不贴边
  const lo = min - span * 0.12
  const hi = max + span * 0.12
  const innerW = props.width - PAD * 2
  const innerH = props.height - PAD * 2

  const coords = props.points.map((v, i) => ({
    x: PAD + (i / (props.points.length - 1 || 1)) * innerW,
    y: PAD + (1 - (v - lo) / (hi - lo)) * innerH,
  }))

  // Catmull-Rom 转三次贝塞尔，得到平滑曲线
  let d = `M ${coords[0]!.x} ${coords[0]!.y}`
  for (let i = 0; i < coords.length - 1; i++) {
    const p0 = coords[i - 1] ?? coords[i]!
    const p1 = coords[i]!
    const p2 = coords[i + 1]!
    const p3 = coords[i + 2] ?? p2
    const c1x = p1.x + (p2.x - p0.x) / 6
    const c1y = p1.y + (p2.y - p0.y) / 6
    const c2x = p2.x - (p3.x - p1.x) / 6
    const c2y = p2.y - (p3.y - p1.y) / 6
    d += ` C ${c1x} ${c1y}, ${c2x} ${c2y}, ${p2.x} ${p2.y}`
  }

  const area = `${d} L ${coords[coords.length - 1]!.x} ${props.height} L ${coords[0]!.x} ${props.height} Z`
  return { d, area, last: coords[coords.length - 1]!, coords }
})
</script>

<template>
  <div class="trend" data-spec="TrendChart">
    <svg
      :width="width"
      :height="height"
      :viewBox="`0 0 ${width} ${height}`"
      role="img"
      :aria-label="`${formatSize(points[0] ?? 0)} → ${formatSize(points[points.length - 1] ?? 0)}`"
    >
      <defs>
        <linearGradient id="trendFill" x1="0" y1="0" x2="0" y2="1">
          <stop offset="0%" stop-color="var(--c-primary)" stop-opacity="0.26" />
          <stop offset="100%" stop-color="var(--c-primary)" stop-opacity="0" />
        </linearGradient>
      </defs>
      <path :d="geometry.area" fill="url(#trendFill)" />
      <path
        class="trend__line"
        :d="geometry.d"
        fill="none"
        stroke="var(--c-primary)"
        stroke-width="3"
        stroke-linecap="round"
        stroke-linejoin="round"
      />
      <circle
        :cx="geometry.last.x"
        :cy="geometry.last.y"
        r="5"
        fill="var(--c-primary)"
        stroke="var(--c-surface)"
        stroke-width="2.5"
      />
    </svg>
    <div class="trend__labels t-c1 fg-muted">
      <span v-for="l in labels" :key="l">{{ l }}</span>
    </div>
  </div>
</template>

<style scoped>
.trend {
  display: flex;
  flex-direction: column;
  gap: var(--sp-s);
}

/* 曲线绘制动画，800ms 与数字滚动同步 */
.trend__line {
  stroke-dasharray: 900;
  stroke-dashoffset: 900;
  animation: trend-draw 800ms cubic-bezier(0.4, 0, 0.2, 1) forwards;
}
@keyframes trend-draw {
  to {
    stroke-dashoffset: 0;
  }
}

.trend__labels {
  display: flex;
  justify-content: space-between;
}
</style>
