<script setup lang="ts">
import NutIcon from '../asset/NutIcon.vue'
import { useI18n } from '@/i18n'

/**
 * §6.4 多选态顶栏：✕ 退出 + 「已选 N 项」+ 全选。
 *
 * 长按进入多选的页面（P-05 / P-06 / P-07 / P-08 / P-16 / P-20）在多选态下
 * 用这一栏替换常规顶栏 —— 返回键此时的语义是「退出多选」，不是「回上一页」，
 * 所以换成 ✕，避免误退出页面。
 */
defineProps<{ count: number; allSelected?: boolean }>()

const emit = defineEmits<{ exit: []; selectAll: [] }>()
const { t, tp } = useI18n()
</script>

<template>
  <div class="sbar" data-spec="SelectTopBar 56dp">
    <button class="sbar__icon" :aria-label="t('common_cancel')" @click="emit('exit')">
      <NutIcon name="ic_close" :size="24" />
    </button>
    <h1 class="sbar__title">{{ tp('common_selected_count', count) }}</h1>
    <button class="sbar__all t-c1" @click="emit('selectAll')">
      {{ allSelected ? t('common_deselect_all') : t('common_select_all') }}
    </button>
  </div>
</template>

<style scoped>
.sbar {
  display: flex;
  align-items: center;
  gap: var(--sp-xs);
  min-height: 56px;
  padding: 0 var(--sp-s);
}

.sbar__icon {
  flex: none;
  display: flex;
  align-items: center;
  justify-content: center;
  width: 44px;
  height: 44px;
  border-radius: 50%;
  color: var(--c-on-surface);
}
.sbar__icon:active {
  background: var(--c-surface-variant);
}

.sbar__title {
  flex: 1;
  min-width: 0;
  font-size: calc(18px * var(--fs));
  line-height: calc(26px * var(--fs));
  font-weight: 700;
  color: var(--c-on-surface);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

/* 「Deselect all」比「取消全选」宽不少，限到 40% 并省略，
   保证中间的「已选 N 项」始终看得见（§12.4） */
.sbar__all {
  flex: none;
  max-width: 40%;
  height: 44px;
  padding: 0 var(--sp-m);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  color: var(--c-primary);
  font-weight: 600;
}
</style>
