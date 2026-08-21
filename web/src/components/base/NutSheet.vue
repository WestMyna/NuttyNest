<script setup lang="ts">
/**
 * §6.11 底部弹层。
 * 顶角 radius-xl，顶部 4×32dp 拖拽条（色 outline）。
 * 用于：更多操作菜单、排序选择、文件详情、解压选项。
 * §9.1：280ms 升起 / 220ms 落下。
 */
withDefaults(defineProps<{ open?: boolean; title?: string }>(), { open: true })

const emit = defineEmits<{ close: [] }>()
</script>

<template>
  <Transition name="sheet-layer">
    <div v-if="open" class="sheet-layer">
      <div class="sheet-scrim" @click="emit('close')" />
      <div class="sheet" role="dialog" aria-modal="true" data-spec="NutSheet">
        <div class="sheet__grab" aria-hidden="true" />
        <h2 v-if="title" class="sheet__title t-h2">{{ title }}</h2>
        <div class="sheet__body"><slot /></div>
        <div class="sheet__inset" aria-hidden="true" />
      </div>
    </div>
  </Transition>
</template>

<style scoped>
.sheet-layer {
  position: absolute;
  inset: 0;
  z-index: 80;
  display: flex;
  flex-direction: column;
  justify-content: flex-end;
}

.sheet-scrim {
  position: absolute;
  inset: 0;
  background: var(--c-scrim);
  animation: sheet-fade 280ms both;
}

.sheet {
  position: relative;
  border-radius: var(--r-xl) var(--r-xl) 0 0;
  background: var(--c-surface);
  box-shadow: var(--card-ring);
  padding: var(--sp-s) 0 0;
  animation: sheet-up var(--mo-sheet-in) both;
  max-height: 72dvh;
  display: flex;
  flex-direction: column;
}

.sheet__grab {
  width: 32px;
  height: 4px;
  margin: 0 auto var(--sp-m);
  border-radius: 2px;
  background: var(--c-outline);
  flex: none;
}

.sheet__title {
  padding: 0 var(--sp-l) var(--sp-m);
  color: var(--c-on-surface);
  flex: none;
  display: -webkit-box;
  overflow: hidden;
  -webkit-box-orient: vertical;
  -webkit-line-clamp: 2;
}

.sheet__body {
  overflow-y: auto;
  scrollbar-width: none;
}
.sheet__body::-webkit-scrollbar {
  display: none;
}

/* §10.3 底部弹层内部 padding 让出手势条 */
.sheet__inset {
  height: var(--dev-nav-inset);
  flex: none;
}

@keyframes sheet-fade {
  from {
    opacity: 0;
  }
}
@keyframes sheet-up {
  from {
    transform: translateY(100%);
  }
}

.sheet-layer-leave-active {
  transition: opacity var(--mo-sheet-out);
}
.sheet-layer-leave-active .sheet {
  transition: transform var(--mo-sheet-out), opacity var(--mo-sheet-out);
}
.sheet-layer-leave-to {
  opacity: 0;
}
.sheet-layer-leave-to .sheet {
  opacity: 0;
  transform: translateY(100%);
}
</style>
