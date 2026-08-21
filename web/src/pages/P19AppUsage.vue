<script setup lang="ts">
/**
 * P-19 App 占用分析。
 *
 * 推导说明：UI_DESIGN §7 没有给这一屏的线框，布局依据 PRD 的 F3-03 App 占用分析
 * 推导，环形图沿用 §6.3 的画法（2dp 段间隙、圆头端点）。
 * Android 端参考时请注意这不是文档原文规范。
 *
 * - 顶部环形图拆「应用本身 / 存下来的东西 / 碎屑」三段，用品牌色而非分类色，
 *   因为这三者不是文件分类，避免与 §3.3 的色义冲突。
 * - 每个应用一行堆叠条，一眼看出谁的碎屑最多。
 * - 「扫掉碎屑」只能跳系统设置（PRD 已说明无法直接清理他人缓存），
 *   因此按钮文案是「去系统里看看」而不是承诺清理。
 *
 * 两种形态，用 ?v= 切换（§6.12）：
 *   filled 数出来了
 *   empty  一个应用都没读到：il_empty_folder + breathe，环形图与底部按钮一并撤掉
 */
import { computed } from 'vue'
import AppScaffold from '@/components/shell/AppScaffold.vue'
import TopBar from '@/components/nav/TopBar.vue'
import BottomNav from '@/components/nav/BottomNav.vue'
import PageIntro from '@/components/biz/PageIntro.vue'
import NutCard from '@/components/base/NutCard.vue'
import NutThumb from '@/components/biz/NutThumb.vue'
import DonutChart from '@/components/chart/DonutChart.vue'
import StackedBar from '@/components/chart/StackedBar.vue'
import BottomPrimaryAction from '@/components/biz/BottomPrimaryAction.vue'
import NutEmpty from '@/components/base/NutEmpty.vue'
import { useI18n } from '@/i18n'
import { useScreenNav } from '@/composables/useScreenNav'
import { useVariant } from '@/composables/useVariant'
import { allApps, appTotal } from '@/mock/apps'

const { t, formatSize, formatSizeParts } = useI18n()
const { back } = useScreenNav()
const variant = useVariant('filled')
const isEmpty = computed(() => variant.value === 'empty')

const totals = computed(() => ({
  app: allApps.reduce((s, a) => s + a.appBytes, 0),
  data: allApps.reduce((s, a) => s + a.dataBytes, 0),
  cache: allApps.reduce((s, a) => s + a.cacheBytes, 0),
}))

const grandTotal = computed(() => totals.value.app + totals.value.data + totals.value.cache)
const headline = computed(() => formatSizeParts(grandTotal.value))

const donut = computed(() => [
  { key: 'app', color: 'var(--b-pine-brown)', value: totals.value.app },
  { key: 'data', color: 'var(--b-nut-orange)', value: totals.value.data },
  { key: 'cache', color: 'var(--b-honey-yellow)', value: totals.value.cache },
])

const legend = [
  { key: 'app', labelKey: 'tidy_appusage_app', color: 'var(--b-pine-brown)' },
  { key: 'data', labelKey: 'tidy_appusage_data', color: 'var(--b-nut-orange)' },
  { key: 'cache', labelKey: 'tidy_appusage_cache', color: 'var(--b-honey-yellow)' },
] as const

const ranked = computed(() => [...allApps].sort((a, b) => appTotal(b) - appTotal(a)))
</script>

<template>
  <AppScaffold>
    <template #topBar>
      <TopBar back :title="t('tidy_appusage_title')" @back="back()" />
    </template>

    <NutEmpty
      v-if="isEmpty"
      illus="il_empty_folder"
      anim="breathe"
      :title="t('tidy_appusage_empty_title')"
      :desc="t('tidy_appusage_empty_desc')"
    />

    <template v-else>
      <PageIntro
        illus="il_func_appusage"
        :title="t('tidy_appusage_summary', allApps.length, formatSize(grandTotal))"
        :size="56"
      />

      <NutCard roomy class="usage__card">
        <DonutChart :segments="donut" :size="120" :stroke="16">
          <span class="t-h2 num">{{ headline.value }}</span>
          <span class="t-c1 fg-muted num num--semi">{{ headline.unit }}</span>
        </DonutChart>
        <ul class="usage__legend">
          <li v-for="l in legend" :key="l.key" class="t-c1">
            <i :style="{ background: l.color }" />
            <span class="ellipsis">{{ t(l.labelKey) }}</span>
            <b class="num num--semi">{{ formatSize(totals[l.key]) }}</b>
          </li>
        </ul>
      </NutCard>

      <NutCard variant="group" class="usage__list">
        <div v-for="a in ranked" :key="a.id" class="urow">
          <NutThumb :size="40" :hue="a.hue" radius="var(--r-m)" />
          <div class="urow__body">
            <div class="urow__head">
              <span class="t-t1 ellipsis">{{ a.name }}</span>
              <span class="t-t2 num num--semi">{{ formatSize(appTotal(a)) }}</span>
            </div>
            <StackedBar
              :segments="[
                { key: 'app', color: 'var(--b-pine-brown)', bytes: a.appBytes },
                { key: 'data', color: 'var(--b-nut-orange)', bytes: a.dataBytes },
                { key: 'cache', color: 'var(--b-honey-yellow)', bytes: a.cacheBytes },
              ]"
              :total-bytes="appTotal(a)"
              :height="8"
            />
            <div class="urow__cache t-c1 fg-muted">
              {{ t('tidy_appusage_cache') }}
              <span class="num num--semi">{{ formatSize(a.cacheBytes) }}</span>
            </div>
          </div>
        </div>
      </NutCard>
    </template>

    <template #bottom>
      <BottomPrimaryAction v-if="!isEmpty">
        {{ t('tidy_appusage_open_settings') }}
      </BottomPrimaryAction>
    </template>

    <template #bottomNav>
      <BottomNav active="tidy" />
    </template>
  </AppScaffold>
</template>

<style scoped>
.usage__card {
  display: flex;
  align-items: center;
  gap: var(--sp-l);
  margin: 0 var(--sp-l) var(--sp-l);
}

.usage__legend {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: var(--sp-s);
}
.usage__legend li {
  display: flex;
  align-items: center;
  gap: 6px;
  min-width: 0;
}
.usage__legend i {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  flex: none;
}
.usage__legend span {
  flex: 1;
  color: var(--c-on-surface-variant);
}
.usage__legend b {
  flex: none;
  color: var(--c-on-surface);
  font-weight: 600;
}

.usage__list {
  margin: 0 var(--sp-l);
}

.urow {
  position: relative;
  display: flex;
  align-items: center;
  gap: var(--sp-m);
  padding: var(--sp-m) var(--sp-l);
  transition: transform var(--mo-micro), background-color var(--mo-micro);
}
.urow:active {
  transform: scale(0.995);
  background: var(--c-surface-variant);
}
.urow + .urow::before {
  content: '';
  position: absolute;
  top: 0;
  left: var(--sp-l);
  right: var(--sp-l);
  height: 1px;
  background: var(--c-outline-variant);
}

.urow__body {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.urow__head {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  gap: var(--sp-s);
  color: var(--c-on-surface);
}
.urow__head span:last-child {
  flex: none;
}

@media (max-width: 340px) {
  .usage__card {
    flex-direction: column;
  }
  .usage__legend {
    width: 100%;
  }
}
</style>
