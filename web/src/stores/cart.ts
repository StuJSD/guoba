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

/** cart：游客 guestCart 持久化、会员项、勾选/数量/删除、合并触发（03-04 §6.2）。 */
export const useCartStore = defineStore('cart', () => {
  const guestCart = ref<GuestCartItem[]>(getLocal<GuestCartItem[]>(STORAGE_KEYS.guestCart, []))
  const items = ref<CartItem[]>([])
  const checkedIds = ref<string[]>([])
  const mergePending = ref(false)
  const guestCount = computed(() => guestCart.value.reduce((sum, item) => sum + item.qty, 0))

  function persistGuestCart(): void {
    setLocal(STORAGE_KEYS.guestCart, guestCart.value)
  }

  function addGuestItem(item: GuestCartItem): void {
    const existing = guestCart.value.find((candidate) => candidate.skuId === item.skuId)
    if (existing) existing.qty = item.qty
    else guestCart.value.push({ ...item })
    persistGuestCart()
  }

  function clearGuestCart(): void {
    guestCart.value = []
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
    addGuestItem,
    clearGuestCart,
    fetchCart,
    addItem,
    updateItem,
    removeItem,
    toggleChecked,
    mergeGuestCart,
  }
})
