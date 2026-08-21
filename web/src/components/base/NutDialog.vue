<script setup lang="ts">
import NutIllus from '../asset/NutIllus.vue'
import NutButton from './NutButton.vue'

/**
 * §6.11 确认弹窗。
 * 宽度 screen - 48dp，radius-xl，白底。
 * 顶部 80dp 小插画（与操作语义对应），标题 H2 居中，说明 T2 居中最多 3 行。
 * 按钮上下排：主操作在上（胶囊全宽），取消在下（文字按钮）。
 * 不可逆操作：主按钮为 SoftClay，且额外一行 C1 提示。
 */
withDefaults(
  defineProps<{
    open?: boolean
    illus?: string
    title: string
    desc?: string
    confirmText: string
    cancelText: string
    /** 不可逆操作，主按钮转 SoftClay 并显示 warnText */
    destructive?: boolean
    warnText?: string
  }>(),
  { open: true, destructive: false },
)

const emit = defineEmits<{ confirm: []; cancel: [] }>()
</script>

<template>
  <div v-if="open" class="dlg-layer">
    <div class="dlg-scrim" @click="emit('cancel')" />
    <div class="dlg" role="dialog" aria-modal="true" data-spec="NutDialog">
      <NutIllus v-if="illus" :name="illus" :size="80" class="dlg__illus" />
      <h2 class="dlg__title t-h2">{{ title }}</h2>
      <p v-if="desc" class="dlg__desc t-t2 fg-muted">{{ desc }}</p>
      <p v-if="destructive && warnText" class="dlg__warn t-c1">{{ warnText }}</p>
      <NutButton
        class="dlg__ok"
        :variant="destructive ? 'danger' : 'primary'"
        block
        @click="emit('confirm')"
        >{{ confirmText }}</NutButton
      >
      <NutButton variant="text" block @click="emit('cancel')">{{ cancelText }}</NutButton>
    </div>
  </div>
</template>

<style scoped>
.dlg-layer {
  position: absolute;
  inset: 0;
  z-index: 80;
  display: flex;
  align-items: center;
  justify-content: center;
}

.dlg-scrim {
  position: absolute;
  inset: 0;
  background: var(--c-scrim);
  animation: dlg-fade var(--mo-enter) both;
}

.dlg {
  position: relative;
  width: calc(var(--dev-w) - 48px);
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: var(--sp-s);
  padding: var(--sp-xl) var(--sp-l) var(--sp-l);
  border-radius: var(--r-xl);
  background: var(--c-surface);
  border: var(--card-border);
  box-shadow: none;
  animation: dlg-pop var(--mo-enter) both;
  max-height: calc(100dvh - 48px);
  overflow-y: auto;
}

.dlg__illus {
  margin-bottom: var(--sp-xs);
}

.dlg__title {
  text-align: center;
  color: var(--c-on-surface);
}

.dlg__desc {
  text-align: center;
  max-width: 240px;
  display: -webkit-box;
  overflow: hidden;
  -webkit-box-orient: vertical;
  -webkit-line-clamp: 5;
}

.dlg__warn {
  color: var(--c-error);
  text-align: center;
}

.dlg__ok {
  margin-top: var(--sp-s);
}

@keyframes dlg-fade {
  from {
    opacity: 0;
  }
}
@keyframes dlg-pop {
  from {
    opacity: 0;
    transform: scale(0.92);
  }
}
</style>
