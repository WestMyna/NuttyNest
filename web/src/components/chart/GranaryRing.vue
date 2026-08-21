<script setup lang="ts">
import { computed } from 'vue'
import { useCountUp } from '@/composables/useCountUp'
import { useI18n } from '@/i18n'
import NutIllus from '../asset/NutIllus.vue'

/**
 * §6.3 粮仓环形进度。
 * - 外径 160dp，环宽 18dp，圆头端点
 * - 轨道色 CreamSunk；进度色为分类渐变，各段之间留 2dp 间隙
 * - 中心：D1 大数字（可用空间）+ T2「还能放下」+ C1「已存 x / 共 y」
 * - 环外顶部 12 点方向坐一只 40dp 的小松，随进度增长做一次轻微跳动
 * - 占用超 90% 时环末段变 HoneyYellow，中心文案变「小窝快满啦」，不变红、不加感叹号
 *
 * §9.2 粮仓填充：环形进度从 0 扫到目标值，中心数字同步滚动。
 * §10.2：用 progressbar 语义并提供文字化描述。
 */
const props = withDefaults(
  defineProps<{
    /** 各分类占用，字节 */
    segments: { key: string; color: string; bytes: number }[]
    totalBytes: number
    size?: number
    stroke?: number
    /** 迷你形态：只画环弧，无中心文字与小松，用于折叠顶栏 */
    mini?: boolean
  }>(),
  { size: 160, stroke: 18, mini: false },
)

const { t, formatSize, formatSizeParts } = useI18n()

const usedBytes = computed(() => props.segments.reduce((s, x) => s + x.bytes, 0))
const usedRatio = computed(() => Math.min(1, usedBytes.value / props.totalBytes))
const freeBytes = computed(() => Math.max(0, props.totalBytes - usedBytes.value))
const almostFull = computed(() => usedRatio.value > 0.9)

const radius = computed(() => (props.size - props.stroke) / 2)
const circumference = computed(() => 2 * Math.PI * radius.value)

/** 环从 0 扫到目标值；迷你形态直接满弧（进场靠分段 stagger 点亮） */
const grow = useCountUp(() => 1, 800)
const growValue = computed(() => (props.mini ? 1 : grow.value))

/** 2dp 间隙换算成弧长，同样是 2px */
const GAP = 2

const arcs = computed(() => {
  const c = circumference.value
  let offset = 0
  return props.segments
    .filter((s) => s.bytes > 0)
    .map((s) => {
      const len = Math.max(0, (s.bytes / props.totalBytes) * c * growValue.value - GAP)
      const arc = { ...s, len, offset, dash: `${len} ${c - len}` }
      offset += (s.bytes / props.totalBytes) * c * growValue.value
      return arc
    })
})

/** 占用超 90% 时末段染成蜂蜜黄 */
const lastColor = computed(() => (almostFull.value ? 'var(--b-honey-yellow)' : undefined))

/**
 * 环心可用宽度只有 108dp，两个容量单位相同时省掉前一个，
 * 「85.8 GB / 128 GB」写成「85.8 / 128 GB」。
 */
const storedPair = computed(() => {
  const used = formatSizeParts(usedBytes.value)
  const total = formatSizeParts(props.totalBytes)
  const usedText = used.unit === total.unit ? used.value : `${used.value} ${used.unit}`
  return [usedText, `${total.value} ${total.unit}`]
})

const freeCount = useCountUp(() => freeBytes.value, 800)
const freeParts = computed(() => formatSizeParts(freeCount.value))
</script>

<template>
  <div
    class="ring"
    :class="{ 'ring--mini': mini }"
    :style="{ width: size + 'px', height: size + 'px' }"
    role="progressbar"
    :aria-valuenow="Math.round(usedRatio * 100)"
    aria-valuemin="0"
    aria-valuemax="100"
    :aria-label="t('a11y_granary', formatSize(usedBytes), formatSize(totalBytes))"
    data-spec="GranaryRing 160dp"
  >
    <svg :width="size" :height="size" :viewBox="`0 0 ${size} ${size}`" aria-hidden="true">
      <g :transform="`rotate(-90 ${size / 2} ${size / 2})`">
        <circle
          :cx="size / 2"
          :cy="size / 2"
          :r="radius"
          fill="none"
          :stroke-width="stroke"
          class="ring__track"
        />
        <circle
          v-for="(a, i) in arcs"
          :key="a.key"
          class="ring__arc"
          :style="{ '--ai': i }"
          :cx="size / 2"
          :cy="size / 2"
          :r="radius"
          fill="none"
          :stroke="i === arcs.length - 1 && lastColor ? lastColor : a.color"
          :stroke-width="stroke"
          stroke-linecap="round"
          :stroke-dasharray="a.dash"
          :stroke-dashoffset="-a.offset"
        />
      </g>
    </svg>

    <div v-if="!mini" class="ring__center">
      <div class="ring__value">
        <span class="t-d1 num">{{ freeParts.value }}</span>
        <span class="ring__unit t-t1 num num--semi">{{ freeParts.unit }}</span>
      </div>
      <div class="ring__label t-t2" :class="{ 'ring__label--full': almostFull }">
        {{ almostFull ? t('nest_granary_almost_full') : t('nest_granary_room_left') }}
      </div>
      <div class="ring__stored t-c1 fg-muted">
        {{ t('nest_granary_stored', storedPair[0], storedPair[1]) }}
      </div>
    </div>

    <!-- 环外顶部 12 点方向坐一只 40dp 的小松 -->
    <NutIllus v-if="!mini" name="il_scene_granary" :size="40" class="ring__nutty" />
  </div>
</template>

<style scoped>
.ring {
  position: relative;
  flex: none;
}

.ring__track {
  stroke: var(--c-surface-variant);
}

/* 进场：各分段依次点亮（stagger），而不是整圈一次扫完 */
.ring__arc {
  animation: ring-arc-in var(--mo-transition) both;
  animation-delay: calc(var(--ai) * 110ms);
}
@keyframes ring-arc-in {
  from {
    stroke-opacity: 0;
  }
  to {
    stroke-opacity: 1;
  }
}
.ring--mini .ring__arc {
  animation-delay: calc(var(--ai) * 70ms);
}

.ring__center {
  position: absolute;
  inset: 0;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 1px;
  text-align: center;
  padding: 0 26px;
}

/* §4.2 容量数字「数值 + 单位」分开排版，基线对齐 */
.ring__value {
  display: flex;
  align-items: baseline;
  gap: 3px;
  color: var(--c-on-surface);
}

.ring__unit {
  color: var(--c-on-surface-variant);
}

.ring__label {
  color: var(--c-on-surface);
}
.ring__label--full {
  color: #8a6a1c;
}
/* 用收过饱和度的蜂蜜黄，不用品牌原色 —— 原色 S=90% 在暗底上会发光 */
[data-theme='dark'] .ring__label--full {
  color: #e0c486;
}

/* §12.4：Room left 比「还能放下」长，英文下字号降到 12sp */
:global([lang='en'] .ring__label) {
  font-size: calc(12px * var(--fs));
  line-height: calc(18px * var(--fs));
}

/* 兜底：任何语言下都不允许这行压到环身上 */
.ring__stored {
  max-width: 100%;
  overflow: hidden;
  white-space: nowrap;
  text-overflow: ellipsis;
}

.ring__nutty {
  position: absolute;
  top: -22px;
  left: 50%;
  transform: translateX(-50%);
  animation: ring-nutty-hop var(--mo-bouncy) 700ms both;
}

@keyframes ring-nutty-hop {
  0%,
  100% {
    transform: translateX(-50%) translateY(0);
  }
  45% {
    transform: translateX(-50%) translateY(-6px);
  }
}
</style>
