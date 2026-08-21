/**
 * 从地址栏读取初始开关，优先级高于 localStorage。
 *
 * hash 路由下查询串可能出现在两处：`?theme=dark#/p/P-05` 或 `#/p/P-05?theme=dark`，
 * 两处都扫一遍。用途是批量截图和分享链接时直接锁定某个组合，
 * 例如 `#/p/P-12?theme=dark&lang=en`。
 */
export function readUrlFlag(key: string): string | null {
  const url = new URL(window.location.href)
  const fromSearch = url.searchParams.get(key)
  if (fromSearch) return fromSearch

  const qIndex = url.hash.indexOf('?')
  if (qIndex === -1) return null
  return new URLSearchParams(url.hash.slice(qIndex + 1)).get(key)
}

/**
 * 裸屏模式：只渲染 360×800 视口本身，去掉设备边框、模拟状态栏、手势条和顶部工具条。
 *
 * 截图比对用。Android 那边截出来是纯粹的一屏，web 这边留着外壳就没法逐像素比。
 * 一次性读取，不做响应式 —— 截图脚本每屏都是新开页面。
 */
export const IS_BARE = readUrlFlag('bare') === '1'

/**
 * 用真机量到的系统栏高度覆盖 --dev-status / --dev-nav-inset。
 *
 * tokens.css 里那两个值（24dp / 24dp）是设计稿的标称值，真机上状态栏往往更高
 * —— 手上这台模拟器就是 52dp。差着 28dp 去截图，整屏内容会整体错位，
 * 逐像素比对全是红的，但那不是还原问题。比对脚本量完真机再传进来。
 */
export function applyViewportOverrides(): void {
  const status = readUrlFlag('statusbar')
  const navInset = readUrlFlag('navinset')
  const root = document.documentElement
  if (status) root.style.setProperty('--dev-status', `${Number(status)}px`)
  if (navInset) root.style.setProperty('--dev-nav-inset', `${Number(navInset)}px`)
}
