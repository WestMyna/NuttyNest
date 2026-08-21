<script setup lang="ts">
import NutIcon from '../asset/NutIcon.vue'
import { useI18n } from '@/i18n'

/**
 * §6.6 顶部栏。
 * 高度 56dp，背景透明（跟随页面背景），无阴影。
 * 标题左对齐，与内容左边距一致（16dp）。
 * 滚动后的 1dp 分割线由 AppScaffold 统一处理。
 *
 * 两种模式：
 * - 常规：标题 H2 18sp 一直可见。
 * - 大标题（`large`）：这一栏只放返回键与操作，标题交给滚动区里的 LargeTitle
 *   （H1 22sp / 48dp 块）；滚过 24dp 后 `collapsed` 转真，栏内的紧凑标题淡入接手，
 *   点它回到顶部。等于 Compose 的 exitUntilCollapsed，只是折叠的那一半在列表里。
 *
 * `collapsed` 由 AppScaffold 的插槽 prop 传入：插槽内容拿不到 AppScaffold 的 provide。
 */
withDefaults(
  defineProps<{
    title?: string
    subtitle?: string
    back?: boolean
    close?: boolean
    large?: boolean
    /** 大标题模式下是否已折叠 */
    collapsed?: boolean
    /** 浮在内容之上（首页渐变），未折叠时整栏透明且不挡点击 */
    overlay?: boolean
  }>(),
  { back: false, close: false, large: false, collapsed: false, overlay: false },
)

const emit = defineEmits<{ back: []; titleClick: [] }>()
const { t } = useI18n()
</script>

<template>
  <div
    class="topbar"
    :class="{
      'topbar--large': large,
      'topbar--overlay': overlay,
      'topbar--sunk': overlay && collapsed,
    }"
    data-spec="TopBar 56dp"
  >
    <div class="topbar__row">
      <button
        v-if="back || close"
        class="topbar__icon"
        :aria-label="t('a11y_back')"
        @click="emit('back')"
      >
        <NutIcon :name="close ? 'ic_close' : 'ic_back'" :size="24" />
      </button>
      <div v-else class="topbar__pad" />

      <div class="topbar__titles">
        <!-- 大标题模式下这一行是折叠后的形态，未折叠时透明且不可点 -->
        <component
          :is="large ? 'button' : 'h1'"
          v-if="title"
          class="topbar__title topbar__title--compact"
          :class="{ 'topbar__title--hidden': large && !collapsed }"
          @click="large && collapsed ? emit('titleClick') : undefined"
        >
          {{ title }}
        </component>
        <p v-if="subtitle" class="topbar__sub t-c1 fg-muted ellipsis">{{ subtitle }}</p>
      </div>

      <div class="topbar__actions"><slot name="actions" /></div>
    </div>
    <slot />
  </div>
</template>

<style scoped>
.topbar {
  background: transparent;
}

/* 浮层顶栏：折叠前透明、点击穿透；折叠后补上页面底色，让列表从下面穿过 */
.topbar--overlay {
  pointer-events: none;
  transition: background-color var(--mo-micro);
}
.topbar--overlay .topbar__icon,
.topbar--overlay .topbar__actions,
.topbar--sunk .topbar__title {
  pointer-events: auto;
}
.topbar--sunk {
  background: var(--c-background);
}

.topbar__row {
  display: flex;
  align-items: center;
  gap: var(--sp-xs);
  min-height: 56px;
  padding: 0 var(--sp-s);
}

/* 无返回键时标题仍与内容左边距 16dp 对齐 */
.topbar__pad {
  width: 8px;
  flex: none;
}

.topbar__icon {
  flex: none;
  display: flex;
  align-items: center;
  justify-content: center;
  width: 44px;
  height: 44px;
  color: var(--c-on-surface);
  border-radius: 50%;
  transition: background-color var(--mo-micro);
}
.topbar__icon:active {
  background: var(--c-surface-variant);
}

.topbar__titles {
  flex: 1;
  min-width: 0;
}

.topbar__title {
  display: block;
  width: 100%;
  text-align: left;
  color: var(--c-on-surface);
  letter-spacing: 0.02em;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

/* §6.6 上滑折叠后的常规栏标题，与 H2 同档 18sp */
.topbar__title--compact {
  font-size: calc(18px * var(--fs));
  line-height: calc(26px * var(--fs));
  font-weight: 700;
  /* 折叠是 120ms 交叉淡入：这一半淡入，LargeTitle 那一半同时淡出 */
  transition:
    opacity var(--mo-micro),
    transform var(--mo-micro);
}
.topbar__title--hidden {
  opacity: 0;
  transform: translateY(4px);
  pointer-events: none;
}

.topbar__actions {
  flex: none;
  display: flex;
  align-items: center;
  gap: 0;
  padding-right: var(--sp-s);
}
</style>
