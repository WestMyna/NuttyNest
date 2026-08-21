<script setup lang="ts">
/**
 * P-18 存储趋势。
 *
 * 推导说明：UI_DESIGN §7 没有给这一屏的线框，布局依据 PRD 的 F3-02 存储空间趋势
 * 推导，图表用 §6.3 已定义的品牌化画法（平滑曲线 + 面积渐变，不用尖锐折线）。
 * Android 端参考时请注意这不是文档原文规范。
 *
 * - 区间 Chip：近 7 天 / 近 30 天 / 近 90 天。
 * - 环比变化用「多存了 / 少存了」而不是箭头加百分比，保持拟物化话术。
 * - 预测满仓天数是这屏的差异点，但措辞不制造焦虑，不用感叹号。
 *
 * 两种形态，用 ?v= 切换（§6.12）：
 *   filled 有历史数据
 *   empty  新设备/记账不足 3 天：il_func_trend + breathe，还没有真实趋势可画
 */
import { computed, ref } from 'vue'
import AppScaffold from '@/components/shell/AppScaffold.vue'
import TopBar from '@/components/nav/TopBar.vue'
import BottomNav from '@/components/nav/BottomNav.vue'
import NutCard from '@/components/base/NutCard.vue'
import NutIllus from '@/components/asset/NutIllus.vue'
import NutIcon from '@/components/asset/NutIcon.vue'
import NutEmpty from '@/components/base/NutEmpty.vue'
import TrendChart from '@/components/chart/TrendChart.vue'
import ChipRow from '@/components/biz/ChipRow.vue'
import SectionHeader from '@/components/biz/SectionHeader.vue'
import { useI18n } from '@/i18n'
import { useScreenNav } from '@/composables/useScreenNav'
import { useVariant } from '@/composables/useVariant'
import { fastestGrowing, FORECAST_DAYS, trendRanges, WEEK_DELTA } from '@/mock/trend'

const { t, formatSize } = useI18n()
const { back } = useScreenNav()

const variant = useVariant('filled')
const isEmpty = computed(() => variant.value === 'empty')

const range = ref<'week' | 'month' | 'quarter'>('week')
const rangeOptions = computed(() =>
  trendRanges.map((r) => ({ key: r.key, label: t(r.labelKey) })),
)
const current = computed(() => trendRanges.find((r) => r.key === range.value)!)
</script>

<template>
  <AppScaffold>
    <template #topBar>
      <TopBar back :title="t('burrow_trend_title')" @back="back()" />
    </template>

    <NutEmpty
      v-if="isEmpty"
      illus="il_func_trend"
      anim="breathe"
      :title="t('burrow_trend_empty_title')"
      :desc="t('burrow_trend_empty_desc')"
    />

    <template v-else>
      <ChipRow
        :model-value="range"
        :options="rangeOptions"
        class="trd__chips"
        @update:model-value="range = $event as typeof range"
      />

      <NutCard roomy class="trd__card">
        <div class="trd__delta">
          <NutIllus name="il_func_trend" :size="40" />
          <span class="t-t1">{{ t('burrow_trend_delta_up', formatSize(WEEK_DELTA)) }}</span>
        </div>
        <TrendChart :key="range" :points="current.points" :labels="current.labels" />
      </NutCard>

      <div class="trd__forecast">
        <NutIcon name="ic_info" :size="20" />
        <span class="t-t2">{{ t('burrow_trend_forecast', FORECAST_DAYS) }}</span>
      </div>

      <div class="grp">
        <SectionHeader :title="t('burrow_trend_grower')" />
        <NutCard variant="group" class="grp__card">
          <div v-for="g in fastestGrowing" :key="g.key" class="grow">
            <span class="grow__tile" :style="{ '--tile': `var(--cat-${g.key})` }">
              <NutIcon :name="`ic_cat_${g.key}`" :size="24" />
            </span>
            <span class="grow__name t-t1 ellipsis">{{ t(`cat_${g.key}`) }}</span>
            <span class="grow__delta t-t2 num num--semi">+{{ formatSize(g.delta) }}</span>
          </div>
        </NutCard>
      </div>
    </template>

    <template #bottomNav>
      <BottomNav active="burrow" />
    </template>
  </AppScaffold>
</template>

<style scoped>
.trd__chips {
  padding-bottom: var(--sp-l);
}

.trd__card {
  margin: 0 var(--sp-l);
  display: flex;
  flex-direction: column;
  gap: var(--sp-l);
}

.trd__delta {
  display: flex;
  align-items: center;
  gap: var(--sp-s);
  color: var(--c-on-surface);
}

.trd__forecast {
  display: flex;
  align-items: center;
  gap: var(--sp-s);
  margin: var(--sp-l) var(--sp-l) var(--sp-xl);
  padding: var(--sp-m);
  border-radius: var(--r-m);
  background: var(--c-tertiary-container);
  color: var(--c-on-tertiary-container);
}
.trd__forecast span {
  flex: 1;
  min-width: 0;
}

/* 与 P-10 / P-11 / P-15 / P-17 同构的分组列表，分组之间留 16dp */
.grp {
  padding-bottom: var(--sp-l);
}

.grp__card {
  margin: 0 var(--sp-l);
}

.grow {
  position: relative;
  display: flex;
  align-items: center;
  gap: var(--sp-m);
  min-height: 56px;
  padding: 0 var(--sp-l);
}
.grow + .grow::before {
  content: '';
  position: absolute;
  top: 0;
  left: var(--sp-l);
  right: var(--sp-l);
  height: 1px;
  background: var(--c-outline-variant);
}

/* 现代化：与 P-04 一致的柔和同色系图标格 */
.grow__tile {
  flex: none;
  display: flex;
  align-items: center;
  justify-content: center;
  width: 40px;
  height: 40px;
  border-radius: var(--r-m);
  background: color-mix(in srgb, var(--tile) 20%, transparent);
  color: var(--tile);
}

.grow__name {
  flex: 1;
  min-width: 0;
  color: var(--c-on-surface);
}

.grow__delta {
  flex: none;
  color: var(--c-primary);
}
</style>
