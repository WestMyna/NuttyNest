<script setup lang="ts">
import { computed } from 'vue'
import { illustrations } from './illusRegistry'
import { illusUrl } from './assetUrls'
import { useThemeStore } from '@/stores/theme'
import { useI18n } from '@/i18n'
import NutIcon from './NutIcon.vue'

/**
 * 插画渲染器。真图未到位时画一只小松剪影 + 道具提示 + 资产名，
 * 保证尺寸精确、构图重心正确，Android 端可以直接照这个位置摆真图。
 *
 * §8.1：同一张插画在 40dp 到 280dp 之间复用，因此占位也要在 40dp 下可辨识，
 * 小尺寸时自动隐藏文字标签只留剪影。
 */
const props = withDefaults(
  defineProps<{
    name: string
    /** dp。§8.1 常用档位：40 / 48 / 56 / 88 / 200 / 240 / 280 */
    size?: number
    /** 呼吸浮动，§9.2 空态插画上下浮动 3dp，3s 循环 */
    breathe?: boolean
  }>(),
  { size: 96, breathe: false },
)

const theme = useThemeStore()
const { isEn } = useI18n()

const real = computed(() => illusUrl(props.name, theme.mode === 'dark'))
const def = computed(() => illustrations[props.name])
const showLabel = computed(() => props.size >= 120)
const showProp = computed(() => props.size >= 56)
const scene = computed(() => (isEn.value ? def.value?.sceneEn : def.value?.scene) ?? '')
</script>

<template>
  <img
    v-if="real"
    class="nillus"
    :class="{ 'nillus--breathe anim-loop': breathe }"
    :src="real"
    :width="size"
    :height="size"
    :alt="scene"
  />

  <div
    v-else-if="def"
    class="nillus nillus--ph"
    :class="{ 'nillus--breathe anim-loop': breathe }"
    :style="{ width: size + 'px', height: size + 'px', '--tint': def.tint }"
    role="img"
    :aria-label="scene"
    :title="`${name} — ${scene}`"
  >
    <svg class="nillus__nutty" viewBox="0 0 100 100" aria-hidden="true">
      <!-- 尾巴：大而蓬松，占画面右侧，§2.2 一致性红线要求尾巴始终可见 -->
      <path
        d="M74 78c14-4 20-18 16-32C86 32 74 26 64 30c-8 3-11 11-8 17 2 5 8 7 12 4"
        fill="var(--nut-fur-light)"
        stroke="var(--nut-ink)"
        stroke-width="4"
        stroke-linecap="round"
        stroke-linejoin="round"
      />
      <!-- 身体 -->
      <path
        d="M50 88c-14 0-23-9-23-22 0-12 9-21 23-21s23 9 23 21c0 13-9 22-23 22Z"
        fill="var(--nut-fur)"
        stroke="var(--nut-ink)"
        stroke-width="4"
        stroke-linejoin="round"
      />
      <!-- 肚皮 -->
      <ellipse cx="50" cy="72" rx="12" ry="13" fill="var(--nut-belly)" />
      <!-- 耳朵簇毛 -->
      <path
        d="M34 26c-4-7-3-13 1-14 4-1 8 3 9 9M66 26c4-7 3-13-1-14-4-1-8 3-9 9"
        fill="var(--nut-fur)"
        stroke="var(--nut-ink)"
        stroke-width="4"
        stroke-linecap="round"
        stroke-linejoin="round"
      />
      <!-- 头 -->
      <path
        d="M50 52c-12 0-20-8-20-19s8-19 20-19 20 8 20 19-8 19-20 19Z"
        fill="var(--nut-fur)"
        stroke="var(--nut-ink)"
        stroke-width="4"
        stroke-linejoin="round"
      />
      <!-- 眼睛与鼻子。E-01 开心表情 -->
      <circle cx="42" cy="31" r="3.4" fill="var(--nut-ink)" />
      <circle cx="58" cy="31" r="3.4" fill="var(--nut-ink)" />
      <circle cx="43.2" cy="29.8" r="1.2" fill="#fff" />
      <circle cx="59.2" cy="29.8" r="1.2" fill="#fff" />
      <path d="M50 37.5a2.6 2.6 0 0 1-2.6-2.6h5.2A2.6 2.6 0 0 1 50 37.5Z" fill="var(--nut-ink)" />
      <!-- 腮红 -->
      <ellipse cx="35" cy="37" rx="4" ry="2.6" fill="#F6A9A0" opacity="0.75" />
      <ellipse cx="65" cy="37" rx="4" ry="2.6" fill="#F6A9A0" opacity="0.75" />
    </svg>

    <span v-if="showProp" class="nillus__prop">
      <NutIcon :name="def.prop ?? 'ic_nut'" :size="Math.round(size * 0.2)" />
    </span>

    <span v-if="showLabel" class="nillus__name">{{ name }}</span>
  </div>

  <span
    v-else
    class="nillus nillus--missing"
    :style="{ width: size + 'px', height: size + 'px' }"
    >{{ name }}</span
  >
</template>

<style scoped>
.nillus {
  flex: none;
  display: block;
}

.nillus--ph {
  --nut-fur: #e8a35c;
  --nut-fur-light: #f6c68f;
  --nut-belly: #fff1dd;
  --nut-ink: #5b3b26;
  position: relative;
  display: flex;
  align-items: center;
  justify-content: center;
  border-radius: 24%;
  background:
    radial-gradient(circle at 50% 42%, color-mix(in srgb, var(--tint) 62%, #fff) 0%, var(--tint) 100%);
  overflow: hidden;
}

/* §10.1 深色下插画描边转浅，主体降饱和降亮度（ASSET_SPEC §4.3 的 -modulate 96,74,100）。
   注意是降亮度不是提亮 —— 暗底上抬亮度只会更晃眼。
   底色渐变也要重算：浅色版往 #fff 提亮，深色下照搬会让占位块变成一片刺眼的亮斑，
   改成往 surface 沉，保住色相识别度但压回暗底的亮度区间 */
[data-theme='dark'] .nillus--ph {
  --nut-fur: #d39c64;
  --nut-fur-light: #e6be90;
  --nut-belly: #f8e8d1;
  --nut-ink: #dfd5cd;
  background:
    radial-gradient(
      circle at 50% 42%,
      color-mix(in srgb, var(--tint) 50%, var(--c-surface)) 0%,
      color-mix(in srgb, var(--tint) 32%, var(--c-surface)) 100%
    );
  filter: saturate(0.74) brightness(0.96);
}

.nillus__nutty {
  width: 78%;
  height: 78%;
}

.nillus__prop {
  position: absolute;
  right: 6%;
  bottom: 8%;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 5%;
  border-radius: 999px;
  background: rgba(255, 255, 255, 0.82);
  box-shadow: 0 1px 3px rgba(91, 59, 38, 0.18);
}
[data-theme='dark'] .nillus__prop {
  background: rgba(56, 48, 43, 0.85);
}

/* 资产名只在大尺寸下露出，提示这是占位而非终稿 */
.nillus__name {
  position: absolute;
  left: 0;
  right: 0;
  bottom: 0;
  padding: 2px 0 3px;
  font-family: ui-monospace, SFMono-Regular, Menlo, monospace;
  font-size: 9px;
  line-height: 12px;
  text-align: center;
  color: #5b3b26;
  background: rgba(255, 255, 255, 0.66);
}
[data-theme='dark'] .nillus__name {
  color: #dfd5cd;
  background: rgba(44, 36, 33, 0.6);
}

/* §9.2 空态呼吸：上下浮动 3dp，3s 循环 */
.nillus--breathe {
  animation: nillus-breathe 3s ease-in-out infinite;
}
@keyframes nillus-breathe {
  0%,
  100% {
    transform: translateY(0);
  }
  50% {
    transform: translateY(-3px);
  }
}

.nillus--missing {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  border-radius: 12px;
  border: 1px dashed var(--c-error);
  color: var(--c-error);
  font-size: 9px;
  text-align: center;
  padding: 4px;
}
</style>
