<script setup lang="ts">
/**
 * P-17 小松的建议（智能清理推荐）。
 *
 * 推导说明：UI_DESIGN §7 没有给这一屏的线框，布局依据 PRD 的 F3-01 智能清理推荐
 * 推导，复用 §6.10 的分组卡片结构 + §6.2 的建议卡片语汇。
 * Android 端参考时请注意这不是文档原文规范。
 *
 * - 按 PRD F3-01 的 safety 打分分两组：safety >= 0.5 归「可以放心删」并默认勾选，
 *   < 0.5 归「看看再说」默认不勾选。
 * - 每条都写明理由，这是这个功能与普通清理列表的核心差别。
 * - 长按或右侧菜单可以「这条不用提了」，对应 PRD 里的负反馈降权。
 *
 * 空态（§6.12）：建议全被忽略、或本来就没有建议时，走 il_empty_all_clean + sparkle。
 * 这一屏的空态不需要 ?v= —— 把几条建议都点「不用提了」就能走到，
 * ?v=empty 只是让 Gallery 里能直接看到。
 */
import { computed, ref } from 'vue'
import AppScaffold from '@/components/shell/AppScaffold.vue'
import TopBar from '@/components/nav/TopBar.vue'
import BottomNav from '@/components/nav/BottomNav.vue'
import NutIllus from '@/components/asset/NutIllus.vue'
import SectionHeader from '@/components/biz/SectionHeader.vue'
import NutCard from '@/components/base/NutCard.vue'
import NutCheckbox from '@/components/base/NutCheckbox.vue'
import BottomPrimaryAction from '@/components/biz/BottomPrimaryAction.vue'
import NutBadge from '@/components/base/NutBadge.vue'
import NutEmpty from '@/components/base/NutEmpty.vue'
import { useI18n } from '@/i18n'
import { useCountUp } from '@/composables/useCountUp'
import { useScreenNav } from '@/composables/useScreenNav'
import { useVariant } from '@/composables/useVariant'
import { picks } from '@/mock/trend'

const { t, tp, formatSize, formatSizeParts } = useI18n()
const { back } = useScreenNav()
const variant = useVariant('filled')

const ignored = ref(new Set<string>())
const selected = ref(new Set(picks.filter((p) => p.safety >= 0.5).map((p) => p.id)))

function toggle(id: string) {
  const next = new Set(selected.value)
  if (next.has(id)) next.delete(id)
  else next.add(id)
  selected.value = next
}

function ignore(id: string) {
  ignored.value = new Set([...ignored.value, id])
  const next = new Set(selected.value)
  next.delete(id)
  selected.value = next
}

const live = computed(() =>
  variant.value === 'empty' ? [] : picks.filter((p) => !ignored.value.has(p.id)),
)
const isEmpty = computed(() => live.value.length === 0)
const groups = computed(() => [
  { key: 'safe', titleKey: 'nest_picks_safe', items: live.value.filter((p) => p.safety >= 0.5) },
  { key: 'review', titleKey: 'nest_picks_review', items: live.value.filter((p) => p.safety < 0.5) },
])

const totalBytes = computed(() => live.value.reduce((s, p) => s + p.bytes, 0))
const selectedBytes = computed(() =>
  live.value.filter((p) => selected.value.has(p.id)).reduce((s, p) => s + p.bytes, 0),
)

const animated = useCountUp(() => totalBytes.value, 800)
const headline = computed(() => formatSizeParts(animated.value))
</script>

<template>
  <AppScaffold>
    <template #topBar>
      <TopBar back :title="t('nest_picks_title')" @back="back()" />
    </template>

    <NutEmpty
      v-if="isEmpty"
      illus="il_empty_all_clean"
      anim="sparkle"
      :title="t('nest_picks_empty_title')"
      :desc="t('nest_picks_empty_desc')"
    />

    <template v-else>
      <div class="picks__hero">
        <NutIllus name="il_func_suggest" :size="88" />
        <div class="picks__headline">
          <div class="picks__value">
            <span class="t-d2 num">{{ headline.value }}</span>
            <span class="picks__unit t-t1 num num--semi">{{ headline.unit }}</span>
          </div>
          <p class="t-c1 fg-muted">
            {{ t('nest_picks_summary', live.length, formatSize(totalBytes)) }}
          </p>
        </div>
      </div>

      <template v-for="g in groups" :key="g.key">
        <div v-if="g.items.length" class="grp">
          <SectionHeader :title="t(g.titleKey)" />
          <div class="grp__cards">
            <NutCard v-for="p in g.items" :key="p.id" class="pick">
              <NutCheckbox
                class="pick__cbx"
                :model-value="selected.has(p.id)"
                @update:model-value="toggle(p.id)"
              />
              <NutIllus :name="p.illus" :size="48" class="pick__illus" />
              <div class="pick__body">
                <div class="pick__head">
                  <span class="pick__title t-t1 ellipsis">{{ t(p.titleKey) }}</span>
                  <NutBadge :tone="p.safety >= 0.5 ? 'safe' : 'notice'">
                    {{ p.safety >= 0.5 ? t('nest_picks_safe') : t('nest_picks_review') }}
                  </NutBadge>
                </div>
                <div class="pick__meta t-c1 fg-muted">
                  {{ tp('common_items', p.count) }} ·
                  <span class="num num--semi">{{ formatSize(p.bytes) }}</span>
                </div>
                <div class="pick__reasonrow">
                  <span class="pick__reason t-c1 ellipsis">{{ t(p.reasonKey) }}</span>
                  <button class="pick__ignore t-c2 tap44" @click="ignore(p.id)">
                    {{ t('nest_picks_ignore') }}
                  </button>
                </div>
              </div>
            </NutCard>
          </div>
        </div>
      </template>
    </template>

    <template #bottom>
      <BottomPrimaryAction v-if="!isEmpty" :disabled="selected.size === 0">
        {{ t('nest_picks_do_all', formatSize(selectedBytes)) }}
      </BottomPrimaryAction>
    </template>

    <template #bottomNav>
      <BottomNav active="nest" />
    </template>
  </AppScaffold>
</template>

<style scoped>
.picks__hero {
  display: flex;
  align-items: center;
  gap: var(--sp-l);
  padding: var(--sp-s) var(--sp-l) var(--sp-xl);
}

.picks__headline {
  flex: 1;
  min-width: 0;
}

.picks__value {
  display: flex;
  align-items: baseline;
  gap: 4px;
  color: var(--c-on-background);
}
.picks__unit {
  color: var(--c-on-surface-variant);
}

.grp {
  padding-bottom: var(--sp-l);
}

.grp__cards {
  display: flex;
  flex-direction: column;
  gap: var(--sp-m);
  padding: 0 var(--sp-l);
}

/* 勾选框与插画相对整卡垂直居中，不再顶在高卡片顶部 */
.pick {
  display: flex;
  align-items: center;
  gap: var(--sp-m);
}

.pick__cbx,
.pick__illus {
  align-self: center;
}

.pick__body {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 3px;
}

/* 标题行并入语义徽标：标题占满、可省略，徽标定宽不被挤压 */
.pick__head {
  display: flex;
  align-items: center;
  gap: var(--sp-s);
}
.pick__title {
  flex: 1;
  min-width: 0;
  color: var(--c-on-surface);
}
.pick__head :deep(.badge) {
  flex: none;
}

/* 理由与「不用提了」同排：理由靠左省略，动作靠右定宽 */
.pick__reasonrow {
  display: flex;
  align-items: center;
  gap: var(--sp-s);
}
.pick__reason {
  flex: 1;
  min-width: 0;
  color: var(--c-secondary);
}

.pick__ignore {
  flex: none;
  color: var(--c-on-surface-variant);
  white-space: nowrap;
}

</style>
