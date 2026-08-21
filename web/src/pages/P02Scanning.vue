<script setup lang="ts">
/**
 * P-02 巡视中。线框见 docs/UI_DESIGN.md §7 P-02，动效见 §6.9 与 §9.2。
 *
 * - 中央 200dp 区域：小松举放大镜，放大镜沿 8 字（利萨如）轨迹移动 2.4s 循环，
 *   身体做 4dp 幅度的上下呼吸。
 * - 进度条 10dp，末端有一颗小松果跟随。
 * - 进度文字路径中间省略，更新频率上限 6 次/秒，避免闪烁。
 * - 已发现的分类以贴纸形式逐个「啪」地弹入（0 → 1.15 → 1，交错 80ms）。
 * - 全屏无底部导航，返回键触发「要停下吗」确认。
 */
import { computed, onMounted, onUnmounted, ref } from 'vue'
import AppScaffold from '@/components/shell/AppScaffold.vue'
import TopBar from '@/components/nav/TopBar.vue'
import NutIllus from '@/components/asset/NutIllus.vue'
import NutIcon from '@/components/asset/NutIcon.vue'
import NutProgressBar from '@/components/base/NutProgressBar.vue'
import NutButton from '@/components/base/NutButton.vue'
import NutDialog from '@/components/base/NutDialog.vue'
import { useI18n } from '@/i18n'
import { useScreenNav } from '@/composables/useScreenNav'
import { useVariant } from '@/composables/useVariant'
import { scanFindings, scanPaths } from '@/mock/storage'

const { t, formatSize } = useI18n()
const { go, back } = useScreenNav()
const variant = useVariant('filled')

const progress = ref(0)
const pathIndex = ref(0)
const askStop = ref(variant.value === 'dialog')

let timer = 0

onMounted(() => {
  // 路径文字更新频率上限 6 次/秒，这里取 6 次/秒的下限 166ms 的整数倍
  timer = window.setInterval(() => {
    progress.value = Math.min(1, progress.value + 0.012)
    if (progress.value >= 1) {
      window.clearInterval(timer)
      return
    }
    pathIndex.value = Math.floor(progress.value * scanPaths.length) % scanPaths.length
  }, 180)
})

onUnmounted(() => window.clearInterval(timer))

/** 贴纸随进度逐个出现 */
const visibleFindings = computed(() =>
  scanFindings.filter((_, i) => progress.value > (i + 1) / (scanFindings.length + 1)),
)

const currentPath = computed(() => scanPaths[pathIndex.value] ?? scanPaths[0]!)
const percent = computed(() => Math.round(progress.value * 100))
</script>

<template>
  <AppScaffold :inset-bottom="true">
    <template #topBar>
      <TopBar back @back="askStop = true" />
    </template>

    <div class="scan">
      <!-- 200dp 插画区，放大镜沿 8 字轨迹 -->
      <div class="scan__stage">
        <NutIllus name="il_scene_scan" :size="200" class="scan__nutty anim-loop" />
        <span class="scan__glass anim-loop">
          <NutIcon name="ic_search" :size="40" />
        </span>
      </div>

      <h2 class="scan__title t-h2">{{ t('scan_title') }}</h2>
      <p class="scan__path t-c1 fg-muted ellipsis">{{ t('scan_path', currentPath) }}</p>

      <div class="scan__bar">
        <NutProgressBar :value="progress" nut />
        <span class="scan__pct t-c1 num num--semi">{{ percent }}%</span>
      </div>

      <!-- 发现贴纸逐个弹入 -->
      <TransitionGroup name="sticker" tag="div" class="scan__stickers">
        <div
          v-for="(f, i) in visibleFindings"
          :key="f.key"
          class="sticker"
          :style="{ '--i': i, borderColor: `var(--cat-${f.key})` }"
        >
          <NutIcon :name="`ic_cat_${f.key}`" :size="20" />
          <span class="t-c2">{{ t(`cat_${f.key}`) }}</span>
          <span class="t-c1 num num--semi">{{ formatSize(f.bytes) }}</span>
        </div>
      </TransitionGroup>

      <NutButton variant="text" class="scan__stop" @click="askStop = true">
        {{ t('scan_stop') }}
      </NutButton>

      <NutButton v-if="progress >= 1" class="scan__done" @click="go('P-03')">
        {{ t('common_done') }}
      </NutButton>
    </div>

    <NutDialog
      v-if="askStop"
      illus="il_scene_scan"
      :title="t('scan_stop_confirm_title')"
      :desc="t('scan_stop_confirm_desc')"
      :confirm-text="t('scan_stop_confirm_ok')"
      :cancel-text="t('scan_stop_confirm_cancel')"
      @confirm="back()"
      @cancel="askStop = false"
    />
  </AppScaffold>
</template>

<style scoped>
.scan {
  display: flex;
  flex-direction: column;
  align-items: center;
  padding: var(--sp-s) var(--sp-l) 0;
}

.scan__stage {
  position: relative;
  width: 200px;
  height: 200px;
}

/* 身体 4dp 幅度上下呼吸 */
.scan__nutty {
  animation: scan-breathe 2400ms ease-in-out infinite;
}
@keyframes scan-breathe {
  0%,
  100% {
    transform: translateY(0);
  }
  50% {
    transform: translateY(-4px);
  }
}

/* 放大镜沿 8 字（利萨如 1:2）轨迹，2.4s 循环，两路正弦 */
.scan__glass {
  position: absolute;
  top: 28px;
  left: 96px;
  display: block;
  color: var(--c-secondary);
  animation:
    scan-x 2400ms linear infinite,
    scan-y 1200ms ease-in-out infinite alternate;
}
@keyframes scan-x {
  0% {
    transform: translateX(-46px);
  }
  25% {
    transform: translateX(46px);
  }
  50% {
    transform: translateX(-46px);
  }
  75% {
    transform: translateX(46px);
  }
  100% {
    transform: translateX(-46px);
  }
}
@keyframes scan-y {
  from {
    margin-top: 0;
  }
  to {
    margin-top: 52px;
  }
}

.scan__title {
  margin-top: var(--sp-s);
  color: var(--c-on-background);
}

.scan__path {
  margin-top: var(--sp-xs);
  max-width: 100%;
}

.scan__bar {
  display: flex;
  align-items: center;
  gap: var(--sp-m);
  width: 100%;
  margin-top: var(--sp-xl);
}

.scan__pct {
  flex: none;
  width: 34px;
  text-align: right;
  color: var(--c-on-surface-variant);
}

.scan__stickers {
  display: flex;
  flex-wrap: wrap;
  justify-content: center;
  gap: var(--sp-s);
  margin-top: var(--sp-xl);
  min-height: 62px;
}

.sticker {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 1px;
  width: 74px;
  padding: var(--sp-s) 4px;
  border-radius: var(--r-m);
  border: 1.5px solid;
  background: var(--c-surface);
  color: var(--c-on-surface);
  box-shadow: var(--sh-l1);
}

/* 贴纸弹入：0 → 1.15 → 1 缩放 + 轻微旋转 ±4°，交错 80ms */
.sticker-enter-active {
  animation: sticker-pop var(--mo-bouncy) both;
  animation-delay: calc(var(--i) * 80ms);
}
@keyframes sticker-pop {
  0% {
    opacity: 0;
    transform: scale(0) rotate(-4deg);
  }
  60% {
    opacity: 1;
    transform: scale(1.15) rotate(4deg);
  }
  100% {
    opacity: 1;
    transform: scale(1) rotate(0deg);
  }
}

.scan__stop {
  margin-top: var(--sp-l);
}

.scan__done {
  margin-top: var(--sp-xs);
}
</style>
