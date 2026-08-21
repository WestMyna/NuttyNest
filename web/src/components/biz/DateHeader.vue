<script setup lang="ts">
import SectionHeader from './SectionHeader.vue'

/**
 * §7 P-06 吸顶日期头 40dp，右侧「全选」文字按钮。
 * 就是 SectionHeader 的日期分组用法，保留这个名字是因为线框里叫日期头。
 */
withDefaults(defineProps<{ title: string; allSelected?: boolean }>(), { allSelected: false })

const emit = defineEmits<{ selectAll: [] }>()
</script>

<template>
  <SectionHeader :title="title" selectable :all-selected="allSelected" @select-all="emit('selectAll')" />
</template>
