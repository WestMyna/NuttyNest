<script setup lang="ts">
/**
 * P-13 长得像的照片（相似图片）。线框见 docs/UI_DESIGN.md §7 P-13。
 *
 * - 相似程度 Chip：严格 / 标准 / 宽松。
 * - 每组左侧 140dp 推荐保留大图（带皇冠 + 评分理由标签 + 分辨率），
 *   右侧其余 68dp 小图 2 列排布。
 * - 组底「对比看看」进入并排双图模式。
 *
 * 两种形态，用 ?v= 切换（§6.12）：
 *   filled 有相似组
 *   empty  没有相似的：il_empty_all_clean + sparkle，相似程度 Chip 与摘要一并撤掉
 */
import { computed, ref } from 'vue'
import AppScaffold from '@/components/shell/AppScaffold.vue'
import TopBar from '@/components/nav/TopBar.vue'
import BottomNav from '@/components/nav/BottomNav.vue'
import PageIntro from '@/components/biz/PageIntro.vue'
import ChipRow from '@/components/biz/ChipRow.vue'
import NutCard from '@/components/base/NutCard.vue'
import NutButton from '@/components/base/NutButton.vue'
import NutThumb from '@/components/biz/NutThumb.vue'
import NutCheckbox from '@/components/base/NutCheckbox.vue'
import NutIcon from '@/components/asset/NutIcon.vue'
import BulkActionBar from '@/components/biz/BulkActionBar.vue'
import NutEmpty from '@/components/base/NutEmpty.vue'
import { useI18n } from '@/i18n'
import { useScreenNav } from '@/composables/useScreenNav'
import { useVariant } from '@/composables/useVariant'
import { similarGroups, SIMILAR_TOTAL_GROUPS } from '@/mock/duplicates'
import { MB } from '@/mock/types'

const { t, tp, formatSize, formatDate } = useI18n()
const { back } = useScreenNav()
const variant = useVariant('filled')
const isEmpty = computed(() => variant.value === 'empty')

const level = ref('normal')
const levels = computed(() => [
  { key: 'strict', label: t('tidy_similar_strict') },
  { key: 'normal', label: t('tidy_similar_normal') },
  { key: 'loose', label: t('tidy_similar_loose') },
])

const selected = ref(
  new Set(similarGroups.flatMap((g) => g.members.filter((m) => !m.recommended).map((m) => m.id))),
)
const selectableIds = computed(
  () => new Set(similarGroups.flatMap((g) => g.members.filter((m) => !m.recommended).map((m) => m.id))),
)
const allSelected = computed(
  () => selectableIds.value.size > 0 && [...selectableIds.value].every((id) => selected.value.has(id)),
)

function toggle(id: string) {
  const next = new Set(selected.value)
  if (next.has(id)) next.delete(id)
  else next.add(id)
  selected.value = next
}

function autoSelect() {
  selected.value = new Set(selectableIds.value)
}

function toggleAll() {
  selected.value = allSelected.value ? new Set() : new Set(selectableIds.value)
}

/** 单张按 8MB 估算，仅原型用 */
const PER_PHOTO = 8 * MB
const selectedBytes = computed(() => selected.value.size * PER_PHOTO)
const hasSelection = computed(() => !isEmpty.value && selected.value.size > 0)
</script>

<template>
  <AppScaffold :back-to-top="!hasSelection">
    <template #topBar>
      <TopBar back :title="t('tidy_similar_title')" @back="back()">
        <template v-if="!isEmpty" #actions>
          <button class="topaction t-t2" @click="autoSelect">
            {{ t('tidy_similar_auto_select') }}
          </button>
        </template>
      </TopBar>
    </template>

    <NutEmpty
      v-if="isEmpty"
      illus="il_empty_all_clean"
      anim="sparkle"
      :title="t('tidy_similar_empty_title')"
      :desc="t('tidy_similar_empty_desc')"
    />

    <template v-else>
      <div class="sim__level">
        <span class="t-c1 fg-muted">{{ t('tidy_similar_level') }}</span>
      </div>
      <ChipRow v-model="level" :options="levels" />

      <PageIntro illus="il_func_similar" :title="tp('tidy_similar_summary', SIMILAR_TOTAL_GROUPS)" />

      <div class="sim__groups">
        <NutCard v-for="g in similarGroups" :key="g.id" class="sgroup">
          <div class="sgroup__head t-t2">
            {{ t('tidy_similar_group_burst', g.members.length, formatDate(g.date)) }}
          </div>

          <div class="sgroup__body">
            <div class="sgroup__hero">
              <NutThumb :size="140" :hue="g.members[0]!.hue" radius="var(--r-m)" />
              <NutIcon name="ic_badge_crown" :size="20" class="sgroup__crown" />
              <div class="sgroup__reason">
                <span class="t-c2">{{ t(g.members[0]!.reasonKey!) }}</span>
                <span class="t-c2 num num--semi">{{ g.members[0]!.resolution }}</span>
              </div>
            </div>

            <div class="sgroup__rest">
              <div
                v-for="m in g.members.slice(1)"
                :key="m.id"
                class="sgroup__small"
                role="checkbox"
                tabindex="0"
                :aria-checked="selected.has(m.id)"
                @click="toggle(m.id)"
                @keydown.enter.prevent="toggle(m.id)"
                @keydown.space.prevent="toggle(m.id)"
              >
                <NutThumb
                  :size="68"
                  :hue="m.hue"
                  radius="var(--r-s)"
                  :selected="selected.has(m.id)"
                />
                <NutCheckbox
                  class="sgroup__cbx"
                  :size="20"
                  :model-value="selected.has(m.id)"
                  @update:model-value="toggle(m.id)"
                />
              </div>
            </div>
          </div>

          <NutButton variant="pill" class="sgroup__compare">
            {{ t('tidy_similar_compare') }}
          </NutButton>
        </NutCard>
      </div>
    </template>

    <template #bottom>
      <BulkActionBar
        v-if="hasSelection"
        compact
        :count="selected.size"
        :size-text="formatSize(selectedBytes)"
        :all-selected="allSelected"
        @select-all="toggleAll"
      />
    </template>

    <template #bottomNav>
      <BottomNav active="tidy" :hidden="hasSelection" />
    </template>
  </AppScaffold>
</template>

<style scoped>
.topaction {
  height: 44px;
  padding: 0 var(--sp-m);
  color: var(--c-primary);
  font-weight: 600;
}

.sim__level {
  padding: 0 var(--sp-l) var(--sp-s);
}

.sim__groups {
  display: flex;
  flex-direction: column;
  gap: var(--sp-m);
  padding: 0 var(--sp-l);
}

.sgroup {
  display: flex;
  flex-direction: column;
  gap: var(--sp-m);
}

.sgroup__head {
  font-weight: 600;
  color: var(--c-on-surface);
}

.sgroup__body {
  display: flex;
  gap: var(--sp-s);
}

.sgroup__hero {
  position: relative;
  flex: 1 1 140px;
  min-width: 0;
  max-width: 140px;
  aspect-ratio: 1;
}
:deep(.sgroup__hero .nthumb) {
  width: 100% !important;
  height: auto !important;
  aspect-ratio: 1;
}

.sgroup__crown {
  position: absolute;
  top: -6px;
  left: -6px;
}

/* 评分理由标签压在大图底部 */
.sgroup__reason {
  position: absolute;
  left: 0;
  right: 0;
  bottom: 0;
  display: flex;
  flex-direction: column;
  gap: 1px;
  padding: 6px 8px;
  border-radius: 0 0 var(--r-m) var(--r-m);
  background: color-mix(in srgb, var(--b-ink-brown) 72%, transparent);
  color: #fff;
}

.sgroup__rest {
  flex: 1 1 140px;
  min-width: 0;
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 4px;
  align-content: start;
}

.sgroup__small {
  position: relative;
  min-width: 0;
  aspect-ratio: 1;
  cursor: pointer;
  transition: transform var(--mo-micro);
}
.sgroup__small:active {
  transform: scale(0.97);
}
.sgroup__small:focus-visible {
  outline: 2px solid var(--c-primary);
  outline-offset: 2px;
  border-radius: var(--r-s);
}
:deep(.sgroup__small .nthumb) {
  width: 100% !important;
  height: auto !important;
  aspect-ratio: 1;
}

.sgroup__cbx {
  position: absolute;
  top: 6px;
  right: 6px;
  border-radius: 50%;
  background: var(--c-surface);
  box-shadow: 0 0 0 2px var(--c-surface);
}

.sgroup__compare {
  align-self: center;
}
</style>
