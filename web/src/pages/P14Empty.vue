<script setup lang="ts">
/**
 * P-14 空壳松果 / 空抽屉。
 *
 * 推导说明：UI_DESIGN §7 没有给这一屏的线框，布局依据 PRD 的
 * F2-05 空文件 与 F2-06 空目录 两条功能推导，复用 §6 已有组件规范
 * （Chip 切换 + PageIntro + 列表 + 批量操作栏）。Android 端参考时请注意
 * 这不是文档原文规范。
 *
 * - 两个 Tab：空壳松果（0 字节文件）/ 空抽屉（空目录）。
 * - 空目录额外标注嵌套层数，避免用户误以为只删一层。
 * - 单项体积为 0，因此批量栏的容量位显示 0 B，靠数量说话。
 *
 * 两种形态，用 ?v= 切换（§6.12）：
 *   filled 有空壳
 *   empty  当前 Tab 没有空壳：il_empty_all_clean + sparkle，Tab 保留方便切另一边看
 */
import { computed, ref } from 'vue'
import AppScaffold from '@/components/shell/AppScaffold.vue'
import TopBar from '@/components/nav/TopBar.vue'
import BottomNav from '@/components/nav/BottomNav.vue'
import PageIntro from '@/components/biz/PageIntro.vue'
import ChipRow from '@/components/biz/ChipRow.vue'
import NutCard from '@/components/base/NutCard.vue'
import NutListItem from '@/components/base/NutListItem.vue'
import NutIcon from '@/components/asset/NutIcon.vue'
import BulkActionBar from '@/components/biz/BulkActionBar.vue'
import NutEmpty from '@/components/base/NutEmpty.vue'
import { useI18n } from '@/i18n'
import { useScreenNav } from '@/composables/useScreenNav'
import { useVariant } from '@/composables/useVariant'
import { emptyDirs, emptyFiles } from '@/mock/files'

const { t, formatSize } = useI18n()
const { back } = useScreenNav()
const variant = useVariant('filled')

const tab = ref('file')
const tabs = computed(() => [
  { key: 'file', label: t('tidy_empty_tab_file') },
  { key: 'dir', label: t('tidy_empty_tab_dir') },
])

const selected = ref(
  new Set<string>(variant.value === 'selected' ? emptyFiles.slice(0, 2).map((file) => file.id) : []),
)

function toggle(id: string) {
  const next = new Set(selected.value)
  if (next.has(id)) next.delete(id)
  else next.add(id)
  selected.value = next
}

const currentIds = computed(() =>
  tab.value === 'file' ? emptyFiles.map((f) => f.id) : emptyDirs.map((d) => d.id),
)

function selectAll() {
  const allIn = currentIds.value.every((id) => selected.value.has(id))
  const next = new Set(selected.value)
  for (const id of currentIds.value) {
    if (allIn) next.delete(id)
    else next.add(id)
  }
  selected.value = next
}

const hasSelection = computed(() => selected.value.size > 0)
const isEmptyList = computed(
  () =>
    variant.value === 'empty' ||
    (tab.value === 'file' ? emptyFiles.length === 0 : emptyDirs.length === 0),
)
</script>

<template>
  <AppScaffold :back-to-top="!hasSelection">
    <template #topBar>
      <TopBar back :title="t('tidy_empty_title')" @back="back()" />
    </template>

    <ChipRow v-model="tab" :options="tabs" sticky />

    <NutEmpty
      v-if="isEmptyList"
      illus="il_empty_all_clean"
      anim="sparkle"
      :title="t('tidy_empty_none_title')"
      :desc="t('tidy_empty_none_desc')"
    />

    <template v-else>
      <PageIntro
        illus="il_func_empty"
        :title="
          tab === 'file'
            ? t('tidy_empty_summary', emptyFiles.length)
            : t('tidy_empty_dir_summary', emptyDirs.length)
        "
      />

      <div class="emp__list">
        <template v-if="tab === 'file'">
          <NutCard
            v-for="f in emptyFiles"
            :key="f.id"
            class="emp__item"
          >
            <NutListItem
              height="double"
              selectable
              :selected="selected.has(f.id)"
              @toggle="toggle(f.id)"
            >
              <template #leading><NutIcon name="ic_nut" :size="28" /></template>
              <template #title>{{ f.name }}</template>
              <template #subtitle>{{ t('tidy_empty_zero_byte') }} · {{ f.path }}</template>
            </NutListItem>
          </NutCard>
        </template>

        <template v-else>
          <NutCard
            v-for="d in emptyDirs"
            :key="d.id"
            class="emp__item"
          >
            <NutListItem
              height="double"
              selectable
              :selected="selected.has(d.id)"
              @toggle="toggle(d.id)"
            >
              <template #leading><NutIcon name="ic_folder" :size="28" class="emp__folder" /></template>
              <template #title>{{ d.name }}</template>
              <template #subtitle>{{ d.path }}</template>
              <template v-if="d.nested > 0" #path>{{ t('tidy_empty_nested', d.nested) }}</template>
            </NutListItem>
          </NutCard>
        </template>
      </div>
    </template>

    <template #bottom>
      <BulkActionBar
        v-if="hasSelection"
        compact
        :count="selected.size"
        :size-text="formatSize(0)"
        :all-selected="currentIds.every((id) => selected.has(id))"
        @select-all="selectAll"
      />
    </template>

    <template #bottomNav>
      <BottomNav active="tidy" :hidden="hasSelection" />
    </template>
  </AppScaffold>
</template>

<style scoped>
.emp__tabs {
  padding-bottom: var(--sp-s);
}

.emp__list {
  display: flex;
  flex-direction: column;
  gap: 10px;
  margin: 0 var(--sp-l);
}

.emp__item {
  padding: 0;
  overflow: hidden;
}

.emp__folder {
  color: var(--c-secondary);
}
</style>
