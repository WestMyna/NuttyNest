<script setup lang="ts">
import StatusBar from './StatusBar.vue'

/**
 * 360x800dp 设备外壳。1dp = 1px，内部一切尺寸可被 Android 直接采用。
 * Gallery 里用 scale 缩小平铺，缩放不改变内部布局计算。
 */
withDefaults(
  defineProps<{
    label?: string
    caption?: string
    scale?: number
    /** 首页等渐变页需要让状态栏图标处在浅底之上 */
    statusOnDark?: boolean
  }>(),
  { scale: 1, statusOnDark: false },
)
</script>

<template>
  <figure class="device" :style="{ '--scale': scale }">
    <div class="device__screen">
      <StatusBar :on-dark="statusOnDark" />
      <div class="device__content">
        <slot />
      </div>
      <div class="device__gesture" aria-hidden="true"><span /></div>
    </div>
    <figcaption v-if="label" class="device__cap">
      <b>{{ label }}</b>
      <span v-if="caption">{{ caption }}</span>
    </figcaption>
  </figure>
</template>

<style scoped>
.device {
  --scale: 1;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 10px;
  width: calc(var(--dev-w) * var(--scale));
}

.device__screen {
  position: relative;
  width: var(--dev-w);
  height: var(--dev-h);
  flex: none;
  border-radius: 34px;
  background: var(--c-background);
  color: var(--c-on-background);
  overflow: hidden;
  box-shadow:
    0 0 0 8px #2a211a,
    0 18px 40px rgba(61, 43, 30, 0.28);
  transform: scale(var(--scale));
  transform-origin: top center;
  margin-bottom: calc((var(--scale) - 1) * var(--dev-h));
}

.device__content {
  position: absolute;
  inset: 0;
  display: flex;
  flex-direction: column;
}

/* 手势导航条，§10.3 底部 inset 的可视化 */
.device__gesture {
  position: absolute;
  left: 0;
  right: 0;
  bottom: 0;
  height: var(--dev-nav-inset);
  display: flex;
  align-items: center;
  justify-content: center;
  pointer-events: none;
  z-index: 55;
}
.device__gesture span {
  width: 108px;
  height: 4px;
  border-radius: 2px;
  background: var(--c-on-surface);
  opacity: 0.28;
}

.device__cap {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 2px;
  font-size: 12px;
  line-height: 16px;
  color: #6b5a49;
  text-align: center;
}
.device__cap b {
  font-size: 13px;
  color: #3d2b1e;
}
</style>
