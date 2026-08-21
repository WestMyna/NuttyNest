<script setup lang="ts">
import NutIllus from '../asset/NutIllus.vue'

/**
 * §6.12 空状态。统一结构：插画 200dp → 主文案 H2 → 副文案 T2 → 可选按钮。
 * §12.4：空态文案两行以内，居中，左右各留 32dp。
 *
 * §9.2 四种动画原型，按场景选一种，不叠加：
 *   breathe  插画上下浮动 3dp / 3s      —— 中性的「这里暂时没东西」
 *   leaf     两片落叶飘过 / 4s          —— 抽屉、目录空了
 *   sway     插画整体 ±3° 摆动 / 2.4s   —— 抱着空箱子晃、出错时的懊恼
 *   sparkle  三颗星星依次闪 / 1.8s      —— 「很整齐，没活干」的满足感
 *
 * 装饰元素一律 aria-hidden，并挂 anim-loop：reset.css 的 reduce-motion 规则
 * 与 P-26「少一些动画」开关会自动把它们停掉（§9.3）。
 * Android 侧对应 Canvas 粒子 + infiniteTransition，不引第三方库。
 */
withDefaults(
  defineProps<{
    illus: string
    title: string
    desc?: string
    size?: number
    anim?: 'breathe' | 'leaf' | 'sway' | 'sparkle'
  }>(),
  { size: 200, anim: 'breathe' },
)
</script>

<template>
  <div class="empty" data-spec="NutEmpty">
    <div
      class="empty__art"
      :class="[`empty__art--${anim}`, { 'anim-loop': anim === 'sway' }]"
      :style="{ width: size + 'px', height: size + 'px' }"
    >
      <NutIllus :name="illus" :size="size" :breathe="anim === 'breathe'" />

      <template v-if="anim === 'leaf'">
        <svg
          v-for="i in 2"
          :key="i"
          class="empty__leaf anim-loop"
          :class="`empty__leaf--${i}`"
          viewBox="0 0 20 20"
          aria-hidden="true"
        >
          <path d="M17 3C9 3 3 8 3 14c0 1 .2 2 .6 2.8C10 16.6 16.6 10.6 17 3Z" fill="currentColor" />
          <path
            d="M17 3C12 6.5 8.2 11 5.6 16.8"
            fill="none"
            stroke="var(--b-ink-brown)"
            stroke-opacity="0.22"
            stroke-width="1.1"
          />
        </svg>
      </template>

      <template v-if="anim === 'sparkle'">
        <svg
          v-for="i in 3"
          :key="i"
          class="empty__star anim-loop"
          :class="`empty__star--${i}`"
          viewBox="0 0 20 20"
          aria-hidden="true"
        >
          <path
            d="M10 1.4c.9 5 2.7 6.7 7.6 7.6-4.9.9-6.7 2.6-7.6 7.6-.9-5-2.7-6.7-7.6-7.6C7.3 8.1 9.1 6.4 10 1.4Z"
            fill="currentColor"
          />
        </svg>
      </template>
    </div>

    <h2 class="empty__title t-h2">{{ title }}</h2>
    <p v-if="desc" class="empty__desc t-t2 fg-muted">{{ desc }}</p>
    <div v-if="$slots.action" class="empty__action"><slot name="action" /></div>
  </div>
</template>

<style scoped>
.empty {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: var(--sp-m);
  padding: var(--sp-xxl) var(--sp-xxl) var(--sp-xl);
  text-align: center;
}

/* 装饰粒子相对插画定位，插画本身仍是精确的 200dp 方块 */
.empty__art {
  position: relative;
  flex: none;
}

.empty__title {
  margin-top: var(--sp-s);
  color: var(--c-on-surface);
}

.empty__desc {
  max-width: 232px;
}

.empty__action {
  margin-top: var(--sp-s);
}

/* ---- sway：整体 ±3° 摆动，支点在脚下 ---- */
.empty__art--sway {
  transform-origin: 50% 92%;
  animation: empty-sway 2400ms ease-in-out infinite;
}
@keyframes empty-sway {
  0%,
  100% {
    transform: rotate(-3deg);
  }
  50% {
    transform: rotate(3deg);
  }
}

/* ---- leaf：两片落叶从插画上方飘下，错开 1.6s ---- */
.empty__leaf {
  position: absolute;
  top: 0;
  width: 15%;
  height: 15%;
  animation: empty-leaf 4000ms ease-in-out infinite;
}
.empty__leaf--1 {
  left: 16%;
  color: var(--b-honey-yellow);
}
.empty__leaf--2 {
  left: 62%;
  color: var(--cat-archive);
  animation-delay: 1600ms;
}
/* 位移百分比是叶片自身尺寸（插画的 15%）的倍数，
   520% ≈ 插画高度的 78%，正好落到小松脚边就淡出，不越界压到文案 */
@keyframes empty-leaf {
  0% {
    transform: translate3d(0, -60%, 0) rotate(-14deg);
    opacity: 0;
  }
  18%,
  72% {
    opacity: 1;
  }
  100% {
    transform: translate3d(60%, 520%, 0) rotate(48deg);
    opacity: 0;
  }
}

/* ---- sparkle：三颗星星依次闪，错开 300ms ---- */
.empty__star {
  position: absolute;
  width: 13%;
  height: 13%;
  color: var(--b-honey-yellow);
  animation: empty-sparkle 1800ms ease-in-out infinite;
}
.empty__star--1 {
  top: 6%;
  left: 10%;
}
.empty__star--2 {
  top: 0;
  left: 74%;
  width: 10%;
  height: 10%;
  animation-delay: 300ms;
}
.empty__star--3 {
  top: 42%;
  left: 88%;
  width: 8%;
  height: 8%;
  animation-delay: 600ms;
}
@keyframes empty-sparkle {
  0%,
  100% {
    transform: scale(0.6);
    opacity: 0.25;
  }
  45% {
    transform: scale(1);
    opacity: 1;
  }
}
</style>
