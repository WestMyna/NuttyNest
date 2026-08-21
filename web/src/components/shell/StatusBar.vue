<script setup lang="ts">
/**
 * 系统状态栏模拟，高 24dp。
 * §10.3 边到边：内容绘制在状态栏后方，因此这里是绝对定位的浮层而非占位块。
 * 图标颜色随主题反转（浅色模式深色图标，深色模式浅色图标）。
 */
withDefaults(defineProps<{ onDark?: boolean }>(), { onDark: false })
</script>

<template>
  <div class="statusbar" :class="{ 'statusbar--on-dark': onDark }">
    <span class="statusbar__time num num--semi">9:41</span>
    <div class="statusbar__right">
      <svg width="16" height="11" viewBox="0 0 16 11" aria-hidden="true">
        <path d="M1 8h2v3H1zM5 5.5h2V11H5zM9 3h2v8H9zM13 0h2v11h-2z" fill="currentColor" />
      </svg>
      <svg width="15" height="11" viewBox="0 0 15 11" aria-hidden="true">
        <path
          d="M7.5 10.5 0 3.2A10.6 10.6 0 0 1 7.5 0 10.6 10.6 0 0 1 15 3.2Z"
          fill="currentColor"
        />
      </svg>
      <svg width="24" height="11" viewBox="0 0 24 11" aria-hidden="true">
        <rect x="0.6" y="0.6" width="19" height="9.8" rx="2.6" fill="none" stroke="currentColor" stroke-width="1.1" opacity="0.5" />
        <rect x="2.2" y="2.2" width="13" height="6.6" rx="1.4" fill="currentColor" />
        <path d="M21.4 3.9v3.2a2 2 0 0 0 0-3.2Z" fill="currentColor" opacity="0.5" />
      </svg>
    </div>
  </div>
</template>

<style scoped>
.statusbar {
  position: absolute;
  inset: 0 0 auto 0;
  z-index: 60;
  height: var(--dev-status);
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 var(--sp-l);
  color: var(--c-on-background);
  pointer-events: none;
}

/* 首页顶部渐变为天空蓝，其上仍用深色图标；此类留给未来的深底页面 */
.statusbar--on-dark {
  color: #fff;
}

.statusbar__time {
  font-size: 11px;
  line-height: 11px;
}

.statusbar__right {
  display: flex;
  align-items: center;
  gap: 4px;
}
</style>
