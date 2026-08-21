<script setup lang="ts">
/**
 * P-07 目录浏览。线框见 docs/UI_DESIGN.md §7 P-07。
 *
 * - 面包屑可点、可横向滚动，超长时中间折叠。
 * - 快捷位置 64dp。
 * - 文件夹行 56dp，文件行 72dp。
 * - 无权限目录显示锁 + 「这个抽屉小松打不开」，点击进入授权流程。
 * - 右下 FAB 56dp 新建文件夹。
 *
 * 两种形态，用 ?v= 切换（§6.12）：
 *   filled 有内容
 *   empty  这一层什么都没有：il_empty_folder + leaf。快捷位置与 FAB 保留 ——
 *          空目录里「新建文件夹」恰好是用户最可能要做的事
 */
import { computed, ref } from 'vue'
import AppScaffold from '@/components/shell/AppScaffold.vue'
import TopBar from '@/components/nav/TopBar.vue'
import SelectTopBar from '@/components/nav/SelectTopBar.vue'
import BottomNav from '@/components/nav/BottomNav.vue'
import BulkActionBar from '@/components/biz/BulkActionBar.vue'
import PathBreadcrumb from '@/components/biz/PathBreadcrumb.vue'
import NutCard from '@/components/base/NutCard.vue'
import NutListItem from '@/components/base/NutListItem.vue'
import NutIcon from '@/components/asset/NutIcon.vue'
import NutButton from '@/components/base/NutButton.vue'
import NutThumb from '@/components/biz/NutThumb.vue'
import NutEmpty from '@/components/base/NutEmpty.vue'
import NutSnackbar from '@/components/base/NutSnackbar.vue'
import SwipeRow from '@/components/biz/SwipeRow.vue'
import RowMoreSheet from '@/components/biz/RowMoreSheet.vue'
import { useI18n } from '@/i18n'
import { useScreenNav } from '@/composables/useScreenNav'
import { useVariant } from '@/composables/useVariant'
import { useSelectMode } from '@/composables/useSelectMode'
import { browseFolders, browseFiles } from '@/mock/files'

const { t, tp, formatSize } = useI18n()
const { go, back } = useScreenNav()
const variant = useVariant('filled')
const isEmpty = computed(() => variant.value === 'empty')

const crumbs = computed(() => [t('common_internal_storage'), 'DCIM', 'Camera'])

const shortcuts = computed(() => [
  { key: 'dl', label: t('pantry_shortcut_download'), icon: 'ic_cat_archive' },
  { key: 'album', label: t('pantry_shortcut_album'), icon: 'ic_cat_image' },
  { key: 'doc', label: t('pantry_shortcut_doc'), icon: 'ic_cat_doc' },
  { key: 'wechat', label: t('pantry_shortcut_wechat'), icon: 'ic_cat_app' },
])

const active = ref('album')

/** 目录浏览是先看后挑：单击进入 / 打开，长按 500ms 才进多选（§6.4） */
const sel = useSelectMode(() => browseFiles.map((f) => f.id))
const selectedBytes = computed(() =>
  browseFiles.filter((f) => sel.has(f.id)).reduce((s, f) => s + f.bytes, 0),
)

/** 左滑快捷块与 ··· 弹层；文件夹开出来的那份多一项「算一下多大」 */
const moreFor = ref<{ name: string; folder: boolean } | null>(
  variant.value === 'sheet' ? { name: browseFiles[0]!.name, folder: false } : null,
)
const swipedToast = ref(variant.value === 'snackbar')

function sendToHollow() {
  moreFor.value = null
  swipedToast.value = true
  window.setTimeout(() => (swipedToast.value = false), 5000)
}
</script>

<template>
  <AppScaffold :back-to-top="!sel.on.value">
    <template #topBar>
      <SelectTopBar
        v-if="sel.on.value"
        :count="sel.count.value"
        :all-selected="sel.allSelected.value"
        @exit="sel.exit()"
        @select-all="sel.selectAll()"
      />
      <TopBar v-else back @back="back()">
        <template #actions>
          <button class="tbicon"><NutIcon name="ic_more_vert" :size="24" /></button>
        </template>
        <div class="brw__crumbs">
          <PathBreadcrumb :segments="crumbs" />
        </div>
      </TopBar>
    </template>

    <!-- 快捷位置 64dp -->
    <div class="shortcuts scroll-x">
      <button
        v-for="s in shortcuts"
        :key="s.key"
        class="shortcut"
        :class="{ 'shortcut--on': active === s.key }"
        @click="active = s.key"
      >
        <NutIcon :name="s.icon" :size="24" />
        <span class="t-c2 ellipsis">{{ s.label }}</span>
      </button>
    </div>

    <NutEmpty
      v-if="isEmpty"
      illus="il_empty_folder"
      anim="leaf"
      :title="t('pantry_empty_title')"
      :desc="t('pantry_empty_desc')"
    />

    <NutCard v-else variant="group" class="brw__list">
      <NutListItem
        v-for="f in browseFolders"
        :key="f.id"
        height="single"
        :show-chevron="!f.locked"
        long-press
        @open="f.locked && go('P-22')"
        @longpress="moreFor = { name: f.name, folder: true }"
      >
        <template #leading>
          <NutIcon :name="f.locked ? 'ic_folder_lock' : 'ic_folder'" :size="28" class="brw__folder" />
        </template>
        <template #title>{{ f.name }}</template>
        <template v-if="f.locked" #subtitle>{{ t('pantry_locked_folder') }}</template>
        <template v-else #trailing>
          <span class="t-c1 fg-muted">{{ tp('pantry_folder_items', f.count) }}</span>
        </template>
      </NutListItem>

      <SwipeRow
        v-for="(f, i) in browseFiles"
        :key="f.id"
        :disabled="sel.on.value"
        :preopen="i === 0"
        @action="sendToHollow()"
      >
        <NutListItem
          height="double"
          show-more
          selectable
          :select-mode="sel.on.value"
          :selected="sel.has(f.id)"
          @toggle="sel.toggle(f.id)"
          @longpress="sel.enter(f.id)"
          @more="moreFor = { name: f.name, folder: false }"
        >
          <template #leading><NutThumb :size="44" :hue="f.hue" :category="f.category" /></template>
          <template #title>{{ f.name }}</template>
          <template #subtitle>
            <span class="num num--semi">{{ formatSize(f.bytes) }}</span>
          </template>
        </NutListItem>
      </SwipeRow>
    </NutCard>

    <!-- FAB 的落点与下滚收缩由 AppScaffold 统一给（§6.15）；多选态让位给批量栏 -->
    <template v-if="!sel.on.value" #fab="{ shrunk }">
      <NutButton
        variant="fab"
        icon="ic_folder_add"
        :label="t('pantry_new_folder')"
        :shrunk="shrunk"
      />
    </template>

    <template #bottom>
      <BulkActionBar
        v-if="sel.on.value"
        :count="sel.count.value"
        :size-text="formatSize(selectedBytes)"
        :all-selected="sel.allSelected.value"
        @select-all="sel.selectAll()"
        @move="go('P-09')"
        @copy="go('P-09')"
      />
    </template>

    <template #bottomNav>
      <BottomNav active="pantry" :hidden="sel.on.value" />
    </template>

    <NutSnackbar
      v-if="swipedToast"
      :text="t('snack_into_hollow')"
      :action-text="t('common_undo')"
      @action="swipedToast = false"
    />

    <RowMoreSheet
      v-if="moreFor"
      :name="moreFor.name"
      :folder="moreFor.folder"
      @close="moreFor = null"
      @move="go('P-09')"
      @delete="sendToHollow()"
    />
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

.brw__crumbs {
  padding: 0 var(--sp-l) var(--sp-s);
  margin-top: -8px;
}

.shortcuts {
  display: flex;
  gap: var(--sp-m);
  padding: var(--sp-s) var(--sp-l) var(--sp-l);
}

.shortcut {
  flex: none;
  width: 64px;
  height: 64px;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 4px;
  border-radius: var(--r-m);
  background: var(--c-surface-variant);
  color: var(--c-on-surface-variant);
  transition:
    transform var(--mo-micro),
    background-color var(--mo-micro);
}
.shortcut:active {
  transform: scale(0.95);
}
.shortcut--on {
  background: var(--b-nut-orange-light);
  color: var(--b-ink-brown);
}
[data-theme='dark'] .shortcut--on {
  background: var(--c-primary-container);
  color: var(--c-on-primary-container);
}

.shortcut span {
  max-width: 100%;
}

.brw__list {
  margin: 0 var(--sp-l);
}

.brw__folder {
  color: var(--c-secondary);
}
</style>
