export const KB = 1024
export const MB = 1024 * KB
export const GB = 1024 * MB

export type CategoryKey =
  | 'image'
  | 'video'
  | 'audio'
  | 'doc'
  | 'apk'
  | 'archive'
  | 'app'
  | 'other'

export interface FileItem {
  id: string
  name: string
  bytes: number
  /** 距今天数，用于相对时间格式化 */
  daysAgo: number
  path: string
  category: CategoryKey
  /** 缩略图色相，占位缩略图用 */
  hue?: number
}

export interface FolderItem {
  id: string
  name: string
  count: number
  locked?: boolean
}

export interface AppItem {
  id: string
  name: string
  /** 应用本身 */
  appBytes: number
  /** 存下来的东西 */
  dataBytes: number
  /** 碎屑 */
  cacheBytes: number
  /** 已经睡了多少天 */
  sleptDays: number
  hue: number
}

export interface ApkItem {
  id: string
  name: string
  version: string
  bytes: number
  status: 'same' | 'newer' | 'not_installed' | 'broken'
  hue: number
}

export interface DupGroup {
  id: string
  /** 每个副本的大小 */
  eachBytes: number
  members: { id: string; path: string; hue: number; recommended?: boolean }[]
}

export interface SimilarGroup {
  id: string
  date: string
  members: {
    id: string
    hue: number
    recommended?: boolean
    reasonKey?: string
    resolution?: string
  }[]
}

export interface TrashItem {
  id: string
  name: string
  bytes: number
  deletedDaysAgo: number
  origin: string
  category: CategoryKey
  hue: number
}
