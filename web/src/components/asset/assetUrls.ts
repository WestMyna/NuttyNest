/**
 * 真实资产查找表。
 *
 * 生成好的 WebP 按下面的路径放进来即可自动生效，无需改任何代码：
 *   src/assets/icon/{name}.webp        浅色图标
 *   src/assets/icon/night/{name}.webp  深色图标
 *   src/assets/illus/{name}.webp       浅色插画
 *   src/assets/illus/night/{name}.webp 深色插画
 *
 * 对应 Android 的 res/drawable-xxhdpi/ 与 res/drawable-night-xxhdpi/。
 * 注意 ASSET_SPEC §4.3：深色版是从浅色版按固定规则派生的，不是重画的，
 * 且 Android 侧代码里只写一个资源名，由系统切换目录；
 * Web 没有这个机制，所以这里显式按主题选路径。
 */

type UrlMap = Record<string, string>

function collect(glob: Record<string, unknown>, prefix: string): UrlMap {
  const out: UrlMap = {}
  for (const [path, url] of Object.entries(glob)) {
    const file = path.slice(path.lastIndexOf('/') + 1)
    const name = file.replace(/\.(webp|png)$/, '')
    const isNight = path.includes(`${prefix}/night/`)
    out[isNight ? `night:${name}` : name] = url as string
  }
  return out
}

const iconGlob = import.meta.glob('/src/assets/icon/**/*.{webp,png}', {
  eager: true,
  query: '?url',
  import: 'default',
})
const illusGlob = import.meta.glob('/src/assets/illus/**/*.{webp,png}', {
  eager: true,
  query: '?url',
  import: 'default',
})

const iconUrls = collect(iconGlob, 'icon')
const illusUrls = collect(illusGlob, 'illus')

/** 旧页面名统一落到已经定稿的 v2 切图，避免同一功能维护两套重复位图。 */
const illusAliases: Record<string, string> = {
  il_func_delete: 'il_func_delete_v2',
  il_func_duplicate: 'il_func_duplicate_v2',
  il_func_suggest: 'il_func_suggest_v2',
}

export function iconUrl(name: string, dark: boolean): string | undefined {
  return (dark ? iconUrls[`night:${name}`] : undefined) ?? iconUrls[name]
}

export function illusUrl(name: string, dark: boolean): string | undefined {
  const canonical = illusAliases[name] ?? name
  return (dark ? illusUrls[`night:${canonical}`] : undefined) ?? illusUrls[canonical]
}

/** 走查时用：已就位的真实资产数量 */
export const assetCounts = {
  icon: Object.keys(iconUrls).filter((k) => !k.startsWith('night:')).length,
  iconNight: Object.keys(iconUrls).filter((k) => k.startsWith('night:')).length,
  illus: Object.keys(illusUrls).filter((k) => !k.startsWith('night:')).length,
  illusNight: Object.keys(illusUrls).filter((k) => k.startsWith('night:')).length,
}
