import { request } from './request'

/** INF-15：level 取值与券数量字段名尚未定稿。 */
export interface UserProfile {
  memberId: number
  level: unknown
  levelName: string
}

export function fetchProfile(): Promise<UserProfile> {
  return request<UserProfile>({ url: '/bff/v1/user/profile', method: 'GET' })
}

// 优惠券明细入口：03-03 INF-15 只返回券数量，明细接口待定稿后补 stub。
