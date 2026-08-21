/**
 * 设计 Token 唯一事实来源。
 * 逐项抄自 docs/UI_DESIGN.md §3 色彩 / §4 字阶 / §5 形状间距投影 / §9.1 动效。
 * 任何页面与组件都不允许硬编码色值或尺寸，一律从这里取。
 *
 * 与 Android 的对应关系（均在 core/designsystem/theme/ 下）：
 *   brand / light / dark        -> Color.kt，scheme 组装在 Theme.kt
 *   category / categoryDark     -> CategoryColors.kt
 *   type                        -> Type.kt
 *   radius                      -> Shape.kt
 */

/** §3.1 品牌色板 */
export const brand = {
  nutOrange: '#F0913F',
  nutOrangeDeep: '#D4762A',
  nutOrangeLight: '#FFD9AE',
  pineBrown: '#8B5E3C',
  inkBrown: '#5B3B26',
  creamBase: '#FFF8EE',
  creamSunk: '#F6EADA',
  skyBlue: '#7EC2E8',
  skyBlueLight: '#DCF0FA',
  blushPink: '#F6A9A0',
  sproutGreen: '#8FC98A',
  honeyYellow: '#F6C453',
  softClay: '#E38071',
} as const

/** §3.3 分类色，存储分析与所有图表统一使用 */
export const category = {
  image: '#F6A9A0',
  video: '#7EC2E8',
  audio: '#B9A7E0',
  doc: '#8FC98A',
  apk: '#F6C453',
  archive: '#EFA26A',
  app: '#B98A63',
  other: '#D8CBBA',
} as const

/**
 * §3.3 分类色的深色版，手调而非公式派生。色相与浅色完全一致，
 * 只收饱和度（16-55%）与亮度（60-72%）。理由见 UI_DESIGN §10.1。
 */
export const categoryDark: Record<keyof typeof category, string> = {
  image: '#DA938B',
  video: '#89B8D1',
  audio: '#AE9ED1',
  doc: '#8CBF88',
  apk: '#D3B369',
  archive: '#D5A17B',
  app: '#B8967A',
  other: '#B2A595',
}

export type CategoryKey = keyof typeof category

/** §3.4 Light 主题 Token（Material 3 role 映射） */
export const light = {
  primary: '#F0913F',
  onPrimary: '#FFFFFF',
  primaryContainer: '#FFD9AE',
  onPrimaryContainer: '#5B3B26',
  secondary: '#8B5E3C',
  onSecondary: '#FFFFFF',
  secondaryContainer: '#F0E0CE',
  onSecondaryContainer: '#4A3223',
  tertiary: '#7EC2E8',
  onTertiary: '#FFFFFF',
  tertiaryContainer: '#DCF0FA',
  onTertiaryContainer: '#22506A',
  error: '#E38071',
  onError: '#FFFFFF',
  errorContainer: '#FBE0DB',
  onErrorContainer: '#7A3327',
  background: '#FFF8EE',
  onBackground: '#3D2B1E',
  /* 纯白卡片压在奶油底上过于亮眼（受众是年轻女性用户，长时间看会累），
     改成带一点奶油的暖白，层级差交给 cardHairline + 双层柔影补回来 */
  surface: '#FFFDF8',
  onSurface: '#3D2B1E',
  surfaceVariant: '#F6EADA',
  onSurfaceVariant: '#7A6551',
  outline: '#E4D6C3',
  outlineVariant: '#F1E7DA',
  scrim: 'rgba(61, 43, 30, 0.40)',
  /* M3 没有对应 role，本产品自定义：卡片外沿那条 1dp 暖描边。
     比 outlineVariant 深一点，才能在暖白卡与奶油底之间画出边界 */
  cardHairline: '#F0E3D2',
} as const

/**
 * §3.5 Dark 主题 Token（现代玫瑰暖夜方案，2026 改版）。
 *
 * 旧版黄褐「咖啡土」底色闷旧显脏，新版把中性色色相转到玫瑰梅调（~340），
 * 底色是带一丝粉紫的暖炭黑，主色换成明亮柔甜的蜜桃珊瑚，二级色走柔玫瑰，
 * 整体偏「暖粉奶茶」，更贴合年轻女性受众。
 *
 * 三条硬约束仍守：正文对比度锁 10-11:1、彩色饱和度低于浅色对应色、
 * surface 明显亮于 background（分层拉开让卡片浮起）。
 * 改值要重算对比度，并与 web/src/styles/tokens.css 及移植时的 Android Color.kt 同步。
 */
export const dark: Record<keyof typeof light, string> = {
  primary: '#F2A98C',
  onPrimary: '#4A2416',
  primaryContainer: '#6B4436',
  onPrimaryContainer: '#FFDAC8',
  secondary: '#DDB2BC',
  onSecondary: '#402A31',
  secondaryContainer: '#59414A',
  onSecondaryContainer: '#F8DCE4',
  tertiary: '#AAC0DE',
  onTertiary: '#21344A',
  tertiaryContainer: '#3B4C63',
  onTertiaryContainer: '#DCE6F5',
  error: '#E8988D',
  onError: '#4A211B',
  errorContainer: '#6A3F39',
  onErrorContainer: '#F8DBD5',
  background: '#1C181A',
  onBackground: '#E8DCDF',
  surface: '#282227',
  onSurface: '#E8DCDF',
  surfaceVariant: '#372F34',
  onSurfaceVariant: '#BEB0B5',
  outline: '#7C6E74',
  outlineVariant: '#453D42',
  scrim: 'rgba(20, 12, 15, 0.60)',
  /* 描边比 surface 亮一档，给卡片一条清晰的暖玫瑰边界 */
  cardHairline: '#524850',
}

/** §5.1 间距，8dp 基准 */
export const space = {
  xs: 4,
  s: 8,
  m: 12,
  l: 16,
  xl: 24,
  xxl: 32,
} as const

/** §5.2 圆角。radius-full 是本产品的形状识别符，所有按钮一律胶囊 */
export const radius = {
  xs: 8,
  s: 12,
  m: 16,
  l: 20,
  xl: 28,
  full: 999,
} as const

/**
 * §5.3 投影。不用 Material 灰影，改用暖色柔影。
 *
 * L1 是双层：1dp 的贴地影负责画出卡片边界，4dp 的散影负责柔和过渡。
 * 单层 8dp 影在暖白卡 + 奶油底这种低反差组合下会整片糊掉，卡片看着是浮不起来的。
 */
export const shadow = {
  l1: '0 1px 2px rgba(201, 165, 127, 0.10), 0 4px 12px rgba(201, 165, 127, 0.10)',
  l2: '0 6px 16px rgba(201, 165, 127, 0.16)',
  l3: '0 -4px 24px rgba(139, 94, 60, 0.18)',
} as const

/**
 * §4.2 字阶。fontSize / lineHeight 单位 sp，此处 1sp = 1px。
 *
 * 这里是「标准档」的值，实际渲染还要乘 §4.3 的应用内字号档位（--fs）。
 * 大字档（D1/D2/H1/H2）比初版各降 2-4sp：初版的 40sp 大数字在 360dp 宽下
 * 压得两侧留白不足，正文档 T1 以下不动，降了会伤可读性。
 */
export const type = {
  d1: { size: 36, line: 44, weight: 800, name: 'Display' },
  d2: { size: 28, line: 36, weight: 800, name: 'Display-S' },
  h1: { size: 22, line: 30, weight: 700, name: '标题' },
  h2: { size: 18, line: 26, weight: 700, name: '小标题' },
  t1: { size: 16, line: 24, weight: 600, name: '正文-强' },
  t2: { size: 14, line: 22, weight: 400, name: '正文' },
  c1: { size: 12, line: 18, weight: 400, name: '辅助' },
  c2: { size: 10, line: 14, weight: 600, name: '微标' },
} as const

/**
 * §4.3 应用内字号档位。乘在 type 的 size / line 上，
 * 与系统字体缩放叠乘后 clamp 到 1.3（§10.2 承诺 1.3 倍不破版）。
 */
export const fontScales = {
  small: 0.9,
  standard: 1,
  large: 1.15,
} as const

export type FontLevel = keyof typeof fontScales

/** §9.1 动效时长与缓动 */
export const motion = {
  micro: { duration: 120, easing: 'cubic-bezier(0.4, 0, 0.2, 1)' },
  enter: { duration: 250, easing: 'cubic-bezier(0.2, 0.9, 0.3, 1.05)' },
  transition: { duration: 320, easing: 'cubic-bezier(0.4, 0, 0.2, 1)' },
  sheetIn: { duration: 280, easing: 'cubic-bezier(0.2, 0.9, 0.3, 1.02)' },
  sheetOut: { duration: 220, easing: 'cubic-bezier(0.4, 0, 1, 1)' },
  /** spring(dampingRatio=0.5, stiffness=Low) 的 CSS 近似，带明显回弹 */
  bouncy: { duration: 400, easing: 'cubic-bezier(0.18, 1.4, 0.4, 1)' },
  counter: { duration: 800, easing: 'cubic-bezier(0.4, 0, 0.2, 1)' },
  loop: { duration: 2400, easing: 'linear' },
} as const

/** 设备外壳尺寸。§7 所有线框以 360dp 宽为基准 */
export const device = {
  width: 360,
  height: 800,
  statusBar: 24,
  topBar: 56,
  bottomNav: 64,
  /** 手势导航条 inset，§10.3 边到边 */
  navInset: 24,
} as const

/** 生成注入到 :root 与 [data-theme="dark"] 的 CSS 变量 */
function schemeToVars(scheme: Record<string, string>): Record<string, string> {
  const out: Record<string, string> = {}
  for (const [key, value] of Object.entries(scheme)) {
    out[`--c-${key.replace(/([A-Z])/g, '-$1').toLowerCase()}`] = value
  }
  return out
}

export const lightVars = schemeToVars(light)
export const darkVars = schemeToVars(dark)
