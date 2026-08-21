<script setup lang="ts">
/**
 * P-25 储藏室首页（储藏室 Tab 的落地页）。线框见 docs/UI_DESIGN.md §7 P-25。
 *
 * - 顶部搜索位是按钮不是输入框，点击整屏推入 P-08，键盘在那边才弹，
 *   这样落地页不会被 IME 顶起。
 * - 六张分类卡按占用从大到小固定排列，数值取 mock/storage 的 categoryStats，
 *   压缩包用 mock/files 的 archives，与 P-04 / P-20 同口径。
 */
import { computed } from 'vue'
import AppScaffold from '@/components/shell/AppScaffold.vue'
import TopBar from '@/components/nav/TopBar.vue'
import LargeTitle from '@/components/nav/LargeTitle.vue'
import BottomNav from '@/components/nav/BottomNav.vue'
import FeatureCard from '@/components/biz/FeatureCard.vue'
import NutCard from '@/components/base/NutCard.vue'
import NutListItem from '@/components/base/NutListItem.vue'
import NutIcon from '@/components/asset/NutIcon.vue'
import { useI18n } from '@/i18n'
import { useScreenNav } from '@/composables/useScreenNav'
import { useTabNav } from '@/composables/useTabNav'
import { categoryStats } from '@/mock/storage'
import { archives } from '@/mock/files'
import type { CategoryKey } from '@/mock/types'

const { t, tp, formatSize } = useI18n()
const { go } = useScreenNav()
const { goTab } = useTabNav()

const ILLUS: Partial<Record<CategoryKey, string>> = {
  image: 'il_func_image',
  video: 'il_func_video',
  audio: 'il_func_audio',
  doc: 'il_func_doc',
  archive: 'il_func_archive',
  apk: 'il_func_apk',
}

const archiveBytes = archives.reduce((s, a) => s + a.bytes, 0)

/** 分类卡按线框顺序：图片 / 视频 / 音频 / 文档 / 压缩包 / 安装包 */
const categories = computed(() => {
  const stat = (key: CategoryKey) => categoryStats.find((c) => c.key === key)
  const rows: { key: CategoryKey; count: number; bytes: number }[] = [
    'image',
    'video',
    'audio',
    'doc',
  ].map((key) => {
    const s = stat(key as CategoryKey)
    return { key: key as CategoryKey, count: s?.count ?? 0, bytes: s?.bytes ?? 0 }
  })
  rows.push({ key: 'archive', count: archives.length, bytes: archiveBytes })
  const apk = stat('apk')
  rows.push({ key: 'apk', count: apk?.count ?? 0, bytes: apk?.bytes ?? 0 })

  // 副标题把占用放前面：卡内文字只有 120dp，英文「12,483 items」会把后半截挤掉，
  // 而分类卡上最该看清的是占用
  return rows.map((r) => ({
    ...r,
    illus: ILLUS[r.key] ?? 'il_func_pantry',
    title: t(`cat_${r.key}`),
    sub: `${formatSize(r.bytes)} · ${tp('common_items', r.count)}`,
  }))
})
</script>

<template>
  <AppScaffold overlay-top>
    <template #topBar="{ collapsed, scrollToTop }">
      <TopBar overlay large :collapsed="collapsed" :title="t('nav_pantry')" @title-click="scrollToTop" />
    </template>

    <LargeTitle :title="t('nav_pantry')" />

    <div class="phome__searchbox">
      <button class="phome__search" @click="go('P-08')">
        <NutIcon name="ic_search" :size="20" />
        <span class="t-t2">{{ t('pantry_search_hint') }}</span>
      </button>
    </div>

    <section class="sec">
      <header class="sec__head">
        <h2 class="t-h2">{{ t('pantry_home_sec_type') }}</h2>
      </header>
      <div class="grid">
        <FeatureCard
          v-for="c in categories"
          :key="c.key"
          :illus="c.illus"
          :title="c.title"
          :sub="c.sub"
          @click="go('P-06')"
        />
      </div>
    </section>

    <section class="sec">
      <header class="sec__head">
        <h2 class="t-h2">{{ t('pantry_home_sec_other') }}</h2>
      </header>
      <NutCard variant="group" class="phome__list">
        <NutListItem height="single" show-chevron @open="go('P-07')">
          <template #leading>
            <span class="phome__tile"><NutIcon name="ic_folder" :size="24" /></span>
          </template>
          <template #title>{{ t('pantry_home_browse') }}</template>
          <template #subtitle>{{ t('common_internal_storage') }}</template>
        </NutListItem>
        <NutListItem height="single" show-chevron @open="go('P-20')">
          <template #leading>
            <span class="phome__tile"><NutIcon name="ic_cat_archive" :size="24" /></span>
          </template>
          <template #title>{{ t('pantry_home_archive') }}</template>
        </NutListItem>
      </NutCard>
    </section>

    <template #bottomNav>
      <BottomNav active="pantry" @change="goTab" />
    </template>
  </AppScaffold>
</template>

<style scoped>
/* 16dp 边距由外层容器给：button 的 width:auto 是按内容收缩的，
   自己撑不满一行，只能靠外面这层 padding（§5.4） */
.phome__searchbox {
  padding: 0 var(--sp-l) var(--sp-l);
}

/* §7 P-25：搜索位与 P-08 的输入框同规格（44dp radius-full surfaceVariant），只是不可输入 */
.phome__search {
  display: flex;
  align-items: center;
  gap: var(--sp-s);
  width: 100%;
  height: 44px;
  padding: 0 var(--sp-m);
  border-radius: var(--r-full);
  background: var(--c-surface-variant);
  color: var(--c-on-surface-variant);
  transition: transform var(--mo-micro);
}
.phome__search:active {
  transform: scale(0.99);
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

/* §5.4 分类卡 2 列，卡宽 (屏宽 - 16*2 - 12) / 2，由 1fr 算出 */
.grid {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: var(--sp-m);
  padding: 0 var(--sp-l);
}

.phome__list {
  margin: 0 var(--sp-l);
}

/* 柔和同色系 tile 图标，与 P-04 / P-09 一致 */
.phome__tile {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 40px;
  height: 40px;
  border-radius: var(--r-m);
  background: color-mix(in srgb, var(--c-secondary) 14%, transparent);
  color: var(--c-secondary);
}
</style>
