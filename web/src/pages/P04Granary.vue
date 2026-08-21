<script setup lang="ts">
/**
 * P-04 存储空间分析详情。线框见 docs/UI_DESIGN.md §7 P-04。
 *
 * - 堆叠横条 20dp + 已存/共计文案。
 * - 图例 2 列，颜色统一用 §3.3 分类色。
 * - 分类列表 72dp，可下钻。
 * - 「够不着的部分」点击 ⓘ 弹出说明弹层，解释系统与应用内部占用。
 * - 存储卷切换在右上角下拉（仅多卷设备显示）。
 */
import { ref } from 'vue'
import AppScaffold from '@/components/shell/AppScaffold.vue'
import TopBar from '@/components/nav/TopBar.vue'
import LargeTitle from '@/components/nav/LargeTitle.vue'
import BottomNav from '@/components/nav/BottomNav.vue'
import StackedBar from '@/components/chart/StackedBar.vue'
import NutCard from '@/components/base/NutCard.vue'
import NutListItem from '@/components/base/NutListItem.vue'
import NutButton from '@/components/base/NutButton.vue'
import NutIcon from '@/components/asset/NutIcon.vue'
import NutIllus from '@/components/asset/NutIllus.vue'
import NutSheet from '@/components/base/NutSheet.vue'
import { useI18n } from '@/i18n'
import { useScreenNav } from '@/composables/useScreenNav'
import { categoryStats, ringSegments, TOTAL_BYTES, USED_BYTES } from '@/mock/storage'
import { GB } from '@/mock/types'

const { t, tp, formatSize } = useI18n()
const { go, back } = useScreenNav()

const showUnreachable = ref(false)
</script>

<template>
  <AppScaffold>
    <template #topBar="{ collapsed, scrollToTop }">
      <TopBar
        back
        large
        :collapsed="collapsed"
        :title="t('storage_title')"
        @back="back()"
        @title-click="scrollToTop"
      >
        <template #actions>
          <NutButton variant="pill" tone="tonal">
            {{ t('common_internal_storage') }}
            <NutIcon name="ic_expand" :size="14" />
          </NutButton>
        </template>
      </TopBar>
    </template>

    <LargeTitle :title="t('storage_title')" />

    <div class="gran">
      <StackedBar :segments="ringSegments" :total-bytes="TOTAL_BYTES" />
      <p class="gran__total t-t2">
        {{ t('storage_stored_of', formatSize(USED_BYTES), formatSize(TOTAL_BYTES)) }}
      </p>

      <!-- 图例 2 列 -->
      <ul class="legend">
        <li v-for="c in categoryStats" :key="c.key" class="legend__item t-c1">
          <i class="legend__dot" :style="{ background: `var(--cat-${c.key})` }" />
          <span class="legend__name ellipsis">{{
            c.key === 'other' ? t('storage_unreachable') : t(`cat_${c.key}`)
          }}</span>
          <span class="legend__val num num--semi">{{ formatSize(c.bytes) }}</span>
        </li>
      </ul>

      <NutCard variant="group" class="gran__list">
        <NutListItem
          v-for="c in categoryStats"
          :key="c.key"
          height="double"
          :show-chevron="c.drillable"
          @open="c.drillable && go('P-06')"
        >
          <template #leading>
            <span class="gran__tile" :style="{ '--tile': `var(--cat-${c.key})` }">
              <NutIcon :name="`ic_cat_${c.key}`" :size="24" />
            </span>
          </template>
          <template #title>{{
            c.key === 'other' ? t('storage_unreachable') : t(`cat_${c.key}`)
          }}</template>
          <template #subtitle>
            <template v-if="c.drillable">{{ tp('common_items', c.count) }}</template>
          </template>
          <template #trailing>
            <span class="t-t2 num num--semi gran__size">{{ formatSize(c.bytes) }}</span>
            <button
              v-if="!c.drillable"
              class="gran__info"
              :aria-label="t('storage_unreachable')"
              @click.stop="showUnreachable = true"
            >
              <NutIcon name="ic_info" :size="20" />
            </button>
          </template>
        </NutListItem>
      </NutCard>

      <div class="gran__hint">
        <NutIllus name="il_scene_granary" :size="40" />
        <span class="t-t2">{{ t('storage_estimate', formatSize(4.8 * GB)) }}</span>
        <NutButton variant="pill" tone="filled" class="gran__go" @click="go('P-03')">
          {{ t('storage_estimate_action') }}
        </NutButton>
      </div>
    </div>

    <NutSheet
      v-if="showUnreachable"
      :title="t('storage_unreachable')"
      @close="showUnreachable = false"
    >
      <p class="sheet-text t-t2 fg-muted">{{ t('storage_unreachable_desc') }}</p>
    </NutSheet>

    <template #bottomNav>
      <BottomNav active="nest" />
    </template>
  </AppScaffold>
</template>

<style scoped>
.gran {
  padding: var(--sp-s) var(--sp-l) 0;
}

.gran__total {
  margin-top: var(--sp-s);
  color: var(--c-on-surface);
  font-weight: 600;
}

/* 图例 2 列 */
.legend {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 6px var(--sp-m);
  margin-top: var(--sp-l);
}

.legend__item {
  display: flex;
  align-items: center;
  gap: 6px;
  min-width: 0;
}

.legend__dot {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  flex: none;
}

.legend__name {
  flex: 1;
  color: var(--c-on-surface-variant);
}

.legend__val {
  flex: none;
  color: var(--c-on-surface);
}

.gran__list {
  margin-top: var(--sp-xl);
}

/* 现代化：分类图标放进一个柔和的同色系圆角小格，去掉裸图标的复古感 */
.gran__tile {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 40px;
  height: 40px;
  border-radius: var(--r-m);
  background: color-mix(in srgb, var(--tile) 20%, transparent);
  color: var(--tile);
}

.gran__size {
  color: var(--c-on-surface);
}

.gran__info {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 32px;
  height: 44px;
  margin-right: -8px;
  color: var(--c-on-surface-variant);
}

.gran__hint {
  display: flex;
  align-items: center;
  gap: var(--sp-s);
  margin: var(--sp-l) 0 var(--sp-l);
  padding: var(--sp-m);
  border-radius: var(--r-m);
  background: var(--c-surface-variant);
}
.gran__hint span {
  flex: 1;
  min-width: 0;
  color: var(--c-on-surface);
}

.gran__go {
  flex: none;
}

.sheet-text {
  padding: 0 var(--sp-l) var(--sp-l);
}
</style>
