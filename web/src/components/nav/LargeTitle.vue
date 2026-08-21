<script setup lang="ts">
/**
 * §6.6 大标题模式的展开半边：48dp 块，H1 22sp，左边距与顶栏标题同为 16dp。
 *
 * 它是滚动内容的第一项，上滑时从固定顶栏下面滚出去，同时顶栏里的紧凑标题淡入
 * —— 视觉上等于 Compose 的 `LargeTopAppBar` + `exitUntilCollapsedScrollBehavior`，
 * 但不需要嵌套滚动协议，也不会出现「头部收缩导致内容双倍速上移」。
 *
 * 用在 P-01 / P-04 / P-24 / P-25 / P-26。
 */
defineProps<{ title: string; sub?: string }>()
</script>

<template>
  <div class="ltitle" data-spec="LargeTitle 48dp">
    <h1 class="t-h1 ltitle__text">{{ title }}</h1>
    <p v-if="sub" class="t-t2 fg-muted ltitle__sub">{{ sub }}</p>
  </div>
</template>

<style scoped>
.ltitle {
  min-height: 48px;
  padding: 0 var(--sp-l) var(--sp-s);
  display: flex;
  flex-direction: column;
  justify-content: center;
}

.ltitle__text {
  color: var(--c-on-background);
  letter-spacing: 0.02em;
}

.ltitle__sub {
  margin-top: 2px;
}
</style>
