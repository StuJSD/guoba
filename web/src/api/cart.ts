import { request } from './request'

export interface CartItemPatch {
  qty?: number
  checked?: boolean
}

export interface GuestCartItem {
  skuId: string
  qty: number
}

/** INF-07 items[]（03-03 §4.1）；amount 内部结构未定稿。 */
export interface CartItem {
  skuId: string
  title: string
  qty: number
  checked: boolean
  unitPrice: string
  subtotal: string
  valid: boolean
}

export interface CartResult {
  items: CartItem[]
  amount: unknown
}

/** INF-08 明细（03-03 §4.2）。 */
export interface AddCartItemResult {
  skuId: string
  qty: number
  available: number
}

/** INF-09 明细（03-03 §4.1）。 */
export interface UpdateCartItemResult {
  skuId: string
  qty: number
  checked: boolean
  subtotal: string
}

/** INF-10 明细（03-03 §4.1）。 */
export type RemoveCartItemResult = Record<string, never>

export function fetchCart(): Promise<CartResult> {
  return request<CartResult>({ url: '/bff/v1/cart', method: 'GET' })
}

export function addCartItem(data: GuestCartItem, idempotencyKey?: string): Promise<AddCartItemResult> {
  return request<AddCartItemResult>({
    url: '/bff/v1/cart/items',
    method: 'POST',
    idempotent: true,
    idempotencyKey,
    data,
  })
}

export function updateCartItem(
  skuId: string,
  patch: CartItemPatch,
  idempotencyKey?: string,
): Promise<UpdateCartItemResult> {
  return request<UpdateCartItemResult>({
    url: `/bff/v1/cart/items/${encodeURIComponent(String(skuId))}`,
    method: 'PATCH',
    idempotent: true,
    idempotencyKey,
    data: patch,
  })
}

export function removeCartItem(skuId: string, idempotencyKey?: string): Promise<RemoveCartItemResult> {
  return request<RemoveCartItemResult>({
    url: `/bff/v1/cart/items/${encodeURIComponent(String(skuId))}`,
    method: 'DELETE',
    idempotent: true,
    idempotencyKey,
  })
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
