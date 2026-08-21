<script setup lang="ts">
/**
 * §6.2 卡片。统一无投影，靠底色与 1dp 暖色细描边区分层级。
 *
 * | 类型     | 规格                                                    |
 * | granary  | 全宽 高 200dp radius-xl，SkyBlueLight → CreamBase 垂直渐变 |
 * | entry    | 半宽 高 132dp radius-l 白底                              |
 * | suggest  | 全宽 高 148dp radius-l                                   |
 * | group    | 全宽 radius-l 白底，含标题行 + 内容，内边距归零由行自己给   |
 * | plain    | 全宽 radius-l 白底，标准 16dp 内边距                      |
 *
 * §5.1 除 group 外所有卡片都带 16dp 内边距（roomy 20dp）。高度一律写最小高度，
 * 大字号档（§10.2）下内容要能把卡片撑高，写死高度会裁掉第二行标题。
 */
withDefaults(
  defineProps<{
    variant?: 'granary' | 'entry' | 'suggest' | 'group' | 'plain'
    /** 大卡片内边距 20dp，标准 16dp（§5.1） */
    roomy?: boolean
    interactive?: boolean
  }>(),
  { variant: 'plain', roomy: false, interactive: false },
)
</script>

<template>
  <div
    class="card"
    :class="[`card--${variant}`, { 'card--roomy': roomy, 'card--tap': interactive }]"
    :data-spec="`NutCard/${variant}`"
  >
    <slot />
  </div>
</template>

<style scoped>
.card {
  position: relative;
  background: var(--c-surface);
  border-radius: var(--r-l);
  /* 描边走 inset 阴影而不是 border：border 会把内容整体往里挤 1px，
     深浅色下同一张卡的内容位置就差了 1dp，Compose 侧的描边是画在边界内的。
     再叠一层 --sh-l1：浅色下它是透明的（保持无影），深色下是极轻柔影，让卡片浮起来 */
  box-shadow: var(--card-ring), var(--sh-l1);
  padding: var(--sp-l);
}

.card--roomy {
  padding: 20px;
}

.card--granary {
  min-height: 200px;
  border-radius: var(--r-xl);
  background: linear-gradient(180deg, var(--b-sky-blue-light) 0%, var(--b-cream-base) 100%);
}
[data-theme='dark'] .card--granary {
  background: linear-gradient(180deg, var(--c-tertiary-container) 0%, var(--c-surface) 100%);
}

.card--entry {
  min-height: 132px;
  border-radius: var(--r-l);
}

.card--suggest {
  min-height: 148px;
  border-radius: var(--r-l);
}

.card--group {
  padding: 0;
  overflow: hidden;
}

.card--tap {
  cursor: pointer;
  transition: transform var(--mo-micro);
}
.card--tap:active {
  transform: scale(0.98);
}
</style>
