<script setup lang="ts">
import NutIcon from '../asset/NutIcon.vue'
import NutButton from '../base/NutButton.vue'
import { useI18n } from '@/i18n'

/**
 * §6.8 批量操作栏。从底部升起，浮在底部导航之上（导航栏此时下沉隐藏）。
 *
 * ┌─────────────────────────────────────────────┐
 * │  已选 24 项 · 2.1 GB          [ 全选 ]      │
 * │  ┌────────┐ ┌────────┐ ┌────────┐ ┌──────┐ │
 * │  │送进树洞│ │  移动  │ │  复制  │ │ 更多 │ │
 * │  └────────┘ └────────┘ └────────┘ └──────┘ │
 * └─────────────────────────────────────────────┘
 *
 * 紧凑高度，顶角 radius-xl，白底，无投影。
 * 「送进树洞」为主色填充，其余为描边按钮。
 * 未选中任何项时按钮置灰不可点，但栏不消失（避免布局跳动）。
 */
withDefaults(
  defineProps<{
    count: number
    sizeText: string
    allSelected?: boolean
    /** 只保留删除一个动作的精简形态，P-12 / P-13 用 */
    compact?: boolean
    deleteText?: string
    /** 主按钮图标。树洞里的主动作是「放回原处」，不该再挂树洞图标 */
    deleteIcon?: string
  }>(),
  { allSelected: false, compact: false },
)

const emit = defineEmits<{ selectAll: []; delete: []; move: []; copy: []; more: [] }>()
const { t, tp } = useI18n()
</script>

<template>
  <div class="bulk" :class="{ 'bulk--compact': compact }" data-spec="BulkActionBar 108dp">
    <div class="bulk__head">
      <span class="bulk__count t-t2">
        {{ count > 0 ? t('common_selected_summary', tp('common_items', count), sizeText) : t('common_nothing_selected') }}
      </span>
      <NutButton variant="pill" class="bulk__all" @click="emit('selectAll')">
        {{ allSelected ? t('common_deselect_all') : t('common_select_all') }}
      </NutButton>
    </div>

    <div v-if="!compact" class="bulk__actions">
      <button class="bact bact--main" :disabled="count === 0" @click="emit('delete')">
        <NutIcon name="ic_hollow" :size="18" />
        <span class="ellipsis">{{ t('bulk_delete') }}</span>
      </button>
      <button class="bact" :disabled="count === 0" @click="emit('move')">
        <span class="ellipsis">{{ t('common_move') }}</span>
      </button>
      <button class="bact" :disabled="count === 0" @click="emit('copy')">
        <span class="ellipsis">{{ t('common_copy') }}</span>
      </button>
      <button class="bact bact--narrow" :disabled="count === 0" @click="emit('more')">
        <NutIcon name="ic_more_vert" :size="18" />
      </button>
    </div>

    <div v-else class="bulk__actions">
      <button class="bact bact--main bact--wide" :disabled="count === 0" @click="emit('delete')">
        <NutIcon :name="deleteIcon ?? 'ic_hollow'" :size="18" />
        <span class="ellipsis">{{ deleteText ?? t('bulk_delete') }}</span>
      </button>
    </div>

    <div class="bulk__inset" aria-hidden="true" />
  </div>
</template>

<style scoped>
.bulk {
  display: flex;
  flex-direction: column;
  gap: var(--sp-s);
  padding: var(--sp-m) var(--sp-l) 0;
  border-radius: var(--r-xl) var(--r-xl) 0 0;
  background: var(--c-surface);
  border-top: var(--card-border);
  box-shadow: none;
  animation: bulk-up var(--mo-sheet-in) both;
}

.bulk__head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--sp-s);
}

.bulk__count {
  min-width: 0;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  color: var(--c-on-surface);
  font-weight: 600;
}

.bulk__all {
  flex: none;
  max-width: 46%;
}

.bulk__actions {
  display: flex;
  gap: var(--sp-s);
}

.bact {
  flex: 1;
  min-width: 0;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 4px;
  height: 44px;
  padding: 0 8px;
  border-radius: var(--r-full);
  border: 1.5px solid var(--c-outline);
  color: var(--c-secondary);
  font-size: calc(13px * var(--fs));
  font-weight: 600;
  transition:
    transform var(--mo-micro),
    opacity var(--mo-micro);
}
.bact:active {
  transform: scale(0.96);
}
.bact:disabled {
  opacity: 0.38;
  pointer-events: none;
}

.bact--main {
  flex: 1.3;
  border-color: transparent;
  background: var(--c-primary);
  color: var(--c-on-primary);
}

.bact--wide {
  flex: 1;
}

.bact--narrow {
  flex: none;
  width: 48px;
}

/* §10.3 批量操作栏内部 padding 让出手势条 */
.bulk__inset {
  height: var(--dev-nav-inset);
}

@keyframes bulk-up {
  from {
    transform: translateY(100%);
  }
}
</style>
