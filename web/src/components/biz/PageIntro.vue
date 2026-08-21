<script setup lang="ts">
import NutIllus from '../asset/NutIllus.vue'

/**
 * 功能页顶部的小松导语，§8.1：功能页顶部插画 48-56dp。
 * 结构：插画 + 主句 T1 + 可选副句 C1，构成「小松在跟你说话」的一致开场。
 * 出现在 P-05 / P-10 / P-11 / P-12 / P-13 / P-14 / P-15 / P-16 / P-19 / P-20。
 */
withDefaults(defineProps<{ illus: string; title: string; sub?: string; size?: number }>(), {
  size: 48,
})
</script>

<template>
  <div class="intro" data-spec="PageIntro">
    <NutIllus :name="illus" :size="size" />
    <div class="intro__text">
      <div class="intro__title t-t1">{{ title }}</div>
      <div v-if="sub" class="intro__sub t-c1 fg-muted">{{ sub }}</div>
    </div>
  </div>
</template>

<style scoped>
.intro {
  display: flex;
  align-items: center;
  gap: var(--sp-m);
  padding: var(--sp-s) var(--sp-l) var(--sp-l);
}

.intro__text {
  flex: 1;
  min-width: 0;
}

.intro__title {
  color: var(--c-on-surface);
}
</style>
