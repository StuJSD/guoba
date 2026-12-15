import type { Router } from 'vue-router'

export const LOGIN_ROUTE = '/pages/auth/login'
export const HOME_ROUTE = '/pages/index/index'

/** 03-04 §4：仅 P-06 / P-08 / P-09 需要登录；P-05 是登录入口，豁免。 */
export const LOGIN_GUARDED_ROUTES = [
  '/pages/order/confirm',
  '/pages/order/list',
  '/pages/user/profile',
] as const

export function currentRoute(): string {
  if (typeof window === 'undefined') return ''
  return `${window.location.pathname}${window.location.search}`
}

export function routePath(route = currentRoute()): string {
  return route.split('?')[0] || '/'
}

export function isLoginRoute(route = currentRoute()): boolean {
  return routePath(route) === LOGIN_ROUTE
}

export function isLoginGuarded(route: string): boolean {
  return (LOGIN_GUARDED_ROUTES as readonly string[]).includes(routePath(route))
}

/** P-05 带 redirect 回跳（03-04 §4 / §5.2）。 */
export function buildLoginUrl(redirect?: string): string {
  return redirect ? `${LOGIN_ROUTE}?redirect=${encodeURIComponent(redirect)}` : LOGIN_ROUTE
}

/** 页面级守卫入口；会话状态显式传参，避免 utils 层与 store/router 循环依赖。 */
export function requireLogin(target: string, router: Router, isLoggedIn: boolean): boolean {
  if (isLoggedIn) return true
  void router.replace(buildLoginUrl(target))
  return false
}

/** 登录成功后回跳；仅接受站内绝对路径，避免开放重定向。 */
export function redirectAfterLogin(router: Router, redirect: unknown): void {
  const target = Array.isArray(redirect) ? redirect[0] : redirect
  const safe = typeof target === 'string' && target.startsWith('/') && !isLoginRoute(target)
  void router.replace(safe ? (target as string) : HOME_ROUTE)
}
