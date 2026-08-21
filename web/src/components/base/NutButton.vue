<script setup lang="ts">
import NutIcon from '../asset/NutIcon.vue'

/**
 * §6.1 按钮。所有按钮一律胶囊形，这是本产品的形状识别符（§5.2）。
 *
 * | 类型      | 高度 | 说明                                    |
 * | primary   | 52dp | 填充 primary，按下缩放 0.97 + NutOrangeDeep，每屏最多 1 个 |
 * | secondary | 48dp | 1.5dp outline 描边，文字 PineBrown       |
 * | text      | 40dp | 无底                                     |
 * | danger    | 52dp | 填充 SoftClay，仅不可逆操作               |
 * | icon      | 44dp | 触控区 44×44，图标 24dp                   |
 * | fab       | 56dp | 圆形，L2 阴影                             |
 * | pill      | 32dp | 行内小胶囊，触控区补到 44dp，见下           |
 *
 * `pill` 是列表行、卡片、批量栏里那种「跟一行文字并排」的小按钮的唯一出口：
 * 视觉 32dp 高、14dp 内边距（与 §6.7 Chip 同源），触控区靠 ::after 上下各撑 6dp
 * 到 44dp —— 对应 Compose 的 `Modifier.minimumInteractiveComponentSize()`。
 * 色调用 `tone` 选：outline 描边（默认）/ filled 实心 primary / tonal 弱底。
 *
 * §12.4：主按钮最小宽 160dp，文字超长先降到 14sp，再超则两行居中，不截断。
 */
withDefaults(
  defineProps<{
    variant?: 'primary' | 'secondary' | 'text' | 'danger' | 'icon' | 'fab' | 'pill'
    /** 仅 pill 变体：描边 / 实心 / 弱底 */
    tone?: 'outline' | 'filled' | 'tonal'
    /** 撑满可用宽度 */
    block?: boolean
    disabled?: boolean
    /** 主按钮可选带一个 20dp 的小松果前缀（§6.1） */
    nut?: boolean
    /** icon / fab 变体的图标名 */
    icon?: string
    label?: string
    /** fab 变体下滚时收成 40dp（§6.1 / §6.15） */
    shrunk?: boolean
  }>(),
  { variant: 'primary', tone: 'outline', block: false, disabled: false, nut: false, shrunk: false },
)
</script>

<template>
  <button
    class="btn"
    :class="[
      `btn--${variant}`,
      variant === 'pill' && `btn--pill-${tone}`,
      { 'btn--block': block, 'btn--shrunk': shrunk },
    ]"
    :disabled="disabled"
    :aria-label="label || undefined"
    :data-spec="`NutButton/${variant}`"
  >
    <NutIcon v-if="nut" name="ic_nut" :size="20" />
    <NutIcon v-if="icon" :name="icon" :size="variant === 'fab' ? 24 : 24" />
    <span v-if="$slots.default" class="btn__label"><slot /></span>
  </button>
</template>

<style scoped>
.btn {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: var(--sp-s);
  border-radius: var(--r-full);
  font-size: calc(16px * var(--fs));
  line-height: calc(20px * var(--fs));
  font-weight: 600;
  text-align: center;
  transition:
    transform var(--mo-micro),
    background-color var(--mo-micro),
    border-color var(--mo-micro),
    opacity var(--mo-micro);
}

.btn__label {
  /* §12.4 禁止写死文字宽度，超长换两行居中而不截断 */
  max-width: 100%;
  white-space: normal;
}

.btn--block {
  width: 100%;
}

.btn:disabled {
  opacity: 0.4;
  pointer-events: none;
}

/* 主按钮 */
.btn--primary {
  min-height: 52px;
  min-width: 160px;
  padding: 8px var(--sp-xl);
  background: var(--c-primary);
  color: var(--c-on-primary);
}
.btn--primary:active {
  transform: scale(0.97);
  background: var(--b-nut-orange-deep);
}

/* 次按钮 */
.btn--secondary {
  min-height: 48px;
  padding: 7px var(--sp-xl);
  border: 1.5px solid var(--c-outline);
  color: var(--c-secondary);
}
.btn--secondary:active {
  transform: scale(0.97);
  border-color: var(--c-primary);
}

/* 文字按钮 */
.btn--text {
  min-height: 40px;
  padding: 6px var(--sp-m);
  color: var(--c-primary);
}
.btn--text:active {
  transform: scale(0.97);
}

/* 危险按钮：只在彻底删除等不可逆操作使用（§3.2） */
.btn--danger {
  min-height: 52px;
  min-width: 160px;
  padding: 8px var(--sp-xl);
  background: var(--c-error);
  color: var(--c-on-error);
}
.btn--danger:active {
  transform: scale(0.97);
}

/* 图标按钮：44×44 触控区，图标 24dp */
.btn--icon {
  width: 44px;
  height: 44px;
  padding: 0;
  color: var(--c-on-surface);
}
.btn--icon:active {
  transform: scale(0.9);
}

/* 行内小胶囊：视觉 32dp，触控区 44dp */
.btn--pill {
  position: relative;
  height: 32px;
  padding: 0 14px;
  /* C1 13sp：比 Chip 小一档。这类按钮总是跟一行正文并排，
     用 Chip 的 14sp 会比它旁边的文字还显眼 */
  font-size: calc(13px * var(--fs));
  line-height: calc(18px * var(--fs));
}
/* 上下各外扩 6dp 到 44dp。放 ::after 而不是加 margin，
   是为了不影响它在行里的排版位置（§10.2 触控区不小于 44dp） */
.btn--pill::after {
  content: '';
  position: absolute;
  inset: -6px 0;
}
.btn--pill:active {
  transform: scale(0.96);
}
.btn--pill .btn__label {
  display: inline-flex;
  align-items: center;
  gap: 2px;
  white-space: nowrap;
}

.btn--pill-outline {
  border: 1.5px solid var(--c-outline);
  color: var(--c-secondary);
}
.btn--pill-outline:active {
  border-color: var(--c-primary);
}

.btn--pill-filled {
  background: var(--c-primary);
  color: var(--c-on-primary);
}
.btn--pill-filled:active {
  background: var(--b-nut-orange-deep);
}

.btn--pill-tonal {
  background: var(--c-surface-variant);
  color: var(--c-on-surface-variant);
}

/* 悬浮按钮 */
.btn--fab {
  width: 56px;
  height: 56px;
  padding: 0;
  background: var(--c-primary);
  color: var(--c-on-primary);
  box-shadow: none;
}
.btn--fab:active {
  transform: scale(0.94);
}
/**
 * §6.15 下滚收缩：56 → 40dp，图标同步缩到 20dp。
 * 不整块藏起来 —— 这一屏（目录浏览、压缩包）的新建动作随时都可能要用，
 * 收小只是把列表让出来一点。
 */
.btn--fab.btn--shrunk {
  width: 40px;
  height: 40px;
}
.btn--fab {
  transition:
    width var(--mo-enter),
    height var(--mo-enter),
    transform var(--mo-micro);
}
.btn--fab.btn--shrunk :deep(.nicon) {
  transform: scale(0.84);
}

/* 英文长文案降一档字号（§12.4）。
   整条选择器都要包在 :global() 里：写成 :global([lang='en']) .a .b 的话，
   scoped 编译只会留下 [lang=en]，后面的 .a .b 被丢掉，规则等于打在 <html> 上 */
:global([lang='en'] .btn--primary .btn__label),
:global([lang='en'] .btn--danger .btn__label) {
  font-size: calc(14px * var(--fs));
}
</style>
