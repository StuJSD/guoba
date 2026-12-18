import axios, { type AxiosAdapter, type AxiosInstance, type AxiosRequestConfig } from 'axios'
import pkg from '../../../package.json'
import type { ApiResult, QueryValue } from '@/types'
import { createTraceId } from '@/utils/trace'
import {
  invalidResponseError,
  isUnauthorized,
  normalizeAxiosError,
  responseError,
} from './error'
import { serializeQuery } from './query'

declare module 'axios' {
  interface AxiosRequestConfig {
    /** PUBLIC 接口显式跳过 Bearer；不使用 axios 自带的 auth（Basic Auth）。 */
    skipAuth?: boolean
    /** 需要幂等键的写操作显式开启，避免默认给所有写请求加键。 */
    idempotent?: boolean
    idempotencyKey?: string
    traceId?: string
  }
}

export interface HttpClientDeps {
  baseURL: string
  getToken: () => string | null | undefined
  createIdempotencyKey: () => string
  onUnauthorized?: (error: import('./error').ApiError, config: AxiosRequestConfig) => unknown | Promise<unknown>
  adapter?: AxiosAdapter
  timeout?: number
}

export interface HttpClient {
  request<T = unknown>(config: AxiosRequestConfig): Promise<T>
}

export type RequestConfig = AxiosRequestConfig

export function createHttpClient(deps: HttpClientDeps): HttpClient {
  const instance: AxiosInstance = axios.create({
    baseURL: deps.baseURL,
    timeout: deps.timeout ?? 10_000,
    validateStatus: () => true,
    paramsSerializer: (params: unknown) => serializeQuery(params as Record<string, QueryValue>),
    adapter: deps.adapter,
    headers: {
      'X-Client-Type': 'web',
      'X-App-Version': pkg.version,
    },
  })

  let unauthorizedTask: Promise<void> | null = null

  function runUnauthorized(error: import('./error').ApiError, config: AxiosRequestConfig): Promise<void> {
    if (!deps.onUnauthorized) return Promise.resolve()
    if (!unauthorizedTask) {
      unauthorizedTask = Promise.resolve(deps.onUnauthorized(error, config))
        .then(() => undefined)
        .catch(() => undefined)
        .finally(() => {
          unauthorizedTask = null
        })
    }
    return unauthorizedTask
  }

  instance.interceptors.request.use((config) => {
    const traceId = createTraceId()
    config.traceId = traceId
    config.headers.set('X-Trace-Id', traceId)

    if (!config.skipAuth) {
      const token = deps.getToken()
      if (token) config.headers.set('Authorization', `Bearer ${token}`)
    }

    if (config.idempotent || config.idempotencyKey) {
      config.headers.set('X-Idempotency-Key', config.idempotencyKey ?? deps.createIdempotencyKey())
    }

    // X-Seller-Id 必须由网关注入，客户端永不传递。
    config.headers.delete('X-Seller-Id')

    return config
  })

  instance.interceptors.response.use(
    async (response) => {
      const config = response.config
      const traceId = config.traceId ?? ''
      const body = response.data as ApiResult<unknown> | null | undefined

      if (!body || typeof body.code !== 'number') {
        throw invalidResponseError(response.status, traceId)
      }

      if (body.code === 0 && response.status >= 200 && response.status < 300) {
        return response
      }

      const error = responseError(body, response.status, traceId)
      if (isUnauthorized(error)) await runUnauthorized(error, config)
      throw error
    },
    async (error: unknown) => {
      const config = (error as { config?: AxiosRequestConfig })?.config
      const apiError = normalizeAxiosError(error, config?.traceId ?? '')

      if (isUnauthorized(apiError) && config) await runUnauthorized(apiError, config)
      return Promise.reject(apiError)
    },
  )

  return {
    request: async <T>(config: AxiosRequestConfig): Promise<T> => {
      const response = await instance.request<ApiResult<T>>(config)
      return response.data.data
    },
  }
}
