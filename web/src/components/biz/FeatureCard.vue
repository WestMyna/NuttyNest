<script setup lang="ts">
import NutCard from '../base/NutCard.vue'
import NutIllus from '../asset/NutIllus.vue'

/**
 * §6.2 功能入口卡片：半宽，高 132dp，radius-l，白底，2 列不变。
 * 版式：左文右图——标题 T1（可两行）+ 占用副标题靠左，插画 56dp 垂直居中靠右，
 * 用插画把右侧留白均衡地占满，不做出血/旋转/chip，保持干净。
 * 卡片仅 158dp 宽（360dp 屏），插画收在 56dp 才给左侧文字留够横向空间。
 * §5.4 宽度交给外层 grid 的 1fr；§12.4 标题两行 + Ellipsis。
 */
defineProps<{ illus: string; title: string; sub?: string }>()
</script>

<template>
  <NutCard variant="entry" interactive class="fcard">
    <div class="fcard__text">
      <div class="fcard__title t-t1 ellipsis-2">{{ title }}</div>
      <div v-if="sub" class="fcard__sub t-c1 fg-muted ellipsis-2">{{ sub }}</div>
    </div>
    <NutIllus :name="illus" :size="56" class="fcard__art" aria-hidden="true" />
  </NutCard>
</template>

<style scoped>
.fcard {
  display: flex;
  align-items: center;
  gap: var(--sp-s);
  min-width: 0;
}

.fcard__text {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: var(--sp-xs);
}

.fcard__title {
  color: var(--c-on-surface);
}

/* 插画垂直居中靠右，均衡填掉右侧留白 */
.fcard__art {
  flex: none;
}

@media (max-width: 340px) {
  .fcard {
    gap: var(--sp-s);
  }
  .fcard__art {
    width: 52px !important;
    height: 52px !important;
  }
}
</style>
