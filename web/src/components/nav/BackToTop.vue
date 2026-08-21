<script setup lang="ts">
import NutIcon from '../asset/NutIcon.vue'
import { useI18n } from '@/i18n'

/**
 * §6.15 回到顶部。
 *
 * 40dp 圆，surface 底 + 1dp cardHairline 描边 + L2 阴影，图标用 U-11 `ic_expand`
 * 旋转 180° 当上箭头 —— 不为这一个控件新增资产。
 * 滚过 1200dp（1.5 屏）后 250ms 弹入，点击平滑回顶并让箭头弹跳一次。
 */
const props = withDefaults(defineProps<{ visible?: boolean }>(), { visible: false })

const emit = defineEmits<{ click: [] }>()
const { t } = useI18n()
</script>

<template>
  <button
    v-if="props.visible"
    class="totop anim-in"
    :aria-label="t('a11y_back_to_top')"
    data-spec="BackToTop 40dp"
    @click="emit('click')"
  >
    <NutIcon name="ic_expand" :size="20" class="totop__ic" />
  </button>
</template>

<style scoped>
.totop {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 40px;
  height: 40px;
  border-radius: 50%;
  background: var(--c-surface);
  color: var(--c-on-surface-variant);
  box-shadow:
    var(--sh-l2),
    inset 0 0 0 1px var(--c-card-hairline);
}
.totop:active {
  transform: scale(0.94);
}

/* 上箭头由 chevron-down 转 180°，同时承担点击后的弹跳 */
.totop__ic {
  transform: rotate(180deg);
}
.totop:active .totop__ic {
  animation: totop-hop 300ms cubic-bezier(0.18, 1.4, 0.4, 1);
}

.anim-in {
  animation: totop-in var(--mo-enter);
}

@keyframes totop-in {
  from {
    opacity: 0;
    transform: scale(0.7) translateY(6px);
  }
  to {
    opacity: 1;
    transform: none;
  }
}

@keyframes totop-hop {
  0%,
  100% {
    transform: rotate(180deg) translateY(0);
  }
  45% {
    transform: rotate(180deg) translateY(4px);
  }
}
</style>
