<script setup lang="ts">
/**
 * P-16 树洞（回收站）。线框见 docs/UI_DESIGN.md §7 P-16。
 *
 * 两种形态，用 ?v= 切换：
 *   filled 有内容：每项显示删除时间、原路径、剩余天数与「还原」按钮
 *   empty  空态：il_empty_hollow + 「树洞空空的 / 删掉的东西会先落在这里」
 *
 * 右上「全部倒掉」是不可逆操作，走 destructive 弹窗（§6.11）。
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
import NutButton from '@/components/base/NutButton.vue'
import NutThumb from '@/components/biz/NutThumb.vue'
import SwipeRow from '@/components/biz/SwipeRow.vue'
import NutEmpty from '@/components/base/NutEmpty.vue'
import NutDialog from '@/components/base/NutDialog.vue'
import NutSnackbar from '@/components/base/NutSnackbar.vue'
import { useI18n } from '@/i18n'
import { useScreenNav } from '@/composables/useScreenNav'
import { useVariant } from '@/composables/useVariant'
import { useSelectMode } from '@/composables/useSelectMode'
import {
  trashItems,
  TRASH_KEEP_DAYS,
  TRASH_TOTAL_BYTES,
  TRASH_TOTAL_COUNT,
} from '@/mock/duplicates'

const { t, tp, formatSize, formatRelativeDays } = useI18n()
const { back } = useScreenNav()
const variant = useVariant('filled')

const purging = ref(variant.value === 'dialog')
const toast = ref(variant.value === 'snackbar')

function restore() {
  toast.value = true
  window.setTimeout(() => (toast.value = false), 5000)
}

const items = computed(() => (variant.value === 'empty' ? [] : trashItems))

/** 树洞里也能挑着捞：长按 500ms 进多选，批量放回原处（§6.4） */
const sel = useSelectMode(() => items.value.map((it) => it.id))
const selectedBytes = computed(() =>
  trashItems.filter((it) => sel.has(it.id)).reduce((s, it) => s + it.bytes, 0),
)

function restoreSelected() {
  sel.exit()
  restore()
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
      <TopBar v-else back :title="t('burrow_hollow_title')" @back="back()">
        <template #actions>
          <button
            v-if="items.length"
            class="topaction t-t2"
            @click="purging = true"
          >
            {{ t('burrow_hollow_empty_all') }}
          </button>
        </template>
      </TopBar>
    </template>

    <template v-if="items.length">
      <PageIntro
        illus="il_func_hollow"
        :title="t('burrow_hollow_summary', TRASH_TOTAL_COUNT, formatSize(TRASH_TOTAL_BYTES))"
        :sub="t('burrow_hollow_auto_clear')"
        :size="56"
      />

      <NutCard variant="group" class="hol__list">
        <!-- 这一屏左滑是「放回原处」：树洞里再往左划一次删除没有意义 -->
        <SwipeRow
          v-for="(it, i) in items"
          :key="it.id"
          action="restore"
          :disabled="sel.on.value"
          :preopen="i === 0"
          @action="restore()"
        >
          <NutListItem
            height="thumb"
            selectable
            :select-mode="sel.on.value"
            :selected="sel.has(it.id)"
            @toggle="sel.toggle(it.id)"
            @longpress="sel.enter(it.id)"
          >
            <template #leading>
              <NutThumb :size="56" :hue="it.hue" :category="it.category" />
            </template>
            <template #title>{{ it.name }}</template>
            <template #subtitle>
              <span class="num num--semi">{{ formatSize(it.bytes) }}</span>
              · {{ t('burrow_hollow_deleted_at', formatRelativeDays(it.deletedDaysAgo)) }}
            </template>
            <template #path>
              {{ t('burrow_hollow_origin', it.origin) }} ·
              {{ tp('burrow_hollow_expire_days', TRASH_KEEP_DAYS - it.deletedDaysAgo) }}
            </template>
            <template #trailing>
              <NutButton variant="pill" @click.stop="restore">
                {{ t('common_restore') }}
              </NutButton>
            </template>
          </NutListItem>
        </SwipeRow>
      </NutCard>
    </template>

    <NutEmpty
      v-else
      illus="il_empty_hollow"
      anim="leaf"
      :title="t('burrow_hollow_empty_title')"
      :desc="t('burrow_hollow_empty_desc')"
    />

    <NutDialog
      v-if="purging"
      illus="il_func_hollow"
      destructive
      :title="t('burrow_hollow_purge_title')"
      :desc="t('burrow_hollow_purge_desc')"
      :warn-text="t('dialog_delete_forever_desc')"
      :confirm-text="t('common_delete_forever')"
      :cancel-text="t('common_cancel')"
      @confirm="purging = false"
      @cancel="purging = false"
    />

    <NutSnackbar v-if="toast" :text="t('snack_restored', 1)" :bottom-offset="104" />

    <!-- 树洞里的主动作是「放回原处」，不是再删一遍 -->
    <template #bottom>
      <BulkActionBar
        v-if="sel.on.value"
        compact
        :count="sel.count.value"
        :size-text="formatSize(selectedBytes)"
        :all-selected="sel.allSelected.value"
        :delete-text="t('common_restore')"
        delete-icon="ic_refresh"
        @select-all="sel.selectAll()"
        @delete="restoreSelected"
      />
    </template>

    <template #bottomNav>
      <BottomNav active="burrow" :hidden="sel.on.value" />
    </template>
  </AppScaffold>
</template>

<style scoped>
.topaction {
  height: 44px;
  padding: 0 var(--sp-m);
  color: var(--c-error);
  font-weight: 600;
}

.hol__list {
  margin: 0 var(--sp-l);
}
</style>
