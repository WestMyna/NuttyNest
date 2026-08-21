<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, readonly, ref, useSlots } from 'vue'
import BackToTop from '../nav/BackToTop.vue'
import { provideScrollState } from '@/composables/useScrollState'
import { readUrlFlag } from '@/stores/urlFlag'

/**
 * 页面骨架，对应 Compose 的 Scaffold。
 * 结构：topBar 插槽（吸顶） / 默认插槽（可滚动内容） / fab / bottom 插槽（吸底） / bottomNav 插槽。
 *
 * §6.6 顶部栏：内容滚动超过 8dp 后底部渐显 1dp 分割线。
 * §6.15 滚动行为：这里是全页唯一的滚动源，折叠顶栏、回到顶部、FAB 收缩、
 *   「滚动中暂停循环动画」都读它。滚动状态用 provide 下发给 AppScaffold 内部组件，
 *   插槽内容（TopBar、FAB）拿不到 inject，所以额外用插槽 prop 传出去
 *   —— 与 Compose 里把 scrollBehavior 显式传进 TopAppBar 是同一个意思。
 * §10.3 边到边：内容顶部留出状态栏 24dp；底部列表额外留 navInset + 16dp。
 */
const props = withDefaults(
  defineProps<{
    /** 页面背景，不传则用 background token */
    background?: string
    /** 内容区顶部是否让出状态栏高度。首页渐变要延伸到状态栏后方，传 false */
    insetTop?: boolean
    /** 无底部导航时，内容底部仍需让出手势条 */
    insetBottom?: boolean
    /** 顶栏浮在内容之上（首页那种渐变一直铺到状态栏后方的页面） */
    overlayTop?: boolean
    /**
     * 顶栏折叠阈值。默认 24dp（大标题块滚掉一半）。
     * 浮层顶栏要等它盖住的内容先滚过去，所以首页传得更大。
     */
    collapseAt?: number
    /** 是否提供「回到顶部」。批量操作栏升起时页面传 false 让位 */
    backToTop?: boolean
  }>(),
  { insetTop: true, insetBottom: true, overlayTop: false, collapseAt: 24, backToTop: true },
)

const slots = useSlots()

const bodyEl = ref<HTMLElement | null>(null)
const offset = ref(0)
const direction = ref<'up' | 'down'>('down')
const scrolling = ref(false)

let last = 0
let idleTimer = 0

function onScroll(e: Event) {
  const top = (e.target as HTMLElement).scrollTop
  // 方向只在超过 4dp 抖动阈值时更新，避免手指停住时 FAB 反复伸缩
  if (Math.abs(top - last) > 4) {
    direction.value = top > last ? 'down' : 'up'
    last = top
  }
  offset.value = top

  scrolling.value = true
  window.clearTimeout(idleTimer)
  idleTimer = window.setTimeout(() => (scrolling.value = false), 120)
}

function scrollToTop() {
  bodyEl.value?.scrollTo({ top: 0, behavior: 'smooth' })
}

provideScrollState({
  offset: readonly(offset),
  direction: readonly(direction),
  scrolling: readonly(scrolling),
  scrollToTop,
})

/** §6.6：大标题移出一半（默认 24dp）时紧凑标题接手 */
const collapsed = computed(() => offset.value > props.collapseAt)
/** FAB 下滚收缩、上滚展开（§6.1） */
const fabShrunk = computed(() => direction.value === 'down' && offset.value > 24)
const showBackToTop = computed(() => props.backToTop && offset.value > 1200)

/** 原型工具位：?sy=240 预设滚动位置，让折叠态、吸顶态可被截图复现 */
onMounted(() => {
  const sy = Number(readUrlFlag('sy') ?? 0)
  if (sy > 0 && bodyEl.value) {
    bodyEl.value.scrollTop = sy
    offset.value = sy
    last = sy
  }
})

onBeforeUnmount(() => window.clearTimeout(idleTimer))
</script>

<template>
  <div
    class="scaffold"
    :style="background ? { background } : undefined"
    :data-scrolling="scrolling ? '1' : undefined"
  >
    <div
      v-if="slots.topBar"
      class="scaffold__top"
      :class="{
        'scaffold__top--divided': offset > 8,
        'scaffold__top--overlay': overlayTop,
        'scaffold__top--sunk': overlayTop && collapsed,
      }"
    >
      <div v-if="insetTop || overlayTop" class="scaffold__statusgap" />
      <slot name="topBar" :collapsed="collapsed" :offset="offset" :scroll-to-top="scrollToTop" />
    </div>

    <div
      ref="bodyEl"
      class="scaffold__body scroll-y"
      :class="{ 'scaffold__body--navpad': !!slots.bottomNav }"
      @scroll="onScroll"
    >
      <div v-if="insetTop && (!slots.topBar || overlayTop)" class="scaffold__statusgap" />
      <div class="scaffold__enter"><slot :offset="offset" :collapsed="collapsed" /></div>
      <div v-if="insetBottom && !slots.bottomNav" class="scaffold__bottomgap" />
    </div>

    <!-- 悬浮层：FAB 与回到顶部共用右下角，回到顶部叠在 FAB 上方 12dp -->
    <div v-if="slots.fab" class="scaffold__fab">
      <slot name="fab" :shrunk="fabShrunk" />
    </div>
    <BackToTop
      class="scaffold__totop"
      :class="{ 'scaffold__totop--overfab': !!slots.fab }"
      :visible="showBackToTop"
      @click="scrollToTop"
    />

    <div v-if="slots.bottom" class="scaffold__bottom">
      <slot name="bottom" :offset="offset" :scrolled="offset > 8" />
    </div>

    <slot name="bottomNav" />
  </div>
</template>

<style scoped>
.scaffold {
  position: relative;
  display: flex;
  flex-direction: column;
  height: 100%;
  background: var(--c-background);
  overflow: hidden;
}

/**
 * 顶栏与页面同底色。看上去和透明一样，但它必须是实色：
 * 大标题块折叠时是从这一栏下面滚过去的（§6.6），透明的话两个标题会叠在一起。
 */
.scaffold__top {
  position: relative;
  z-index: 40;
  flex: none;
  background: var(--c-background);
}
/* §6.6 顶部栏无阴影，滚动后才出 1dp 分割线 */
.scaffold__top--divided::after {
  content: '';
  position: absolute;
  left: 0;
  right: 0;
  bottom: 0;
  height: 1px;
  background: var(--c-outline-variant);
}

/**
 * 浮在内容之上的顶栏：不占位、初始全透明（首页渐变要透出来），
 * 折叠后才补上底色与分割线。
 */
.scaffold__top--overlay {
  position: absolute;
  top: 0;
  left: 0;
  right: 0;
  background: transparent;
  transition: background-color var(--mo-micro);
}
.scaffold__top--overlay:not(.scaffold__top--sunk)::after {
  display: none;
}
.scaffold__top--sunk {
  background: var(--c-background);
}

.scaffold__statusgap {
  height: var(--dev-status);
  flex: none;
}

.scaffold__body {
  flex: 1;
  min-height: 0;
}

/* 页面内容进场：轻微上移淡入，让每次导航都「活」起来而不是硬切出现。
   动画结束后 transform 归零，不会破坏内部 sticky 头（§6.15） */
.scaffold__enter {
  animation: scaffold-enter var(--mo-enter) both;
}
@keyframes scaffold-enter {
  from {
    opacity: 0;
    transform: translateY(10px);
  }
  to {
    opacity: 1;
    transform: none;
  }
}

/**
 * 底部导航是绝对定位的浮层，所以列表要自己让出高度。
 * §10.3：列表底部额外增加 navigationBars + 16dp 的 contentPadding，
 * 保证最后一项不被遮挡。
 */
.scaffold__body--navpad {
  padding-bottom: calc(var(--dev-nav) + var(--dev-nav-inset) + var(--sp-l));
}

.scaffold__bottomgap {
  height: calc(var(--dev-nav-inset) + var(--sp-l));
}

/* FAB 与回到顶部的落点由骨架统一算，页面不再各自写 absolute */
.scaffold__fab {
  position: absolute;
  right: var(--sp-l);
  bottom: calc(var(--dev-nav) + var(--dev-nav-inset) + var(--sp-l));
  z-index: 44;
}

.scaffold__totop {
  position: absolute;
  right: var(--sp-l);
  bottom: calc(var(--dev-nav) + var(--dev-nav-inset) + var(--sp-l));
  z-index: 44;
}
/* 同页有 FAB 时叠到它上方：56dp FAB + 12dp 间距 */
.scaffold__totop--overfab {
  bottom: calc(var(--dev-nav) + var(--dev-nav-inset) + var(--sp-l) + 56px + var(--sp-m));
}

/**
 * 吸底区（主按钮或批量操作栏）。z-index 高于底部导航，
 * 批量栏升起时正好盖住下沉的导航栏（§6.8）。
 */
.scaffold__bottom {
  flex: none;
  position: relative;
  z-index: 45;
}
</style>
