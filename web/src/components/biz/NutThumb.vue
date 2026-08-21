<script setup lang="ts">
import NutIcon from '../asset/NutIcon.vue'

/**
 * 缩略图占位。§6.4：缩略图圆角 radius-s，加载中显示 CreamSunk 底 + 类型图标占位。
 * 原型没有真实媒体文件，因此一律走「占位」形态，用 hue 生成柔和色块区分不同文件。
 */
withDefaults(
  defineProps<{
    size?: number
    /** 0-360，给不同文件不同的柔和色相 */
    hue?: number
    category?: string
    radius?: string
    /** 宫格里选中态缩小到 92% + 2dp 橙色描边（§7 P-06） */
    selected?: boolean
  }>(),
  { size: 56, category: 'image', radius: 'var(--r-s)' },
)
</script>

<template>
  <div
    class="thumb"
    :class="{ 'thumb--on': selected }"
    :style="{
      width: size + 'px',
      height: size + 'px',
      borderRadius: radius,
      '--hue': hue ?? 30,
    }"
  >
    <NutIcon v-if="hue === undefined" :name="`ic_cat_${category}`" :size="Math.round(size * 0.45)" />
  </div>
</template>

<style scoped>
.thumb {
  flex: none;
  display: flex;
  align-items: center;
  justify-content: center;
  overflow: hidden;
  background:
    linear-gradient(
      142deg,
      hsl(var(--hue) 58% 84%) 0%,
      hsl(calc(var(--hue) + 24) 52% 74%) 100%
    );
  transition:
    transform var(--mo-micro),
    box-shadow var(--mo-micro);
}

/* 无 hue 时是纯类型占位，用下沉底色而非彩色 */
.thumb:has(> svg),
.thumb:has(> img),
.thumb:has(> span) {
  background: var(--c-surface-variant);
}

.thumb--on {
  transform: scale(0.92);
  box-shadow: 0 0 0 2px var(--c-primary);
}

[data-theme='dark'] .thumb {
  background: linear-gradient(
    142deg,
    hsl(var(--hue) 34% 46%) 0%,
    hsl(calc(var(--hue) + 24) 30% 38%) 100%
  );
}
</style>
