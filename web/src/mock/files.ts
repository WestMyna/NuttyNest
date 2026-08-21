import { GB, KB, MB, type CategoryKey, type FileItem, type FolderItem } from './types'

/**
 * 长列表的补量数据。
 *
 * 手写的那几条对着 UI_DESIGN §7 的线框，放在最前面不动；后面按下标推出来的部分
 * 只为把列表撑到 3 屏以上 —— 折叠顶栏、吸顶分组头、回到顶部这些滚动行为（§6.15）
 * 在两屏的列表上根本看不出来。全部是下标算出来的定值，不用随机数，
 * 截图比对才能逐像素稳定。
 */
function fill<T>(count: number, make: (i: number) => T): T[] {
  return Array.from({ length: count }, (_, i) => make(i))
}

/** 让生成的体积在档位之间来回跳，不要单调递减 */
function wobble(i: number, base: number, spread: number) {
  return base + ((i * 37) % spread)
}

/** P-05 巨型松果，示例数据取自 UI_DESIGN §7 P-05 线框 */
const bigFilesSeed: FileItem[] = [
  { id: 'bf1', name: '旅行记录.mp4', bytes: 1.2 * GB, daysAgo: 92, path: '/Movies', category: 'video', hue: 205 },
  { id: 'bf2', name: '会议录屏.mp4', bytes: 842 * MB, daysAgo: 7, path: '/Movies/Screen', category: 'video', hue: 190 },
  { id: 'bf3', name: '毕业典礼原片.mov', bytes: 2.1 * GB, daysAgo: 420, path: '/DCIM/Camera', category: 'video', hue: 168 },
  { id: 'bf4', name: '设计稿归档.zip', bytes: 738 * MB, daysAgo: 45, path: '/Download', category: 'archive', hue: 28 },
  { id: 'bf5', name: '有声书合集.m4b', bytes: 612 * MB, daysAgo: 210, path: '/Music/Books', category: 'audio', hue: 268 },
  { id: 'bf6', name: '演唱会现场.mp4', bytes: 1.6 * GB, daysAgo: 15, path: '/DCIM/Camera', category: 'video', hue: 320 },
  { id: 'bf7', name: '项目素材备份.tar', bytes: 524 * MB, daysAgo: 130, path: '/Documents', category: 'archive', hue: 42 },
]

const BIG_NAMES = [
  ['运动会合集', 'mp4', 'video', '/DCIM/Camera'],
  ['露营 vlog 原片', 'mov', 'video', '/DCIM/Camera'],
  ['网课回放', 'mp4', 'video', '/Movies/Course'],
  ['宠物日常', 'mp4', 'video', '/DCIM/Camera'],
  ['听书缓存', 'm4b', 'audio', '/Music/Books'],
  ['写真原图包', 'zip', 'archive', '/Download'],
  ['旧手机备份', 'tar', 'archive', '/Documents/Backup'],
  ['年会录像', 'mp4', 'video', '/Movies'],
  ['演示文稿母版', 'pptx', 'doc', '/Documents'],
  ['照片精修', 'psd', 'image', '/Pictures/Edit'],
] as const

/** 7 条线框数据 + 21 条补量 = 28 条，够 3 屏 */
export const bigFiles: FileItem[] = [
  ...bigFilesSeed,
  ...fill(21, (i) => {
    const [stem, ext, category, path] = BIG_NAMES[i % BIG_NAMES.length]
    return {
      id: `bfx${i}`,
      name: `${stem}_${String(i + 1).padStart(2, '0')}.${ext}`,
      bytes: wobble(i, 56, 460) * MB,
      daysAgo: 6 + ((i * 29) % 380),
      path,
      category: category as CategoryKey,
      hue: (28 + i * 31) % 360,
    }
  }),
]

/** P-06 分类文件列表的宫格照片，按日期分组 */
export interface PhotoGroup {
  labelKey: string
  photos: { id: string; hue: number; bytes: number }[]
}

function makePhotos(prefix: string, count: number, baseHue: number) {
  return Array.from({ length: count }, (_, i) => ({
    id: `${prefix}${i}`,
    hue: (baseHue + i * 23) % 360,
    bytes: (1.2 + ((i * 7) % 9) * 0.4) * MB,
  }))
}

/**
 * 5 组共 72 张：前三组是线框里的分组，后两组是为了让日期头吸顶
 * （一个头顶掉上一个头）能看出来。
 */
export const photoGroups: PhotoGroup[] = [
  { labelKey: 'pantry_group_today', photos: makePhotos('t', 6, 18) },
  { labelKey: 'pantry_group_week', photos: makePhotos('w', 15, 96) },
  { labelKey: 'pantry_group_month', photos: makePhotos('m', 18, 210) },
  { labelKey: 'pantry_group_earlier', photos: makePhotos('e', 21, 300) },
  { labelKey: 'pantry_group_last_year', photos: makePhotos('y', 12, 140) },
]

/** P-07 目录浏览 */
export const browseFolders: FolderItem[] = [
  { id: 'f1', name: 'Screenshots', count: 128 },
  { id: 'f2', name: 'Panorama', count: 4 },
  { id: 'f3', name: 'Restored', count: 0, locked: true },
]

const browseFilesSeed: FileItem[] = [
  { id: 'g1', name: 'IMG_2043.jpg', bytes: 3.2 * MB, daysAgo: 2, path: '/DCIM/Camera', category: 'image', hue: 24 },
  { id: 'g2', name: 'VID_0088.mp4', bytes: 248 * MB, daysAgo: 5, path: '/DCIM/Camera', category: 'video', hue: 200 },
  { id: 'g3', name: 'IMG_2044.jpg', bytes: 2.8 * MB, daysAgo: 5, path: '/DCIM/Camera', category: 'image', hue: 130 },
  { id: 'g4', name: 'IMG_2051.heic', bytes: 4.1 * MB, daysAgo: 9, path: '/DCIM/Camera', category: 'image', hue: 320 },
]

/** 目录里 24 个文件：相机目录本来就是最长的那种列表 */
export const browseFiles: FileItem[] = [
  ...browseFilesSeed,
  ...fill(20, (i) => {
    const isVideo = i % 5 === 4
    return {
      id: `gx${i}`,
      name: isVideo
        ? `VID_${String(90 + i).padStart(4, '0')}.mp4`
        : `IMG_${2052 + i}.${i % 3 === 0 ? 'heic' : 'jpg'}`,
      bytes: isVideo ? wobble(i, 60, 240) * MB : wobble(i, 1200, 4200) * KB,
      daysAgo: 10 + ((i * 13) % 90),
      path: '/DCIM/Camera',
      category: (isVideo ? 'video' : 'image') as CategoryKey,
      hue: (12 + i * 27) % 360,
    }
  }),
]

/** P-09 移动目标选择时只显示文件夹 */
export const moveTargets: FolderItem[] = [
  { id: 'mt1', name: '工作', count: 42 },
  { id: 'mt2', name: '学习', count: 18 },
  { id: 'mt3', name: '票据', count: 63 },
  { id: 'mt4', name: '旅行', count: 7 },
]

/** P-08 搜索 */
export const searchHistory = ['合同', '发票', '旅行']
export const searchHistoryEn = ['contract', 'invoice', 'travel']

const searchResultsSeed: FileItem[] = [
  { id: 's1', name: '【合同】租房.pdf', bytes: 2.1 * MB, daysAgo: 30, path: '/Download', category: 'doc', hue: 120 },
  { id: 's2', name: '合同扫描件.jpg', bytes: 860 * KB, daysAgo: 62, path: '/DCIM/Scan', category: 'image', hue: 20 },
  { id: 's3', name: '劳动合同_2024.docx', bytes: 128 * KB, daysAgo: 140, path: '/Documents', category: 'doc', hue: 140 },
  { id: 's4', name: '合同附件.zip', bytes: 12.4 * MB, daysAgo: 88, path: '/Download', category: 'archive', hue: 32 },
]

const SEARCH_STEMS = ['合同补充协议', '合同签署页', '装修合同', '合同照片', '合同草稿'] as const
const SEARCH_DIRS = ['/Download', '/Documents', '/DCIM/Scan', '/Documents/2023'] as const

/** 搜索结果 16 条：足够验证「结果多到要滚」时筛选行还在不在 */
export const searchResults: FileItem[] = [
  ...searchResultsSeed,
  ...fill(12, (i) => {
    const stem = SEARCH_STEMS[i % SEARCH_STEMS.length]
    const isDoc = i % 3 !== 1
    return {
      id: `sx${i}`,
      name: `${stem}_${String(i + 1).padStart(2, '0')}.${isDoc ? 'pdf' : 'jpg'}`,
      bytes: wobble(i, 90, 5600) * KB,
      daysAgo: 12 + ((i * 41) % 300),
      path: SEARCH_DIRS[i % SEARCH_DIRS.length],
      category: (isDoc ? 'doc' : 'image') as CategoryKey,
      hue: (110 + i * 23) % 360,
    }
  }),
]

/** P-14 空壳松果 / 空抽屉。推导自 PRD F2-05 / F2-06 */
const emptyFilesSeed: FileItem[] = [
  { id: 'e1', name: '.nomedia', bytes: 0, daysAgo: 300, path: '/Pictures/Cache', category: 'other' },
  { id: 'e2', name: 'log_20240312.txt', bytes: 0, daysAgo: 210, path: '/Android/logs', category: 'doc' },
  { id: 'e3', name: 'temp.dat', bytes: 0, daysAgo: 95, path: '/Download/tmp', category: 'other' },
  { id: 'e4', name: 'output.csv', bytes: 0, daysAgo: 42, path: '/Documents/export', category: 'doc' },
]

const EMPTY_DIRS_POOL = ['/Android/logs', '/Download/tmp', '/Documents/export', '/Pictures/Cache'] as const

/** 空壳松果 14 条 */
export const emptyFiles: FileItem[] = [
  ...emptyFilesSeed,
  ...fill(10, (i) => ({
    id: `ex${i}`,
    name: i % 2 === 0 ? `log_2024${String(i + 10).padStart(2, '0')}.txt` : `cache_${i}.dat`,
    bytes: 0,
    daysAgo: 20 + ((i * 33) % 320),
    path: EMPTY_DIRS_POOL[i % EMPTY_DIRS_POOL.length],
    category: (i % 2 === 0 ? 'doc' : 'other') as CategoryKey,
  })),
]

const emptyDirsSeed: (FolderItem & { path: string; nested: number })[] = [
  { id: 'ed1', name: 'tmp', count: 0, path: '/Download', nested: 0 },
  { id: 'ed2', name: 'cache', count: 0, path: '/Android/data/com.demo', nested: 2 },
  { id: 'ed3', name: 'old_backup', count: 0, path: '/Documents', nested: 3 },
]

export const emptyDirs: (FolderItem & { path: string; nested: number })[] = [
  ...emptyDirsSeed,
  ...fill(9, (i) => ({
    id: `edx${i}`,
    name: ['thumbs', 'temp', 'trash', 'export'][i % 4] + `_${i}`,
    count: 0,
    path: EMPTY_DIRS_POOL[i % EMPTY_DIRS_POOL.length],
    nested: i % 4,
  })),
]

/** P-15 快递箱整理。推导自 PRD F2-07 */
export interface DownloadItem extends FileItem {
  from: string
  keptDays: number
  group: 'old' | 'installed' | 'recent'
}

const downloadItemsSeed: DownloadItem[] = [
  { id: 'd1', name: '设计规范_v3.pdf', bytes: 18.4 * MB, daysAgo: 96, path: '/Download', category: 'doc', hue: 128, from: 'Chrome', keptDays: 96, group: 'old' },
  { id: 'd2', name: 'installer_2.4.1.apk', bytes: 84 * MB, daysAgo: 120, path: '/Download', category: 'apk', hue: 48, from: 'Chrome', keptDays: 120, group: 'installed' },
  { id: 'd3', name: '素材包.zip', bytes: 412 * MB, daysAgo: 64, path: '/Download', category: 'archive', hue: 30, from: '微信', keptDays: 64, group: 'old' },
  { id: 'd4', name: '发票_202408.pdf', bytes: 320 * KB, daysAgo: 3, path: '/Download', category: 'doc', hue: 140, from: '邮件', keptDays: 3, group: 'recent' },
  { id: 'd5', name: 'game_setup.apk', bytes: 1.8 * GB, daysAgo: 40, path: '/Download', category: 'apk', hue: 52, from: '浏览器', keptDays: 40, group: 'installed' },
]

const DL_SOURCES = ['Chrome', '微信', '邮件', '浏览器'] as const
const DL_FILES = [
  ['课程讲义', 'pdf', 'doc'],
  ['壁纸合集', 'zip', 'archive'],
  ['更新包', 'apk', 'apk'],
  ['电子书', 'epub', 'doc'],
  ['账单', 'pdf', 'doc'],
  ['字体包', 'zip', 'archive'],
] as const

/** 快递箱 18 条，三组都撑到能滚（组头吸顶才有东西可换） */
export const downloadItems: DownloadItem[] = [
  ...downloadItemsSeed,
  ...fill(13, (i) => {
    const [stem, ext, category] = DL_FILES[i % DL_FILES.length]
    const keptDays = 2 + ((i * 17) % 150)
    return {
      id: `dx${i}`,
      name: `${stem}_${String(i + 1).padStart(2, '0')}.${ext}`,
      bytes: wobble(i, 240, 380) * MB,
      daysAgo: keptDays,
      path: '/Download',
      category: category as CategoryKey,
      hue: (36 + i * 29) % 360,
      from: DL_SOURCES[i % DL_SOURCES.length],
      keptDays,
      group: (ext === 'apk' ? 'installed' : keptDays > 30 ? 'old' : 'recent') as DownloadItem['group'],
    }
  }),
]

/** P-20 压缩包管理。推导自 PRD F3-05 */
export interface ArchiveItem extends FileItem {
  entries: number
  encrypted: boolean
}

const archivesSeed: ArchiveItem[] = [
  { id: 'a1', name: '设计稿归档.zip', bytes: 738 * MB, daysAgo: 45, path: '/Download', category: 'archive', hue: 28, entries: 214, encrypted: false },
  { id: 'a2', name: '照片备份_2023.7z', bytes: 2.4 * GB, daysAgo: 300, path: '/Documents', category: 'archive', hue: 36, entries: 1820, encrypted: true },
  { id: 'a3', name: '合同附件.zip', bytes: 12.4 * MB, daysAgo: 88, path: '/Download', category: 'archive', hue: 22, entries: 9, encrypted: false },
  { id: 'a4', name: '项目素材备份.tar', bytes: 524 * MB, daysAgo: 130, path: '/Documents', category: 'archive', hue: 42, entries: 76, encrypted: false },
]

const ARCHIVE_STEMS = ['旧项目', '课件打包', '票据归档', '相册导出', '源码快照', '录音整理'] as const
const ARCHIVE_EXTS = ['zip', '7z', 'tar', 'rar'] as const

/** 压缩包 12 条 */
export const archives: ArchiveItem[] = [
  ...archivesSeed,
  ...fill(8, (i) => ({
    id: `ax${i}`,
    name: `${ARCHIVE_STEMS[i % ARCHIVE_STEMS.length]}_${2021 + (i % 4)}.${ARCHIVE_EXTS[i % ARCHIVE_EXTS.length]}`,
    bytes: wobble(i, 40, 900) * MB,
    daysAgo: 18 + ((i * 47) % 400),
    path: i % 2 === 0 ? '/Download' : '/Documents',
    category: 'archive' as CategoryKey,
    hue: (20 + i * 19) % 360,
    entries: 12 + ((i * 53) % 900),
    encrypted: i % 5 === 3,
  })),
]
