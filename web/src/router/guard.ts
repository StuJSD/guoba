import type { Router } from 'vue-router'
import { useUserStore } from '@/stores/user'
import { buildLoginUrl, isLoginGuarded } from '@/utils/guard'

/**
 * 03-04 §4：P-06 / P-08 / P-09 检查 user.token；P-05 豁免。
 * 未登录跳 P-05 并带 redirect，登录成功后回跳；跳转用 router.replace。
 */
export function installRouterGuard(router: Router): void {
  router.beforeEach((to) => {
    if (!isLoginGuarded(to.path)) return true
    if (useUserStore().isLoggedIn) return true
    return buildLoginUrl(to.fullPath)
  })
}
