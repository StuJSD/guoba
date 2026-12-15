import { request } from './request'

/** INF-15 GET /bff/v1/user/profile */
export function fetchProfile(): Promise<unknown> {
  return request({ url: '/bff/v1/user/profile', method: 'GET' })
}

// 优惠券明细入口：03-03 INF-15 只返回券数量，明细接口待定稿后补 stub。
