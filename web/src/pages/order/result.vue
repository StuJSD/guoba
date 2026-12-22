<template>
  <main class="guoba-page result-page">
    <EmptyState v-if="!order" title="未找到订单" description="没有可展示的提交结果，可前往订单列表查看"
                action-text="查看订单" @action="viewOrder" />
    <template v-else>
      <section class="result-hero" aria-label="提交结果">
        <span
          class="result-hero__icon"
          :class="{ 'result-hero__icon--paid': status !== 'PENDING_PAYMENT' }"
          aria-hidden="true"
        >{{ status === 'PENDING_PAYMENT' ? '⏳' : '✓' }}</span>
        <h1 class="result-hero__title"> {{ status === 'PENDING_PAYMENT' ? '订单提交成功' : '订单已支付' }} </h1>
        <p class="result-hero__desc"> {{
            status === 'PENDING_PAYMENT' ? '请在 30 分钟内完成支付，超时将自动取消' : '感谢购买，我们会尽快为你发货'
          }} </p>
      </section>
      <section class="result-card" aria-label="订单信息">
        <div class="result-card__row"><span>订单号</span> <strong class="result-card__sn">{{ order.orderSn }}</strong>
        </div>
        <div class="result-card__row">
          <span>订单状态</span>
          <OrderStatusTag :status="status" :text="statusText" />
        </div>
        <div class="result-card__row result-card__row--amount">
          <span>应付金额</span>
          <PriceText :value="payableAmount" size="large" />
        </div>
        <p class="result-card__note">订单为本地 mock 生成，状态与金额非真实服务端数据。</p>
      </section>
      <div class="result-actions">
        <button v-if="status === 'PENDING_PAYMENT'" type="button" class="result-actions__primary" @click="onPay">
          模拟支付
        </button>
        <button type="button" class="result-actions__secondary" @click="viewOrder">查看订单</button>
        <button type="button" class="result-actions__secondary" @click="goHome">返回首页</button>
      </div>
    </template>
    <div v-if="toast" class="result-toast" role="status">{{ toast }}</div>
  </main>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useOrderStore } from '@/stores/order'
import OrderStatusTag from '@/components/business/OrderStatusTag.vue'
import PriceText from '@/components/business/PriceText.vue'
import EmptyState from '@/components/business/EmptyState.vue'
import type { MockOrderStatus } from '@/types'

/** P-07 订单提交结果：读 order store 的 submitResult（或 query.orderSn 兜底），
 * 展示订单号、状态标签、模拟支付入口、查看订单入口。支付/状态均为本地 mock，非真实支付。 */
const route = useRoute()
const router = useRouter()
const orderStore = useOrderStore()
const toast = ref('')
let toastTimer: ReturnType<typeof setTimeout> | undefined
const orderSn = computed(() => {
  const fromQuery = route.query.orderSn
  if (typeof fromQuery === 'string' && fromQuery) return fromQuery
  return orderStore.submitResult?.orderSn ?? ''
})
const order = computed(() => (orderSn.value ? orderStore.getMockOrder(orderSn.value) : undefined))
const status = computed<MockOrderStatus>(() => order.value?.status ?? 'PENDING_PAYMENT')
const statusText = computed(() => order.value?.statusText ?? '待付款')
const payableAmount = computed(() => order.value?.payableAmount ?? orderStore.submitResult?.payableAmount ?? '0.00')
onMounted(() => {
  // 保证直接访问 / 刷新时 mockOrders 已注入种子订单（非真实接口）。
  orderStore.loadOrdersMock()
})
function showToast(message: string): void {
  toast.value = message
  if (toastTimer) clearTimeout(toastTimer)
  toastTimer = setTimeout(() => { toast.value = '' }, 2200)
}
function onPay(): void {
  if (!orderSn.value) return
  const ok = orderStore.mockPay(orderSn.value)
  showToast(ok ? '模拟支付成功（非真实支付）' : '订单状态不可支付')
}
function viewOrder(): void {
  void router.push({ name: 'P-08' })
}
function goHome(): void {
  void router.push({ name: 'P-01' })
}
</script>

<style scoped lang="scss">
.result-page {
  max-width: 640px;
  padding-top: 24px;
}
.result-hero {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 8px;
  padding: 24px 16px;
  text-align: center;
}
.result-hero__icon {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 64px;
  height: 64px;
  border-radius: 50%;
  background: #fff5f1;
  color: #b26a00;
  font-size: 32px;
}
.result-hero__icon--paid {
  background: #eaf5eb;
  color: #2e7d32;
}
.result-hero__title {
  margin: 0;
  font-size: 20px;
  line-height: 1.4;
  font-weight: 600;
  color: #1f2329;
}
.result-hero__desc {
  margin: 0;
  font-size: 12px;
  color: #6b7280;
}
.result-card {
  display: flex;
  flex-direction: column;
  gap: 12px;
  margin-top: 16px;
  padding: 16px;
  border: 1px solid #e5e6eb;
  border-radius: 12px;
  background: #fff;
}
.result-card__row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  font-size: 14px;
  color: #1f2329;
}
.result-card__sn {
  font-size: 14px;
  color: #1f2329;
  word-break: break-all;
  text-align: right;
}
.result-card__row--amount {
  padding-top: 12px;
  border-top: 1px solid #e5e6eb;
}
.result-card__note {
  margin: 0;
  font-size: 12px;
  color: #6b7280;
}
.result-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
  margin-top: 16px;
}
.result-actions__primary, .result-actions__secondary {
  min-height: 44px;
  padding: 0 24px;
  border-radius: 8px;
  font-size: 14px;
  font-weight: 600;
  cursor: pointer;
}
.result-actions__primary {
  flex: 1 1 160px;
  border: 0;
  background: #e8552d;
  color: #fff;
}
.result-actions__primary:hover {
  background: #c8431f;
}
.result-actions__secondary {
  border: 1px solid #e5e6eb;
  background: #fff;
  color: #1f2329;
}
.result-actions__secondary:hover {
  border-color: #e8552d;
  color: #e8552d;
}
.result-toast {
  position: fixed;
  left: 50%;
  bottom: 96px;
  transform: translateX(-50%);
  max-width: calc(100% - 32px);
  padding: 10px 16px;
  border-radius: 8px;
  background: rgba(31, 35, 41, 0.9);
  color: #fff;
  font-size: 14px;
  text-align: center;
  z-index: 20;
}
</style>
