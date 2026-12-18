import { request } from './request'

/** INF-02 POST /bff/v1/auth/login（PUBLIC） */
export interface LoginPayload {
  account: string
  password: string
  captcha: string
  clientType: string
}

export interface LoginResult {
  memberId: number
  token: string
  expiresIn: number
  clientType: string
}

/** INF-01 POST /bff/v1/auth/register（PUBLIC） */
export interface RegisterPayload {
  phone: string
  password: string
  captcha: string
}

export interface RegisterResult {
  memberId: number
}

/** INF-03 POST /bff/v1/auth/logout（MEMBER） */
export type LogoutResult = Record<string, never>

export function login(data: LoginPayload): Promise<LoginResult> {
  return request<LoginResult>({ url: '/bff/v1/auth/login', method: 'POST', skipAuth: true, data })
}

export function register(data: RegisterPayload): Promise<RegisterResult> {
  return request<RegisterResult>({ url: '/bff/v1/auth/register', method: 'POST', skipAuth: true, data })
}

export function logout(): Promise<LogoutResult> {
  return request<LogoutResult>({ url: '/bff/v1/auth/logout', method: 'POST', data: {} })
}
