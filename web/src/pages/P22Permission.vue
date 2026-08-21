<script setup lang="ts">
/**
 * P-22 权限说明页。线框见 docs/UI_DESIGN.md §7 P-22。
 *
 * 两种形态，对应 PRD §6 的双轨权限策略，用 ?v= 切换：
 *   cn   国内版：全文件访问（MANAGE_EXTERNAL_STORAGE）单独一屏，
 *        额外提供「只授权部分目录」的次要入口。
 *   play Play 版：引导 SAF 目录授权，说明改为「选一个文件夹给小松看看」。
 *
 * 承诺三条固定展示，折叠区解释为什么需要这个权限。
 */
import { computed, ref } from 'vue'
import AppScaffold from '@/components/shell/AppScaffold.vue'
import TopBar from '@/components/nav/TopBar.vue'
import NutIllus from '@/components/asset/NutIllus.vue'
import NutIcon from '@/components/asset/NutIcon.vue'
import NutButton from '@/components/base/NutButton.vue'
import BottomActionBar from '@/components/biz/BottomActionBar.vue'
import { useI18n } from '@/i18n'
import { useScreenNav } from '@/composables/useScreenNav'
import { useVariant } from '@/composables/useVariant'

const { t } = useI18n()
const { back } = useScreenNav()
const variant = useVariant('cn')

const expanded = ref(false)

const title = computed(() => (variant.value === 'play' ? t('perm_saf_title') : t('perm_title')))
const desc = computed(() => (variant.value === 'play' ? t('perm_saf_desc') : t('perm_desc')))

const promises = computed(() => [t('perm_promise_1'), t('perm_promise_2'), t('perm_promise_3')])
</script>

<template>
  <AppScaffold>
    <template #topBar>
      <TopBar close @back="back()" />
    </template>

    <div class="perm">
      <NutIllus name="il_scene_permission" :size="200" breathe />

      <h1 class="perm__title t-h1">{{ title }}</h1>
      <p class="perm__desc t-t2 fg-muted">{{ desc }}</p>

      <ul class="perm__promises">
        <li v-for="p in promises" :key="p" class="perm__promise t-t2">
          <NutIcon name="ic_check" :size="18" class="perm__tick" />
          <span>{{ p }}</span>
        </li>
      </ul>

      <button class="perm__why t-t2" @click="expanded = !expanded">
        <span>{{ t('perm_why') }}</span>
        <NutIcon :name="expanded ? 'ic_expand' : 'ic_chevron_right'" :size="18" />
      </button>
      <p v-if="expanded" class="perm__whytext t-c1 fg-muted">{{ t('perm_why_detail') }}</p>
    </div>

    <template #bottom="{ scrolled }">
      <BottomActionBar fade :scrolled="scrolled">
        <NutButton block>{{ t('common_go_enable') }}</NutButton>
        <NutButton v-if="variant === 'cn'" variant="text" block>{{ t('perm_partial') }}</NutButton>
        <NutButton variant="text" block @click="back()">{{ t('common_not_now') }}</NutButton>
      </BottomActionBar>
    </template>
  </AppScaffold>
</template>

<style scoped>
.perm {
  display: flex;
  flex-direction: column;
  align-items: center;
  padding: var(--sp-s) var(--sp-xl) 0;
  text-align: center;
}

.perm__title {
  margin-top: var(--sp-l);
  color: var(--c-on-background);
}

.perm__desc {
  margin-top: var(--sp-s);
  max-width: 260px;
}

.perm__promises {
  width: 100%;
  margin-top: var(--sp-xl);
  padding: var(--sp-l);
  border-radius: var(--r-l);
  background: var(--c-surface);
  border: var(--card-border);
  box-shadow: var(--sh-l1);
  display: flex;
  flex-direction: column;
  gap: var(--sp-m);
}

.perm__promise {
  display: flex;
  align-items: flex-start;
  gap: var(--sp-s);
  text-align: left;
  color: var(--c-on-surface);
}

.perm__tick {
  flex: none;
  margin-top: 2px;
  color: var(--b-sprout-green);
}

.perm__why {
  display: flex;
  align-items: center;
  justify-content: space-between;
  width: 100%;
  min-height: 48px;
  margin-top: var(--sp-l);
  color: var(--c-on-surface);
}

.perm__whytext {
  text-align: left;
  padding-bottom: var(--sp-l);
}
</style>
