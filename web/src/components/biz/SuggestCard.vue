<script setup lang="ts">
import NutCard from '../base/NutCard.vue'
import NutButton from '../base/NutButton.vue'
import NutIllus from '../asset/NutIllus.vue'

/**
 * §6.2 建议卡片：暖杏到柔粉的轻渐变、插画软底座、右侧文案与横排操作（低姿态瘦身版）。
 * 用于 P-01 首页的「小松的建议」与 P-24。
 */
defineProps<{
  illus: string
  title: string
  desc: string
  primaryText: string
  secondaryText: string
}>()

const emit = defineEmits<{ primary: []; secondary: [] }>()
</script>

<template>
  <NutCard variant="suggest" class="scard">
    <i class="scard__glow scard__glow--top" aria-hidden="true" />
    <i class="scard__glow scard__glow--bottom" aria-hidden="true" />
    <div class="scard__art">
      <span class="scard__spark" aria-hidden="true">✦</span>
      <NutIllus :name="illus" :size="60" />
    </div>
    <div class="scard__body">
      <div class="scard__text">
        <div class="scard__title t-t1 ellipsis">{{ title }}</div>
        <div class="scard__desc t-c1 fg-muted ellipsis">{{ desc }}</div>
      </div>
      <div class="scard__actions">
        <NutButton variant="pill" tone="filled" @click="emit('primary')">{{ primaryText }}</NutButton>
        <NutButton variant="pill" @click="emit('secondary')">{{ secondaryText }}</NutButton>
      </div>
    </div>
  </NutCard>
</template>

<style scoped>
/* .card--suggest 基线是 148dp；瘦身后自然高度由内容撑（约 96dp），
   用双类选择器压过 NutCard 的 min-height，不改动 NutCard 本身 */
.scard.card--suggest {
  display: flex;
  align-items: center;
  gap: var(--sp-m);
  min-height: 0;
  overflow: hidden;
  background:
    linear-gradient(135deg, color-mix(in srgb, var(--b-nut-orange-light) 42%, var(--c-surface)) 0%, var(--c-surface) 52%, color-mix(in srgb, var(--b-blush-pink) 20%, var(--c-surface)) 100%);
}

.scard__glow {
  position: absolute;
  border-radius: 999px;
  pointer-events: none;
}
.scard__glow--top {
  width: 92px;
  height: 92px;
  right: -34px;
  top: -42px;
  background: color-mix(in srgb, var(--b-honey-yellow) 16%, transparent);
}
.scard__glow--bottom {
  width: 76px;
  height: 76px;
  left: 48px;
  bottom: -48px;
  background: color-mix(in srgb, var(--b-blush-pink) 18%, transparent);
}

.scard__art {
  position: relative;
  width: 72px;
  height: 72px;
  flex: none;
  display: grid;
  place-items: center;
  border-radius: 26px 26px 20px 28px;
  background: linear-gradient(145deg, color-mix(in srgb, var(--b-sky-blue-light) 76%, #fff), color-mix(in srgb, var(--b-cream-base) 72%, #fff));
  box-shadow: inset 0 0 0 1px rgba(255, 255, 255, 0.72);
  transform: rotate(-2deg);
}
.scard__art .nillus {
  transform: rotate(2deg);
}
.scard__spark {
  position: absolute;
  z-index: 1;
  right: 6px;
  top: 4px;
  color: var(--b-honey-yellow);
  font-size: 13px;
}

.scard__body {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: var(--sp-s);
}

.scard__text {
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.scard__title {
  color: var(--c-on-surface);
}

/* 卡内按钮是 §6.1 的小胶囊，横排一行；主操作在前，「去看看」在后。
   窄屏或大字号下允许换行，但不再竖排占满，保持卡片低姿态。 */
.scard__actions {
  display: flex;
  flex-flow: row wrap;
  align-items: center;
  gap: var(--sp-s);
}
.scard__actions :deep(.btn__label) {
  white-space: nowrap;
  text-align: center;
}

/* large 档：主按钮吃满剩余宽度，次按钮跟随换行 */
:global(html[data-font-scale='large']) .scard__actions :deep(.btn--pill-filled) {
  flex: 1 1 auto;
}

@media (max-width: 340px) {
  .scard.card--suggest { gap: var(--sp-s); }
  .scard__art { width: 60px; height: 60px; }
  :deep(.scard__art .nillus) { width: 48px !important; height: 48px !important; }
}

[data-theme='dark'] .scard.card--suggest {
  background: linear-gradient(135deg, color-mix(in srgb, var(--c-primary-container) 28%, var(--c-surface)), var(--c-surface) 62%, color-mix(in srgb, var(--c-tertiary-container) 18%, var(--c-surface)));
}
[data-theme='dark'] .scard__art {
  background: linear-gradient(145deg, var(--c-tertiary-container), color-mix(in srgb, var(--c-primary-container) 48%, var(--c-surface)));
  box-shadow: inset 0 0 0 1px var(--c-outline-variant);
}
</style>
