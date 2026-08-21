<script setup lang="ts">
import { onMounted, watch } from 'vue'
import NutIcon from '../asset/NutIcon.vue'
import { useI18n } from '@/i18n'
import { useSwipeRow } from '@/composables/useSwipeRow'
import { readUrlFlag } from '@/stores/urlFlag'

/**
 * §6.4 左滑露出快捷操作的行包装。
 *
 * 露出的 72dp 圆角块用主色底：列表页是「送进树洞」，树洞页是「放回原处」。
 * 同一时刻只有一行是开着的；进多选态时全部收起（手势让位给勾选）。
 *
 * 原型工具位：`?swipe=1` 让页面里第一行预先打开，方便截图。
 */
const props = withDefaults(
  defineProps<{
    /** hollow = 送进树洞，restore = 放回原处 */
    action?: 'hollow' | 'restore'
    /** 多选态里禁用手势 */
    disabled?: boolean
    /** 原型：初始就打开（配合 ?swipe=1 只给第一行） */
    preopen?: boolean
  }>(),
  { action: 'hollow', disabled: false, preopen: false },
)

const emit = defineEmits<{ action: [] }>()
const { t } = useI18n()

const swipe = useSwipeRow()

watch(
  () => props.disabled,
  (off) => off && swipe.close(),
)

onMounted(() => {
  if (props.preopen && readUrlFlag('swipe') === '1') swipe.open()
})

function onAction() {
  swipe.close()
  emit('action')
}
</script>

<template>
  <div class="swrow" :class="{ 'swrow--dragging': swipe.dragging.value }">
    <button
      class="swrow__act"
      :class="`swrow__act--${action}`"
      :aria-hidden="!swipe.opened.value"
      :tabindex="swipe.opened.value ? 0 : -1"
      @click="onAction"
    >
      <NutIcon :name="action === 'restore' ? 'ic_refresh' : 'ic_hollow'" :size="22" />
      <span class="swrow__label t-c2">
        {{ action === 'restore' ? t('common_restore') : t('common_delete') }}
      </span>
    </button>

    <div
      class="swrow__body"
      :style="{ transform: `translateX(${swipe.offset.value}px)` }"
      v-on="disabled ? {} : swipe.handlers"
    >
      <slot />
    </div>
  </div>
</template>

<style scoped>
.swrow {
  position: relative;
  overflow: hidden;
}

.swrow__body {
  position: relative;
  background: var(--c-surface);
  /* 220dp spring 回弹；拖动跟手时不要过渡，否则手指和行会脱节 */
  transition: transform 220ms cubic-bezier(0.2, 0.9, 0.3, 1.05);
}
.swrow--dragging .swrow__body {
  transition: none;
}

/* 72dp 快捷块贴右侧，行推开多少就露出多少 */
.swrow__act {
  position: absolute;
  top: var(--sp-xs);
  right: 0;
  bottom: var(--sp-xs);
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 2px;
  width: 72px;
  border-radius: var(--r-m) 0 0 var(--r-m);
  color: var(--c-on-primary);
}

.swrow__act--hollow {
  background: var(--c-primary);
}
.swrow__act--restore {
  background: var(--c-secondary);
}

.swrow__label {
  font-weight: 600;
}

/* 卡片最后一行不画分割线：包了一层之后 :last-child 落在包装上，得在这儿补 */
.swrow:last-child .swrow__body :deep(.li)::after {
  display: none;
}

/**
 * §12.4 英文文案平均长 1.4 倍：「Into the hollow」塞不进 72dp，
 * 英文下只留图标 —— 快捷块的语义主要靠颜色与图标，文字是辅助。
 */
:global([lang='en'] .swrow__label) {
  display: none;
}
</style>
