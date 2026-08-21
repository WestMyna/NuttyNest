<script setup lang="ts">
import { computed } from 'vue'
import NutSheet from '../base/NutSheet.vue'
import NutIcon from '../asset/NutIcon.vue'
import { useI18n } from '@/i18n'

/**
 * §6.4 列表项 `···` 的更多操作弹层。
 *
 * 长按被多选占用之后，单项操作全靠这个按钮：
 * 详情 / 重命名 / 送进树洞 / 算一下多大（只有文件夹才有，PRD F1-04）。
 * 删除项用 error 色，与 §6.11 的 destructive 口径一致。
 */
const props = withDefaults(
  defineProps<{ name: string; folder?: boolean }>(),
  { folder: false },
)

const emit = defineEmits<{ close: []; detail: []; rename: []; move: []; delete: []; measure: [] }>()
const { t } = useI18n()

const items = computed(() =>
  [
    { key: 'detail', icon: 'ic_info', label: t('row_more_detail'), danger: false },
    { key: 'rename', icon: 'ic_folder', label: t('row_more_rename'), danger: false },
    { key: 'move', icon: 'ic_move', label: t('common_move'), danger: false },
    props.folder
      ? { key: 'measure', icon: 'ic_search', label: t('row_more_measure'), danger: false }
      : null,
    { key: 'delete', icon: 'ic_hollow', label: t('common_delete'), danger: true },
  ].filter((i): i is { key: string; icon: string; label: string; danger: boolean } => i !== null),
)

function pick(key: string) {
  if (key === 'detail') emit('detail')
  else if (key === 'rename') emit('rename')
  else if (key === 'move') emit('move')
  else if (key === 'measure') emit('measure')
  else emit('delete')
  emit('close')
}
</script>

<template>
  <NutSheet :title="name" @close="emit('close')">
    <div class="rmore">
      <button
        v-for="it in items"
        :key="it.key"
        class="rmore__item"
        :class="{ 'rmore__item--danger': it.danger }"
        @click="pick(it.key)"
      >
        <NutIcon :name="it.icon" :size="24" />
        <span class="t-t1">{{ it.label }}</span>
      </button>
    </div>
  </NutSheet>
</template>

<style scoped>
.rmore {
  padding-bottom: var(--sp-s);
}

.rmore__item {
  display: flex;
  align-items: center;
  gap: var(--sp-m);
  width: 100%;
  min-height: 56px;
  padding: 0 var(--sp-l);
  color: var(--c-on-surface);
  transition: background-color var(--mo-micro);
}
.rmore__item:active {
  background: var(--c-surface-variant);
}

.rmore__item--danger {
  color: var(--c-error);
}
</style>
