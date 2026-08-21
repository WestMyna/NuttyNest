import type { Component } from 'vue'
import { defineAsyncComponent } from 'vue'

/**
 * 26 个页面的登记表，与 docs/PRD.md §3 的页面清单一一对应。
 * 四个 Tab 根屏（P-01 / P-24 / P-25 / P-26）排在最前，其余按 ID 顺序。
 *
 * derived = true 表示 UI_DESIGN §7 没有给线框，布局依据 PRD 的功能条目推导，
 * Android 端参考时需知道这几屏不是既定规范。
 */
export interface ScreenMeta {
  id: string
  /** 中文页面名，取自 PRD §3 页面清单 */
  name: string
  nameEn: string
  version: 'V1' | 'V2' | 'V3'
  /** 归属的底部导航 Tab，全局页为 null */
  tab: 'nest' | 'tidy' | 'pantry' | 'burrow' | null
  derived?: boolean
  /** 文档里定义了两种整页形态的屏，通过 ?v= 切换 */
  variants?: { key: string; label: string }[]
  component: Component
}

const lazy = (loader: () => Promise<unknown>) =>
  defineAsyncComponent(loader as () => Promise<{ default: Component }>)

/**
 * 「有内容 / 空态」这一对变体在很多列表页是同一件事（§6.12），共用一份定义。
 * 真机上空态由数据决定，原型里用 ?v=empty 强制切过去，方便逐屏走查。
 */
const EMPTY_VARIANTS = [
  { key: 'filled', label: '有内容' },
  { key: 'empty', label: '空态' },
]

export const screens: ScreenMeta[] = [
  { id: 'P-01', name: '小窝首页', nameEn: 'Nest home', version: 'V1', tab: 'nest', component: lazy(() => import('./P01Home.vue')) },
  { id: 'P-24', name: '整理首页', nameEn: 'Tidy home', version: 'V1', tab: 'tidy', component: lazy(() => import('./P24Tidy.vue')) },
  { id: 'P-25', name: '储藏室首页', nameEn: 'Pantry home', version: 'V1', tab: 'pantry', component: lazy(() => import('./P25Pantry.vue')) },
  { id: 'P-26', name: '松鼠洞首页', nameEn: 'Burrow home', version: 'V1', tab: 'burrow', component: lazy(() => import('./P26Burrow.vue')) },

  { id: 'P-02', name: '巡视中', nameEn: 'Looking around', version: 'V1', tab: 'nest', component: lazy(() => import('./P02Scanning.vue')) },
  { id: 'P-03', name: '巡视结果', nameEn: 'Scan result', version: 'V1', tab: 'nest', variants: EMPTY_VARIANTS, component: lazy(() => import('./P03Result.vue')) },
  { id: 'P-04', name: '存储空间分析', nameEn: 'Granary', version: 'V1', tab: 'nest', component: lazy(() => import('./P04Granary.vue')) },
  { id: 'P-05', name: '巨型松果', nameEn: 'Big Nuts', version: 'V1', tab: 'tidy', variants: EMPTY_VARIANTS, component: lazy(() => import('./P05BigFiles.vue')) },
  {
    id: 'P-06',
    name: '分类文件列表',
    nameEn: 'Category list',
    version: 'V1',
    tab: 'pantry',
    // 加载失败态是全局通用样式（§6.12），只在这一屏留一个可点的样板
    variants: [...EMPTY_VARIANTS, { key: 'error', label: '加载失败' }],
    component: lazy(() => import('./P06Category.vue')),
  },
  { id: 'P-07', name: '目录浏览', nameEn: 'Browse', version: 'V1', tab: 'pantry', variants: EMPTY_VARIANTS, component: lazy(() => import('./P07Browse.vue')) },
  { id: 'P-08', name: '搜索', nameEn: 'Search', version: 'V1', tab: 'pantry', component: lazy(() => import('./P08Search.vue')) },
  { id: 'P-09', name: '移动/复制目标选择', nameEn: 'Move target', version: 'V1', tab: 'pantry', variants: EMPTY_VARIANTS, component: lazy(() => import('./P09MoveTarget.vue')) },
  { id: 'P-10', name: '待拆的礼物盒', nameEn: 'Gift Boxes', version: 'V1', tab: 'tidy', variants: EMPTY_VARIANTS, component: lazy(() => import('./P10Apk.vue')) },
  {
    id: 'P-11',
    name: '冬眠的伙伴',
    nameEn: 'Hibernating Friends',
    version: 'V1',
    tab: 'tidy',
    variants: [
      { key: 'granted', label: '已授权' },
      { key: 'denied', label: '未授权' },
    ],
    component: lazy(() => import('./P11Hibernate.vue')),
  },
  {
    id: 'P-22',
    name: '权限说明',
    nameEn: 'Permission',
    version: 'V1',
    tab: null,
    variants: [
      { key: 'cn', label: '国内版 全文件' },
      { key: 'play', label: 'Play 版 SAF' },
    ],
    component: lazy(() => import('./P22Permission.vue')),
  },
  { id: 'P-23', name: '首次启动引导', nameEn: 'Onboarding', version: 'V1', tab: null, component: lazy(() => import('./P23Onboard.vue')) },

  { id: 'P-12', name: '双胞胎松果', nameEn: 'Twin Nuts', version: 'V2', tab: 'tidy', variants: EMPTY_VARIANTS, component: lazy(() => import('./P12Duplicate.vue')) },
  { id: 'P-13', name: '长得像的照片', nameEn: 'Look-alikes', version: 'V2', tab: 'tidy', variants: EMPTY_VARIANTS, component: lazy(() => import('./P13Similar.vue')) },
  { id: 'P-14', name: '空壳松果 / 空抽屉', nameEn: 'Empty Shells', version: 'V2', tab: 'tidy', derived: true, variants: EMPTY_VARIANTS, component: lazy(() => import('./P14Empty.vue')) },
  { id: 'P-15', name: '快递箱整理', nameEn: 'Delivery Boxes', version: 'V2', tab: 'tidy', derived: true, variants: EMPTY_VARIANTS, component: lazy(() => import('./P15Download.vue')) },
  { id: 'P-16', name: '树洞（回收站）', nameEn: 'Tree Hollow', version: 'V2', tab: 'burrow', variants: EMPTY_VARIANTS, component: lazy(() => import('./P16Hollow.vue')) },

  { id: 'P-17', name: '小松的建议', nameEn: "Nutty's Picks", version: 'V3', tab: 'nest', derived: true, variants: EMPTY_VARIANTS, component: lazy(() => import('./P17Picks.vue')) },
  { id: 'P-18', name: '存储趋势', nameEn: 'Trend', version: 'V3', tab: 'burrow', derived: true, variants: EMPTY_VARIANTS, component: lazy(() => import('./P18Trend.vue')) },
  { id: 'P-19', name: 'App 占用分析', nameEn: 'App usage', version: 'V3', tab: 'tidy', derived: true, variants: EMPTY_VARIANTS, component: lazy(() => import('./P19AppUsage.vue')) },
  { id: 'P-20', name: '压缩包管理', nameEn: 'Nut Sacks', version: 'V3', tab: 'pantry', derived: true, variants: EMPTY_VARIANTS, component: lazy(() => import('./P20Archive.vue')) },
  {
    id: 'P-21',
    name: '秘密树洞',
    nameEn: 'Secret Hollow',
    version: 'V3',
    tab: 'burrow',
    variants: [
      { key: 'locked', label: '锁定态' },
      { key: 'unlocked', label: '解锁后' },
    ],
    component: lazy(() => import('./P21Secret.vue')),
  },
]

/** Gallery 与路由都按版本分组展示 */
export const screensByVersion = {
  V1: screens.filter((s) => s.version === 'V1'),
  V2: screens.filter((s) => s.version === 'V2'),
  V3: screens.filter((s) => s.version === 'V3'),
}

export function findScreen(id: string): ScreenMeta | undefined {
  return screens.find((s) => s.id.toLowerCase() === id.toLowerCase())
}
