<script setup lang="ts">
import NutCheckbox from '../base/NutCheckbox.vue'
import NutIcon from '../asset/NutIcon.vue'
import NutIllus from '../asset/NutIllus.vue'

/**
 * §6.10 结果页分组行：分类插画 40dp + 名称 + 大小 + 数量 + 全选复选框 + 展开箭头。
 * 也用于 P-10 / P-15 的分组头。
 * §12.4：分组标题单行 + Ellipsis，右侧计数固定宽度，不允许被挤掉。
 */
withDefaults(
  defineProps<{
    illus?: string
    title: string
    meta: string
    checked?: boolean
    indeterminate?: boolean
    expandable?: boolean
    expanded?: boolean
    selectable?: boolean
  }>(),
  { checked: false, indeterminate: false, expandable: true, expanded: false, selectable: true },
)

const emit = defineEmits<{ toggle: []; expand: [] }>()
</script>

<template>
  <div class="grow" data-spec="GroupCard row">
    <NutCheckbox
      v-if="selectable"
      :model-value="checked"
      :indeterminate="indeterminate"
      @update:model-value="emit('toggle')"
    />
    <NutIllus v-if="illus" :name="illus" :size="40" />
    <div class="grow__text">
      <div class="grow__title t-t1 ellipsis">{{ title }}</div>
      <div class="grow__meta t-c1 fg-muted">{{ meta }}</div>
    </div>
    <button v-if="expandable" class="grow__chev" @click="emit('expand')">
      <NutIcon :name="expanded ? 'ic_expand' : 'ic_chevron_right'" :size="20" />
    </button>
  </div>
</template>

<style scoped>
.grow {
  position: relative;
  display: flex;
  align-items: center;
  gap: var(--sp-m);
  min-height: 72px;
  padding: var(--sp-m) var(--sp-l);
}

.grow + .grow::before {
  content: '';
  position: absolute;
  top: 0;
  left: var(--sp-l);
  right: var(--sp-l);
  height: 1px;
  background: var(--c-outline-variant);
}

.grow__text {
  flex: 1;
  min-width: 0;
}

.grow__title {
  color: var(--c-on-surface);
}

.grow__chev {
  flex: none;
  display: flex;
  align-items: center;
  justify-content: center;
  width: 32px;
  height: 44px;
  margin-right: -8px;
  color: var(--c-on-surface-variant);
}
</style>
