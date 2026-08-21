<script setup lang="ts">
import NutIcon from '../asset/NutIcon.vue'
import NutThumb from './NutThumb.vue'
import NutListItem from '../base/NutListItem.vue'
import NutButton from '../base/NutButton.vue'

/**
 * 应用列表项，用于 P-11 冬眠的伙伴与 P-19 App 占用分析。
 * §7 P-11：图标右上带睡帽角标（ic_badge_sleep，16dp）。
 * §10.2：卸载按钮是文字按钮而非纯图标，状态不只靠颜色。
 */
withDefaults(
  defineProps<{
    name: string
    hue: number
    subtitle: string
    /** 冬眠中的应用在图标右上角挂睡帽 */
    sleeping?: boolean
    actionText?: string
    selectable?: boolean
    selected?: boolean
  }>(),
  { sleeping: false, selectable: false, selected: false },
)

const emit = defineEmits<{ action: []; toggle: []; open: [] }>()
</script>

<template>
  <NutListItem
    height="thumb"
    :selectable="selectable"
    :selected="selected"
    @toggle="emit('toggle')"
    @open="emit('open')"
  >
    <template #leading>
      <div class="arow__icon">
        <NutThumb :size="48" :hue="hue" radius="var(--r-m)" />
        <NutIcon v-if="sleeping" name="ic_badge_sleep" :size="16" class="arow__badge" />
      </div>
    </template>
    <template #title>{{ name }}</template>
    <template #subtitle>{{ subtitle }}</template>
    <template v-if="actionText" #trailing>
      <NutButton
        variant="pill"
        tone="tonal"
        class="arow__action"
        @click.stop="emit('action')"
      >{{ actionText }}</NutButton>
    </template>
  </NutListItem>
</template>

<style scoped>
.arow__icon {
  position: relative;
}

.arow__badge {
  position: absolute;
  top: -4px;
  right: -4px;
}

/* 列表尾动作只收紧可见胶囊，透明伪元素仍把触控区补足到 44px。 */
:deep(.arow__action.btn--pill) {
  height: 28px;
  padding-inline: 8px;
}
:deep(.arow__action.btn--pill::after) {
  inset-block: -8px;
}
</style>
