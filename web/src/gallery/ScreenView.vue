<script setup lang="ts">
/**
 * 单屏交互态。左侧 1:1 设备框，右侧是这一屏的规格信息，
 * 包含页面归属、底部导航 Tab、状态变体切换与推导声明。
 */
import { computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import DeviceFrame from '@/components/shell/DeviceFrame.vue'
import { findScreen, screens } from '@/pages/registry'
import { useSpecStore } from '@/stores/spec'
import { IS_BARE } from '@/stores/urlFlag'

const props = defineProps<{ id: string }>()

const route = useRoute()
const router = useRouter()
const spec = useSpecStore()

const meta = computed(() => findScreen(props.id))
const activeVariant = computed(() => (route.query.v as string | undefined) ?? meta.value?.variants?.[0]?.key)

const index = computed(() => screens.findIndex((s) => s.id === meta.value?.id))
const prev = computed(() => screens[index.value - 1])
const next = computed(() => screens[index.value + 1])

function setVariant(key: string) {
  router.replace({ query: { ...route.query, v: key } })
}

const tabNames: Record<string, string> = {
  nest: '小窝',
  tidy: '整理',
  pantry: '储藏室',
  burrow: '松鼠洞',
}
</script>

<template>
  <!-- 裸屏模式：只留 360×800 视口，供截图脚本逐像素比对 -->
  <div v-if="meta && IS_BARE" class="bare">
    <component :is="meta.component" />
  </div>

  <div v-else-if="meta" class="sv">
    <DeviceFrame :key="`${meta.id}-${activeVariant}`">
      <component :is="meta.component" />
    </DeviceFrame>

    <aside class="sv__side">
      <h1 class="sv__title">{{ meta.id }} {{ meta.name }}</h1>
      <p class="sv__en">{{ meta.nameEn }}</p>

      <dl class="sv__facts">
        <div>
          <dt>版本</dt>
          <dd>{{ meta.version }}</dd>
        </div>
        <div>
          <dt>导航归属</dt>
          <dd>{{ meta.tab ? tabNames[meta.tab] : '全局页，无 Tab' }}</dd>
        </div>
        <div>
          <dt>画布</dt>
          <dd>360 × 800 dp（1dp = 1px）</dd>
        </div>
      </dl>

      <div v-if="meta.variants" class="sv__variants">
        <span class="sv__label">状态</span>
        <div class="sv__vbtns">
          <button
            v-for="v in meta.variants"
            :key="v.key"
            :class="{ 'is-on': activeVariant === v.key }"
            @click="setVariant(v.key)"
          >
            {{ v.label }}
          </button>
        </div>
      </div>

      <p v-if="meta.derived" class="sv__derived">
        UI_DESIGN §7 未提供这一屏的线框。布局依据 PRD 对应功能条目与 §6 组件规范推导，
        <b>不是文档原文规范</b>，还原前请与设计确认。
      </p>

      <button class="sv__spec" :class="{ 'is-on': spec.on }" @click="spec.toggle()">
        {{ spec.on ? '关闭标注' : '打开标注' }}
      </button>
      <p class="sv__hint">标注模式会为每个组件叠加虚线框与组件名，可直接量取 dp 值。</p>

      <nav class="sv__nav">
        <RouterLink v-if="prev" :to="`/p/${prev.id}`">‹ {{ prev.id }}</RouterLink>
        <span v-else />
        <RouterLink v-if="next" :to="`/p/${next.id}`">{{ next.id }} ›</RouterLink>
      </nav>
    </aside>
  </div>

  <p v-else class="sv__missing">没有找到这一屏：{{ id }}</p>
</template>

<style scoped>
.bare {
  position: relative;
  width: var(--dev-w);
  height: var(--dev-h);
  overflow: hidden;
  background: var(--c-background);
  color: var(--c-on-background);
}
/* 与 DeviceFrame 的 .device__content 一致，页面内部的坐标系才不会变 */
.bare > * {
  position: absolute;
  inset: 0;
  display: flex;
  flex-direction: column;
}

.sv {
  display: flex;
  gap: 40px;
  justify-content: center;
  align-items: flex-start;
}

.sv__side {
  width: 300px;
  padding-top: 8px;
}

.sv__title {
  font-size: 18px;
  font-weight: 700;
  color: #3d2b1e;
}

.sv__en {
  margin-top: 2px;
  font-size: 13px;
  color: #8a7663;
}

.sv__facts {
  margin-top: 20px;
  display: flex;
  flex-direction: column;
  gap: 8px;
}
.sv__facts > div {
  display: flex;
  gap: 10px;
  font-size: 13px;
}
.sv__facts dt {
  width: 72px;
  flex: none;
  color: #8a7663;
}
.sv__facts dd {
  color: #3d2b1e;
}

.sv__variants {
  margin-top: 20px;
}

.sv__label {
  display: block;
  margin-bottom: 8px;
  font-size: 13px;
  color: #8a7663;
}

.sv__vbtns {
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
}
.sv__vbtns button {
  height: 30px;
  padding: 0 14px;
  border-radius: 999px;
  border: 1px solid #e4d6c3;
  background: #fff;
  font-size: 12px;
  font-weight: 600;
  color: #7a6551;
}
.sv__vbtns button.is-on {
  background: #f0913f;
  border-color: #f0913f;
  color: #fff;
}

.sv__derived {
  margin-top: 20px;
  padding: 10px 12px;
  border-radius: 10px;
  background: #fdf3e6;
  border: 1px solid #f0d5b0;
  font-size: 12px;
  line-height: 18px;
  color: #7a5a2e;
}
.sv__derived b {
  color: #a94b2c;
}

.sv__spec {
  margin-top: 24px;
  height: 34px;
  padding: 0 18px;
  border-radius: 999px;
  border: 1px solid #e4d6c3;
  background: #fff;
  font-size: 13px;
  font-weight: 600;
  color: #7a6551;
}
.sv__spec.is-on {
  background: #e05252;
  border-color: #e05252;
  color: #fff;
}

.sv__hint {
  margin-top: 8px;
  font-size: 12px;
  line-height: 18px;
  color: #8a7663;
}

.sv__nav {
  display: flex;
  justify-content: space-between;
  margin-top: 32px;
  font-size: 13px;
  font-weight: 600;
  color: #8b5e3c;
}

.sv__missing {
  text-align: center;
  color: #8a7663;
}
</style>
