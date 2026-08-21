import { GB, MB } from './types'

/** P-18 存储趋势，推导自 PRD F3-02 */
export interface TrendRange {
  key: 'week' | 'month' | 'quarter'
  labelKey: string
  points: number[]
  labels: string[]
}

export const trendRanges: TrendRange[] = [
  {
    key: 'week',
    labelKey: 'burrow_trend_range_week',
    points: [83.1, 83.4, 84.0, 84.2, 84.9, 85.3, 85.8].map((g) => g * GB),
    labels: ['一', '二', '三', '四', '五', '六', '日'],
  },
  {
    key: 'month',
    labelKey: 'burrow_trend_range_month',
    points: [78.2, 79.6, 80.1, 81.4, 82.0, 83.3, 84.1, 85.8].map((g) => g * GB),
    labels: ['4 周前', '3 周前', '2 周前', '本周'],
  },
  {
    key: 'quarter',
    labelKey: 'burrow_trend_range_quarter',
    points: [61.4, 66.2, 70.8, 74.1, 78.2, 81.0, 85.8].map((g) => g * GB),
    labels: ['3 月前', '2 月前', '1 月前', '现在'],
  },
]

export const WEEK_DELTA = 2.7 * GB
export const FORECAST_DAYS = 96

/** 长得最快的分类 */
export const fastestGrowing = [
  { key: 'video', delta: 1.8 * GB },
  { key: 'image', delta: 640 * MB },
  { key: 'app', delta: 260 * MB },
] as const

/** P-17 小松的建议，推导自 PRD F3-01 */
export interface Pick {
  id: string
  illus: string
  titleKey: string
  bytes: number
  count: number
  /** PRD F3-01：safety < 0.5 归入「看看再说」 */
  safety: number
  reasonKey: string
}

export const picks: Pick[] = [
  { id: 'pk1', illus: 'il_func_apk', titleKey: 'tidy_apk_title', count: 8, bytes: 1.2 * GB, safety: 0.92, reasonKey: 'pick_reason_apk' },
  { id: 'pk2', illus: 'il_func_duplicate_v2', titleKey: 'tidy_dup_title', count: 18, bytes: 2.7 * GB, safety: 0.86, reasonKey: 'pick_reason_dup' },
  { id: 'pk3', illus: 'il_func_download', titleKey: 'tidy_download_title', count: 14, bytes: 2.3 * GB, safety: 0.71, reasonKey: 'pick_reason_download' },
  { id: 'pk4', illus: 'il_func_hibernate', titleKey: 'tidy_hibernate_title', count: 9, bytes: 6.2 * GB, safety: 0.42, reasonKey: 'pick_reason_hibernate' },
  { id: 'pk5', illus: 'il_func_bigfile', titleKey: 'tidy_bigfile_title', count: 12, bytes: 8.4 * GB, safety: 0.34, reasonKey: 'pick_reason_bigfile' },
]
