<script setup lang="ts">
/**
 * P-09 移动/复制目标选择。线框见 docs/UI_DESIGN.md §7 P-09。
 *
 * - 全屏页，从底部推入，左上是 ✕ 而非返回箭头。
 * - 只显示文件夹。
 * - 底部空间预检：剩余空间不足时「就放这儿」置灰并提示还差多少。
 * - 同名冲突弹层：跳过 / 替换 / 两个都留 + 「以后都这样」复选框。
 *
 * 两种形态，用 ?v= 切换（§6.12）：
 *   filled 这一层有子文件夹
 *   empty  这一层没有子文件夹：il_empty_folder + breathe。
 *          底部「新建文件夹 / 就放这儿」照常可用，空目录本来就是个合法的落点
 */
import { computed, ref } from 'vue'
import AppScaffold from '@/components/shell/AppScaffold.vue'
import TopBar from '@/components/nav/TopBar.vue'
import PathBreadcrumb from '@/components/biz/PathBreadcrumb.vue'
import NutCard from '@/components/base/NutCard.vue'
import NutListItem from '@/components/base/NutListItem.vue'
import NutIcon from '@/components/asset/NutIcon.vue'
import NutButton from '@/components/base/NutButton.vue'
import BottomActionBar from '@/components/biz/BottomActionBar.vue'
import NutSheet from '@/components/base/NutSheet.vue'
import NutCheckbox from '@/components/base/NutCheckbox.vue'
import NutEmpty from '@/components/base/NutEmpty.vue'
import { useI18n } from '@/i18n'
import { useScreenNav } from '@/composables/useScreenNav'
import { useVariant } from '@/composables/useVariant'
import { moveTargets } from '@/mock/files'
import { FREE_BYTES } from '@/mock/storage'
import { GB } from '@/mock/types'

const { t, tp, formatSize } = useI18n()
const { back } = useScreenNav()
const variant = useVariant('filled')
const isEmpty = computed(() => variant.value === 'empty')

const MOVING_COUNT = 12
const NEEDED = 2.1 * GB
const enoughRoom = FREE_BYTES >= NEEDED

const conflict = ref(variant.value === 'sheet')
const remember = ref(false)

const shortcuts = computed(() => [
  { key: 'dl', label: t('pantry_shortcut_download'), icon: 'ic_cat_archive' },
  { key: 'album', label: t('pantry_shortcut_album'), icon: 'ic_cat_image' },
  { key: 'doc', label: t('pantry_shortcut_doc'), icon: 'ic_cat_doc' },
])

const crumbs = computed(() => [t('common_internal_storage'), 'Documents'])
</script>

<template>
  <AppScaffold>
    <template #topBar>
      <TopBar close :title="t('pantry_move_title', MOVING_COUNT)" @back="back()">
        <div class="mv__crumbs"><PathBreadcrumb :segments="crumbs" compact /></div>
      </TopBar>
    </template>

    <div class="shortcuts scroll-x">
      <button v-for="s in shortcuts" :key="s.key" class="shortcut">
        <NutIcon :name="s.icon" :size="24" />
        <span class="t-c2 ellipsis">{{ s.label }}</span>
      </button>
    </div>

    <NutEmpty
      v-if="isEmpty"
      illus="il_empty_folder"
      anim="breathe"
      :title="t('pantry_move_empty_title')"
      :desc="t('pantry_move_empty_desc')"
    />

    <NutCard v-else variant="group" class="mv__list">
      <NutListItem v-for="f in moveTargets" :key="f.id" height="single" show-chevron>
        <template #leading>
          <span class="mv__tile"><NutIcon name="ic_folder" :size="24" /></span>
        </template>
        <template #title>{{ f.name }}</template>
        <template #trailing>
          <span class="t-c1 fg-muted">{{ tp('pantry_folder_items', f.count) }}</span>
        </template>
      </NutListItem>
    </NutCard>

    <template #bottom="{ scrolled }">
      <BottomActionBar dual :scrolled="scrolled">
        <template #hint>
          <p class="mv__space t-c1" :class="enoughRoom ? 'fg-muted' : 'fg-danger'">
            {{
              enoughRoom
                ? t('pantry_move_space', formatSize(FREE_BYTES), formatSize(NEEDED))
                : t('pantry_move_space_short', formatSize(NEEDED - FREE_BYTES))
            }}
          </p>
        </template>
        <template #secondary>
          <NutButton variant="secondary">{{ t('pantry_new_folder') }}</NutButton>
        </template>
        <template #primary>
          <NutButton block :disabled="!enoughRoom" @click="conflict = true">
            {{ t('pantry_move_confirm') }}
          </NutButton>
        </template>
      </BottomActionBar>
    </template>

    <NutSheet v-if="conflict" :title="t('pantry_conflict_title')" @close="conflict = false">
      <div class="conf">
        <button class="conf__opt t-t1" @click="conflict = false">
          {{ t('pantry_conflict_skip') }}
        </button>
        <button class="conf__opt t-t1" @click="conflict = false">
          {{ t('pantry_conflict_replace') }}
        </button>
        <button class="conf__opt t-t1" @click="conflict = false">
          {{ t('pantry_conflict_keep_both') }}
        </button>
        <label class="conf__remember t-t2">
          <NutCheckbox v-model="remember" :size="22" />
          {{ t('pantry_conflict_remember') }}
        </label>
      </div>
    </NutSheet>
  </AppScaffold>
</template>

<style scoped>
.mv__crumbs {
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
}

.mv__list {
  margin: 0 var(--sp-l);
}

/* 柔和同色系 tile 图标，与 P-04 / P-25 一致 */
.mv__tile {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 40px;
  height: 40px;
  border-radius: var(--r-m);
  background: color-mix(in srgb, var(--c-secondary) 14%, transparent);
  color: var(--c-secondary);
}

.mv__space {
  margin: 0;
}

.conf {
  display: flex;
  flex-direction: column;
  padding: 0 var(--sp-l);
}

.conf__opt {
  height: 56px;
  text-align: left;
  color: var(--c-on-surface);
  border-bottom: 1px solid var(--c-outline-variant);
}

.conf__remember {
  display: flex;
  align-items: center;
  gap: var(--sp-s);
  height: 56px;
  color: var(--c-on-surface-variant);
}
</style>
