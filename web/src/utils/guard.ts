import { useUserStore } from '@/stores/user'

export const LOGIN_ROUTE = '/pages/auth/login'
export const LOGIN_GUARDED_ROUTES = [
  '/pages/order/confirm',
  '/pages/order/result',
  '/pages/order/list',
  '/pages/user/profile',
] as const

export function currentRoute(): string {
  const pages = getCurrentPages()
  const current = pages[pages.length - 1] as { route?: string } | undefined
  const route = current?.route || ''
  return route.startsWith('/') ? route : `/${route}`
}

export function isLoginRoute(route = currentRoute()): boolean {
  return route === LOGIN_ROUTE
}

export function isLoginGuarded(route: string): boolean {
  return (LOGIN_GUARDED_ROUTES as readonly string[]).includes(route)
}

/** P-05 带 redirect 回跳（03-04 §4 / §5.2）。 */
export function buildLoginUrl(redirect?: string): string {
  return redirect ? `${LOGIN_ROUTE}?redirect=${encodeURIComponent(redirect)}` : LOGIN_ROUTE
}

/** 页面级登录守卫；返回 true 表示可继续。 */
export function requireLogin(target: string): boolean {
  if (useUserStore().isLoggedIn) return true
  uni.redirectTo({ url: buildLoginUrl(target) })
  return false
}
