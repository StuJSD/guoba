import pkg from '../../package.json'
import type { ApiResult, QueryValue, RequestMethod } from '@/types'
import { createTraceId } from '@/utils/trace'
import { buildLoginUrl, currentRoute, isLoginRoute } from '@/utils/guard'
import { useUserStore } from '@/stores/user'
import { useOrderStore } from '@/stores/order'

const APP_VERSION: string = pkg.version
const API_BASE: string = import.meta.env.VITE_API_BASE || '/api'

/** 认证豁免路径（03-04 §5.2 白名单；03-03 INF-01 / INF-02 为 PUBLIC）。 */
const AUTH_FREE_PATHS = ['/bff/v1/auth/login', '/bff/v1/auth/register']

/** 模块级防重入标志：并发 401 只跳一次登录页。 */
let sessionRedirecting = false

/** 游客购物车合并钩子；由 main.ts 注入 cart store 实现。 */
let guestCartMergeHook: (() => Promise<void>) | null = null

export function setGuestCartMergeHook(hook: () => Promise<void>): void {
  guestCartMergeHook = hook
}

export async function runGuestCartMergeHook(): Promise<void> {
  if (guestCartMergeHook) await guestCartMergeHook()
}

export interface RequestOptions<TData = unknown> {
  url: string
  method?: RequestMethod
  data?: TData
  params?: Record<string, QueryValue>
  header?: Record<string, string>
  /** 默认按 AUTH_FREE_PATHS 判定是否携带 Authorization */
  auth?: boolean
  /** 默认所有写操作携带（03-03 §4.1：写接口幂等键必带，GET 免除） */
  idempotent?: boolean
  /** 指定幂等键；提交订单重试场景由 order store 提供同键 */
  idempotencyKey?: string
}

export class ApiError extends Error {
  readonly code: number
  readonly traceId: string
  readonly statusCode: number

  constructor(message: string, code: number, traceId: string, statusCode = 0) {
    super(message)
    this.name = 'ApiError'
    this.code = code
    this.traceId = traceId
    this.statusCode = statusCode
  }
}

function isAuthFree(url: string): boolean {
  return AUTH_FREE_PATHS.some((path) => url === path || url.startsWith(`${path}?`))
}

function appendQuery(url: string, params: RequestOptions['params']): string {
  if (!params) return url
  const pairs = Object.keys(params)
    .filter((key) => {
      const value = params[key]
      return value !== undefined && value !== null && value !== ''
    })
    .map((key) => {
      const value = params[key] as string | number | boolean | Array<string | number>
      if (Array.isArray(value)) {
        return value.map((item) => `${encodeURIComponent(key)}=${encodeURIComponent(String(item))}`).join('&')
      }
      return `${encodeURIComponent(key)}=${encodeURIComponent(String(value))}`
    })
    .filter(Boolean)
    .join('&')
  return pairs ? `${url}${url.includes('?') ? '&' : '?'}${pairs}` : url
}

function handleSessionExpired(fromRoute: string, traceId: string): void {
  if (sessionRedirecting || isLoginRoute()) return
  sessionRedirecting = true
  useUserStore().clearSession()
  uni.redirectTo({
    url: buildLoginUrl(fromRoute),
    complete: () => {
      sessionRedirecting = false
    },
  })
  // 兜底：部分端 complete 不触发时也要解除模块级锁
  setTimeout(() => {
    sessionRedirecting = false
  }, 1500)
  void traceId
}

export function request<T = unknown>(options: RequestOptions): Promise<T> {
  const method = (options.method || 'GET').toUpperCase() as RequestMethod
  const traceId = createTraceId()
  const url = `${API_BASE}${appendQuery(options.url, options.params)}`
  const orderStore = useOrderStore()
  const withAuth = options.auth ?? !isAuthFree(options.url)
  const withIdempotency = options.idempotent ?? method !== 'GET'
  const token = useUserStore().token

  // 六个 Header 中的五个由客户端注入；X-Seller-Id 由网关覆盖注入，客户端不传。
  const header: Record<string, string> = {
    'X-Client-Type': 'web',
    'X-App-Version': APP_VERSION,
    'X-Trace-Id': traceId,
    ...(withAuth && token ? { Authorization: `Bearer ${token}` } : {}),
    ...(withIdempotency
      ? { 'X-Idempotency-Key': options.idempotencyKey || orderStore.ensureIdempotencyKey() }
      : {}),
    ...(options.header || {}),
  }

  return new Promise<T>((resolve, reject) => {
    uni.request({
      url,
      method: method as any,
      data: options.data as Record<string, unknown> | undefined,
      header,
      success: (res) => {
        const body = (res.data || {}) as ApiResult<T>
        const responseTraceId = body.traceId || traceId
        const statusCode = res.statusCode

        if (statusCode === 401 || body.code === 401 || body.code === 40101) {
          handleSessionExpired(currentRoute(), responseTraceId)
          reject(new ApiError(body.message || '登录态已失效', body.code || statusCode, responseTraceId, statusCode))
          return
        }
        if (statusCode < 200 || statusCode >= 300 || body.code !== 0) {
          reject(
            new ApiError(
              body.message || `请求失败（HTTP ${statusCode}）`,
              body.code || statusCode,
              responseTraceId,
              statusCode,
            ),
          )
          return
        }
        resolve(body.data)
      },
      fail: (error) => {
        reject(new ApiError(error.errMsg || '网络请求失败', -1, traceId))
      },
    })
  })
}
