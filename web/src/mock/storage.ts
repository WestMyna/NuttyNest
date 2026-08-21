import { GB, MB, type CategoryKey } from './types'

/**
 * 存储总览数据，取自 UI_DESIGN §7 P-04 的分类清单。
 *
 * 注意一处文档内不自洽：P-04 的图例只列了 6 项，合计正好 82.4 GB
 * （P-01 的「45.6 GB 还能放下」= 128 - 82.4 由此而来），
 * 但下方分类列表比图例多出「安装包 3.4 GB」一行，7 项合计 85.8 GB。
 * 原型取 7 项全量（列表是更完整的那份），因此已用 85.8 GB、剩余 42.2 GB。
 * Android 端接真实 StorageStatsManager 数据后这个问题自然消失。
 */

export interface CategoryStat {
  key: CategoryKey
  bytes: number
  count: number
  /** 是否可下钻，「够不着的部分」只能看说明 */
  drillable: boolean
}

export const TOTAL_BYTES = 128 * GB

export const categoryStats: CategoryStat[] = [
  { key: 'image', bytes: 24.1 * GB, count: 12483, drillable: true },
  { key: 'video', bytes: 38.2 * GB, count: 842, drillable: true },
  { key: 'audio', bytes: 3.4 * GB, count: 320, drillable: true },
  { key: 'doc', bytes: 1.1 * GB, count: 156, drillable: true },
  { key: 'apk', bytes: 3.4 * GB, count: 12, drillable: true },
  { key: 'app', bytes: 12.3 * GB, count: 87, drillable: true },
  { key: 'other', bytes: 3.3 * GB, count: 0, drillable: false },
]

export const USED_BYTES = categoryStats.reduce((s, c) => s + c.bytes, 0)
export const FREE_BYTES = TOTAL_BYTES - USED_BYTES

/** §6.3 环形进度的分段，颜色引用 CSS 变量以便深色模式自动降饱和 */
export const ringSegments = categoryStats.map((c) => ({
  key: c.key,
  color: `var(--cat-${c.key})`,
  bytes: c.bytes,
}))

/** P-03 巡视结果的可整理分组，safety 见 PRD F3-01，< 0.5 默认不勾选 */
export interface ResultGroup {
  id: string
  illus: string
  titleKey: string
  count: number
  bytes: number
  safety: number
}

export const resultGroups: ResultGroup[] = [
  { id: 'apk', illus: 'il_func_apk', titleKey: 'tidy_apk_title', count: 8, bytes: 1.2 * GB, safety: 0.92 },
  { id: 'dup', illus: 'il_func_duplicate_v2', titleKey: 'tidy_dup_title', count: 18, bytes: 2.7 * GB, safety: 0.86 },
  { id: 'empty', illus: 'il_func_empty', titleKey: 'tidy_empty_title', count: 43, bytes: 12 * MB, safety: 0.78 },
  { id: 'bigfile', illus: 'il_func_bigfile', titleKey: 'tidy_bigfile_title', count: 12, bytes: 8.4 * GB, safety: 0.34 },
]

/** P-02 扫描过程中逐个弹入的发现贴纸 */
export const scanFindings = [
  { key: 'image' as CategoryKey, bytes: 2.1 * GB },
  { key: 'video' as CategoryKey, bytes: 5.4 * GB },
  { key: 'doc' as CategoryKey, bytes: 0.3 * GB },
  { key: 'apk' as CategoryKey, bytes: 1.2 * GB },
]

export const scanPaths = [
  '/DCIM/Camera',
  '/Pictures/Screenshots',
  '/Movies',
  '/Download',
  '/Android/media',
  '/Documents',
]
