import axios, { type AxiosError } from 'axios'
import type { ApiResult } from '@/types'

export const ApiErrorCode = {
  network: -1,
  timeout: -2,
  aborted: -3,
  invalidResponse: -4,
} as const

/** 03-04 §5.2 / INF 契约中的会话失效码。 */
const UNAUTHORIZED_CODES = new Set([401, 40101])

export type ApiErrorKind =
  | 'network'
  | 'timeout'
  | 'aborted'
  | 'http'
  | 'business'
  | 'invalid-response'

export class ApiError extends Error {
  readonly code: number
  readonly status: number
  readonly traceId: string
  readonly kind: ApiErrorKind

  constructor(
    message: string,
    code: number,
    status: number,
    traceId: string,
    kind: ApiErrorKind,
    options?: ErrorOptions,
  ) {
    super(message, options)
    this.name = 'ApiError'
    this.code = code
    this.status = status
    this.traceId = traceId
    this.kind = kind
  }
}

export function isUnauthorized(error: ApiError): boolean {
  return error.status === 401 || UNAUTHORIZED_CODES.has(error.code)
}

export function responseError(
  body: ApiResult<unknown>,
  status: number,
  fallbackTraceId: string,
): ApiError {
  return new ApiError(
    body.message || `请求失败（HTTP ${status}）`,
    body.code || status,
    status,
    body.traceId || fallbackTraceId,
    'business',
  )
}

export function invalidResponseError(status: number, traceId: string): ApiError {
  return new ApiError('响应格式无效', ApiErrorCode.invalidResponse, status, traceId, 'invalid-response')
}

export function normalizeAxiosError(error: unknown, traceId: string): ApiError {
  if (error instanceof ApiError) return error

  if (axios.isAxiosError<unknown>(error)) {
    const axiosError = error as AxiosError<unknown>
    const body = axiosError.response?.data as ApiResult<unknown> | undefined
    const status = axiosError.response?.status ?? 0

    if (body && typeof body.code === 'number') {
      return responseError(body, status, traceId)
    }

    if (axiosError.response) {
      return new ApiError(
        `请求失败（HTTP ${status}）`,
        status,
        status,
        traceId,
        'http',
        { cause: error },
      )
    }

    if (axiosError.code === 'ERR_CANCELED') {
      return new ApiError('请求已取消', ApiErrorCode.aborted, 0, traceId, 'aborted', { cause: error })
    }

    if (axiosError.code === 'ECONNABORTED') {
      return new ApiError('请求超时', ApiErrorCode.timeout, 0, traceId, 'timeout', { cause: error })
    }

    return new ApiError('网络请求失败', ApiErrorCode.network, 0, traceId, 'network', { cause: error })
  }

  return new ApiError('未知请求错误', ApiErrorCode.network, 0, traceId, 'network', { cause: error })
}
