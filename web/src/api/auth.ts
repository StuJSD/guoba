import { request } from './request'

// 字段取自 03-03 INF-01～INF-03 定稿清单，业务 DTO 类型待落盘后替换。
export interface LoginPayload {
  account: string
  password: string
  captcha: string
  clientType: string
}

export interface RegisterPayload {
  phone: string
  password: string
  captcha: string
}

export interface LoginResult {
  memberId: number
  token: string
  expiresIn: number
  clientType: string
}

/** INF-02 POST /bff/v1/auth/login（PUBLIC） */
export function login(data: LoginPayload): Promise<LoginResult> {
  return request<LoginResult>({ url: '/bff/v1/auth/login', method: 'POST', data })
}

/** INF-01 POST /bff/v1/auth/register（PUBLIC） */
export function register(data: RegisterPayload): Promise<{ memberId: number }> {
  return request<{ memberId: number }>({ url: '/bff/v1/auth/register', method: 'POST', data })
}

/** INF-03 POST /bff/v1/auth/logout（MEMBER） */
export function logout(): Promise<Record<string, never>> {
  return request<Record<string, never>>({ url: '/bff/v1/auth/logout', method: 'POST', data: {} })
}
