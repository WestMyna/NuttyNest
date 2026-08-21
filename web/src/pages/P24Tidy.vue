<script setup lang="ts">
/**
 * P-24 整理首页（整理 Tab 的落地页）。线框见 docs/UI_DESIGN.md §7 P-24。
 *
 * - 落地页只做汇总与分发，没有多选也没有批量操作栏。
 * - 顶部导语用 mock/trend 的 picks（PRD F3-01 那份清单），与 P-01 建议卡、P-17 同口径。
 * - 两个分区都是 §5.4 的 2 列 152dp 功能卡，副标题取各功能页自己的汇总。
 */
import { computed } from 'vue'
import AppScaffold from '@/components/shell/AppScaffold.vue'
import TopBar from '@/components/nav/TopBar.vue'
import LargeTitle from '@/components/nav/LargeTitle.vue'
import BottomNav from '@/components/nav/BottomNav.vue'
import PageIntro from '@/components/biz/PageIntro.vue'
import SuggestCard from '@/components/biz/SuggestCard.vue'
import FeatureCard from '@/components/biz/FeatureCard.vue'
import { useI18n } from '@/i18n'
import { useScreenNav } from '@/composables/useScreenNav'
import { useTabNav } from '@/composables/useTabNav'
import { bigFiles, downloadItems, emptyDirs, emptyFiles } from '@/mock/files'
import { allApps, apks, appTotal, hibernatingApps } from '@/mock/apps'
import { DUP_SAVABLE, DUP_TOTAL_GROUPS, SIMILAR_TOTAL_GROUPS } from '@/mock/duplicates'
import { picks } from '@/mock/trend'

const { t, tp, formatSize } = useI18n()
const { go } = useScreenNav()
const { goTab } = useTabNav()

const sum = (list: number[]) => list.reduce((s, n) => s + n, 0)

const tidyableBytes = sum(picks.map((p) => p.bytes))
const bigFileBytes = sum(bigFiles.map((f) => f.bytes))
const downloadBytes = sum(downloadItems.map((d) => d.bytes))
const apkBytes = sum(apks.map((a) => a.bytes))
// 冬眠伙伴只统计应用与数据，碎屑归 P-19 的「碎屑」口径
const hibernateBytes = sum(hibernatingApps.map((a) => a.appBytes + a.dataBytes))
const appUsageBytes = sum(allApps.map(appTotal))
const emptyCount = emptyFiles.length + emptyDirs.length

const mainFeatures = computed(() => [
  {
    id: 'P-05',
    illus: 'il_func_bigfile',
    title: t('tidy_bigfile_title'),
    sub: `${tp('common_items', bigFiles.length)} · ${formatSize(bigFileBytes)}`,
  },
  {
    id: 'P-12',
    illus: 'il_func_duplicate_v2',
    title: t('tidy_dup_title'),
    sub: `${tp('common_items', DUP_TOTAL_GROUPS)} · ${formatSize(DUP_SAVABLE)}`,
  },
  {
    id: 'P-13',
    illus: 'il_func_similar',
    title: t('tidy_similar_title'),
    sub: tp('tidy_similar_summary', SIMILAR_TOTAL_GROUPS),
  },
  {
    id: 'P-15',
    illus: 'il_func_download',
    title: t('tidy_download_title'),
    sub: `${tp('common_items', downloadItems.length)} · ${formatSize(downloadBytes)}`,
  },
])

const moreFeatures = computed(() => [
  {
    id: 'P-10',
    illus: 'il_func_apk',
    title: t('tidy_apk_title'),
    sub: `${tp('common_items', apks.length)} · ${formatSize(apkBytes)}`,
  },
  {
    id: 'P-11',
    illus: 'il_func_hibernate',
    title: t('tidy_hibernate_title'),
    sub: `${tp('common_apps', hibernatingApps.length)} · ${formatSize(hibernateBytes)}`,
  },
  // 空壳松果几乎不占空间，只报项数，不报 0 B
  {
    id: 'P-14',
    illus: 'il_func_empty',
    title: t('tidy_empty_title'),
    sub: tp('common_items', emptyCount),
  },
  {
    id: 'P-19',
    illus: 'il_func_appusage',
    title: t('tidy_appusage_title'),
    sub: `${tp('common_apps', allApps.length)} · ${formatSize(appUsageBytes)}`,
  },
])
</script>

<template>
  <AppScaffold overlay-top>
    <template #topBar="{ collapsed, scrollToTop }">
      <TopBar overlay large :collapsed="collapsed" :title="t('nav_tidy')" @title-click="scrollToTop" />
    </template>

    <LargeTitle :title="t('nav_tidy')" />

    <PageIntro
      class="thome__intro"
      illus="il_func_delete_v2"
      :size="56"
      :title="t('tidy_home_summary', formatSize(tidyableBytes))"
      :sub="tp('tidy_home_summary_sub', picks.length)"
    />

    <SuggestCard
      class="thome__suggest"
      illus="il_func_apk_opened_v3"
      :title="t('nest_suggest_apk_title')"
      :desc="t('nest_suggest_apk_desc')"
      :primary-text="t('nest_suggest_accept')"
      :secondary-text="t('nest_suggest_review')"
      @primary="go('P-10')"
      @secondary="go('P-10')"
    />

    <section class="sec">
      <header class="sec__head">
        <h2 class="t-h2">{{ t('tidy_home_sec_main') }}</h2>
      </header>
      <div class="grid">
        <FeatureCard
          v-for="f in mainFeatures"
          :key="f.id"
          :illus="f.illus"
          :title="f.title"
          :sub="f.sub"
          @click="go(f.id)"
        />
      </div>
    </section>

    <section class="sec">
      <header class="sec__head">
        <h2 class="t-h2">{{ t('tidy_home_sec_more') }}</h2>
      </header>
      <div class="grid">
        <FeatureCard
          v-for="f in moreFeatures"
          :key="f.id"
          :illus="f.illus"
          :title="f.title"
          :sub="f.sub"
          @click="go(f.id)"
        />
      </div>
    </section>

    <template #bottomNav>
      <BottomNav active="tidy" @change="goTab" />
    </template>
  </AppScaffold>
</template>

<style scoped>
/* 导语紧跟大标题，8dp 的间距由 LargeTitle 下沿给，这里不再叠一层，
   否则同为落地页的 P-25 / P-26 是 8dp、这一页是 16dp */
.thome__intro {
  padding-top: 0;
}

/* §5.1 页面左右统一 16dp */
.thome__suggest {
  margin: 0 var(--sp-l) var(--sp-xl);
}

.sec {
  padding-bottom: var(--sp-xl);
}

.sec__head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 var(--sp-l) var(--sp-m);
}
.sec__head h2 {
  color: var(--c-on-background);
}

/* §5.4 功能卡 2 列，列间距 12dp，卡宽 (屏宽 - 16*2 - 12) / 2，由 1fr 算出 */
.grid {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: var(--sp-m);
  padding: 0 var(--sp-l);
}
</style>
