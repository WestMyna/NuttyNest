<script setup lang="ts">
/**
 * P-01 小窝首页。线框见 docs/UI_DESIGN.md §7 P-01。
 *
 * - 顶部渐变高度 280dp，SkyBlueLight → CreamBase，模拟参考图的天空/地面分段，
 *   §10.3 要求渐变延伸至状态栏后方，因此这一屏 insetTop = false。
 * - 问候语随时间变化。
 * - 功能卡数量随版本增长，最多展示 6 个 + 全部功能入口。
 */
import { computed } from 'vue'
import AppScaffold from '@/components/shell/AppScaffold.vue'
import TopBar from '@/components/nav/TopBar.vue'
import BottomNav from '@/components/nav/BottomNav.vue'
import GranaryRing from '@/components/chart/GranaryRing.vue'
import NutButton from '@/components/base/NutButton.vue'
import SuggestCard from '@/components/biz/SuggestCard.vue'
import FeatureCard from '@/components/biz/FeatureCard.vue'
import NutIcon from '@/components/asset/NutIcon.vue'
import { useI18n } from '@/i18n'
import { useScreenNav } from '@/composables/useScreenNav'
import { ringSegments, TOTAL_BYTES } from '@/mock/storage'
import { DUP_SAVABLE, DUP_TOTAL_GROUPS, SIMILAR_TOTAL_GROUPS } from '@/mock/duplicates'
import { bigFiles } from '@/mock/files'
import { hibernatingApps } from '@/mock/apps'
import { GB } from '@/mock/types'

const { t, tp, formatSize } = useI18n()
const { go } = useScreenNav()

/**
 * 折叠头联动：0→120dp 之间，hero 大环 scale+fade 退场，
 * 顶栏迷你环在后半程淡入接手（与 collapseAt=120 对齐）。
 */
const COLLAPSE = 120
const clamp01 = (v: number) => Math.min(1, Math.max(0, v))
function heroRingStyle(offset: number) {
  const p = clamp01(offset / COLLAPSE)
  return {
    opacity: String(1 - p),
    transform: `scale(${1 - 0.16 * p}) translateY(${-p * 10}px)`,
    pointerEvents: p >= 1 ? 'none' : 'auto',
  } as const
}
function miniRingStyle(offset: number) {
  const a = clamp01((offset / COLLAPSE - 0.45) / 0.55)
  return {
    opacity: String(a),
    transform: `scale(${0.72 + 0.28 * a})`,
    pointerEvents: a > 0.6 ? 'auto' : 'none',
  } as const
}

const greeting = computed(() => {
  const h = new Date().getHours()
  if (h < 11) return t('nest_greeting_morning')
  if (h < 18) return t('nest_greeting_afternoon')
  if (h < 23) return t('nest_greeting_evening')
  return t('nest_greeting_night')
})

const bigFileBytes = bigFiles.reduce((s, f) => s + f.bytes, 0)
const hibernateBytes = hibernatingApps.reduce((s, a) => s + a.appBytes + a.dataBytes, 0)

const features = computed(() => [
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
    id: 'P-11',
    illus: 'il_func_hibernate',
    title: t('tidy_hibernate_title'),
    sub: `${tp('common_apps', hibernatingApps.length)} · ${formatSize(hibernateBytes)}`,
  },
  {
    id: 'P-10',
    illus: 'il_func_apk',
    title: t('tidy_apk_title'),
    sub: `${tp('common_items', 12)} · ${formatSize(3.4 * GB)}`,
  },
  {
    id: 'P-15',
    illus: 'il_func_download',
    title: t('tidy_download_title'),
    sub: `${tp('common_items', 14)} · ${formatSize(2.3 * GB)}`,
  },
])
</script>

<template>
  <AppScaffold :inset-top="false" overlay-top :collapse-at="120">
    <!--
      §6.6 首页的顶栏是浮层：渐变要一直铺到状态栏后方，所以栏本身初始全透明、不挡点击，
      等问候语滚过去（120dp）之后才补上底色与标题。
    -->
    <template #topBar="{ collapsed, offset, scrollToTop }">
      <TopBar
        overlay
        large
        :collapsed="collapsed"
        :title="t('nav_nest')"
        @title-click="scrollToTop"
      >
        <template #actions>
          <!-- 折叠后接手大环的迷你环，点它进存储分析 -->
          <button
            class="hero__mini"
            :style="miniRingStyle(offset)"
            :aria-label="t('nav_nest')"
            @click="go('P-04')"
          >
            <GranaryRing
              mini
              :segments="ringSegments"
              :total-bytes="TOTAL_BYTES"
              :size="28"
              :stroke="5"
            />
          </button>
        </template>
      </TopBar>
    </template>

    <!-- 顶部 280dp 渐变，延伸到状态栏后方 -->
    <template #default="{ offset }">
    <div class="hero">
      <div class="hero__greet">
        <h2 class="t-h2">{{ greeting }}</h2>
        <p class="t-t2 fg-muted">{{ t('nest_greeting_sub') }}</p>
      </div>
      <button
        class="hero__ring"
        :style="heroRingStyle(offset)"
        :aria-label="t('nest_granary_room_left')"
        @click="go('P-04')"
      >
        <GranaryRing :segments="ringSegments" :total-bytes="TOTAL_BYTES" />
      </button>
      <NutButton nut class="hero__scan" @click="go('P-02')">{{ t('nest_scan_button') }}</NutButton>
    </div>

    <section class="sec">
      <header class="sec__head">
        <h2 class="t-h2">{{ t('nest_suggest_title') }}</h2>
        <button class="sec__more t-c1 tap44" @click="go('P-17')">
          {{ t('nest_suggest_more') }}
          <NutIcon name="ic_chevron_right" :size="14" />
        </button>
      </header>
      <SuggestCard
        class="sec__card"
        illus="il_func_suggest_v2"
        :title="t('nest_suggest_apk_title')"
        :desc="t('nest_suggest_apk_desc')"
        :primary-text="t('nest_suggest_accept')"
        :secondary-text="t('nest_suggest_review')"
        @secondary="go('P-10')"
      />
    </section>

    <section class="sec">
      <header class="sec__head">
        <h2 class="t-h2">{{ t('nest_entry_title') }}</h2>
      </header>
      <div class="grid">
        <FeatureCard
          v-for="f in features"
          :key="f.id"
          :illus="f.illus"
          :title="f.title"
          :sub="f.sub"
          @click="go(f.id)"
        />
      </div>
    </section>
    </template>

    <template #bottomNav>
      <BottomNav active="nest" />
    </template>
  </AppScaffold>
</template>

<style scoped>
.hero {
  position: relative;
  min-height: 280px;
  padding: calc(var(--dev-status) + var(--sp-m)) var(--sp-l) var(--sp-xl);
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: var(--sp-l);
  background: linear-gradient(180deg, var(--b-sky-blue-light) 0%, var(--b-cream-base) 78%);
}
/* 渐变顶随 background 一起抬亮（旧值 #26343D 是配 #1F1712 调的，现在会显脏） */
[data-theme='dark'] .hero {
  background: linear-gradient(180deg, #354650 0%, var(--c-background) 78%);
}

.hero__greet {
  align-self: stretch;
}
.hero__greet h2 {
  color: var(--c-on-background);
}

/* 大环现在是可点区（进存储分析），去掉按钮默认样式，只保留联动 transform */
.hero__ring {
  margin-top: var(--sp-s);
  display: block;
  background: none;
  border: 0;
  padding: 0;
  cursor: pointer;
  transform-origin: center top;
  will-change: transform, opacity;
}

/* 顶栏迷你环：默认透明，滚动到后半程淡入 */
.hero__mini {
  display: grid;
  place-items: center;
  width: 44px;
  height: 44px;
  background: none;
  border: 0;
  padding: 0;
  cursor: pointer;
  transform-origin: center;
  will-change: transform, opacity;
}

.hero__scan {
  margin-top: var(--sp-xs);
}

.sec {
  padding-bottom: var(--sp-xl);
}

/* §5.1 页面左右统一 16dp。建议卡之前漏了这一层，整张卡贴着屏幕边缘 */
.sec__card {
  margin: 0 var(--sp-l);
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

.sec__more {
  display: flex;
  align-items: center;
  gap: 2px;
  color: var(--c-primary);
  font-weight: 600;
}

/* §5.4 首页功能卡片 2 列，列间距 12dp，左右边距 16dp。
   列宽用 1fr 而不是写死数值：写死就得靠居中收口，多出来的几 dp 会摊到两侧，
   卡片区看着比上方的建议卡窄一圈。 */
.grid {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: var(--sp-m);
  padding: 0 var(--sp-l);
}

/* §11 小屏（< 360dp）功能卡片高度降至 116dp，这里作为规格备注保留 */
</style>
