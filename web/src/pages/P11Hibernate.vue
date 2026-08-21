<script setup lang="ts">
/**
 * P-11 冬眠的伙伴（不常用 App）。线框见 docs/UI_DESIGN.md §7 P-11。
 *
 * 两种整页形态，用 ?v= 切换：
 *   granted 已授权使用记录：分「睡得很沉 · 90 天以上」与「打盹中 · 30-89 天」两组
 *   denied  未授权：整页替换为 il_scene_permission + 去开启 / 先不用
 *
 * App 图标右上挂睡帽角标 ic_badge_sleep（16dp）。
 */
import { computed } from 'vue'
import AppScaffold from '@/components/shell/AppScaffold.vue'
import TopBar from '@/components/nav/TopBar.vue'
import BottomNav from '@/components/nav/BottomNav.vue'
import PageIntro from '@/components/biz/PageIntro.vue'
import AppRow from '@/components/biz/AppRow.vue'
import SectionHeader from '@/components/biz/SectionHeader.vue'
import NutCard from '@/components/base/NutCard.vue'
import NutIcon from '@/components/asset/NutIcon.vue'
import NutEmpty from '@/components/base/NutEmpty.vue'
import NutButton from '@/components/base/NutButton.vue'
import { useI18n } from '@/i18n'
import { useScreenNav } from '@/composables/useScreenNav'
import { useVariant } from '@/composables/useVariant'
import { hibernatingApps } from '@/mock/apps'

const { t, formatSize } = useI18n()
const { go, back } = useScreenNav()
const variant = useVariant('granted')

const deep = hibernatingApps.filter((a) => a.sleptDays >= 90)
const light = hibernatingApps.filter((a) => a.sleptDays < 90)
const totalBytes = hibernatingApps.reduce((s, a) => s + a.appBytes + a.dataBytes, 0)

const groups = computed(() => [
  { key: 'deep', titleKey: 'tidy_hibernate_group_deep', items: deep },
  { key: 'light', titleKey: 'tidy_hibernate_group_light', items: light },
])
</script>

<template>
  <AppScaffold>
    <template #topBar>
      <TopBar back :title="t('tidy_hibernate_title')" @back="back()">
        <template #actions>
          <button class="tbicon"><NutIcon name="ic_sort" :size="24" /></button>
        </template>
      </TopBar>
    </template>

    <template v-if="variant === 'granted'">
      <PageIntro
        illus="il_func_hibernate"
        :title="t('tidy_hibernate_summary', hibernatingApps.length)"
        :sub="t('tidy_hibernate_summary_sub', formatSize(totalBytes))"
        :size="56"
      />

      <template v-for="g in groups" :key="g.key">
        <div v-if="g.items.length" class="grp">
          <SectionHeader :title="t(g.titleKey)" :count="String(g.items.length)" />
          <NutCard variant="group" class="grp__card">
            <AppRow
              v-for="a in g.items"
              :key="a.id"
              :name="a.name"
              :hue="a.hue"
              sleeping
              :subtitle="`${formatSize(a.appBytes + a.dataBytes)} · ${t('tidy_hibernate_slept', a.sleptDays)}`"
              :action-text="t('common_uninstall')"
            />
          </NutCard>
        </div>
      </template>
    </template>

    <NutEmpty
      v-else
      illus="il_scene_permission"
      anim="breathe"
      :title="t('tidy_hibernate_perm_title')"
      :desc="t('tidy_hibernate_perm_desc')"
    >
      <template #action>
        <div class="perm__actions">
          <NutButton @click="go('P-22')">{{ t('common_go_enable') }}</NutButton>
          <NutButton variant="text" @click="back()">{{ t('common_not_now') }}</NutButton>
        </div>
      </template>
    </NutEmpty>

    <template #bottomNav>
      <BottomNav active="tidy" />
    </template>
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

.grp {
  padding-bottom: var(--sp-l);
}

.grp__card {
  margin: 0 var(--sp-l);
}

.perm__actions {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: var(--sp-xs);
}
</style>
