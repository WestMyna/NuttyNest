<script setup lang="ts">
/**
 * P-08 搜索。线框见 docs/UI_DESIGN.md §7 P-08。
 *
 * - 搜索框 44dp radius-full，右侧「取消」。
 * - 类型 Chip + 大小/时间下拉。
 * - 空查询显示「最近找过」历史 Chip；有结果高亮关键字为橙色；
 *   无结果走 il_empty_search 空态。
 */
import { computed, ref } from 'vue'
import AppScaffold from '@/components/shell/AppScaffold.vue'
import SelectTopBar from '@/components/nav/SelectTopBar.vue'
import BottomNav from '@/components/nav/BottomNav.vue'
import BulkActionBar from '@/components/biz/BulkActionBar.vue'
import NutChip from '@/components/base/NutChip.vue'
import NutCard from '@/components/base/NutCard.vue'
import NutListItem from '@/components/base/NutListItem.vue'
import NutIcon from '@/components/asset/NutIcon.vue'
import NutThumb from '@/components/biz/NutThumb.vue'
import NutEmpty from '@/components/base/NutEmpty.vue'
import RowMoreSheet from '@/components/biz/RowMoreSheet.vue'
import NutSnackbar from '@/components/base/NutSnackbar.vue'
import { useI18n } from '@/i18n'
import { useScreenNav } from '@/composables/useScreenNav'
import { useSelectMode } from '@/composables/useSelectMode'
import { useVariant } from '@/composables/useVariant'
import { searchHistory, searchHistoryEn, searchResults } from '@/mock/files'

const { t, tp, formatSize, isEn } = useI18n()
const { go, back } = useScreenNav()
const variant = useVariant('filled')

const query = ref(
  variant.value === 'empty' ? (isEn.value ? 'missing' : '不存在') : isEn.value ? 'contract' : '合同',
)
const type = ref('all')

const types = computed(() => [
  { key: 'all', label: t('common_all') },
  { key: 'image', label: t('cat_image') },
  { key: 'video', label: t('cat_video') },
  { key: 'doc', label: t('cat_doc') },
])

const history = computed(() => (isEn.value ? searchHistoryEn : searchHistory))

/** mock 数据是中文文件名，英文环境下用 contract 作为等价关键字命中同一批结果 */
const results = computed(() => {
  const q = query.value.trim()
  if (!q) return []
  const key = isEn.value && q.toLowerCase() === 'contract' ? '合同' : q
  return searchResults.filter((f) => f.name.includes(key))
})

/** 搜到了再挑：长按某条结果进多选（§6.4） */
const sel = useSelectMode(() => results.value.map((f) => f.id))
const selectedBytes = computed(() =>
  searchResults.filter((f) => sel.has(f.id)).reduce((s, f) => s + f.bytes, 0),
)

/**
 * 搜索结果不接左滑：这里的一行只是别处那份文件的一个投影，
 * 顺手划掉容易误伤，删除留在 ··· 弹层里走一次确认。
 */
const moreFor = ref<string | null>(null)
const swipedToast = ref(false)

function sendToHollow() {
  moreFor.value = null
  swipedToast.value = true
  window.setTimeout(() => (swipedToast.value = false), 5000)
}

/** 关键字高亮：拆成 命中前 / 命中 / 命中后 三段 */
function highlight(name: string): { text: string; hit: boolean }[] {
  const q = query.value.trim()
  const key = isEn.value && q.toLowerCase() === 'contract' ? '合同' : q
  if (!key) return [{ text: name, hit: false }]
  const i = name.indexOf(key)
  if (i < 0) return [{ text: name, hit: false }]
  return [
    { text: name.slice(0, i), hit: false },
    { text: name.slice(i, i + key.length), hit: true },
    { text: name.slice(i + key.length), hit: false },
  ].filter((p) => p.text)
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
      <div v-else class="srch__bar">
        <button class="tbicon" :aria-label="t('a11y_back')" @click="back()">
          <NutIcon name="ic_back" :size="24" />
        </button>
        <div class="srch__field">
          <NutIcon name="ic_search" :size="20" />
          <input v-model="query" class="t-t2" :placeholder="t('pantry_search_hint')" />
          <button v-if="query" class="srch__clear tap44" @click="query = ''">
            <NutIcon name="ic_close" :size="16" />
          </button>
        </div>
        <button class="srch__cancel t-t2 tap44" @click="back()">
          {{ t('pantry_search_cancel') }}
        </button>
      </div>
    </template>

    <!--
      类型 Chip 与两个下拉 Chip 摊在同一行里，不套 ChipRow：
      套了就是滚动容器里再套一个滚动容器，而且左边距来自子组件、右边距来自父容器，
      两侧的 16dp 由两条不同的规则拼出来（§5.4 横向边距只由一处给）。
    -->
    <div class="srch__filters scroll-x">
      <NutChip
        v-for="o in types"
        :key="o.key"
        :selected="o.key === type"
        @click="type = o.key"
      >
        {{ o.label }}
      </NutChip>
      <NutChip>{{ t('pantry_search_filter_size') }} <NutIcon name="ic_expand" :size="14" /></NutChip>
      <NutChip>{{ t('pantry_search_filter_time') }} <NutIcon name="ic_expand" :size="14" /></NutChip>
    </div>

    <template v-if="!query.trim()">
      <div class="srch__histhead">
        <span class="t-c1 fg-muted">{{ t('pantry_search_recent') }}</span>
        <button class="t-c1 fg-primary tap44">{{ t('pantry_search_clear') }}</button>
      </div>
      <div class="srch__hist">
        <NutChip v-for="h in history" :key="h" @click="query = h">
          <NutIcon name="ic_refresh" :size="14" />
          {{ h }}
        </NutChip>
      </div>
    </template>

    <template v-else-if="results.length">
      <p class="srch__count t-t2">{{ tp('pantry_search_found', results.length) }}</p>
      <NutCard variant="group" class="srch__list">
        <NutListItem
          v-for="f in results"
          :key="f.id"
          height="double"
          show-more
          selectable
          :select-mode="sel.on.value"
          :selected="sel.has(f.id)"
          @toggle="sel.toggle(f.id)"
          @longpress="sel.enter(f.id)"
          @more="moreFor = f.name"
        >
          <template #leading><NutThumb :size="44" :hue="f.hue" :category="f.category" /></template>
          <template #title>
            <span v-for="(p, i) in highlight(f.name)" :key="i" :class="{ hit: p.hit }">{{
              p.text
            }}</span>
          </template>
          <template #subtitle>
            <span class="num num--semi">{{ formatSize(f.bytes) }}</span> · {{ f.path }}
          </template>
        </NutListItem>
      </NutCard>
    </template>

    <NutEmpty
      v-else
      illus="il_empty_search"
      anim="sway"
      :title="t('pantry_search_empty_title')"
      :desc="t('pantry_search_empty_desc')"
    />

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
  flex: none;
}

.srch__bar {
  display: flex;
  align-items: center;
  gap: 4px;
  min-height: 56px;
  padding: 0 var(--sp-s);
}

/* 搜索框 44dp radius-full */
.srch__field {
  flex: 1;
  min-width: 0;
  display: flex;
  align-items: center;
  gap: var(--sp-s);
  height: 44px;
  padding: 0 var(--sp-m);
  border-radius: var(--r-full);
  background: var(--c-surface-variant);
  color: var(--c-on-surface-variant);
}
.srch__field input {
  flex: 1;
  min-width: 0;
  color: var(--c-on-surface);
}
.srch__field input::placeholder {
  color: var(--c-on-surface-variant);
}

.srch__clear {
  display: flex;
  color: var(--c-on-surface-variant);
}

.srch__cancel {
  flex: none;
  padding: 0 var(--sp-s);
  color: var(--c-primary);
  font-weight: 600;
}

/* 筛选行吸顶（§6.15）：结果多到要滚时，换类型不用先滚回去。
   上下 8dp + Chip 34dp = 50dp，与 ChipRow 的吸顶版对齐 */
.srch__filters {
  position: sticky;
  top: 0;
  z-index: 12;
  display: flex;
  align-items: center;
  gap: var(--sp-s);
  padding: var(--sp-s) var(--sp-l);
  background: var(--c-background);
}

.srch__histhead {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 var(--sp-l) var(--sp-s);
}

.srch__hist {
  display: flex;
  flex-wrap: wrap;
  gap: var(--sp-s);
  padding: 0 var(--sp-l);
}

.srch__count {
  padding: 0 var(--sp-l) var(--sp-m);
  color: var(--c-on-surface);
  font-weight: 600;
}

.srch__list {
  margin: 0 var(--sp-l);
}

/* 关键字高亮橙色 */
.hit {
  color: var(--c-primary);
}
</style>
