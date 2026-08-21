<script setup lang="ts">
/**
 * P-12 双胞胎松果（重复文件）。线框见 docs/UI_DESIGN.md §7 P-12。
 *
 * - 类型 Tab：图片 / 视频 / 文件。
 * - 组头「N 个一样 · 每个 xx」+ 展开箭头。
 * - 96dp 缩略图，皇冠标记建议保留的那份（ic_badge_crown）。
 * - 组内至少保留 1 项：想把最后一个未选项也选中时，
 *   按钮抖动 + Toast「总得留一颗吧～」。
 *
 * 两种形态，用 ?v= 切换（§6.12）：
 *   filled 有重复组
 *   empty  没有重复：il_empty_all_clean + sparkle，类型 Tab 与摘要一并撤掉
 */
import { computed, ref } from 'vue'
import AppScaffold from '@/components/shell/AppScaffold.vue'
import TopBar from '@/components/nav/TopBar.vue'
import BottomNav from '@/components/nav/BottomNav.vue'
import PageIntro from '@/components/biz/PageIntro.vue'
import ChipRow from '@/components/biz/ChipRow.vue'
import SectionHeader from '@/components/biz/SectionHeader.vue'
import NutCard from '@/components/base/NutCard.vue'
import NutThumb from '@/components/biz/NutThumb.vue'
import NutCheckbox from '@/components/base/NutCheckbox.vue'
import NutIcon from '@/components/asset/NutIcon.vue'
import BulkActionBar from '@/components/biz/BulkActionBar.vue'
import NutSnackbar from '@/components/base/NutSnackbar.vue'
import NutEmpty from '@/components/base/NutEmpty.vue'
import { useI18n } from '@/i18n'
import { useScreenNav } from '@/composables/useScreenNav'
import { useVariant } from '@/composables/useVariant'
import { dupGroups, DUP_SAVABLE, DUP_TOTAL_GROUPS } from '@/mock/duplicates'

const { t, formatSize } = useI18n()
const { back } = useScreenNav()
const variant = useVariant('filled')
const isEmpty = computed(() => variant.value === 'empty')

const tab = ref('image')
const tabs = computed(() => [
  { key: 'image', label: t('tidy_dup_tab_image') },
  { key: 'video', label: t('tidy_dup_tab_video') },
  { key: 'file', label: t('tidy_dup_tab_file') },
])

/** 默认勾选每组中非推荐保留的副本 */
const selected = ref(
  new Set(dupGroups.flatMap((g) => g.members.filter((m) => !m.recommended).map((m) => m.id))),
)
const shakingGroup = ref<string | null>(null)
const toast = ref(false)

function toggle(groupId: string, memberId: string) {
  const group = dupGroups.find((g) => g.id === groupId)!
  const next = new Set(selected.value)
  if (next.has(memberId)) {
    next.delete(memberId)
  } else {
    const unselectedAfter = group.members.filter((m) => m.id !== memberId && !next.has(m.id))
    if (unselectedAfter.length === 0) {
      // 组内至少保留 1 项
      shakingGroup.value = groupId
      toast.value = true
      window.setTimeout(() => (shakingGroup.value = null), 400)
      window.setTimeout(() => (toast.value = false), 3000)
      return
    }
    next.add(memberId)
  }
  selected.value = next
}

function smartSelect() {
  selected.value = new Set(
    dupGroups.flatMap((g) => g.members.filter((m) => !m.recommended).map((m) => m.id)),
  )
}

const selectedBytes = computed(() =>
  dupGroups.reduce(
    (s, g) => s + g.members.filter((m) => selected.value.has(m.id)).length * g.eachBytes,
    0,
  ),
)
const hasSelection = computed(() => !isEmpty.value && selected.value.size > 0)
</script>

<template>
  <AppScaffold :back-to-top="!hasSelection">
    <template #topBar>
      <TopBar back :title="t('tidy_dup_title')" @back="back()">
        <template v-if="!isEmpty" #actions>
          <button class="topaction t-t2" @click="smartSelect">
            {{ t('tidy_dup_smart_select') }}
          </button>
        </template>
      </TopBar>
    </template>

    <NutEmpty
      v-if="isEmpty"
      illus="il_empty_all_clean"
      anim="sparkle"
      :title="t('tidy_dup_empty_title')"
      :desc="t('tidy_dup_empty_desc')"
    />

    <template v-else>
      <ChipRow v-model="tab" :options="tabs" sticky />

      <PageIntro
        illus="il_func_duplicate_v2"
        :title="t('tidy_dup_summary', DUP_TOTAL_GROUPS, formatSize(DUP_SAVABLE))"
      />

      <!--
        每组一张卡：组头要吸顶（§6.15），而吸顶不能被祖先的 overflow: hidden 裁掉，
        所以组头放在卡外面，不再是一张大卡里的分节。
      -->
      <div
        v-for="g in dupGroups"
        :key="g.id"
        class="dgroup"
        :class="{ 'dgroup--shake': shakingGroup === g.id }"
      >
        <SectionHeader :title="t('tidy_dup_group_head', g.members.length, formatSize(g.eachBytes))">
          <template #trailing>
            <NutIcon name="ic_expand" :size="18" class="fg-muted" />
          </template>
        </SectionHeader>

        <NutCard variant="group" class="dgroup__card">
          <div class="dgroup__row scroll-x">
            <div v-for="m in g.members" :key="m.id" class="dmember">
              <div class="dmember__thumb">
                <NutThumb :size="96" :hue="m.hue" radius="var(--r-m)" />
                <NutIcon
                  v-if="m.recommended"
                  name="ic_badge_crown"
                  :size="18"
                  class="dmember__crown"
                />
                <NutCheckbox
                  class="dmember__cbx"
                  :size="22"
                  :model-value="selected.has(m.id)"
                  @update:model-value="toggle(g.id, m.id)"
                />
              </div>
              <span class="dmember__path t-c1 fg-muted ellipsis">{{ m.path }}</span>
              <span v-if="m.recommended" class="dmember__keep t-c2">
                {{ t('tidy_dup_badge_keep') }}
              </span>
            </div>
          </div>
        </NutCard>
      </div>
    </template>

    <template #bottom>
      <BulkActionBar
        v-if="hasSelection"
        compact
        :count="selected.size"
        :size-text="formatSize(selectedBytes)"
        @select-all="smartSelect"
      />
    </template>

    <template #bottomNav>
      <BottomNav active="tidy" :hidden="hasSelection" />
    </template>

    <NutSnackbar v-if="toast" :text="t('tidy_dup_keep_one')" :bottom-offset="120" />
  </AppScaffold>
</template>

<style scoped>
.topaction {
  height: 44px;
  padding: 0 var(--sp-m);
  color: var(--c-primary);
  font-weight: 600;
}

/* 组头吸顶在 50dp 的筛选行下沿 */
.dgroup {
  --stick-y: 50px;
  padding-bottom: var(--sp-l);
}

.dgroup__card {
  margin: 0 var(--sp-l);
  padding: var(--sp-xs) 0 var(--sp-m);
}

/* 取消最后一项勾选时整组抖动 */
.dgroup--shake {
  animation: dgroup-shake 400ms cubic-bezier(0.36, 0.07, 0.19, 0.97);
}
@keyframes dgroup-shake {
  0%,
  100% {
    transform: translateX(0);
  }
  20%,
  60% {
    transform: translateX(-6px);
  }
  40%,
  80% {
    transform: translateX(6px);
  }
}

/* 顶部留 8dp，避免皇冠角标被横向滚动容器裁掉 */
.dgroup__row {
  display: flex;
  gap: var(--sp-s);
  padding: var(--sp-s) var(--sp-l) 0;
}

.dmember {
  flex: none;
  width: 96px;
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.dmember__thumb {
  position: relative;
}

.dmember__crown {
  position: absolute;
  top: -6px;
  left: -4px;
}

.dmember__cbx {
  position: absolute;
  top: 5px;
  right: 5px;
}

.dmember__path {
  max-width: 96px;
}

.dmember__keep {
  color: #7a5a12;
}
/* 用收过饱和度的蜂蜜黄，不用品牌原色 —— 原色 S=90% 在暗底上会发光 */
[data-theme='dark'] .dmember__keep {
  color: #e0c486;
}
</style>
