<script setup lang="ts">
/**
 * P-15 快递箱整理（下载清理）。
 *
 * 推导说明：UI_DESIGN §7 没有给这一屏的线框，布局依据 PRD 的 F2-07 下载清理
 * 推导，沿用 P-10 的「分组 + 组内全选 + 吸底主按钮」结构，
 * 保证同为整理类页面的操作手感一致。Android 端参考时请注意这不是文档原文规范。
 *
 * - 三组：放了很久（30 天以上）/ 装过就没再看 / 最近才到。
 * - 每项标注来源应用与滞留天数，让用户有判断依据而不是只看大小。
 * - 「最近才到」默认不勾选，避免误删刚下载的东西。
 *
 * 两种形态，用 ?v= 切换（§6.12）：
 *   filled 有快递箱
 *   empty  门口是空的：il_empty_box + sway，摘要与底部按钮一并撤掉
 */
import { computed, ref } from 'vue'
import AppScaffold from '@/components/shell/AppScaffold.vue'
import TopBar from '@/components/nav/TopBar.vue'
import BottomNav from '@/components/nav/BottomNav.vue'
import PageIntro from '@/components/biz/PageIntro.vue'
import SectionHeader from '@/components/biz/SectionHeader.vue'
import NutCard from '@/components/base/NutCard.vue'
import NutListItem from '@/components/base/NutListItem.vue'
import NutThumb from '@/components/biz/NutThumb.vue'
import BottomPrimaryAction from '@/components/biz/BottomPrimaryAction.vue'
import NutEmpty from '@/components/base/NutEmpty.vue'
import SwipeRow from '@/components/biz/SwipeRow.vue'
import RowMoreSheet from '@/components/biz/RowMoreSheet.vue'
import NutSnackbar from '@/components/base/NutSnackbar.vue'
import { useI18n } from '@/i18n'
import { useScreenNav } from '@/composables/useScreenNav'
import { useVariant } from '@/composables/useVariant'
import { downloadItems } from '@/mock/files'

const { t, formatSize } = useI18n()
const { go, back } = useScreenNav()
const variant = useVariant('filled')
const isEmpty = computed(() => variant.value === 'empty')

const groups = computed(() => [
  {
    key: 'old',
    titleKey: 'tidy_download_group_old',
    items: downloadItems.filter((d) => d.group === 'old'),
  },
  {
    key: 'installed',
    titleKey: 'tidy_download_group_installed',
    items: downloadItems.filter((d) => d.group === 'installed'),
  },
  {
    key: 'recent',
    titleKey: 'tidy_download_group_recent',
    items: downloadItems.filter((d) => d.group === 'recent'),
  },
])

const selected = ref(
  new Set(downloadItems.filter((d) => d.group !== 'recent').map((d) => d.id)),
)

function toggle(id: string) {
  const next = new Set(selected.value)
  if (next.has(id)) next.delete(id)
  else next.add(id)
  selected.value = next
}

function toggleGroup(ids: string[]) {
  const allIn = ids.every((id) => selected.value.has(id))
  const next = new Set(selected.value)
  for (const id of ids) {
    if (allIn) next.delete(id)
    else next.add(id)
  }
  selected.value = next
}

const totalBytes = downloadItems.reduce((s, d) => s + d.bytes, 0)
const selectedBytes = computed(() =>
  downloadItems.filter((d) => selected.value.has(d.id)).reduce((s, d) => s + d.bytes, 0),
)

/** 单项左滑 / ··· 与底部批量按钮并存：一个是顺手删一件，一个是按勾选批量处理 */
const moreFor = ref<string | null>(null)
const swipedToast = ref(false)

function sendToHollow() {
  moreFor.value = null
  swipedToast.value = true
  window.setTimeout(() => (swipedToast.value = false), 5000)
}
</script>

<template>
  <AppScaffold>
    <template #topBar>
      <TopBar back :title="t('tidy_download_title')" @back="back()" />
    </template>

    <NutEmpty
      v-if="isEmpty"
      illus="il_empty_box"
      anim="sway"
      :title="t('tidy_download_empty_title')"
      :desc="t('tidy_download_empty_desc')"
    />

    <template v-else>
      <PageIntro
        illus="il_func_download"
        :title="t('tidy_download_summary', downloadItems.length, formatSize(totalBytes))"
        :size="56"
      />

      <template v-for="g in groups" :key="g.key">
        <div v-if="g.items.length" class="grp">
          <SectionHeader
            :title="t(g.titleKey)"
            selectable
            :all-selected="g.items.every((i) => selected.has(i.id))"
            @select-all="toggleGroup(g.items.map((i) => i.id))"
          />
          <div class="grp__list">
            <NutCard v-for="d in g.items" :key="d.id" class="grp__card">
              <SwipeRow @action="sendToHollow()">
              <NutListItem
                height="thumb"
                selectable
                show-more
                :selected="selected.has(d.id)"
                @toggle="toggle(d.id)"
                @more="moreFor = d.name"
              >
                <template #leading>
                  <NutThumb :size="48" :hue="d.hue" :category="d.category" radius="var(--r-s)" />
                </template>
                <template #title>{{ d.name }}</template>
                <template #subtitle>
                  <span class="num num--semi">{{ formatSize(d.bytes) }}</span>
                  · {{ t('tidy_download_kept_days', d.keptDays) }}
                </template>
                <template #path>{{ t('tidy_download_from', d.from) }}</template>
              </NutListItem>
              </SwipeRow>
            </NutCard>
          </div>
        </div>
      </template>
    </template>

    <template #bottom>
      <BottomPrimaryAction v-if="!isEmpty" :disabled="selected.size === 0">
        {{ t('result_action', formatSize(selectedBytes)) }}
      </BottomPrimaryAction>
    </template>

    <template #bottomNav>
      <BottomNav active="tidy" />
    </template>

    <NutSnackbar
      v-if="swipedToast"
      :text="t('snack_into_hollow')"
      :action-text="t('common_undo')"
      :bottom-offset="104"
      @action="swipedToast = false"
    />

    <RowMoreSheet v-if="moreFor" :name="moreFor" @close="moreFor = null" @move="go('P-09')" @delete="sendToHollow()" />
  </AppScaffold>
</template>

<style scoped>
.grp {
  padding-bottom: var(--sp-l);
}

.grp__list {
  display: flex;
  flex-direction: column;
  gap: 10px;
  margin: 0 var(--sp-l);
}

.grp__card {
  padding: 0;
  overflow: hidden;
}

</style>
