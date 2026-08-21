<script setup lang="ts">
import { ref, watch } from 'vue'
import NutIcon from '../asset/NutIcon.vue'
import { useI18n } from '@/i18n'

/**
 * §6.5 底部导航栏。
 * 高度 64dp + 系统导航栏 inset，背景 surface，顶部 1dp outlineVariant。
 * 图标 26dp，文字 C2 10sp。
 * 未选中 outline 线性图标 + onSurfaceVariant；
 * 选中 filled 彩色图标 + 文字变 primary + 图标 y:0→-4→0 弹跳（400ms）+ 下方 4dp 橙色圆点。
 *
 * §12.4：Nest / Tidy / Pantry / Burrow 都很短，10sp 下无压力，无需特殊处理。
 */
const props = withDefaults(
  defineProps<{ active?: 'nest' | 'tidy' | 'pantry' | 'burrow' | null; hidden?: boolean }>(),
  { active: 'nest', hidden: false },
)

const emit = defineEmits<{ change: [tab: string] }>()
const { t } = useI18n()

const tabs = [
  { key: 'nest', icon: 'ic_nav_nest', label: 'nav_nest', a11y: 'a11y_nav_nest' },
  { key: 'tidy', icon: 'ic_nav_tidy', label: 'nav_tidy', a11y: 'a11y_nav_tidy' },
  { key: 'pantry', icon: 'ic_nav_pantry', label: 'nav_pantry', a11y: 'a11y_nav_pantry' },
  { key: 'burrow', icon: 'ic_nav_burrow', label: 'nav_burrow', a11y: 'a11y_nav_burrow' },
] as const

/** 每次切换重放一次弹跳，用 key 递增强制重启动画 */
const bounceKey = ref(0)
watch(
  () => props.active,
  () => bounceKey.value++,
)
</script>

<template>
  <nav class="bnav" :class="{ 'bnav--hidden': hidden }" role="tablist" data-spec="BottomNav 64dp">
    <div class="bnav__row">
      <button
        v-for="tab in tabs"
        :key="tab.key"
        class="bnav__item"
        :class="{ 'bnav__item--on': active === tab.key }"
        role="tab"
        :aria-selected="active === tab.key"
        :aria-label="t(tab.a11y)"
        @click="emit('change', tab.key)"
      >
        <span class="bnav__icon" :key="active === tab.key ? bounceKey : -1">
          <NutIcon :name="active === tab.key ? `${tab.icon}_filled` : tab.icon" :size="26" />
        </span>
        <span class="bnav__label t-c2">{{ t(tab.label) }}</span>
        <span class="bnav__dot" aria-hidden="true" />
      </button>
    </div>
    <div class="bnav__inset" aria-hidden="true" />
  </nav>
</template>

<style scoped>
/**
 * 绝对定位在屏幕底部，不占据 Scaffold 的流式高度。
 * 这样批量操作栏升起时可以直接盖在它上面，不会在下方留出空隙。
 * 列表的避让由 AppScaffold 的 contentPadding 负责。
 */
.bnav {
  position: absolute;
  left: 0;
  right: 0;
  bottom: 0;
  z-index: 40;
  background: var(--c-surface);
  border-top: 1px solid var(--c-outline-variant);
  transition: transform var(--mo-sheet-in);
}

/* 批量操作栏升起时导航栏下沉隐藏（§6.8） */
.bnav--hidden {
  transform: translateY(100%);
}

.bnav__row {
  display: flex;
  height: var(--dev-nav);
}

/* §10.3 底部导航栏内部 padding 使用 navigationBars inset */
.bnav__inset {
  height: var(--dev-nav-inset);
}

.bnav__item {
  position: relative;
  flex: 1;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 2px;
  color: var(--c-on-surface-variant);
  transition: color var(--mo-micro);
}

.bnav__item--on {
  color: var(--c-primary);
}

.bnav__label {
  transition: color var(--mo-micro);
}

/* 选中项图标弹跳 y: 0 → -4 → 0，spring(dampingRatio=0.5) 的近似 */
.bnav__item--on .bnav__icon {
  animation: bnav-hop var(--mo-bouncy) both;
}

@keyframes bnav-hop {
  0% {
    transform: translateY(0);
  }
  40% {
    transform: translateY(-4px);
  }
  100% {
    transform: translateY(0);
  }
}

/* 选中态下方 4dp 宽橙色小圆点 */
.bnav__dot {
  position: absolute;
  bottom: 6px;
  width: 4px;
  height: 4px;
  border-radius: 50%;
  background: var(--c-primary);
  opacity: 0;
  transform: scale(0.4);
  transition:
    opacity var(--mo-micro),
    transform var(--mo-bouncy);
}
.bnav__item--on .bnav__dot {
  opacity: 1;
  transform: scale(1);
}
</style>
