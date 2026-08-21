<script setup lang="ts">
/**
 * P-20 打包好的松果袋（压缩包管理）。
 *
 * 推导说明：UI_DESIGN §7 没有给这一屏的线框，布局依据 PRD 的 F3-05 ZIP/7Z
 * 推导，解压选项走 §6.11 的底部弹层。
 * Android 端参考时请注意这不是文档原文规范。
 *
 * - 列表项显示条目数与是否加密（加密走 ic_folder_lock + 「上了锁」标签）。
 * - 「拆开看看」弹层给两个落点：就在这儿拆 / 拆到新抽屉，
 *   与 PRD 里「避免解压后文件散落」的要求一致。
 * - 常驻吸底主按钮是「打个包」，与其他二级页的主操作规格一致。
 *
 * 两种形态，用 ?v= 切换（§6.12）：
 *   filled 有松果袋
 *   empty  一个袋子都没有：il_empty_nut + breathe。吸底主按钮保留 ——
 *          空态下「打个包」正好是唯一能做的事
 */
import { computed, ref } from 'vue'
import AppScaffold from '@/components/shell/AppScaffold.vue'
import TopBar from '@/components/nav/TopBar.vue'
import SelectTopBar from '@/components/nav/SelectTopBar.vue'
import BottomNav from '@/components/nav/BottomNav.vue'
import BulkActionBar from '@/components/biz/BulkActionBar.vue'
import PageIntro from '@/components/biz/PageIntro.vue'
import NutCard from '@/components/base/NutCard.vue'
import NutListItem from '@/components/base/NutListItem.vue'
import NutIcon from '@/components/asset/NutIcon.vue'
import NutBadge from '@/components/base/NutBadge.vue'
import BottomPrimaryAction from '@/components/biz/BottomPrimaryAction.vue'
import NutSheet from '@/components/base/NutSheet.vue'
import NutEmpty from '@/components/base/NutEmpty.vue'
import SwipeRow from '@/components/biz/SwipeRow.vue'
import RowMoreSheet from '@/components/biz/RowMoreSheet.vue'
import NutSnackbar from '@/components/base/NutSnackbar.vue'
import { useI18n } from '@/i18n'
import { useScreenNav } from '@/composables/useScreenNav'
import { useVariant } from '@/composables/useVariant'
import { useSelectMode } from '@/composables/useSelectMode'
import { archives } from '@/mock/files'

const { t, tp, formatSize } = useI18n()
const { go, back } = useScreenNav()
const variant = useVariant('filled')
const isEmpty = computed(() => variant.value === 'empty')

const totalBytes = archives.reduce((s, a) => s + a.bytes, 0)
const opening = ref<string | null>(null)

/** 单击是「拆开看看」，长按 500ms 才进多选（§6.4） */
const sel = useSelectMode(() => archives.map((a) => a.id))
const selectedBytes = computed(() =>
  archives.filter((a) => sel.has(a.id)).reduce((s, a) => s + a.bytes, 0),
)

const moreFor = ref<string | null>(null)
const swipedToast = ref(false)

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
      <TopBar v-else back :title="t('pantry_archive_title')" @back="back()" />
    </template>

    <NutEmpty
      v-if="isEmpty"
      illus="il_empty_nut"
      anim="breathe"
      :title="t('pantry_archive_empty_title')"
      :desc="t('pantry_archive_empty_desc')"
    />

    <template v-else>
      <PageIntro
        illus="il_func_archive"
        :title="t('pantry_archive_summary', archives.length, formatSize(totalBytes))"
        :size="56"
      />

      <NutCard variant="group" class="arc__list">
        <SwipeRow
          v-for="(a, i) in archives"
          :key="a.id"
          :disabled="sel.on.value"
          :preopen="i === 0"
          @action="sendToHollow()"
        >
          <NutListItem
            height="thumb"
            show-more
            selectable
            :select-mode="sel.on.value"
            :selected="sel.has(a.id)"
            @open="opening = a.id"
            @toggle="sel.toggle(a.id)"
            @longpress="sel.enter(a.id)"
            @more="moreFor = a.name"
          >
            <template #leading>
              <div class="arc__icon">
                <NutIcon name="ic_cat_archive" :size="32" />
                <NutIcon v-if="a.encrypted" name="ic_folder_lock" :size="14" class="arc__lock" />
              </div>
            </template>
            <template #title>{{ a.name }}</template>
            <template #subtitle>
              <span class="num num--semi">{{ formatSize(a.bytes) }}</span>
              · {{ tp('pantry_archive_entries', a.entries) }}
            </template>
            <template #path>{{ a.path }}</template>
            <template v-if="a.encrypted" #trailing>
              <NutBadge tone="notice">{{ t('pantry_archive_encrypted') }}</NutBadge>
            </template>
          </NutListItem>
        </SwipeRow>
      </NutCard>
    </template>

    <NutSheet v-if="opening" :title="t('pantry_archive_extract')" @close="opening = null">
      <div class="arc__opts">
        <button class="arc__opt" @click="opening = null">
          <NutIcon name="ic_folder" :size="24" />
          <span class="t-t1">{{ t('pantry_archive_extract_here') }}</span>
        </button>
        <button class="arc__opt" @click="opening = null">
          <NutIcon name="ic_folder_add" :size="24" />
          <span class="t-t1">{{ t('pantry_archive_extract_new') }}</span>
        </button>
      </div>
    </NutSheet>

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
      <BottomPrimaryAction v-else>
        {{ t('pantry_archive_create') }}
      </BottomPrimaryAction>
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

    <RowMoreSheet v-if="moreFor" :name="moreFor" @close="moreFor = null" @move="go('P-09')" @delete="sendToHollow()" />
  </AppScaffold>
</template>

<style scoped>
.arc__list {
  margin: 0 var(--sp-l);
}

.arc__icon {
  position: relative;
  width: 44px;
  height: 44px;
  display: flex;
  align-items: center;
  justify-content: center;
  border-radius: var(--r-s);
  background: var(--c-surface-variant);
}

.arc__lock {
  position: absolute;
  right: -2px;
  bottom: -2px;
  color: var(--c-secondary);
}

.arc__opts {
  display: flex;
  flex-direction: column;
  padding: 0 var(--sp-l);
}

.arc__opt {
  display: flex;
  align-items: center;
  gap: var(--sp-m);
  min-height: 56px;
  color: var(--c-on-surface);
  border-bottom: 1px solid var(--c-outline-variant);
}
.arc__opt:last-child {
  border-bottom: none;
}
</style>
