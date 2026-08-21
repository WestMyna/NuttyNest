import { GB, KB, MB, type DupGroup, type SimilarGroup, type TrashItem } from './types'

/** P-12 双胞胎松果，组内至少保留 1 项，recommended 为建议保留的那份 */
export const dupGroups: DupGroup[] = [
  {
    id: 'dg1',
    eachBytes: 12.4 * MB,
    members: [
      { id: 'dg1a', path: '/DCIM', hue: 22, recommended: true },
      { id: 'dg1b', path: '/Download', hue: 22 },
      { id: 'dg1c', path: '/微信', hue: 22 },
    ],
  },
  {
    id: 'dg2',
    eachBytes: 88 * MB,
    members: [
      { id: 'dg2a', path: '/Movies', hue: 196, recommended: true },
      { id: 'dg2b', path: '/Download', hue: 196 },
    ],
  },
  {
    id: 'dg3',
    eachBytes: 4.2 * MB,
    members: [
      { id: 'dg3a', path: '/Pictures', hue: 320, recommended: true },
      { id: 'dg3b', path: '/Download', hue: 320 },
      { id: 'dg3c', path: '/DCIM/Screenshots', hue: 320 },
      { id: 'dg3d', path: '/微信/图片', hue: 320 },
    ],
  },
  {
    id: 'dg4',
    eachBytes: 640 * KB,
    members: [
      { id: 'dg4a', path: '/Documents', hue: 128, recommended: true },
      { id: 'dg4b', path: '/Download', hue: 128 },
    ],
  },
]

export const DUP_TOTAL_GROUPS = 18
export const DUP_SAVABLE = 2.7 * GB

/** P-13 长得像的照片，推荐保留项带评分理由 */
export const similarGroups: SimilarGroup[] = [
  {
    id: 'sg1',
    date: '2024-03-12',
    members: [
      { id: 'sg1a', hue: 30, recommended: true, reasonKey: 'tidy_similar_reason_sharp', resolution: '4032×3024' },
      { id: 'sg1b', hue: 34 },
      { id: 'sg1c', hue: 26 },
      { id: 'sg1d', hue: 38 },
      { id: 'sg1e', hue: 22 },
    ],
  },
  {
    id: 'sg2',
    date: '2024-05-02',
    members: [
      { id: 'sg2a', hue: 190, recommended: true, reasonKey: 'tidy_similar_reason_smile', resolution: '3024×4032' },
      { id: 'sg2b', hue: 196 },
      { id: 'sg2c', hue: 184 },
    ],
  },
  {
    id: 'sg3',
    date: '2024-06-18',
    members: [
      { id: 'sg3a', hue: 320, recommended: true, reasonKey: 'tidy_similar_reason_res', resolution: '4032×3024' },
      { id: 'sg3b', hue: 326 },
      { id: 'sg3c', hue: 314 },
      { id: 'sg3d', hue: 332 },
    ],
  },
]

export const SIMILAR_TOTAL_GROUPS = 12

/** P-16 树洞（回收站） */
export const trashItems: TrashItem[] = [
  { id: 'tr1', name: '旅行记录.mp4', bytes: 1.2 * GB, deletedDaysAgo: 2, origin: '/Movies', category: 'video', hue: 205 },
  { id: 'tr2', name: 'IMG_1902.jpg', bytes: 3.4 * MB, deletedDaysAgo: 5, origin: '/DCIM/Camera', category: 'image', hue: 28 },
  { id: 'tr3', name: '旧简历.docx', bytes: 96 * KB, deletedDaysAgo: 11, origin: '/Documents', category: 'doc', hue: 132 },
  { id: 'tr4', name: 'installer_2.4.1.apk', bytes: 84 * MB, deletedDaysAgo: 22, origin: '/Download', category: 'apk', hue: 48 },
]

export const TRASH_TOTAL_COUNT = 23
export const TRASH_TOTAL_BYTES = 1.2 * GB
export const TRASH_KEEP_DAYS = 30
