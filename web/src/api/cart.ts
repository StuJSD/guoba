import { request } from './request'

export interface CartItemPatch {
  qty?: number
  checked?: boolean
}

export interface GuestCartItem {
  skuId: number
  qty: number
}

/** INF-07 GET /bff/v1/cart */
export function fetchCart(): Promise<unknown> {
  return request({ url: '/bff/v1/cart', method: 'GET' })
}

/** INF-08 POST /bff/v1/cart/items */
export function addCartItem(data: GuestCartItem): Promise<unknown> {
  return request({ url: '/bff/v1/cart/items', method: 'POST', data })
}

/** INF-09 PATCH /bff/v1/cart/items/{skuId} */
export function updateCartItem(skuId: number, patch: CartItemPatch): Promise<unknown> {
  return request({ url: `/bff/v1/cart/items/${skuId}`, method: 'PATCH', data: patch })
}

/** INF-10 DELETE /bff/v1/cart/items/{skuId} */
export function removeCartItem(skuId: number): Promise<unknown> {
  return request({ url: `/bff/v1/cart/items/${skuId}`, method: 'DELETE' })
}

/**
 * 游客购物车合并：03-03 INF-01～INF-15 未提供专用合并接口，
 * 骨架按 INF-08 逐项回写；接口补齐后只替换本函数，调用方不变。
 */
export async function mergeGuestCartItems(items: GuestCartItem[]): Promise<void> {
  for (const item of items) {
    await addCartItem(item)
  }
}
