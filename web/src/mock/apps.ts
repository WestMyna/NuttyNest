import { GB, MB, type ApkItem, type AppItem } from './types'

/** P-10 待拆的礼物盒，示例取自 UI_DESIGN §7 P-10 线框 */
export const apks: ApkItem[] = [
  { id: 'k1', name: '某某App', version: 'v3.2.1', bytes: 280 * MB, status: 'same', hue: 210 },
  { id: 'k2', name: '另一个', version: 'v1.0', bytes: 120 * MB, status: 'newer', hue: 140 },
  { id: 'k3', name: '记账本', version: 'v5.8.0', bytes: 96 * MB, status: 'same', hue: 40 },
  { id: 'k4', name: '天气侠', version: 'v2.2', bytes: 64 * MB, status: 'newer', hue: 190 },
  { id: 'k5', name: '某游戏', version: 'v2.0', bytes: 1.8 * GB, status: 'not_installed', hue: 320 },
  { id: 'k6', name: '扫描全能', version: 'v6.1', bytes: 210 * MB, status: 'not_installed', hue: 96 },
  { id: 'k7', name: '未知来源', version: '—', bytes: 32 * MB, status: 'broken', hue: 12 },
]

/** P-11 冬眠的伙伴 */
export const hibernatingApps: AppItem[] = [
  { id: 'h1', name: '旧版相机', appBytes: 820 * MB, dataBytes: 400 * MB, cacheBytes: 40 * MB, sleptDays: 128, hue: 200 },
  { id: 'h2', name: '出行助手', appBytes: 560 * MB, dataBytes: 260 * MB, cacheBytes: 20 * MB, sleptDays: 96, hue: 150 },
  { id: 'h3', name: '拼图工坊', appBytes: 380 * MB, dataBytes: 120 * MB, cacheBytes: 18 * MB, sleptDays: 112, hue: 330 },
  { id: 'h4', name: '记单词', appBytes: 240 * MB, dataBytes: 90 * MB, cacheBytes: 12 * MB, sleptDays: 64, hue: 46 },
  { id: 'h5', name: '老照片修复', appBytes: 610 * MB, dataBytes: 310 * MB, cacheBytes: 26 * MB, sleptDays: 41, hue: 18 },
]

/** P-19 App 占用分析，推导自 PRD F3-03 */
export const allApps: AppItem[] = [
  { id: 'p1', name: '短视频', appBytes: 480 * MB, dataBytes: 3.4 * GB, cacheBytes: 1.2 * GB, sleptDays: 0, hue: 340 },
  { id: 'p2', name: '聊天', appBytes: 620 * MB, dataBytes: 2.8 * GB, cacheBytes: 640 * MB, sleptDays: 0, hue: 130 },
  { id: 'p3', name: '地图', appBytes: 380 * MB, dataBytes: 1.1 * GB, cacheBytes: 220 * MB, sleptDays: 2, hue: 200 },
  { id: 'p4', name: '音乐', appBytes: 260 * MB, dataBytes: 1.6 * GB, cacheBytes: 180 * MB, sleptDays: 1, hue: 268 },
  { id: 'p5', name: '购物', appBytes: 340 * MB, dataBytes: 720 * MB, cacheBytes: 410 * MB, sleptDays: 4, hue: 24 },
  { id: 'p6', name: '旧版相机', appBytes: 820 * MB, dataBytes: 400 * MB, cacheBytes: 40 * MB, sleptDays: 128, hue: 200 },
]

export function appTotal(a: AppItem): number {
  return a.appBytes + a.dataBytes + a.cacheBytes
}
