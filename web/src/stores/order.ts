import { defineStore } from 'pinia'
import { ref } from 'vue'
import {
  fetchOrderConfirm,
  fetchOrderDetail,
  fetchOrders,
  submitOrder,
  type OrderConfirmQuery,
  type SubmitOrderPayload,
} from '@/api/order'
import { createIdempotencyKey } from '@/utils/idempotency'
import type { QueryValue } from '@/types'

/** order：确认快照、券选择态、提交中标记、幂等键、结果（03-04 §6.2）。 */
export const useOrderStore = defineStore('order', () => {
  const confirmSnapshot = ref<unknown>(null)
  const selectedCouponId = ref<number | null>(null)
  const submitting = ref(false)
  const submitResult = ref<unknown>(null)
  const idempotencyKey = ref<string>(createIdempotencyKey('order'))

  /** 提交订单重试沿用同键；新一次下单可显式 regenerate。 */
  function ensureIdempotencyKey(): string {
    if (!idempotencyKey.value) idempotencyKey.value = createIdempotencyKey('order')
    return idempotencyKey.value
  }

  function regenerateIdempotencyKey(): string {
    idempotencyKey.value = createIdempotencyKey('order')
    return idempotencyKey.value
  }

  async function loadConfirm(params: OrderConfirmQuery): Promise<void> {
    confirmSnapshot.value = await fetchOrderConfirm(params)
  }

  async function submit(data: SubmitOrderPayload): Promise<unknown> {
    if (submitting.value) return submitResult.value
    submitting.value = true
    try {
      submitResult.value = await submitOrder(data, ensureIdempotencyKey())
      return submitResult.value
    } finally {
      submitting.value = false
    }
  }

  async function loadOrders(params: Record<string, QueryValue>): Promise<unknown> {
    return fetchOrders(params)
  }

  async function loadDetail(orderSn: string): Promise<unknown> {
    return fetchOrderDetail(orderSn)
  }

  function reset(): void {
    confirmSnapshot.value = null
    selectedCouponId.value = null
    submitResult.value = null
    regenerateIdempotencyKey()
  }

  return {
    confirmSnapshot,
    selectedCouponId,
    submitting,
    submitResult,
    idempotencyKey,
    ensureIdempotencyKey,
    regenerateIdempotencyKey,
    loadConfirm,
    submit,
    loadOrders,
    loadDetail,
    reset,
  }
})
