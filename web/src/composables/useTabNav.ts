import { useScreenNav } from './useScreenNav'

/**
 * 底部导航的四个 Tab 根屏，对应 PRD §3.1 的信息架构。
 * Android 侧是 TopLevelBackStack 的四个 TopLevelKey，这里用页面跳转近似。
 */
const TAB_ROOT: Record<string, string> = {
  nest: 'P-01',
  tidy: 'P-24',
  pantry: 'P-25',
  burrow: 'P-26',
}

export function useTabNav() {
  const { go } = useScreenNav()

  function goTab(tab: string) {
    const id = TAB_ROOT[tab]
    if (id) go(id)
  }

  return { goTab }
}
