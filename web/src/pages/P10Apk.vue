<script setup lang="ts">
/**
 * P-10 待拆的礼物盒（APK 管理）。线框见 docs/UI_DESIGN.md §7 P-10。
 *
 * - 分三组：可以删（已装同版本 / 更新版）、你决定（未安装）、已损坏。
 * - §10.2 状态不只靠颜色：每个状态标签除颜色外都带文字。
 * - 「可以删」组默认全部勾选，其余默认不勾。
 * - 底部主按钮吸底，数值随勾选变化。
 *
 * 两种形态，用 ?v= 切换（§6.12）：
 *   filled 有礼物盒
 *   empty  一个都没有：il_empty_box + sway，摘要与底部按钮一并撤掉
 */
import { computed, ref } from 'vue'
import AppScaffold from '@/components/shell/AppScaffold.vue'
import TopBar from '@/components/nav/TopBar.vue'
import BottomNav from '@/components/nav/BottomNav.vue'
import PageIntro from '@/components/biz/PageIntro.vue'
import SectionHeader from '@/components/biz/SectionHeader.vue'
import NutCard from '@/components/base/NutCard.vue'
import NutListItem from '@/components/base/NutListItem.vue'
import NutThumb from '@/components/biz/NutThumb.vue'
import NutBadge from '@/components/base/NutBadge.vue'
import NutButton from '@/components/base/NutButton.vue'
import BottomPrimaryAction from '@/components/biz/BottomPrimaryAction.vue'
import NutEmpty from '@/components/base/NutEmpty.vue'
import { useI18n } from '@/i18n'
import { useScreenNav } from '@/composables/useScreenNav'
import { useVariant } from '@/composables/useVariant'
import { apks } from '@/mock/apps'
import { GB } from '@/mock/types'

const { t, formatSize } = useI18n()
const { back } = useScreenNav()
const variant = useVariant('filled')
const isEmpty = computed(() => variant.value === 'empty')

const groups = computed(() => [
  {
    key: 'safe',
    titleKey: 'tidy_apk_group_safe',
    items: apks.filter((a) => a.status === 'same' || a.status === 'newer'),
  },
  {
    key: 'review',
    titleKey: 'tidy_apk_group_review',
    items: apks.filter((a) => a.status === 'not_installed'),
  },
  {
    key: 'broken',
    titleKey: 'tidy_apk_group_broken',
    items: apks.filter((a) => a.status === 'broken'),
  },
])

const selected = ref(
  new Set(apks.filter((a) => a.status === 'same' || a.status === 'newer').map((a) => a.id)),
)

function toggle(id: string) {
  const next = new Set(selected.value)
  if (next.has(id)) next.delete(id)
  else next.add(id)
  selected.value = next
}

function toggleGroup(ids: string[]) {
  const allIn = ids.every((id) => selected.value.has(id))
  const next = new Set(selected.value)
  for (const id of ids) {
    if (allIn) next.delete(id)
    else next.add(id)
  }
  selected.value = next
}

const selectedBytes = computed(() =>
  apks.filter((a) => selected.value.has(a.id)).reduce((s, a) => s + a.bytes, 0),
)

const tone = {
  same: 'safe',
  newer: 'safe',
  not_installed: 'neutral',
  broken: 'danger',
} as const
</script>

<template>
  <AppScaffold>
    <template #topBar>
      <TopBar back :title="t('tidy_apk_title')" @back="back()" />
    </template>

    <NutEmpty
      v-if="isEmpty"
      illus="il_empty_box"
      anim="sway"
      :title="t('tidy_apk_empty_title')"
      :desc="t('tidy_apk_empty_desc')"
    />

    <template v-else>
      <PageIntro
        illus="il_func_apk"
        :title="t('tidy_apk_summary', apks.length, formatSize(3.4 * GB))"
        :sub="t('tidy_apk_summary_sub', 8)"
        :size="56"
      />

      <template v-for="g in groups" :key="g.key">
        <div v-if="g.items.length" class="grp">
          <SectionHeader
            :title="t(g.titleKey)"
            :count="`(${g.items.length})`"
            selectable
            :all-selected="g.items.every((i) => selected.has(i.id))"
            @select-all="toggleGroup(g.items.map((i) => i.id))"
          />
          <NutCard variant="group" class="grp__card">
            <NutListItem
              v-for="a in g.items"
              :key="a.id"
              height="thumb"
              selectable
              :selected="selected.has(a.id)"
              @toggle="toggle(a.id)"
            >
              <template #leading>
                <NutThumb :size="48" :hue="a.hue" radius="var(--r-m)" />
              </template>
              <template #title>{{ a.name }} <span class="fg-muted">{{ a.version }}</span></template>
              <!--
                状态标签跟着大小走第二行（§7 P-10 线框）：挪到行尾的话，
                英文标签会把应用名挤成一个字。未安装的那几行只留「装上」按钮 ——
                按钮本身已经说明了状态，两个都放，英文下第二行也放不下。
              -->
              <template #subtitle>
                <span class="apk__sub">
                  <span class="num num--semi">{{ formatSize(a.bytes) }}</span>
                  <NutBadge v-if="a.status !== 'not_installed'" :tone="tone[a.status]">
                    {{ t(`tidy_apk_tag_${a.status}`) }}
                  </NutBadge>
                </span>
              </template>
              <template v-if="a.status === 'not_installed'" #trailing>
                <NutButton variant="pill">{{ t('common_install') }}</NutButton>
              </template>
            </NutListItem>
          </NutCard>
        </div>
      </template>
    </template>

    <template #bottom>
      <BottomPrimaryAction v-if="!isEmpty" :disabled="selected.size === 0">
        {{ t('tidy_apk_action', formatSize(selectedBytes)) }}
      </BottomPrimaryAction>
    </template>

    <template #bottomNav>
      <BottomNav active="tidy" />
    </template>
  </AppScaffold>
</template>

<style scoped>
.grp {
  padding-bottom: var(--sp-l);
}

.grp__card {
  margin: 0 var(--sp-l);
}

.apk__sub {
  display: flex;
  align-items: center;
  gap: var(--sp-s);
}

</style>
