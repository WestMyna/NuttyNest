<script setup lang="ts">
/**
 * P-21 秘密树洞（隐私空间）。线框见 docs/UI_DESIGN.md §7 P-21。
 *
 * 两种形态，用 ?v= 切换：
 *   locked   锁定态：200dp 插画 + 6 位圆点 + 72dp 圆形数字键盘（含指纹 / 退格）
 *   unlocked 解锁后：宫格内容页，右上「移入」
 *
 * - 密码错误：圆点横向抖动 3 次（80ms/次）+ 短震 + 变 SoftClay。
 * - 整页 FLAG_SECURE，任务切换器中显示遮罩（Web 无对应能力，仅注释说明）。
 */
import { computed, ref } from 'vue'
import AppScaffold from '@/components/shell/AppScaffold.vue'
import TopBar from '@/components/nav/TopBar.vue'
import NutIllus from '@/components/asset/NutIllus.vue'
import NutIcon from '@/components/asset/NutIcon.vue'
import PhotoGrid from '@/components/biz/PhotoGrid.vue'
import NutEmpty from '@/components/base/NutEmpty.vue'
import { useI18n } from '@/i18n'
import { useScreenNav } from '@/composables/useScreenNav'
import { useVariant } from '@/composables/useVariant'
import { photoGroups } from '@/mock/files'

const { t } = useI18n()
const { back } = useScreenNav()
const variant = useVariant('locked')

const PIN_LENGTH = 6
const pin = ref('')
const wrong = ref(false)

const keys = ['1', '2', '3', '4', '5', '6', '7', '8', '9', 'fp', '0', 'del']

function press(k: string) {
  if (k === 'del') {
    pin.value = pin.value.slice(0, -1)
    return
  }
  if (k === 'fp') return
  if (pin.value.length >= PIN_LENGTH) return

  pin.value += k
  if (pin.value.length === PIN_LENGTH) {
    // 原型里任何 6 位输入都视为错误，用来演示错误反馈
    wrong.value = true
    window.setTimeout(() => {
      wrong.value = false
      pin.value = ''
    }, 600)
  }
}

const dots = computed(() =>
  Array.from({ length: PIN_LENGTH }, (_, i) => i < pin.value.length),
)

const secretPhotos = photoGroups[1]!.photos
</script>

<template>
  <AppScaffold>
    <template v-if="variant === 'unlocked'" #topBar>
      <TopBar back :title="t('burrow_secret_title')" @back="back()">
        <template #actions>
          <button class="topaction t-t2">{{ t('burrow_secret_move_in') }}</button>
        </template>
      </TopBar>
    </template>

    <template v-if="variant === 'locked'">
      <div class="lock">
        <NutIllus name="il_scene_secret" :size="200" />
        <h1 class="lock__title t-h1">{{ t('burrow_secret_title') }}</h1>
        <p class="lock__hint t-t2" :class="{ 'lock__hint--wrong': wrong }">
          {{ wrong ? t('burrow_secret_wrong') : t('burrow_secret_hint') }}
        </p>

        <div class="lock__dots" :class="{ 'lock__dots--wrong': wrong }">
          <span v-for="(filled, i) in dots" :key="i" :class="{ 'is-on': filled }" />
        </div>

        <div class="pad">
          <button
            v-for="k in keys"
            :key="k"
            class="pad__key"
            :class="{ 'pad__key--plain': k === 'fp' || k === 'del' }"
            @click="press(k)"
          >
            <NutIcon v-if="k === 'fp'" name="ic_check" :size="24" :label="t('burrow_secret_fingerprint')" />
            <NutIcon v-else-if="k === 'del'" name="ic_back" :size="24" />
            <span v-else class="t-h2 num">{{ k }}</span>
          </button>
        </div>
      </div>
    </template>

    <template v-else>
      <PhotoGrid v-if="secretPhotos.length" :photos="secretPhotos" :columns="3" />
      <NutEmpty
        v-else
        illus="il_scene_secret"
        anim="breathe"
        :title="t('burrow_secret_empty_title')"
        :desc="t('burrow_secret_empty_desc')"
      />
    </template>
  </AppScaffold>
</template>

<style scoped>
.topaction {
  height: 44px;
  padding: 0 var(--sp-m);
  color: var(--c-primary);
  font-weight: 600;
}

.lock {
  display: flex;
  flex-direction: column;
  align-items: center;
  padding: calc(var(--dev-status) + var(--sp-s)) var(--sp-xl) 0;
}

.lock__title {
  margin-top: var(--sp-s);
  color: var(--c-on-background);
}

.lock__hint {
  margin-top: var(--sp-xs);
  color: var(--c-on-surface-variant);
}
.lock__hint--wrong {
  color: var(--c-error);
}

.lock__dots {
  display: flex;
  gap: var(--sp-m);
  margin: var(--sp-l) 0 var(--sp-xl);
}
.lock__dots span {
  width: 12px;
  height: 12px;
  border-radius: 50%;
  border: 2px solid var(--c-outline);
  transition:
    background-color var(--mo-micro),
    border-color var(--mo-micro);
}
.lock__dots span.is-on {
  background: var(--c-primary);
  border-color: var(--c-primary);
}

/* 密码错误：横向抖动 3 次，80ms/次，圆点变 SoftClay */
.lock__dots--wrong span.is-on,
.lock__dots--wrong span {
  background: var(--c-error);
  border-color: var(--c-error);
}
.lock__dots--wrong {
  animation: pin-shake 240ms linear 0s 1;
}
@keyframes pin-shake {
  0%,
  100% {
    transform: translateX(0);
  }
  16% {
    transform: translateX(-8px);
  }
  33% {
    transform: translateX(8px);
  }
  50% {
    transform: translateX(-8px);
  }
  66% {
    transform: translateX(8px);
  }
  83% {
    transform: translateX(-8px);
  }
}

/* 数字键盘固定列宽与横纵间距；底排功能键不绘制圆形底。 */
.pad {
  display: grid;
  grid-template-columns: repeat(3, 68px);
  column-gap: 28px;
  row-gap: 16px;
}

.pad__key {
  width: 68px;
  height: 68px;
  border-radius: 50%;
  background: var(--c-surface);
  border: var(--card-border);
  box-shadow: var(--sh-l1);
  color: var(--c-on-surface);
  display: flex;
  align-items: center;
  justify-content: center;
  transition: transform var(--mo-micro);
}
.pad__key:active {
  transform: scale(0.92);
}

.pad__key--plain {
  background: transparent;
  box-shadow: none;
  border: none;
  color: var(--c-on-surface-variant);
}
</style>
