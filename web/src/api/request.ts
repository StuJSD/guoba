import {
  createHttpClient,
  type HttpClient,
  type HttpClientDeps,
  type RequestConfig,
} from './http/client'

let client: HttpClient | null = null

/** 由 main.ts 在应用层注入依赖，api 层不直接依赖 store / router。 */
export function installHttpClient(deps: HttpClientDeps): HttpClient {
  client = createHttpClient(deps)
  return client
}

export function getHttpClient(): HttpClient {
  if (!client) {
    throw new Error('HTTP client 尚未初始化：请在 main.ts 中调用 installHttpClient')
  }
  return client
}

export function request<T = unknown>(config: RequestConfig): Promise<T> {
  return getHttpClient().request<T>(config)
}

export { ApiError } from './http/error'
export type { ApiErrorKind } from './http/error'
export type { HttpClientDeps, RequestConfig } from './http/client'
