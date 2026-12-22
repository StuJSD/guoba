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
import { getLocal, setLocal } from '@/utils/storage'
import type { GuestCartViewItem, MockOrderView } from '@/types'
import {
  MOCK_ADDRESS,
  MOCK_COUPONS,
  MOCK_STATUS_TEXT,
  calcPayable,
  couponDiscount,
  createSeedOrders,
  findMockSku,
  sumMoney,
} from '@/mock/products'

/** mock 订单本地持久化 key（非后端契约；localStorage 经 guoba: 前缀）。 */
const MOCK_ORDERS_KEY = 'mockOrders'

/** order：确认快照、券选择态、提交中标记、幂等键、结果（03-04 §6.2）。 */
export const useOrderStore = defineStore('order', () => {
  const confirmSnapshot = ref<OrderConfirmResult | null>(null)
  const selectedCouponId = ref<string | null>(null)
  const submitting = ref(false)
  const submitResult = ref<SubmitOrderResult | null>(null)
  const idempotencyKey = ref<string>(createIdempotencyKey('order'))

  /** mock 订单列表（本地演示，非服务端返回）：种子 + 本批提交订单，持久化保证刷新后可见。 */
  const mockOrders = ref<MockOrderView[]>(getLocal<MockOrderView[]>(MOCK_ORDERS_KEY, []))

  function persistMockOrders(): void {
    setLocal(MOCK_ORDERS_KEY, mockOrders.value)
  }

  /** 订单快照重算（mock 口径 02-02 §3.3：商品小计 − 券抵扣 + 运费0）。 */
  function buildMockConfirm(items: GuestCartViewItem[], couponId: string | null): OrderConfirmResult {
    const confirmItems = items.map((item) => ({
      skuId: item.skuId,
      title: item.title,
      qty: item.qty,
      unitPrice: item.unitPrice,
      subtotal: item.subtotal,
    }))
    const goodsAmount = sumMoney(confirmItems.map((item) => item.subtotal))
    const freight = '0.00'
    const coupon = couponId ? MOCK_COUPONS.find((candidate) => candidate.couponId === couponId) ?? null : null
    const discountAmount = couponDiscount(coupon, goodsAmount)
    return {
      items: confirmItems,
      addressId: MOCK_ADDRESS.addressId,
      coupon: coupon
        ? {
            couponId: coupon.couponId,
            discount: coupon.discount,
            threshold: coupon.threshold,
          }
        : undefined,
      amount: {
        goodsAmount,
        discountAmount,
        freight,
        payableAmount: calcPayable(goodsAmount, discountAmount, freight),
      },
      priceSnapshotId: `mock-ps-${Date.now()}`,
    }
  }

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

  /* ---------------- mock 演示方法（BFF 503，不调真实接口） ----------------
   * 以下方法仅供本地链路演示；金额、订单号、状态均为 mock，不宣称已联调后端。
   * 上方真实接口方法（loadConfirm / submit / loadOrders / loadDetail）签名保持不变。 */

  /** 由购物车勾选的 guestCart 项生成 mock 确认快照（US-07/08）。 */
  function loadConfirmMock(items: GuestCartViewItem[]): void {
    confirmSnapshot.value = buildMockConfirm(items, selectedCouponId.value)
  }

  /** 选择/切换券后重算 mock 金额（未达门槛的券不参与抵扣，US-08）。 */
  function selectCouponMock(couponId: string | null): void {
    selectedCouponId.value = couponId
    const current = confirmSnapshot.value
    if (!current) return
    const coupon = couponId ? MOCK_COUPONS.find((candidate) => candidate.couponId === couponId) ?? null : null
    const goodsAmount = current.amount.goodsAmount
    const discountAmount = couponDiscount(coupon, goodsAmount)
    confirmSnapshot.value = {
      ...current,
      coupon: coupon
        ? { couponId: coupon.couponId, discount: coupon.discount, threshold: coupon.threshold }
        : undefined,
      amount: {
        ...current.amount,
        discountAmount,
        payableAmount: calcPayable(goodsAmount, discountAmount, current.amount.freight),
      },
      // 券变更视为新一次确认，刷新快照令牌（mock）。
      priceSnapshotId: `mock-ps-${Date.now()}`,
    }
  }

  /** mock 提交：生成 GB+时间戳订单号，写 submitResult 并入库 mockOrders，跳 P-07。 */
  function submitMock(): SubmitOrderResult {
    const snapshot = confirmSnapshot.value
    if (!snapshot || snapshot.items.length === 0) {
      throw new Error('没有可提交的订单商品')
    }
    const goodsAmount = snapshot.amount.goodsAmount
    const discountAmount = couponDiscount(
      selectedCouponId.value ? MOCK_COUPONS.find((c) => c.couponId === selectedCouponId.value) ?? null : null,
      goodsAmount,
    )
    const orderSn = `GB${Date.now()}`
    const result: SubmitOrderResult = {
      orderSn,
      status: 'PENDING_PAYMENT',
      payableAmount: calcPayable(goodsAmount, discountAmount, snapshot.amount.freight),
      items: snapshot.items.map((item) => ({ skuId: item.skuId, qty: item.qty, lockedQty: item.qty })),
    }
    submitResult.value = result
    mockOrders.value = [
      {
        orderSn,
        status: 'PENDING_PAYMENT',
        statusText: MOCK_STATUS_TEXT.PENDING_PAYMENT,
        payableAmount: result.payableAmount,
        items: snapshot.items.map((item) => ({
          skuId: item.skuId,
          title: item.title,
          qty: item.qty,
          unitPrice: item.unitPrice,
          subtotal: item.subtotal,
          imageUrl: findMockSku(item.skuId)?.sku.imageUrl ?? '',
        })),
        createdAt: new Date().toLocaleString('zh-CN', { hour12: false }),
      },
      ...mockOrders.value,
    ]
    persistMockOrders()
    regenerateIdempotencyKey()
    return result
  }

  /** 确保 2~3 条种子订单存在（按 orderSn 去重，不覆盖已持久化的状态变更）。 */
  function ensureSeedOrders(): void {
    const existing = new Set(mockOrders.value.map((order) => order.orderSn))
    let added = false
    for (const seed of createSeedOrders()) {
      if (!existing.has(seed.orderSn)) {
        mockOrders.value.push(seed)
        added = true
      }
    }
    if (added) persistMockOrders()
  }

  /** mock 订单列表：种子 + 本批提交单都在；提交单置顶，种子不覆盖本地状态变更。 */
  function loadOrdersMock(status?: string): MockOrderView[] {
    ensureSeedOrders()
    return status ? mockOrders.value.filter((order) => order.status === status) : [...mockOrders.value]
  }

  /** 按订单号取 mock 订单（P-07 读取提交结果 / 直接访问兜底）。 */
  function getMockOrder(orderSn: string): MockOrderView | undefined {
    return mockOrders.value.find((order) => order.orderSn === orderSn)
  }

  /** mock 支付：待付款 → 已付款（US-11 演示，非真实支付）。 */
  function mockPay(orderSn: string): boolean {
    const order = mockOrders.value.find((candidate) => candidate.orderSn === orderSn)
    if (!order || order.status !== 'PENDING_PAYMENT') return false
    order.status = 'PAID'
    order.statusText = MOCK_STATUS_TEXT.PAID
    persistMockOrders()
    return true
  }

  /** mock 取消：待付款 → 已取消（US-10 演示，非真实关单）。 */
  function mockCancel(orderSn: string): boolean {
    const order = mockOrders.value.find((candidate) => candidate.orderSn === orderSn)
    if (!order || order.status !== 'PENDING_PAYMENT') return false
    order.status = 'CANCELLED'
    order.statusText = MOCK_STATUS_TEXT.CANCELLED
    persistMockOrders()
    return true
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
    mockOrders,
    ensureIdempotencyKey,
    regenerateIdempotencyKey,
    loadConfirm,
    submit,
    loadOrders,
    loadDetail,
    loadConfirmMock,
    selectCouponMock,
    submitMock,
    loadOrdersMock,
    getMockOrder,
    mockPay,
    mockCancel,
    reset,
  }
})
