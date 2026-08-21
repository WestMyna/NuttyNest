<script setup lang="ts">
import { useI18n } from '@/i18n'

/**
 * §6.15 吸顶分组头，40dp。
 *
 * 结构：标题 T2（半粗）+ 可选计数 C1 + 可选「全选 / 取消全选」文字按钮。
 * `position: sticky` 贴在滚动容器顶部，同页若有吸顶筛选行，页面把
 * `--stick-y` 设成筛选行高度（50dp），分组头就停在它下沿而不是压上去。
 *
 * 用在 P-06（日期分组，见 DateHeader）、P-10 / P-15 / P-17（安全性分组）。
 * Android 侧对应 `LazyColumn` 的 `stickyHeader`。
 *
 * 注意：吸顶要求祖先链上没有 `overflow: hidden`，所以分组头必须放在 NutCard 外面。
 */
withDefaults(
  defineProps<{
    title: string
    count?: string
    selectable?: boolean
    allSelected?: boolean
  }>(),
  { selectable: false, allSelected: false },
)

const emit = defineEmits<{ selectAll: [] }>()
const { t } = useI18n()
</script>

<template>
  <div class="shead" data-spec="SectionHeader 40dp">
    <span class="shead__title t-t2">{{ title }}</span>
    <span v-if="count" class="shead__count t-c1 fg-muted">{{ count }}</span>
    <span class="shead__gap" />
    <button v-if="selectable" class="shead__all t-c1 tap44" @click="emit('selectAll')">
      {{ allSelected ? t('common_deselect_all') : t('common_select_all') }}
    </button>
    <slot name="trailing" />
  </div>
</template>

<style scoped>
.shead {
  position: sticky;
  top: var(--stick-y, 0px);
  z-index: 10;
  display: flex;
  align-items: center;
  gap: var(--sp-s);
  min-height: 40px;
  padding: 0 var(--sp-l);
  background: var(--c-background);
}

/* §12.4 长标题（英文分组名）截断自己，别把右边的计数与「全选」挤出去 */
.shead__title {
  min-width: 0;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  font-weight: 600;
  color: var(--c-on-surface);
}

.shead__count {
  flex: none;
}

.shead__gap {
  flex: 1;
}

.shead__all {
  flex: none;
  color: var(--c-primary);
  font-weight: 600;
}
</style>
