<script setup lang="ts">
/**
 * P-23 首次启动引导（3 屏）。见 docs/UI_DESIGN.md §7 P-23。
 *
 * - 插画 280dp，文案两行。
 * - 底部圆点指示器：当前项为橙色胶囊，其余为米色圆点。
 * - 第 3 屏按钮「那就开始吧」，不在引导阶段请求任何权限。
 */
import { computed, ref } from 'vue'
import AppScaffold from '@/components/shell/AppScaffold.vue'
import NutIllus from '@/components/asset/NutIllus.vue'
import NutButton from '@/components/base/NutButton.vue'
import BottomActionBar from '@/components/biz/BottomActionBar.vue'
import { useI18n } from '@/i18n'
import { useScreenNav } from '@/composables/useScreenNav'

const { t } = useI18n()
const { go } = useScreenNav()

const index = ref(0)
const dragStartX = ref<number | null>(null)

const slides = computed(() => [
  { illus: 'il_onboard_1', title: t('onboard_1_title'), desc: t('onboard_1_desc') },
  { illus: 'il_onboard_2', title: t('onboard_2_title'), desc: t('onboard_2_desc') },
  { illus: 'il_onboard_3', title: t('onboard_3_title'), desc: t('onboard_3_desc') },
])

const isLast = computed(() => index.value === slides.value.length - 1)

function next() {
  if (isLast.value) go('P-01')
  else index.value++
}

function beginSwipe(event: PointerEvent) {
  if (!event.isPrimary) return
  dragStartX.value = event.clientX
  ;(event.currentTarget as HTMLElement).setPointerCapture(event.pointerId)
}

function finishSwipe(event: PointerEvent) {
  const start = dragStartX.value
  dragStartX.value = null
  if (start == null) return
  const distance = event.clientX - start
  if (distance < -48 && index.value < slides.value.length - 1) index.value++
  if (distance > 48 && index.value > 0) index.value--
}
</script>

<template>
  <AppScaffold>
    <div
      class="ob"
      @pointerdown="beginSwipe"
      @pointerup="finishSwipe"
      @pointercancel="dragStartX = null"
    >
      <button class="ob__skip t-t2" @click="go('P-01')">{{ t('onboard_skip') }}</button>

      <Transition name="slide" mode="out-in">
        <div :key="index" class="ob__slide">
          <NutIllus :name="slides[index]!.illus" :size="280" />
          <h1 class="ob__title t-h1">{{ slides[index]!.title }}</h1>
          <p class="ob__desc t-t2 fg-muted">{{ slides[index]!.desc }}</p>
        </div>
      </Transition>
    </div>

    <template #bottom="{ scrolled }">
      <BottomActionBar :scrolled="scrolled">
        <template #hint>
          <div class="ob__dots">
            <span
              v-for="(s, i) in slides"
              :key="s.illus"
              class="ob__dot"
              :class="{ 'ob__dot--on': i === index }"
            />
          </div>
        </template>
        <NutButton block @click="next">
          {{ isLast ? t('onboard_start') : t('onboard_next') }}
        </NutButton>
      </BottomActionBar>
    </template>
  </AppScaffold>
</template>

<style scoped>
.ob {
  position: relative;
  display: flex;
  flex-direction: column;
  align-items: center;
  padding: var(--dev-status) var(--sp-xl) 0;
  min-height: 100%;
  touch-action: pan-y;
  user-select: none;
}

.ob__skip {
  align-self: flex-end;
  height: 44px;
  padding: 0 var(--sp-s);
  color: var(--c-on-surface-variant);
}

.ob__slide {
  display: flex;
  flex-direction: column;
  align-items: center;
  text-align: center;
  margin-top: var(--sp-l);
}

.ob__title {
  margin-top: var(--sp-xxl);
  color: var(--c-on-background);
}

.ob__desc {
  margin-top: var(--sp-s);
  max-width: 264px;
}

.ob__dots {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: var(--sp-s);
  margin-bottom: var(--sp-s);
}

.ob__dot {
  width: 6px;
  height: 6px;
  border-radius: var(--r-full);
  background: var(--c-surface-variant);
  transition: all var(--mo-enter);
}

/* 当前项为橙色胶囊 */
.ob__dot--on {
  width: 20px;
  background: var(--c-primary);
}

/* §9.1 页面转场：前进右侧滑入 + 淡入，320ms */
.slide-enter-active,
.slide-leave-active {
  transition: all var(--mo-transition);
}
.slide-enter-from {
  opacity: 0;
  transform: translateX(24px);
}
.slide-leave-to {
  opacity: 0;
  transform: translateX(-24px);
}

@media (max-width: 340px), (max-height: 680px) {
  .ob__slide {
    margin-top: var(--sp-s);
  }
  :deep(.ob__slide .nillus) {
    width: 220px !important;
    height: 220px !important;
  }
  .ob__title {
    margin-top: var(--sp-l);
  }
}
</style>
