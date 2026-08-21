<script setup lang="ts">
/**
 * P-05 巨型松果（大文件）。线框见 docs/UI_DESIGN.md §7 P-05。
 *
 * - 顶部插画为 il_func_bigfile 缩小版（小松抱巨型松果，腿在抖）。
 * - 筛选 Chip：全部 / >50MB / >100MB / >500MB。
 * - 列表项 80dp 带缩略图，多选后批量操作栏升起、底部导航下沉隐藏（§6.8）。
 *
 * 两种形态，用 ?v= 切换（§6.12）：
 *   filled 有内容
 *   empty  没有够大的文件：il_empty_nut + breathe，摘要与筛选 Chip 一并隐藏
 */
import { computed, ref } from 'vue'
import AppScaffold from '@/components/shell/AppScaffold.vue'
import TopBar from '@/components/nav/TopBar.vue'
import SelectTopBar from '@/components/nav/SelectTopBar.vue'
import BottomNav from '@/components/nav/BottomNav.vue'
import PageIntro from '@/components/biz/PageIntro.vue'
import ChipRow from '@/components/biz/ChipRow.vue'
import FileRow from '@/components/biz/FileRow.vue'
import SwipeRow from '@/components/biz/SwipeRow.vue'
import RowMoreSheet from '@/components/biz/RowMoreSheet.vue'
import NutCard from '@/components/base/NutCard.vue'
import NutIcon from '@/components/asset/NutIcon.vue'
import BulkActionBar from '@/components/biz/BulkActionBar.vue'
import NutDialog from '@/components/base/NutDialog.vue'
import NutSnackbar from '@/components/base/NutSnackbar.vue'
import NutEmpty from '@/components/base/NutEmpty.vue'
import { useI18n } from '@/i18n'
import { useScreenNav } from '@/composables/useScreenNav'
import { useVariant } from '@/composables/useVariant'
import { useSelectMode } from '@/composables/useSelectMode'
import { bigFiles } from '@/mock/files'
import { MB } from '@/mock/types'

const { t, formatSize } = useI18n()
const { go, back } = useScreenNav()
const variant = useVariant('filled')
const isEmpty = computed(() => variant.value === 'empty')

const filter = ref('all')
const filters = [
  { key: 'all', label: t('common_all'), min: 0 },
  { key: '50', label: '> 50 MB', min: 50 * MB },
  { key: '100', label: '> 100 MB', min: 100 * MB },
  { key: '500', label: '> 500 MB', min: 500 * MB },
]

const visible = computed(() => {
  if (isEmpty.value) return []
  const min = filters.find((f) => f.key === filter.value)?.min ?? 0
  return bigFiles.filter((f) => f.bytes >= min)
})

/** 先浏览后挑：平时没有复选框，长按 500ms 才进多选（§6.4） */
const sel = useSelectMode(() => visible.value.map((f) => f.id))
const confirming = ref(variant.value === 'dialog')
const toast = ref(variant.value === 'snackbar')

const selectedBytes = computed(() =>
  bigFiles.filter((f) => sel.has(f.id)).reduce((s, f) => s + f.bytes, 0),
)
const totalBytes = bigFiles.reduce((s, f) => s + f.bytes, 0)
const biggestBytes = Math.max(...bigFiles.map((f) => f.bytes))
/** 多选态一开就把批量栏升起来，一项没选时按钮置灰但栏不消失（§6.8） */
const hasSelection = computed(() => sel.on.value && !isEmpty.value)

function doDelete() {
  confirming.value = false
  sel.exit()
  toast.value = true
  window.setTimeout(() => (toast.value = false), 5000)
}

/** 左滑快捷块与 ··· 弹层里的单项操作 */
const moreFor = ref<string | null>(null)
const swipedToast = ref(false)

function sendToHollow() {
  moreFor.value = null
  swipedToast.value = true
  window.setTimeout(() => (swipedToast.value = false), 5000)
}
</script>

<template>
  <!-- 批量操作栏升起时收掉「回到顶部」，右下角只留一个东西 -->
  <AppScaffold :back-to-top="!hasSelection">
    <template #topBar>
      <SelectTopBar
        v-if="sel.on.value"
        :count="sel.count.value"
        :all-selected="sel.allSelected.value"
        @exit="sel.exit()"
        @select-all="sel.selectAll()"
      />
      <TopBar v-else back :title="t('tidy_bigfile_title')" @back="back()">
        <template #actions>
          <button class="tbicon"><NutIcon name="ic_sort" :size="24" /></button>
          <button class="tbicon"><NutIcon name="ic_more_vert" :size="24" /></button>
        </template>
      </TopBar>
    </template>

    <template v-if="!isEmpty">
      <PageIntro
        illus="il_func_bigfile"
        :title="t('tidy_bigfile_summary', bigFiles.length, formatSize(totalBytes))"
        :sub="t('tidy_bigfile_biggest', formatSize(biggestBytes))"
      />

      <ChipRow v-model="filter" :options="filters" sticky />

      <NutCard variant="group" class="list">
        <SwipeRow
          v-for="(f, i) in visible"
          :key="f.id"
          :disabled="sel.on.value"
          :preopen="i === 0"
          @action="sendToHollow()"
        >
          <FileRow
            :file="f"
            selectable
            show-more
            :select-mode="sel.on.value"
            :selected="sel.has(f.id)"
            @toggle="sel.toggle(f.id)"
            @longpress="sel.enter(f.id)"
            @more="moreFor = f.name"
          />
        </SwipeRow>
      </NutCard>
    </template>

    <NutEmpty
      v-else
      illus="il_empty_nut"
      anim="breathe"
      :title="t('tidy_bigfile_empty_title')"
      :desc="t('tidy_bigfile_empty_desc')"
    />

    <template #bottom>
      <BulkActionBar
        v-if="hasSelection"
        :count="sel.count.value"
        :size-text="formatSize(selectedBytes)"
        :all-selected="sel.allSelected.value"
        @select-all="sel.selectAll()"
        @delete="confirming = true"
        @move="go('P-09')"
        @copy="go('P-09')"
      />
    </template>

    <template #bottomNav>
      <BottomNav active="tidy" :hidden="hasSelection" />
    </template>

    <NutDialog
      v-if="confirming"
      illus="il_func_delete_v2"
      :title="t('dialog_delete_title')"
      :desc="t('dialog_delete_desc', sel.count.value)"
      :confirm-text="t('common_delete')"
      :cancel-text="t('common_cancel')"
      @confirm="doDelete"
      @cancel="confirming = false"
    />

    <NutSnackbar
      v-if="toast"
      :text="t('snack_deleted', 2)"
      :action-text="t('common_undo')"
      :bottom-offset="104"
      @action="toast = false"
    />

    <!-- 左滑送进树洞后给一条可撤销的提示（§6.13） -->
    <NutSnackbar
      v-if="swipedToast"
      :text="t('snack_into_hollow')"
      :action-text="t('common_undo')"
      @action="swipedToast = false"
    />

    <RowMoreSheet v-if="moreFor" :name="moreFor" @close="moreFor = null" @move="go('P-09')" @delete="sendToHollow()" />
  </AppScaffold>
</template>

<style scoped>
.tbicon {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 44px;
  height: 44px;
  color: var(--c-on-surface);
}

.list {
  margin: var(--sp-l) var(--sp-l) 0;
}
</style>
