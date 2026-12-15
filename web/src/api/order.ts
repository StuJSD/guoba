import { request } from './request'
import type { PageResult, QueryValue } from '@/types'

export interface OrderConfirmQuery {
  [key: string]: QueryValue
  cartItemIds: number[]
  addressId?: number | null
  couponId?: number | null
}

export interface SubmitOrderPayload {
  addressId: number
  cartItemIds: number[]
  couponId?: number | null
  priceSnapshotId?: string | null
  clientType: string
}

/** INF-11 GET /bff/v1/order/confirm（GET 只重算不落库） */
export function fetchOrderConfirm(params: OrderConfirmQuery): Promise<unknown> {
  return request({ url: '/bff/v1/order/confirm', method: 'GET', params })
}

/** INF-12 POST /bff/v1/orders；同幂等键重试返回原订单。 */
export function submitOrder(data: SubmitOrderPayload, idempotencyKey: string): Promise<unknown> {
  return request({ url: '/bff/v1/orders', method: 'POST', data, idempotencyKey })
}

/** INF-13 GET /bff/v1/orders */
export function fetchOrders(params: Record<string, QueryValue>): Promise<PageResult<unknown>> {
  return request<PageResult<unknown>>({ url: '/bff/v1/orders', method: 'GET', params })
}

/** INF-14 GET /bff/v1/orders/{orderSn} */
export function fetchOrderDetail(orderSn: string): Promise<unknown> {
  return request({ url: `/bff/v1/orders/${orderSn}`, method: 'GET' })
}

// 模拟支付 / 取消订单：03-04 §7 列入依赖，但 03-03 INF 清单尚无定稿路径，
// 待接口定稿后补 stub，本轮不自行编造路径或字段。
