<script setup lang="ts">
import { computed } from 'vue'
import NutCheckbox from './NutCheckbox.vue'
import NutIcon from '../asset/NutIcon.vue'
import { useI18n } from '@/i18n'
import { useLongPress } from '@/composables/useLongPress'

/**
 * §6.4 列表项。
 *
 * ┌─────────────────────────────────────────────┐
 * │ ▢  ┌────┐  文件名.jpg              ●●●     │  80dp
 * │    │缩略│  12.4 MB · 3天前                 │
 * │    └────┘  /DCIM/Camera                    │
 * └─────────────────────────────────────────────┘
 *   ↑     ↑          ↑                     ↑
 *  复选  56dp     主文本T1/副文本C1      更多按钮
 *  24dp  radius-s
 *
 * 高度：single 56dp / double 72dp / thumb 80dp（§5.1）。
 * 选中时整行背景变 NutOrangeLight @ 30%。
 * §10.2 大字体下改为最小高度约束而非固定高度。
 */
const props = withDefaults(
  defineProps<{
    height?: 'single' | 'double' | 'thumb'
    /** 这一项能不能被选 */
    selectable?: boolean
    selected?: boolean
    /**
     * 多选态是否已经打开（§6.4 两类选择模型）。
     * - 不传：常驻多选，复选框一直在（P-03 / P-10 / P-12 / P-13 / P-14 / P-15 / P-17）。
     * - false：先浏览后挑，平时没有复选框，长按 500ms 才进（P-05 / P-06 / P-07 / P-08 / P-16 / P-20）。
     * - true：多选态开着，单击 = 勾选。
     */
    selectMode?: boolean
    showMore?: boolean
    showChevron?: boolean
    divider?: boolean
    /** 不参与多选、但想接长按的行（P-07 文件夹行长按开更多操作） */
    longPress?: boolean
  }>(),
  {
    height: 'double',
    selectable: false,
    selected: false,
    selectMode: undefined,
    showMore: false,
    longPress: false,
    showChevron: false,
    divider: true,
  },
)

const emit = defineEmits<{ toggle: []; more: []; open: []; longpress: [] }>()
const { t } = useI18n()

/** 不传 selectMode 就是常驻多选；传了就听它 */
const showCheckbox = computed(() => props.selectable && (props.selectMode ?? true))
/** 只有「长按进入」的页面才需要长按，常驻多选的页面长按没有意义 */
const canLongPress = computed(() =>
  props.selectable ? props.selectMode === false : props.longPress,
)

const { handlers, fired } = useLongPress(() => emit('longpress'))

function onClick() {
  // 长按刚刚触发过，这一下 click 是它的尾巴，吃掉
  if (fired()) return
  if (props.selectMode && props.selectable) emit('toggle')
  else emit('open')
}
</script>

<template>
  <div
    class="li"
    :class="[`li--${height}`, { 'li--on': selected, 'li--divider': divider }]"
    :data-spec="`NutListItem/${height}`"
    v-on="canLongPress ? handlers : {}"
    @click="onClick"
  >
    <NutCheckbox
      v-if="showCheckbox"
      class="li__cbx"
      :class="{ 'li__cbx--slide': selectMode }"
      :model-value="selected"
      @update:model-value="emit('toggle')"
    />

    <div v-if="$slots.leading" class="li__leading"><slot name="leading" /></div>

    <div class="li__main">
      <div class="li__title t-t1 ellipsis"><slot name="title" /></div>
      <div v-if="$slots.subtitle" class="li__sub t-c1 fg-muted ellipsis">
        <slot name="subtitle" />
      </div>
      <div v-if="$slots.path" class="li__path t-c1 fg-muted ellipsis"><slot name="path" /></div>
    </div>

    <div v-if="$slots.trailing" class="li__trailing"><slot name="trailing" /></div>

    <button
      v-if="showMore"
      class="li__more"
      :aria-label="t('a11y_more_actions')"
      @click.stop="emit('more')"
    >
      <NutIcon name="ic_more_vert" :size="20" />
    </button>

    <NutIcon v-if="showChevron" name="ic_chevron_right" :size="20" class="li__chev" />
  </div>
</template>

<style scoped>
.li {
  position: relative;
  display: flex;
  align-items: center;
  gap: var(--sp-m);
  padding: 0 var(--sp-l);
  background: transparent;
  transition: background-color var(--mo-micro), transform var(--mo-micro);
}
/* 现代化按压反馈：细长的行用整体缩放不自然，改成轻微下压 + 一层柔和高亮，
   高亮走 surface-tint，比几乎看不见的 0.995 缩放更有触感 */
.li:active {
  transform: scale(0.99);
}
.li:not(.li--on):active {
  background: color-mix(in srgb, var(--c-on-surface) 6%, transparent);
}

.li--single {
  min-height: 56px;
}
.li--double {
  min-height: 72px;
}
.li--thumb {
  min-height: 80px;
}

/* 现代化：分割线两侧都从 16dp 缩进，不再拉满贴到卡片边缘，
   去掉「盒子里装表格」的账本感，读起来更像一条留白里的轻线 */
.li--divider::after {
  content: '';
  position: absolute;
  left: var(--sp-l);
  right: var(--sp-l);
  bottom: 0;
  height: 1px;
  background: var(--c-outline-variant);
}
.li:last-child.li--divider::after {
  display: none;
}

/* 多选态整行背景 NutOrangeLight @ 30% */
.li--on {
  background: color-mix(in srgb, var(--b-nut-orange-light) 30%, transparent);
}
[data-theme='dark'] .li--on {
  background: color-mix(in srgb, var(--c-primary-container) 40%, transparent);
}

.li__cbx {
  flex: none;
}

/* §6.4 进入多选态时复选框 150ms 从左滑入，行内容被它推向右侧 */
.li__cbx--slide {
  animation: cbx-in 150ms cubic-bezier(0.2, 0.9, 0.3, 1.05) both;
}

@keyframes cbx-in {
  from {
    opacity: 0;
    transform: translateX(-12px);
  }
}

.li__leading {
  flex: none;
  display: flex;
  align-items: center;
}

.li__main {
  flex: 1;
  min-width: 0;
  padding: 10px 0;
}

.li__title {
  color: var(--c-on-surface);
}

/* 行尾最多吃掉半行：英文状态标签 + 小胶囊并排时，
   不限宽的话文件名会被压成一个字（§12.4 截长的、保短的） */
.li__trailing {
  flex: 0 1 auto;
  min-width: 0;
  max-width: 52%;
  display: flex;
  align-items: center;
  gap: var(--sp-s);
}

/* 图标按钮扩展点击区到 44dp（§10.2 触控目标） */
.li__more {
  flex: none;
  display: flex;
  align-items: center;
  justify-content: center;
  width: 44px;
  height: 44px;
  margin-right: -10px;
  color: var(--c-on-surface-variant);
  transition: transform var(--mo-micro);
}
.li__more:active {
  transform: scale(0.9);
}

.li__chev {
  flex: none;
  color: var(--c-on-surface-variant);
}
</style>
