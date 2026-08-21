<script setup lang="ts">
import { useRoute, useRouter } from 'vue-router'
import { computed } from 'vue'
import { useThemeStore } from '@/stores/theme'
import { useLocaleStore } from '@/stores/locale'
import { useSpecStore } from '@/stores/spec'
import { IS_BARE } from '@/stores/urlFlag'

const theme = useThemeStore()
const locale = useLocaleStore()
const spec = useSpecStore()
const route = useRoute()
const router = useRouter()

const isGallery = computed(() => route.name === 'gallery')
</script>

<template>
  <header v-if="!IS_BARE" class="toolbar">
    <div class="toolbar__brand">
      <button v-if="!isGallery" class="toolbar__back" @click="router.push('/')">‹ 全部页面</button>
      <template v-else>
        <strong>NuttyNest</strong>
        <span>松果小窝 · 高保真原型 · 360×800dp</span>
      </template>
    </div>

    <div class="toolbar__actions">
      <button class="tbtn" :class="{ 'tbtn--on': theme.mode === 'dark' }" @click="theme.toggle()">
        {{ theme.mode === 'dark' ? '深色' : '浅色' }}
      </button>
      <button class="tbtn" :class="{ 'tbtn--on': locale.locale === 'en' }" @click="locale.toggle()">
        {{ locale.locale === 'en' ? 'EN' : '中文' }}
      </button>
      <button class="tbtn" :class="{ 'tbtn--on': spec.on }" @click="spec.toggle()">标注</button>
    </div>
  </header>

  <main class="stage" :class="{ 'stage--bare': IS_BARE }">
    <RouterView />
  </main>
</template>

<style scoped>
.toolbar {
  position: sticky;
  top: 0;
  z-index: 100;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  height: 52px;
  padding: 0 20px;
  background: #fffdfa;
  border-bottom: 1px solid #e4d6c3;
}

.toolbar__brand {
  display: flex;
  align-items: baseline;
  gap: 10px;
  min-width: 0;
}
.toolbar__brand strong {
  font-size: 15px;
  color: #3d2b1e;
}
.toolbar__brand span {
  font-size: 12px;
  color: #8a7663;
}

.toolbar__back {
  font-size: 13px;
  font-weight: 600;
  color: #8b5e3c;
}

.toolbar__actions {
  display: flex;
  gap: 8px;
}

.tbtn {
  height: 30px;
  padding: 0 14px;
  border-radius: 999px;
  border: 1px solid #e4d6c3;
  font-size: 12px;
  font-weight: 600;
  color: #7a6551;
  background: #fff;
  transition: all 120ms cubic-bezier(0.4, 0, 0.2, 1);
}
.tbtn:hover {
  border-color: #d4762a;
}
.tbtn--on {
  background: #f0913f;
  border-color: #f0913f;
  color: #fff;
}

.stage {
  padding: 28px 20px 64px;
}

/* 截图比对：视口以外一个像素都不留 */
.stage--bare {
  padding: 0;
}
</style>
