<script setup lang="ts">
import NutIcon from '../asset/NutIcon.vue'

/**
 * §6.9 扫描进度条：胶囊形，高 10dp，CreamSunk 轨道，primary 填充，
 * 末端有一颗小松果跟随。
 */
withDefaults(
  defineProps<{
    /** 0 ~ 1 */
    value: number
    /** 末端跟随的小松果，扫描页专用 */
    nut?: boolean
    height?: number
  }>(),
  { nut: false, height: 10 },
)
</script>

<template>
  <div
    class="pbar"
    :style="{ height: height + 'px' }"
    role="progressbar"
    :aria-valuenow="Math.round(value * 100)"
    aria-valuemin="0"
    aria-valuemax="100"
    data-spec="NutProgressBar 10dp"
  >
    <div class="pbar__fill" :style="{ width: `${Math.min(1, Math.max(0, value)) * 100}%` }" />
    <span v-if="nut" class="pbar__nut" :style="{ left: `${Math.min(1, Math.max(0, value)) * 100}%` }">
      <NutIcon name="ic_nut" :size="18" />
    </span>
  </div>
</template>

<style scoped>
.pbar {
  position: relative;
  width: 100%;
  border-radius: var(--r-full);
  background: var(--c-surface-variant);
  overflow: visible;
}

.pbar__fill {
  height: 100%;
  border-radius: var(--r-full);
  background: var(--c-primary);
  transition: width 400ms cubic-bezier(0.4, 0, 0.2, 1);
}

.pbar__nut {
  position: absolute;
  top: 50%;
  transform: translate(-50%, -50%);
  transition: left 400ms cubic-bezier(0.4, 0, 0.2, 1);
}
</style>
