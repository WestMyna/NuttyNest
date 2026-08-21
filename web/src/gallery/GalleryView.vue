<script setup lang="ts">
/**
 * 总览页。23 屏按 V1 / V2 / V3 分组平铺，缩放 0.5 展示。
 * 深浅色与中英文是全局开关，切换后所有屏即时生效，
 * 方便在一屏内校验 §12.4 说的「英文平均长 1.4 倍」有没有把哪一屏挤破。
 */
import DeviceFrame from '@/components/shell/DeviceFrame.vue'
import { screensByVersion } from '@/pages/registry'
import { assetCounts } from '@/components/asset/assetUrls'
import { iconNames } from '@/components/asset/iconRegistry'
import { illusNames } from '@/components/asset/illusRegistry'

const versions = [
  { key: 'V1', title: 'V1 · 看得见、管得着', screens: screensByVersion.V1 },
  { key: 'V2', title: 'V2 · 增强清理', screens: screensByVersion.V2 },
  { key: 'V3', title: 'V3 · 差异化', screens: screensByVersion.V3 },
] as const
</script>

<template>
  <div class="gal">
    <p class="gal__note">
      资产进度：图标 {{ assetCounts.icon }} / {{ iconNames.length }}，插画
      {{ assetCounts.illus }} / {{ illusNames.length }}。未就位的走内联 SVG 与带名占位块，
      真图放进 <code>src/assets/</code> 即自动替换。
    </p>

    <section v-for="v in versions" :key="v.key" class="gal__sec">
      <h2 class="gal__title">{{ v.title }}</h2>
      <div class="gal__grid">
        <RouterLink v-for="s in v.screens" :key="s.id" :to="`/p/${s.id}`" class="gal__cell">
          <DeviceFrame
            :scale="0.5"
            :label="`${s.id} ${s.name}`"
            :caption="s.derived ? '推导自 PRD，非文档线框' : undefined"
            :status-on-dark="false"
          >
            <component :is="s.component" />
          </DeviceFrame>
        </RouterLink>
      </div>
    </section>
  </div>
</template>

<style scoped>
.gal {
  max-width: 1240px;
  margin: 0 auto;
}

.gal__note {
  margin-bottom: 28px;
  padding: 10px 14px;
  border-radius: 10px;
  background: #fffdfa;
  border: 1px solid #e4d6c3;
  font-size: 12px;
  line-height: 18px;
  color: #7a6551;
}
.gal__note code {
  font-family: ui-monospace, SFMono-Regular, Menlo, monospace;
  color: #8b5e3c;
}

.gal__sec {
  margin-bottom: 40px;
}

.gal__title {
  margin-bottom: 20px;
  font-size: 15px;
  font-weight: 700;
  color: #3d2b1e;
}

.gal__grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(190px, 1fr));
  gap: 28px 12px;
  justify-items: center;
}

/* 缩略图里禁用页面内部交互，整格是一个跳转链接 */
.gal__cell :deep(.device__screen) {
  pointer-events: none;
}
.gal__cell :deep(.device__screen) {
  transition: box-shadow 160ms ease;
}
.gal__cell:hover :deep(.device__screen) {
  box-shadow:
    0 0 0 8px #2a211a,
    0 0 0 11px #f0913f,
    0 18px 40px rgba(61, 43, 30, 0.28);
}
</style>
