<script setup lang="ts">
/**
 * §6.13 Snackbar。
 * 底部浮起，距底 16dp，radius-full，InkBrown @ 92% 底，白色文字 T2。
 * 右侧文字按钮「撤回」，色 NutOrangeLight。
 * 显示 5 秒，带底部细进度条倒计时。
 */
withDefaults(
  defineProps<{ open?: boolean; text: string; actionText?: string; bottomOffset?: number }>(),
  { open: true, bottomOffset: 16 },
)

const emit = defineEmits<{ action: [] }>()
</script>

<template>
  <div
    v-if="open"
    class="snack"
    :style="{ bottom: bottomOffset + 'px' }"
    role="status"
    data-spec="NutSnackbar"
  >
    <span class="snack__text t-t2">{{ text }}</span>
    <button v-if="actionText" class="snack__action t-t2" @click="emit('action')">
      {{ actionText }}
    </button>
    <div class="snack__timer" aria-hidden="true" />
  </div>
</template>

<style scoped>
.snack {
  position: absolute;
  left: var(--sp-l);
  right: var(--sp-l);
  z-index: 70;
  display: flex;
  align-items: center;
  gap: var(--sp-m);
  min-height: 48px;
  padding: 0 var(--sp-s) 0 20px;
  border-radius: var(--r-full);
  background: color-mix(in srgb, var(--b-ink-brown) 92%, transparent);
  color: #fff;
  overflow: hidden;
  animation: snack-up var(--mo-enter) both;
}

.snack__text {
  flex: 1;
  min-width: 0;
}

.snack__action {
  flex: none;
  padding: 10px 14px;
  font-weight: 600;
  color: var(--b-nut-orange-light);
}

/* 5 秒倒计时细条 */
.snack__timer {
  position: absolute;
  left: 0;
  bottom: 0;
  height: 2px;
  background: var(--b-nut-orange-light);
  opacity: 0.65;
  animation: snack-timer 5s linear forwards;
}

@keyframes snack-up {
  from {
    opacity: 0;
    transform: translateY(16px);
  }
}
@keyframes snack-timer {
  from {
    width: 100%;
  }
  to {
    width: 0%;
  }
}
</style>
