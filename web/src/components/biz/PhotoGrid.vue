<script setup lang="ts">
import { computed, ref } from 'vue'
import NutThumb from './NutThumb.vue'
import NutCheckbox from '../base/NutCheckbox.vue'
import { useLongPress } from '@/composables/useLongPress'

/**
 * §5.4 图片宫格：3 列（默认）/ 4 列（紧凑），间距 2dp。
 * 宫格追求密排，是 8dp 间距规则的唯一例外。
 * §7 P-06：多选时格子右上出现圆形复选框，选中格子缩小到 92% 并加 2dp 橙色描边。
 *
 * §6.4 手势：
 * - 平时单击 = 打开大图（`open`），长按 500ms 进多选（`longpress`）。
 * - 多选态里手指划过连续选中（`paint`），拖动期间锁掉竖向滚动。
 *   Android 侧对应 `Modifier.pointerInput` 里的 drag 手势。
 */
const props = withDefaults(
  defineProps<{
    photos: { id: string; hue: number }[]
    columns?: number
    selectable?: boolean
    selectedIds?: string[]
    /** 多选态是否开着。不传 = 常驻多选 */
    selectMode?: boolean
  }>(),
  { columns: 3, selectable: false, selectedIds: () => [], selectMode: undefined },
)

const emit = defineEmits<{
  toggle: [id: string]
  open: [id: string]
  longpress: [id: string]
  paint: [ids: string[]]
}>()

const inSelect = computed(() => props.selectable && (props.selectMode ?? true))
const canLongPress = computed(() => props.selectable && props.selectMode === false)

/** 一次划选里已经点亮过的格子，避免手指来回擦时反复翻面 */
const painted = ref<string[]>([])
const painting = ref(false)

let pressedId = ''
const { handlers: lp, fired } = useLongPress(() => emit('longpress', pressedId))

function onCellDown(e: PointerEvent, id: string) {
  pressedId = id
  if (canLongPress.value) lp.onPointerdown(e)
  if (!inSelect.value) return
  painting.value = true
  painted.value = [id]
}

function onCellMove(e: PointerEvent) {
  if (canLongPress.value) lp.onPointermove(e)
  if (!painting.value) return
  const el = document.elementFromPoint(e.clientX, e.clientY)
  const id = (el?.closest('[data-photo]') as HTMLElement | null)?.dataset.photo
  if (!id || painted.value.includes(id)) return
  painted.value = [...painted.value, id]
  emit('paint', painted.value)
}

function onCellUp() {
  if (canLongPress.value) lp.onPointerup()
  // 只按了一下没划走：当成普通点击处理，划选不接管单点
  painting.value = false
  painted.value = []
}

function onCellClick(id: string) {
  if (fired()) return
  if (inSelect.value) emit('toggle', id)
  else emit('open', id)
}
</script>

<template>
  <div
    class="pgrid"
    :class="{ 'pgrid--painting': painting }"
    :style="{ '--cols': columns }"
    data-spec="PhotoGrid 2dp"
  >
    <div
      v-for="p in photos"
      :key="p.id"
      class="pgrid__cell"
      :data-photo="p.id"
      @pointerdown="onCellDown($event, p.id)"
      @pointermove="onCellMove"
      @pointerup="onCellUp"
      @pointercancel="onCellUp"
      @click="onCellClick(p.id)"
    >
      <NutThumb
        :size="0"
        :hue="p.hue"
        radius="0"
        :selected="selectedIds.includes(p.id)"
        class="pgrid__thumb"
      />
      <NutCheckbox
        v-if="inSelect"
        class="pgrid__cbx"
        :class="{ 'pgrid__cbx--slide': selectMode }"
        :size="22"
        :model-value="selectedIds.includes(p.id)"
        @update:model-value="emit('toggle', p.id)"
      />
    </div>
  </div>
</template>

<style scoped>
.pgrid {
  display: grid;
  grid-template-columns: repeat(var(--cols), 1fr);
  gap: 2px;
}

/* 划选进行中锁住滚动，否则手指一横一竖两件事会打架 */
.pgrid--painting {
  touch-action: none;
}

.pgrid__cell {
  position: relative;
  aspect-ratio: 1;
  overflow: hidden;
}

.pgrid__thumb {
  width: 100% !important;
  height: 100% !important;
}

.pgrid__cbx {
  position: absolute;
  top: 4px;
  right: 4px;
}

/* 与列表项同一档：进入多选 150ms 滑入，只是宫格里从右上角落下来 */
.pgrid__cbx--slide {
  animation: pcbx-in 150ms cubic-bezier(0.2, 0.9, 0.3, 1.05) both;
}

@keyframes pcbx-in {
  from {
    opacity: 0;
    transform: translateY(-8px) scale(0.8);
  }
}
</style>
