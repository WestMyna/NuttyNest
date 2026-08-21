<script setup lang="ts">
import { useI18n } from '@/i18n'

/**
 * §6.4 复选框：圆形，未选为 2dp outline 描边空心，选中为 primary 填充 + 白色对勾。
 * §9.2 复选勾选：圆圈填充扩散 + 对勾路径描边动画，150ms 弹性缩放。
 * §10.2：选中态除颜色外必须有对勾，不能只靠颜色。
 */
withDefaults(
  defineProps<{
    modelValue?: boolean
    /** 分组全选的半选态 */
    indeterminate?: boolean
    size?: number
    disabled?: boolean
  }>(),
  { modelValue: false, indeterminate: false, size: 24, disabled: false },
)

const emit = defineEmits<{ 'update:modelValue': [boolean] }>()
const { t } = useI18n()

function onClick(e: MouseEvent, checked: boolean) {
  e.stopPropagation()
  emit('update:modelValue', !checked)
}
</script>

<template>
  <button
    class="cbx"
    :class="{ 'cbx--on': modelValue || indeterminate }"
    :style="{ width: size + 'px', height: size + 'px' }"
    role="checkbox"
    :aria-checked="indeterminate ? 'mixed' : modelValue"
    :aria-label="modelValue ? t('a11y_checkbox_checked') : t('a11y_checkbox_unchecked')"
    :disabled="disabled"
    data-spec="NutCheckbox 24dp"
    @click="onClick($event, modelValue)"
  >
    <svg viewBox="0 0 24 24" :width="size" :height="size" aria-hidden="true">
      <circle class="cbx__fill" cx="12" cy="12" r="11" />
      <circle class="cbx__ring" cx="12" cy="12" r="10" fill="none" stroke-width="2" />
      <path
        v-if="!indeterminate"
        class="cbx__tick"
        d="m6.8 12.3 3.5 3.5 6.9-7.6"
        fill="none"
        stroke="#fff"
        stroke-width="2.6"
        stroke-linecap="round"
        stroke-linejoin="round"
      />
      <path
        v-else
        class="cbx__dash"
        d="M7.4 12h9.2"
        stroke="#fff"
        stroke-width="2.6"
        stroke-linecap="round"
      />
    </svg>
  </button>
</template>

<style scoped>
.cbx {
  flex: none;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  border-radius: 50%;
  transition: transform 150ms cubic-bezier(0.18, 1.4, 0.4, 1);
}
.cbx:active {
  transform: scale(0.88);
}
.cbx:disabled {
  opacity: 0.35;
  pointer-events: none;
}

.cbx__ring {
  stroke: var(--c-outline);
  transition: stroke var(--mo-micro);
}

/* 圆圈填充扩散 */
.cbx__fill {
  fill: var(--c-primary);
  transform-origin: center;
  transform: scale(0);
  transition: transform 150ms cubic-bezier(0.18, 1.4, 0.4, 1);
}

.cbx--on .cbx__fill {
  transform: scale(1);
}
.cbx--on .cbx__ring {
  stroke: var(--c-primary);
}

/* 对勾路径描边动画 */
.cbx__tick {
  stroke-dasharray: 20;
  stroke-dashoffset: 20;
  transition: stroke-dashoffset 200ms cubic-bezier(0.4, 0, 0.2, 1) 60ms;
}
.cbx--on .cbx__tick {
  stroke-dashoffset: 0;
}

.cbx__dash {
  opacity: 0;
  transition: opacity var(--mo-micro) 60ms;
}
.cbx--on .cbx__dash {
  opacity: 1;
}
</style>
