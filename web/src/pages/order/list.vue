<template>
  <main class="guoba-page order-list-page">
    <h1 class="order-list-page__title">我的订单</h1>
    <StatusTabs :tabs="tabs" :active="activeTab" @change="onChangeTab" />
    <EmptyState
      v-if="orders.length === 0"
      title="暂无订单"
      :description="emptyDescription"
      action-text="去下单"
      @action="goShopping"
    />
    <ul v-else class="order-list">
      <OrderCard
        v-for="order in orders"
        :key="order.orderSn"
        :order="order"
        @pay="onPay"
        @cancel="onCancel"
        @view="onView"
      />
    </ul>
    <p class="order-list-page__note">订单来自本地 mock（含待付款/已付款/已完成），非真实服务端数据。</p>
    <div v-if="toast" class="order-list-page__toast" role="status">{{ toast }}</div>
  </main>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { useOrderStore } from '@/stores/order'
import StatusTabs from '@/components/business/StatusTabs.vue'
import OrderCard from '@/components/business/OrderCard.vue'
import EmptyState from '@/components/business/EmptyState.vue'
import type { MockOrderView } from '@/types'

/** P-08 订单列表（需登录，路由守卫已拦截）：order store 的 mock 订单（种子 + P-07 提交单）。
 * 状态筛选 / 支付 / 取消均走本地 mock，非真实接口（BFF 503）。 */
const router = useRouter()
const orderStore = useOrderStore()
const tabs = [
  { value: 'ALL', label: '全部' },
  { value: 'PENDING_PAYMENT', label: '待付款' },
  { value: 'PAID', label: '已付款' },
  { value: 'COMPLETED', label: '已完成' },
  { value: 'CANCELLED', label: '已取消' },
]
const activeTab = ref<string>('ALL')
const orders = ref<MockOrderView[]>([])
const toast = ref('')
let toastTimer: ReturnType<typeof setTimeout> | undefined
const emptyDescription = computed(() =>
  activeTab.value === 'ALL' ? '还没有订单，去挑选商品下单吧' : '该状态下暂无订单',
)

function showToast(message: string): void {
  toast.value = message
  if (toastTimer) clearTimeout(toastTimer)
  toastTimer = setTimeout(() => { toast.value = '' }, 2200)
}
function load(): void {
  orders.value = orderStore.loadOrdersMock(activeTab.value === 'ALL' ? undefined : activeTab.value)
}
onMounted(load)
function onChangeTab(value: string): void {
  activeTab.value = value
  load()
}
function onPay(orderSn: string): void {
  const ok = orderStore.mockPay(orderSn)
  showToast(ok ? '模拟支付成功（非真实支付）' : '订单状态不可支付')
  if (ok) load()
}
function onCancel(orderSn: string): void {
  const ok = orderStore.mockCancel(orderSn)
  showToast(ok ? '订单已取消（本地 mock）' : '订单状态不可取消')
  if (ok) load()
}
function onView(orderSn: string): void {
  void router.push({ name: 'P-07', query: { orderSn } })
}
function goShopping(): void {
  void router.push({ name: 'P-02' })
}
</script>

<style scoped lang="scss">
.order-list-page {
  padding-bottom: 88px;
}
.order-list-page__title {
  margin: 16px 0 0;
  font-size: 20px;
  line-height: 1.4;
  font-weight: 600;
  color: #1f2329;
}
.order-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
  margin: 0;
  padding: 0;
  list-style: none;
}
.order-list-page__note {
  margin: 16px 0 0;
  font-size: 12px;
  color: #6b7280;
  text-align: center;
}
.order-list-page__toast {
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
