<script setup lang="ts">
/**
 * P-03 巡视结果。线框见 docs/UI_DESIGN.md §7 P-03，结果页规范见 §6.10。
 *
 * - 顶部大插画 il_scene_celebrate 240dp，配 §9.2 的落叶粒子（12 个，2s 后淡出）。
 * - D2 大数字 + 「可以整理出」+ 一句鼓励文案。
 * - 分组卡片列表，安全度高的默认勾选，safety < 0.5 默认不勾选（PRD F3-01）。
 * - 底部固定主按钮，数值随勾选实时变化。
 *
 * 两种形态，用 ?v= 切换（§6.12）：
 *   filled 有可整理项
 *   empty  无可整理项：il_empty_all_clean + sparkle，庆祝粒子与底部按钮一并撤掉
 */
import { computed, ref } from 'vue'
import AppScaffold from '@/components/shell/AppScaffold.vue'
import TopBar from '@/components/nav/TopBar.vue'
import NutIllus from '@/components/asset/NutIllus.vue'
import NutCard from '@/components/base/NutCard.vue'
import GroupCard from '@/components/biz/GroupCard.vue'
import BottomPrimaryAction from '@/components/biz/BottomPrimaryAction.vue'
import NutDialog from '@/components/base/NutDialog.vue'
import NutEmpty from '@/components/base/NutEmpty.vue'
import { useI18n } from '@/i18n'
import { useCountUp } from '@/composables/useCountUp'
import { useScreenNav } from '@/composables/useScreenNav'
import { useVariant } from '@/composables/useVariant'
import { resultGroups } from '@/mock/storage'

const { t, tp, formatSize, formatSizeParts } = useI18n()
const { back } = useScreenNav()
const variant = useVariant('filled')
const isEmpty = computed(() => variant.value === 'empty')

const checked = ref(new Set(resultGroups.filter((g) => g.safety >= 0.5).map((g) => g.id)))
const confirming = ref(variant.value === 'dialog')

function toggle(id: string) {
  const next = new Set(checked.value)
  if (next.has(id)) next.delete(id)
  else next.add(id)
  checked.value = next
}

const selectedBytes = computed(() =>
  resultGroups.filter((g) => checked.value.has(g.id)).reduce((s, g) => s + g.bytes, 0),
)
const selectedCount = computed(() =>
  resultGroups.filter((g) => checked.value.has(g.id)).reduce((s, g) => s + g.count, 0),
)
const totalBytes = resultGroups.reduce((s, g) => s + g.bytes, 0)

const animated = useCountUp(() => totalBytes, 800)
const headline = computed(() => formatSizeParts(animated.value))

const particles = Array.from({ length: 12 }, (_, i) => i)
</script>

<template>
  <AppScaffold>
    <template #topBar>
      <TopBar back @back="back()">
        <template #actions>
          <button class="topaction t-t2" @click="back()">{{ t('common_done') }}</button>
        </template>
      </TopBar>
    </template>

    <NutEmpty
      v-if="isEmpty"
      illus="il_empty_all_clean"
      anim="sparkle"
      :title="t('result_empty_title')"
      :desc="t('result_empty_desc')"
    />

    <div v-else class="res">
      <div class="res__stage">
        <span v-for="p in particles" :key="p" class="res__particle" :style="{ '--i': p }" />
        <NutIllus name="il_scene_celebrate" :size="240" class="res__illus" />
      </div>

      <p class="t-t2 fg-muted">{{ t('result_can_tidy') }}</p>
      <div class="res__value">
        <span class="t-d2 num">{{ headline.value }}</span>
        <span class="res__unit t-t1 num num--semi">{{ headline.unit }}</span>
      </div>
      <p class="t-t2 fg-muted">{{ t('result_encourage') }}</p>

      <NutCard variant="group" class="res__groups">
        <GroupCard
          v-for="g in resultGroups"
          :key="g.id"
          :illus="g.illus"
          :title="t(g.titleKey)"
          :meta="`${tp('common_items', g.count)} · ${formatSize(g.bytes)}`"
          :checked="checked.has(g.id)"
          @toggle="toggle(g.id)"
        />
      </NutCard>
    </div>

    <template #bottom>
      <BottomPrimaryAction
        v-if="!isEmpty"
        :with-nav="false"
        :disabled="selectedBytes === 0"
        @click="confirming = true"
      >
        {{ t('result_action', formatSize(selectedBytes)) }}
      </BottomPrimaryAction>
    </template>

    <NutDialog
      v-if="confirming"
      illus="il_func_delete_v2"
      :title="t('dialog_delete_title')"
      :desc="t('dialog_delete_desc', selectedCount)"
      :confirm-text="t('common_delete')"
      :cancel-text="t('common_cancel')"
      @confirm="confirming = false"
      @cancel="confirming = false"
    />
  </AppScaffold>
</template>

<style scoped>
.topaction {
  padding: 0 var(--sp-m);
  height: 44px;
  color: var(--c-primary);
  font-weight: 600;
}

.res {
  display: flex;
  flex-direction: column;
  align-items: center;
  padding: 0 var(--sp-l);
}

.res__stage {
  position: relative;
  width: 240px;
  height: 240px;
}

/* 中心插画放大 0.9 → 1 */
.res__illus {
  animation: res-pop 600ms cubic-bezier(0.18, 1.4, 0.4, 1) both;
}
@keyframes res-pop {
  from {
    transform: scale(0.9);
    opacity: 0;
  }
}

/* §9.2 完成庆祝：12 个粒子从顶部飘落，2s 后淡出 */
.res__particle {
  position: absolute;
  top: -12px;
  left: calc(8% + var(--i) * 7.4%);
  width: 8px;
  height: 8px;
  border-radius: 50% 50% 50% 0;
  background: var(--b-honey-yellow);
  opacity: 0;
  animation: res-fall 2s cubic-bezier(0.4, 0, 0.6, 1) both;
  animation-delay: calc(var(--i) * 70ms);
}
.res__particle:nth-child(even) {
  background: var(--b-nut-orange-light);
  width: 7px;
  height: 7px;
}
.res__particle:nth-child(3n) {
  background: var(--b-blush-pink);
}
@keyframes res-fall {
  0% {
    opacity: 0;
    transform: translateY(0) rotate(0deg);
  }
  15% {
    opacity: 1;
  }
  80% {
    opacity: 1;
  }
  100% {
    opacity: 0;
    transform: translateY(230px) rotate(220deg);
  }
}

.res__value {
  display: flex;
  align-items: baseline;
  gap: 4px;
  color: var(--c-on-background);
}
.res__unit {
  color: var(--c-on-surface-variant);
}

.res__groups {
  width: 100%;
  margin-top: var(--sp-xl);
}

</style>
