<script setup lang="ts">
/**
 * P-26 松鼠洞首页（松鼠洞 Tab 的落地页）。线框见 docs/UI_DESIGN.md §7 P-26。
 *
 * - 三个分组卡都是 §6.4 的 single 行，右侧当前值 + chevron。
 * - 字体大小 / 外观 / 语言都点开 §6.11 的底部弹层选择；外观与语言在原型里
 *   只有手动两态，真机多一项「跟随系统」（§10.1 / §12.8），词条已经备好。
 * - 字体大小对应 §4.3 三档，选项标签直接用各自倍率渲染。
 * - 设置/关于每行都带前置图标，与「小松的收纳」保持一致（2026 改版）。
 */
import { computed, ref } from 'vue'
import AppScaffold from '@/components/shell/AppScaffold.vue'
import TopBar from '@/components/nav/TopBar.vue'
import LargeTitle from '@/components/nav/LargeTitle.vue'
import BottomNav from '@/components/nav/BottomNav.vue'
import NutCard from '@/components/base/NutCard.vue'
import NutListItem from '@/components/base/NutListItem.vue'
import NutSheet from '@/components/base/NutSheet.vue'
import NutIcon from '@/components/asset/NutIcon.vue'
import { useI18n } from '@/i18n'
import { useScreenNav } from '@/composables/useScreenNav'
import { useTabNav } from '@/composables/useTabNav'
import { useThemeStore } from '@/stores/theme'
import { useLocaleStore } from '@/stores/locale'
import { useFontScaleStore, FONT_LEVELS, type FontLevel } from '@/stores/fontScale'
import { fontScales } from '@/design/tokens'
import { TRASH_TOTAL_BYTES, TRASH_TOTAL_COUNT } from '@/mock/duplicates'
import { WEEK_DELTA } from '@/mock/trend'

/** 关于行右侧的版本号，真机取 BuildConfig.VERSION_NAME */
const APP_VERSION = '1.0.0'

const { t, formatSize, formatCount } = useI18n()
const { go } = useScreenNav()
const { goTab } = useTabNav()
const theme = useThemeStore()
const localeStore = useLocaleStore()
const fontScale = useFontScaleStore()

const sheet = ref<'font' | 'theme' | 'language' | null>(null)

const fontOptions = FONT_LEVELS.map((key) => ({
  key,
  labelKey: `burrow_home_font_${key}`,
  scale: fontScales[key],
}))

const themeOptions = [
  { key: 'light', labelKey: 'burrow_home_theme_light' },
  { key: 'dark', labelKey: 'burrow_home_theme_dark' },
] as const

const localeOptions = [
  { key: 'zh-CN', labelKey: 'burrow_home_language_zh' },
  { key: 'en', labelKey: 'burrow_home_language_en' },
] as const

const fontLabel = computed(() => t(`burrow_home_font_${fontScale.level}`))
const themeLabel = computed(() =>
  t(theme.mode === 'dark' ? 'burrow_home_theme_dark' : 'burrow_home_theme_light'),
)
const localeLabel = computed(() =>
  t(localeStore.locale === 'en' ? 'burrow_home_language_en' : 'burrow_home_language_zh'),
)

function pickFont(key: FontLevel) {
  fontScale.level = key
  sheet.value = null
}

function pickTheme(key: 'light' | 'dark') {
  theme.mode = key
  sheet.value = null
}

function pickLocale(key: 'zh-CN' | 'en') {
  localeStore.locale = key
  sheet.value = null
}
</script>

<template>
  <AppScaffold overlay-top>
    <template #topBar="{ collapsed, scrollToTop }">
      <TopBar overlay large :collapsed="collapsed" :title="t('nav_burrow')" @title-click="scrollToTop" />
    </template>

    <LargeTitle :title="t('nav_burrow')" />

    <section class="sec">
      <header class="sec__head">
        <h2 class="t-h2">{{ t('burrow_home_sec_keep') }}</h2>
      </header>
      <NutCard variant="group" class="bhome__card">
        <NutListItem height="single" show-chevron @open="go('P-16')">
          <template #leading>
            <span class="bhome__tile"><NutIcon name="ic_hollow" :size="24" /></span>
          </template>
          <template #title>{{ t('burrow_hollow_title') }}</template>
          <template #trailing>
            <span class="bhome__val t-c1">
              {{
                t(
                  'common_size_of_count',
                  formatCount(TRASH_TOTAL_COUNT),
                  formatSize(TRASH_TOTAL_BYTES),
                )
              }}
            </span>
          </template>
        </NutListItem>

        <NutListItem height="single" show-chevron @open="go('P-21')">
          <template #leading>
            <span class="bhome__tile"><NutIcon name="ic_folder_lock" :size="24" /></span>
          </template>
          <template #title>{{ t('burrow_secret_title') }}</template>
          <template #trailing>
            <span class="bhome__val t-c1">{{ t('burrow_home_secret_locked') }}</span>
          </template>
        </NutListItem>

        <NutListItem height="single" show-chevron @open="go('P-18')">
          <template #leading>
            <span class="bhome__tile"><NutIcon name="ic_sort" :size="24" /></span>
          </template>
          <template #title>{{ t('burrow_home_trend') }}</template>
          <template #trailing>
            <span class="bhome__val t-c1">
              {{ t('burrow_home_trend_delta', formatSize(WEEK_DELTA)) }}
            </span>
          </template>
        </NutListItem>
      </NutCard>
    </section>

    <section class="sec">
      <header class="sec__head">
        <h2 class="t-h2">{{ t('burrow_home_sec_settings') }}</h2>
      </header>
      <NutCard variant="group" class="bhome__card">
        <NutListItem height="single" show-chevron @open="sheet = 'font'">
          <template #leading>
            <span class="bhome__tile"><NutIcon name="ic_font_size" :size="24" /></span>
          </template>
          <template #title>{{ t('burrow_home_font') }}</template>
          <template #trailing><span class="bhome__val t-t2">{{ fontLabel }}</span></template>
        </NutListItem>

        <NutListItem height="single" show-chevron @open="sheet = 'theme'">
          <template #leading>
            <span class="bhome__tile"><NutIcon name="ic_appearance" :size="24" /></span>
          </template>
          <template #title>{{ t('burrow_home_theme') }}</template>
          <template #trailing><span class="bhome__val t-t2">{{ themeLabel }}</span></template>
        </NutListItem>

        <NutListItem height="single" show-chevron @open="sheet = 'language'">
          <template #leading>
            <span class="bhome__tile"><NutIcon name="ic_language" :size="24" /></span>
          </template>
          <template #title>{{ t('burrow_home_language') }}</template>
          <template #trailing><span class="bhome__val t-t2">{{ localeLabel }}</span></template>
        </NutListItem>
      </NutCard>
    </section>

    <section class="sec">
      <header class="sec__head">
        <h2 class="t-h2">{{ t('burrow_home_sec_about') }}</h2>
      </header>
      <NutCard variant="group" class="bhome__card">
        <NutListItem height="single" show-chevron @open="go('P-22')">
          <template #leading>
            <span class="bhome__tile"><NutIcon name="ic_shield" :size="24" /></span>
          </template>
          <template #title>{{ t('burrow_home_permission') }}</template>
        </NutListItem>
        <NutListItem height="single" show-chevron @open="go('P-23')">
          <template #leading>
            <span class="bhome__tile"><NutIcon name="ic_refresh" :size="24" /></span>
          </template>
          <template #title>{{ t('burrow_home_replay_guide') }}</template>
        </NutListItem>
        <NutListItem height="single">
          <template #leading>
            <span class="bhome__tile"><NutIcon name="ic_info" :size="24" /></span>
          </template>
          <template #title>{{ t('burrow_home_about') }}</template>
          <template #trailing>
            <span class="bhome__val t-t2 num num--semi">{{ APP_VERSION }}</span>
          </template>
        </NutListItem>
      </NutCard>
    </section>

    <NutSheet v-if="sheet === 'font'" :title="t('burrow_home_font')" @close="sheet = null">
      <button v-for="o in fontOptions" :key="o.key" class="opt" @click="pickFont(o.key)">
        <span class="opt__check">
          <NutIcon v-if="fontScale.level === o.key" name="ic_check" :size="20" />
        </span>
        <!-- 选项标签用自身倍率渲染，一眼能比出三档差多少 -->
        <span class="t-t1" :style="{ '--fs': o.scale }">{{ t(o.labelKey) }}</span>
      </button>
    </NutSheet>

    <NutSheet v-if="sheet === 'theme'" :title="t('burrow_home_theme')" @close="sheet = null">
      <button v-for="o in themeOptions" :key="o.key" class="opt" @click="pickTheme(o.key)">
        <span class="opt__check">
          <NutIcon v-if="theme.mode === o.key" name="ic_check" :size="20" />
        </span>
        <span class="t-t1">{{ t(o.labelKey) }}</span>
      </button>
    </NutSheet>

    <NutSheet v-if="sheet === 'language'" :title="t('burrow_home_language')" @close="sheet = null">
      <button v-for="o in localeOptions" :key="o.key" class="opt" @click="pickLocale(o.key)">
        <span class="opt__check">
          <NutIcon v-if="localeStore.locale === o.key" name="ic_check" :size="20" />
        </span>
        <span class="t-t1">{{ t(o.labelKey) }}</span>
      </button>
    </NutSheet>

    <template #bottomNav>
      <BottomNav active="burrow" @change="goTab" />
    </template>
  </AppScaffold>
</template>

<style scoped>
.sec {
  padding-bottom: var(--sp-xl);
}

/* 大标题「松鼠洞」和第一个分区标题「小松的收纳」之间留出呼吸间距，
   避免两行文字挤在一起 */
.sec:first-of-type {
  padding-top: var(--sp-m);
}

.sec__head {
  display: flex;
  align-items: center;
  padding: 0 var(--sp-l) var(--sp-m);
}
.sec__head h2 {
  color: var(--c-on-background);
}

.bhome__card {
  margin: 0 var(--sp-l);
}

/* 柔和同色系 tile 图标，与 P-04 / P-09 / P-25 统一 */
.bhome__tile {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 40px;
  height: 40px;
  border-radius: var(--r-m);
  background: color-mix(in srgb, var(--c-secondary) 14%, transparent);
  color: var(--c-secondary);
}

.bhome__val {
  color: var(--c-on-surface-variant);
  white-space: nowrap;
}

/* 弹层选项行，左侧 24dp 勾选位 */
.opt {
  display: flex;
  align-items: center;
  gap: var(--sp-m);
  width: 100%;
  min-height: 56px;
  padding: 0 var(--sp-l);
  color: var(--c-on-surface);
  text-align: left;
}

.opt__check {
  flex: none;
  display: flex;
  align-items: center;
  justify-content: center;
  width: 24px;
  color: var(--c-primary);
}
</style>
