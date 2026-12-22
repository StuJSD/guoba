import { defineStore } from 'pinia'
import { computed, ref } from 'vue'
import * as cartApi from '@/api/cart'
import type {
  AddCartItemResult,
  CartItem,
  CartItemPatch,
  CartResult,
  GuestCartItem,
  RemoveCartItemResult,
  UpdateCartItemResult,
} from '@/api/cart'
import { getLocal, removeLocal, setLocal, STORAGE_KEYS } from '@/utils/storage'
import type { GuestCartViewItem } from '@/types'
import { findMockSku, formatSubtotal, sumMoney } from '@/mock/products'

/** cart：游客 guestCart 持久化、会员项、勾选/数量/删除、合并触发（03-04 §6.2）。 */
export const useCartStore = defineStore('cart', () => {
  const guestCart = ref<GuestCartItem[]>(getLocal<GuestCartItem[]>(STORAGE_KEYS.guestCart, []))
  const items = ref<CartItem[]>([])
  const checkedIds = ref<string[]>([])
  const mergePending = ref(false)
  const guestCount = computed(() => guestCart.value.reduce((sum, item) => sum + item.qty, 0))

  /** 游客购物车展示视图：guestCart + 本地 mock 商品/SKU 信息拼装（非后端契约）。
   * 真实购物车数据由 fetchCart() 从服务端读取；这里仅用于联调前游客本地态渲染。 */
  const guestCartView = computed<GuestCartViewItem[]>(() =>
    guestCart.value.map((entry) => {
      const found = findMockSku(entry.skuId)
      const sku = found?.sku
      const detail = found?.detail
      const available = sku?.available ?? 0
      return {
        skuId: entry.skuId,
        spuId: detail?.spuId ?? '',
        title: detail?.title ?? '商品',
        skuLabel: sku?.label ?? '',
        imageUrl: sku?.imageUrl ?? detail?.imageUrl ?? '',
        unitPrice: sku?.price ?? '0.00',
        subtotal: formatSubtotal(sku?.price ?? '0.00', entry.qty),
        qty: entry.qty,
        available,
        checked: checkedIds.value.includes(entry.skuId),
        valid: !!sku && sku.onSale && entry.qty <= available,
      }
    }),
  )

  /** 仅勾选且校验通过项进入结算（03-05 §3.3）；本批只做游客本地展示。 */
  const guestCheckedView = computed(() => guestCartView.value.filter((item) => item.checked && item.valid))
  const guestTotal = computed(() => sumMoney(guestCheckedView.value.map((item) => item.subtotal)))

  function persistGuestCart(): void {
    setLocal(STORAGE_KEYS.guestCart, guestCart.value)
  }

  function addGuestItem(item: GuestCartItem): void {
    const existing = guestCart.value.find((candidate) => candidate.skuId === item.skuId)
    if (existing) existing.qty = item.qty
    else guestCart.value.push({ ...item })
    persistGuestCart()
  }

  /** mock 加购（03-04 §7 联调前占位）：同 SKU 累加，US-05 超库存拦截，写 guestCart 本地持久化。
   * 真实加购接口 addItem() 保持不变；本方法只在游客本地态演示中使用。 */
  function addGuestItemMock(item: GuestCartItem): { ok: boolean; message: string } {
    const found = findMockSku(item.skuId)
    if (!found || !found.sku.onSale) return { ok: false, message: '该商品已下架' }
    if (found.sku.available <= 0) return { ok: false, message: '该规格已售罄' }
    const existing = guestCart.value.find((candidate) => candidate.skuId === item.skuId)
    const nextQty = (existing?.qty ?? 0) + item.qty
    if (nextQty > found.sku.available) {
      return { ok: false, message: `库存不足，可售仅 ${found.sku.available} 件` }
    }
    if (existing) existing.qty = nextQty
    else guestCart.value.push({ ...item })
    if (!checkedIds.value.includes(item.skuId)) checkedIds.value.push(item.skuId)
    persistGuestCart()
    return { ok: true, message: '已加入购物车' }
  }

  /** mock 改数量：US-05 超库存拦截；不超则写入并持久化。 */
  function updateGuestQty(skuId: string, qty: number): boolean {
    const entry = guestCart.value.find((candidate) => candidate.skuId === skuId)
    if (!entry) return false
    const found = findMockSku(skuId)
    const available = found?.sku.available ?? 0
    if (qty > available) return false
    entry.qty = Math.max(1, Math.floor(qty))
    persistGuestCart()
    return true
  }

  function removeGuestItem(skuId: string): void {
    const index = guestCart.value.findIndex((candidate) => candidate.skuId === skuId)
    if (index >= 0) guestCart.value.splice(index, 1)
    const checkedIndex = checkedIds.value.indexOf(skuId)
    if (checkedIndex >= 0) checkedIds.value.splice(checkedIndex, 1)
    persistGuestCart()
  }

  /** 首次进入 P-04 时默认全选已有游客购物车项（US-06 语境）。 */
  function initGuestChecked(): void {
    checkedIds.value = guestCart.value.map((item) => item.skuId)
  }

  function setGuestChecked(skuId: string, checked: boolean): void {
    const index = checkedIds.value.indexOf(skuId)
    if (checked && index < 0) checkedIds.value.push(skuId)
    if (!checked && index >= 0) checkedIds.value.splice(index, 1)
  }

  function checkAllGuest(checked: boolean): void {
    checkedIds.value = checked ? guestCart.value.map((item) => item.skuId) : []
  }

  function clearGuestCart(): void {
    guestCart.value = []
    checkedIds.value = []
    removeLocal(STORAGE_KEYS.guestCart)
  }

  async function fetchCart(): Promise<void> {
    const data: CartResult = await cartApi.fetchCart()
    items.value = data.items ?? []
  }

  async function addItem(item: GuestCartItem): Promise<AddCartItemResult> {
    return cartApi.addCartItem(item)
  }

  async function updateItem(skuId: string, patch: CartItemPatch): Promise<UpdateCartItemResult> {
    return cartApi.updateCartItem(skuId, patch)
  }

  async function removeItem(skuId: string): Promise<RemoveCartItemResult> {
    return cartApi.removeCartItem(skuId)
  }

  function toggleChecked(skuId: string): void {
    const index = checkedIds.value.indexOf(skuId)
    if (index >= 0) checkedIds.value.splice(index, 1)
    else checkedIds.value.push(skuId)
  }

  /** 合并失败保留本地副本，可在 P-04 手动重试（03-04 §5.3）。 */
  async function mergeGuestCart(): Promise<void> {
    if (guestCart.value.length === 0) return
    mergePending.value = true
    try {
      await cartApi.mergeGuestCartItems(guestCart.value)
      clearGuestCart()
      await fetchCart()
    } catch {
      // 保留 guestCart 本地副本，不做清理
    } finally {
      mergePending.value = false
    }
  }

  return {
    guestCart,
    items,
    checkedIds,
    mergePending,
    guestCount,
    guestCartView,
    guestCheckedView,
    guestTotal,
    addGuestItem,
    addGuestItemMock,
    updateGuestQty,
    removeGuestItem,
    initGuestChecked,
    setGuestChecked,
    checkAllGuest,
    clearGuestCart,
    fetchCart,
    addItem,
    updateItem,
    removeItem,
    toggleChecked,
    mergeGuestCart,
  }
})
