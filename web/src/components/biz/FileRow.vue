<script setup lang="ts">
import NutListItem from '../base/NutListItem.vue'
import NutThumb from './NutThumb.vue'
import { useI18n } from '@/i18n'
import type { FileItem } from '@/mock/types'

/**
 * §6.4 标准文件列表项（80dp 带缩略图）。
 * 主文本文件名 T1、副文本「大小 · 相对时间」C1、第三行路径 C1。
 * §12.4：文件名省略位置在中间以保留扩展名，这里用 CSS 无法实现真正的
 * middleEllipsize，因此拆成「主干 + 扩展名」两段来模拟 Android 的自定义实现。
 */
withDefaults(
  defineProps<{
    file: FileItem
    selectable?: boolean
    selected?: boolean
    /** 见 NutListItem：不传 = 常驻多选，false = 长按才进多选 */
    selectMode?: boolean
    showMore?: boolean
  }>(),
  { selectMode: undefined },
)

const emit = defineEmits<{ toggle: []; more: []; open: []; longpress: [] }>()
const { formatSize, formatRelativeDays } = useI18n()

function split(name: string): [string, string] {
  const dot = name.lastIndexOf('.')
  return dot > 0 ? [name.slice(0, dot), name.slice(dot)] : [name, '']
}
</script>

<template>
  <NutListItem
    height="thumb"
    :selectable="selectable"
    :selected="selected"
    :select-mode="selectMode"
    :show-more="showMore"
    @toggle="emit('toggle')"
    @more="emit('more')"
    @open="emit('open')"
    @longpress="emit('longpress')"
  >
    <template #leading>
      <NutThumb :size="56" :hue="file.hue" :category="file.category" />
    </template>
    <template #title>
      <span class="fname">
        <span class="fname__stem">{{ split(file.name)[0] }}</span>
        <span class="fname__ext">{{ split(file.name)[1] }}</span>
      </span>
    </template>
    <template #subtitle>
      <span class="num num--semi">{{ formatSize(file.bytes) }}</span>
      ·
      {{ formatRelativeDays(file.daysAgo) }}
    </template>
    <template #path>{{ file.path }}</template>
  </NutListItem>
</template>

<style scoped>
/* 中间省略：主干可收缩并省略，扩展名固定不缩 */
.fname {
  display: flex;
  min-width: 0;
}
.fname__stem {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  min-width: 0;
}
.fname__ext {
  flex: none;
}
</style>
