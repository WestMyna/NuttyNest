<script setup lang="ts">
/**
 * 状态标签与角标。
 * §10.2 明确要求：状态不能只靠颜色，APK 状态等必须带文字，
 * 所以这里是「圆点 + 文字」而不是纯色块。
 * 文字用 C2 10sp SemiBold（§4.2 微标）。
 */
withDefaults(
  defineProps<{
    tone?: 'safe' | 'info' | 'notice' | 'danger' | 'neutral'
    /** 左侧圆点，语义标签用 */
    dot?: boolean
  }>(),
  { tone: 'neutral', dot: true },
)
</script>

<template>
  <span class="badge t-c2" :class="[`badge--${tone}`]" data-spec="NutBadge">
    <i v-if="dot" class="badge__dot" aria-hidden="true" />
    <slot />
  </span>
</template>

<style scoped>
.badge {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  height: 20px;
  padding: 0 8px;
  border-radius: var(--r-full);
  /* 英文状态词（Not installed）比中文长一截，限宽后自己省略，
     不去挤同一行里的文件名和右侧按钮（§12.4） */
  max-width: 120px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.badge__dot {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: currentColor;
  flex: none;
}

/* §3.2 语义色。成功用嫩芽绿，提醒用蜂蜜黄代替传统警告黄，危险用柔和赤 */
.badge--safe {
  color: #4c7a48;
  background: color-mix(in srgb, var(--b-sprout-green) 28%, transparent);
}
.badge--info {
  color: var(--c-on-tertiary-container);
  background: var(--c-tertiary-container);
}
.badge--notice {
  color: #7a5a12;
  background: color-mix(in srgb, var(--b-honey-yellow) 30%, transparent);
}
.badge--danger {
  color: var(--c-on-error-container);
  background: var(--c-error-container);
}
.badge--neutral {
  color: var(--c-on-surface-variant);
  background: var(--c-surface-variant);
}

/* 深色下把底色 tint 从 28/30% 收到 18%，字才能保住绿/黄的辨识度又过 AA（4.8-5.0:1）。
   tint 不收的话字得淡成奶油色，就看不出是「嫩芽绿」和「蜂蜜黄」了 */
[data-theme='dark'] .badge--safe {
  color: #9ecb9a;
  background: color-mix(in srgb, var(--b-sprout-green) 18%, transparent);
}
[data-theme='dark'] .badge--notice {
  color: #e0c486;
  background: color-mix(in srgb, var(--b-honey-yellow) 18%, transparent);
}
</style>
