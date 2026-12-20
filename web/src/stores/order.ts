import { defineStore } from 'pinia'
import { ref } from 'vue'
import {
  fetchOrderConfirm,
  fetchOrderDetail,
  fetchOrders,
  submitOrder,
  type OrderConfirmQuery,
  type OrderConfirmResult,
  type OrderDetailResult,
  type OrderListQuery,
  type OrderListResult,
  type SubmitOrderPayload,
  type SubmitOrderResult,
} from '@/api/order'
import { createIdempotencyKey } from '@/utils/idempotency'

/** order：确认快照、券选择态、提交中标记、幂等键、结果（03-04 §6.2）。 */
export const useOrderStore = defineStore('order', () => {
  const confirmSnapshot = ref<OrderConfirmResult | null>(null)
  const selectedCouponId = ref<string | null>(null)
  const submitting = ref(false)
  const submitResult = ref<SubmitOrderResult | null>(null)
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

  async function submit(data: SubmitOrderPayload): Promise<SubmitOrderResult | null> {
    if (submitting.value) return submitResult.value
    submitting.value = true
    try {
      submitResult.value = await submitOrder(data, ensureIdempotencyKey())
      return submitResult.value
    } finally {
      submitting.value = false
    }
  }

  async function loadOrders(params: OrderListQuery): Promise<OrderListResult> {
    return fetchOrders(params)
  }

  async function loadDetail(orderSn: string): Promise<OrderDetailResult> {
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
