import { request } from './request'
import type { PageResult } from '@/types'

export interface OrderConfirmQuery {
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

export interface OrderListQuery {
  status?: string
  pageNum?: number
  pageSize?: number
}

export interface OrderConfirmItem {
  skuId: number
  title: string
  qty: number
  unitPrice: string
  subtotal: string
}

export interface OrderConfirmCoupon {
  couponId: number
  discount: string
  threshold: string
}

export interface OrderConfirmAmount {
  goodsAmount: string
  discountAmount: string
  freight: string
  payableAmount: string
}

/** INF-11 明细（03-03 §4.2）：§4.1 写 address，示例实际为 addressId，以示例为准。 */
export interface OrderConfirmResult {
  items: OrderConfirmItem[]
  addressId: number
  coupon?: OrderConfirmCoupon
  amount: OrderConfirmAmount
  priceSnapshotId: string
}

/** INF-12 明细（03-03 §4.2）。 */
export interface SubmitOrderResult {
  orderSn: string
  status: 'PENDING_PAYMENT'
  payableAmount: string
  items: Array<{ skuId: number; qty: number; lockedQty: number }>
}

/** INF-13 list[] 每项字段未定稿。 */
export type OrderListResult = PageResult<unknown>

/** INF-14 顶层字段已定稿，嵌套结构未定稿。 */
export interface OrderDetailResult {
  orderSn: string
  status: string
  statusText: string
  amount: unknown
  items: unknown[]
  statusLogs: unknown[]
}

export function fetchOrderConfirm(params: OrderConfirmQuery): Promise<OrderConfirmResult> {
  return request<OrderConfirmResult>({ url: '/bff/v1/order/confirm', method: 'GET', params })
}

/** 同幂等键重试返回原订单。 */
export function submitOrder(data: SubmitOrderPayload, idempotencyKey: string): Promise<SubmitOrderResult> {
  return request<SubmitOrderResult>({ url: '/bff/v1/orders', method: 'POST', idempotencyKey, data })
}

export function fetchOrders(params: OrderListQuery): Promise<OrderListResult> {
  return request<OrderListResult>({ url: '/bff/v1/orders', method: 'GET', params })
}

export function fetchOrderDetail(orderSn: string): Promise<OrderDetailResult> {
  return request<OrderDetailResult>({
    url: `/bff/v1/orders/${encodeURIComponent(orderSn)}`,
    method: 'GET',
  })
}

// 模拟支付 / 取消订单：03-04 §7 列入依赖，但 03-03 INF 清单尚无定稿路径，
// 待接口定稿后补 stub，本轮不自行编造路径或字段。
