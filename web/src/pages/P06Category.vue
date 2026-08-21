<script setup lang="ts">
/**
 * P-06 分类文件列表。线框见 docs/UI_DESIGN.md §7 P-06。
 *
 * - 右上 ⊞ 切换宫格/列表，⇅ 切换排序。
 * - 子分组 Chip：全部 / 相机 / 截图 / 下载 / 微信。
 * - 吸顶日期头 40dp，右侧「全选」。
 * - 3 列宫格 2dp 间距（§5.4 宫格追求密排，是 8dp 规则的例外）。
 * - 多选时格子右上出现圆形复选框，选中格子缩小到 92% 并加 2dp 橙色描边。
 *
 * 三种形态，用 ?v= 切换（§6.12）：
 *   filled 有内容
 *   empty  分类里没东西：il_empty_folder + leaf
 *   error  加载失败：il_empty_error + sway + 「再试一次」，这一态是全局通用样式，
 *          其余列表页照抄，原型里只在这屏留一个可点的样板
 */
import { computed, ref } from 'vue'
import AppScaffold from '@/components/shell/AppScaffold.vue'
import TopBar from '@/components/nav/TopBar.vue'
import SelectTopBar from '@/components/nav/SelectTopBar.vue'
import BottomNav from '@/components/nav/BottomNav.vue'
import ChipRow from '@/components/biz/ChipRow.vue'
import DateHeader from '@/components/biz/DateHeader.vue'
import PhotoGrid from '@/components/biz/PhotoGrid.vue'
import FileRow from '@/components/biz/FileRow.vue'
import SwipeRow from '@/components/biz/SwipeRow.vue'
import RowMoreSheet from '@/components/biz/RowMoreSheet.vue'
import NutSnackbar from '@/components/base/NutSnackbar.vue'
import NutCard from '@/components/base/NutCard.vue'
import NutIcon from '@/components/asset/NutIcon.vue'
import BulkActionBar from '@/components/biz/BulkActionBar.vue'
import NutEmpty from '@/components/base/NutEmpty.vue'
import NutButton from '@/components/base/NutButton.vue'
import { useI18n } from '@/i18n'
import { useScreenNav } from '@/composables/useScreenNav'
import { useVariant } from '@/composables/useVariant'
import { useSelectMode } from '@/composables/useSelectMode'
import { readUrlFlag } from '@/stores/urlFlag'
import { photoGroups, browseFiles } from '@/mock/files'

const { t, formatSize } = useI18n()
const { go, back } = useScreenNav()
const variant = useVariant('filled')
const isFilled = computed(() => variant.value === 'filled')

const sub = ref('all')
const subs = computed(() => [
  { key: 'all', label: t('common_all') },
  { key: 'camera', label: t('pantry_sub_camera') },
  { key: 'shot', label: t('pantry_sub_screenshot') },
  { key: 'dl', label: t('pantry_sub_download') },
  { key: 'wechat', label: t('pantry_sub_wechat') },
])

/** swipe=1 直接落在列表态，左滑快捷块才有地方演示 */
const grid = ref(readUrlFlag('swipe') !== '1')

const allPhotos = photoGroups.flatMap((g) => g.photos)

/**
 * 相册是先看后挑的地方：平时单击看大图，长按 500ms 才进多选，
 * 进了之后手指划过连续选中（§6.4）。
 */
const sel = useSelectMode(() =>
  grid.value ? allPhotos.map((p) => p.id) : browseFiles.map((f) => f.id),
)

/** 日期头的「全选」是按组翻面，与整页全选不是一回事 */
function selectGroup(ids: string[]) {
  const allIn = ids.every((id) => sel.has(id))
  if (allIn) {
    sel.selected.value = new Set([...sel.selected.value].filter((id) => !ids.includes(id)))
  } else {
    sel.on.value = true
    sel.add(ids)
  }
}

const selectedBytes = computed(() =>
  allPhotos.filter((p) => sel.has(p.id)).reduce((s, p) => s + p.bytes, 0),
)
const hasSelection = computed(() => sel.on.value && isFilled.value)

/** 列表态的左滑快捷块与 ··· 弹层 */
const moreFor = ref<string | null>(null)
const swipedToast = ref(false)

function sendToHollow() {
  moreFor.value = null
  swipedToast.value = true
  window.setTimeout(() => (swipedToast.value = false), 5000)
}
</script>

<template>
  <AppScaffold :back-to-top="!hasSelection">
    <template #topBar>
      <SelectTopBar
        v-if="sel.on.value"
        :count="sel.count.value"
        :all-selected="sel.allSelected.value"
        @exit="sel.exit()"
        @select-all="sel.selectAll()"
      />
      <TopBar v-else back :title="t('cat_image')" @back="back()">
        <template #actions>
          <button class="tbicon" @click="grid = !grid">
            <NutIcon :name="grid ? 'ic_list' : 'ic_grid'" :size="24" />
          </button>
          <button class="tbicon"><NutIcon name="ic_sort" :size="24" /></button>
        </template>
      </TopBar>
    </template>

    <template v-if="isFilled">
      <ChipRow v-model="sub" :options="subs" sticky />

      <!-- 日期头吸顶在筛选行下沿：--stick-y 就是那一行的 50dp（§6.15）。
           宫格/列表切换用交叉淡入，避免硬切闪一下 -->
      <Transition name="fade" mode="out-in">
        <div v-if="grid" key="grid" class="cat__groups">
          <!--
            每组一层容器：吸顶元素的作用范围是它的父级盒子，都摊在同一层的话
            几个日期头会叠在同一个位置，而不是后一个把前一个顶走。
          -->
          <div v-for="g in photoGroups" :key="g.labelKey" class="cat__group">
            <DateHeader
              :title="t(g.labelKey)"
              :all-selected="g.photos.every((p) => sel.has(p.id))"
              @select-all="selectGroup(g.photos.map((p) => p.id))"
            />
            <PhotoGrid
              :photos="g.photos"
              :columns="3"
              selectable
              :select-mode="sel.on.value"
              :selected-ids="[...sel.selected.value]"
              @toggle="sel.toggle($event)"
              @longpress="sel.enter($event)"
              @paint="sel.add($event)"
            />
          </div>
        </div>

        <NutCard v-else key="list" variant="group" class="cat__list">
          <SwipeRow
            v-for="(f, i) in browseFiles"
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
      </Transition>
    </template>

    <NutEmpty
      v-else-if="variant === 'error'"
      illus="il_empty_error"
      anim="sway"
      :title="t('empty_error_title')"
      :desc="t('empty_error_desc')"
    >
      <template #action>
        <NutButton variant="secondary">{{ t('empty_error_action') }}</NutButton>
      </template>
    </NutEmpty>

    <NutEmpty
      v-else
      illus="il_empty_folder"
      anim="leaf"
      :title="t('pantry_empty_title')"
      :desc="t('pantry_empty_desc')"
    />

    <template #bottom>
      <BulkActionBar
        v-if="hasSelection"
        :count="sel.count.value"
        :size-text="formatSize(selectedBytes)"
        :all-selected="sel.allSelected.value"
        @select-all="sel.selectAll()"
        @move="go('P-09')"
        @copy="go('P-09')"
      />
    </template>

    <template #bottomNav>
      <BottomNav active="pantry" :hidden="hasSelection" />
    </template>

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

.cat__groups {
  --stick-y: 50px;
}

/* 组之间不留缝：留了缝，被顶出去的旧组头会和新组头重叠那么几 dp */
.cat__group {
  padding-bottom: 0;
}

.cat__list {
  margin: 0 var(--sp-l);
}
</style>
