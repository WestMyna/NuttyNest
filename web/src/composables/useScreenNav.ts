import { useRouter } from 'vue-router'

/**
 * 页面之间的跳转。对应 Android 的 NavController.navigate(route)。
 * Gallery 缩略图里禁用了内部点击，所以只有单屏模式会真正跳转。
 */
export function useScreenNav() {
  const router = useRouter()

  function go(screenId: string) {
    router.push(`/p/${screenId}`)
  }

  function back() {
    if (history.length > 1) router.back()
    else router.push('/')
  }

  return { go, back }
}
