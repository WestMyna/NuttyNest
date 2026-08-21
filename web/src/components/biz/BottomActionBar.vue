<script setup lang="ts">
/**
 * 二级页吸底动作容器的统一出口。
 *
 * 统一的是「容器」而不是按钮本身（按钮规格见 NutButton）：
 * - 左右 16dp、顶部 12dp，底部统一吃 nav-inset（+12dp）。
 * - 只有页面滚动起来（scrolled）才补 1dp 顶部分割线，静止时无分割线、无投影。
 * - 布局约定：
 *     默认（stack）—— 竖排整宽按钮，用于「1 主 + 若干次」这类（P-22）。
 *     dual        —— 次要(左，定宽) + 主要(右，占满)，gap 12dp（P-09）。
 *   同一条 bar 不混用高度。
 * - hint 槽用于按钮上方的一行提示/指示器（P-09 空间预检、P-23 圆点）。
 *
 * 对齐 BulkActionBar 的圆角/内边距/inset 语义，多选栏形态保持独立。
 */
withDefaults(
  defineProps<{
    /** 页面同时有底部导航时，额外让出导航栏高度 */
    nav?: boolean
    /** 已滚动：补顶部 1dp 分割线 */
    scrolled?: boolean
    /** 次(左)+主(右) 双按钮布局 */
    dual?: boolean
    /** 顶部渐隐底：内容能透出来的引导/权限页用 */
    fade?: boolean
  }>(),
  { nav: false, scrolled: false, dual: false, fade: false },
)
</script>

<template>
  <div class="bar" :class="{ 'bar--nav': nav, 'bar--scrolled': scrolled, 'bar--fade': fade }">
    <div v-if="$slots.hint" class="bar__hint"><slot name="hint" /></div>

    <div v-if="dual" class="bar__row">
      <div class="bar__cell bar__cell--sec"><slot name="secondary" /></div>
      <div class="bar__cell bar__cell--main"><slot name="primary" /></div>
    </div>
    <div v-else class="bar__stack"><slot /></div>
  </div>
</template>

<style scoped>
.bar {
  padding: var(--sp-m) var(--sp-l) calc(var(--dev-nav-inset) + var(--sp-m));
  background: var(--c-background);
}

/* 与底部导航共存时，让出导航栏的高度 */
.bar--nav {
  padding-bottom: calc(var(--dev-nav) + var(--dev-nav-inset) + var(--sp-m));
}

/* 顶部渐隐：只在需要内容透出的页面用，避免生硬的实底边 */
.bar--fade {
  background: linear-gradient(180deg, transparent, var(--c-background) 34%);
}

/* §6.6 同款：滚动后才出 1dp 分割线 */
.bar--scrolled {
  border-top: 1px solid var(--c-outline-variant);
}

.bar__hint {
  margin-bottom: var(--sp-s);
}

.bar__row {
  display: flex;
  align-items: center;
  gap: var(--sp-m);
}
.bar__cell--sec {
  flex: none;
}
.bar__cell--main {
  flex: 1;
  min-width: 0;
}

.bar__stack {
  display: flex;
  flex-direction: column;
  align-items: stretch;
  gap: var(--sp-xs);
}
</style>
