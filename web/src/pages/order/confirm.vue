<template>
  <main class="guoba-page confirm-page">
    <h1 class="confirm-page__title">订单确认</h1>
    <EmptyState v-if="!ready" title="没有待结算的商品" description="请先在购物车勾选商品，再来结算"
                action-text="去购物车" @action="goCart" />
    <template v-else-if="snapshot && amount">
      <AddressCard :address="MOCK_ADDRESS" />
      <section class="confirm-section" aria-labelledby="confirm-items-title">
        <h2 id="confirm-items-title" class="confirm-section__title">商品清单</h2>
        <ul class="confirm-items">
          <li v-for="item in items" :key="item.skuId" class="confirm-item">
            <span class="confirm-item__media">
              <img
                v-if="imageOf(item.skuId)"
                :src="imageOf(item.skuId)"
                :alt="item.title"
                class="confirm-item__image"
              />
              <span v-else class="confirm-item__placeholder" aria-hidden="true">锅巴</span>
            </span>
            <span class="confirm-item__info">
              <span class="confirm-item__name">{{ item.title }}</span>
              <span class="confirm-item__sku">单价 <PriceText :value="item.unitPrice" /> · ×{{ item.qty }}</span>
            </span>
            <span class="confirm-item__subtotal"><PriceText :value="item.subtotal" /></span>
          </li>
        </ul>
        <p class="confirm-section__note">商品只读展示；数量与勾选请在购物车修改。</p>
      </section>
      <CouponPicker
        :coupons="MOCK_COUPONS"
        :selected-id="orderStore.selectedCouponId"
        :goods-amount="amount.goodsAmount"
        @select="onSelectCoupon"
      />
      <section class="confirm-summary" aria-label="金额明细">
        <div class="confirm-summary__row">
          <span>商品小计</span>
          <PriceText :value="amount.goodsAmount" />
        </div>
        <div class="confirm-summary__row">
          <span>运费</span>
          <PriceText :value="amount.freight" />
        </div>
        <div class="confirm-summary__row">
          <span>优惠抵扣</span>
          <span class="confirm-summary__discount">- <PriceText :value="amount.discountAmount" /></span>
        </div>
        <div class="confirm-summary__row confirm-summary__row--payable">
          <span>应付金额</span>
          <PriceText :value="amount.payableAmount" size="large" />
        </div>
        <p class="confirm-summary__note">金额为 mock 展示值，应付以服务端重算为准（US-07）。</p>
      </section>
      <div class="confirm-actions">
        <button type="button" class="confirm-actions__back" @click="goShopping">继续逛逛</button>
        <button type="button" class="confirm-actions__submit" :disabled="orderStore.submitting" @click="onSubmit">
          {{ orderStore.submitting ? '提交中…' : '提交订单' }}
        </button>
      </div>
    </template>
    <div v-if="toast" class="confirm-toast" role="status">{{ toast }}</div>
  </main>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { useCartStore } from '@/stores/cart'
import { useOrderStore } from '@/stores/order'
import { MOCK_ADDRESS, MOCK_COUPONS, findMockSku } from '@/mock/products'
import AddressCard from '@/components/business/AddressCard.vue'
import CouponPicker from '@/components/business/CouponPicker.vue'
import PriceText from '@/components/business/PriceText.vue'
import EmptyState from '@/components/business/EmptyState.vue'

/** P-06 订单确认（需登录，路由守卫已拦截）：读 cart store 勾选的 guestCart 项映射成
 * OrderConfirmItem（mock），金额按 02-02 §3.3 口径 mock 计算（商品小计+运费0−优惠）。
 * BFF 实测 503，全程走 order store 的 mock 方法，不调真实接口；应付以服务端重算为准。 */
const router = useRouter()
const cartStore = useCartStore()
const orderStore = useOrderStore()
const ready = ref(false)
const toast = ref('')
let toastTimer: ReturnType<typeof setTimeout> | undefined
const snapshot = computed(() => orderStore.confirmSnapshot)
const amount = computed(() => snapshot.value?.amount ?? null)
const items = computed(() => snapshot.value?.items ?? [])

function showToast(message: string): void {
  toast.value = message
  if (toastTimer) clearTimeout(toastTimer)
  toastTimer = setTimeout(() => {
    toast.value = ''
  }, 2200)
}
function imageOf(skuId: string): string {
  return findMockSku(skuId)?.sku.imageUrl ?? ''
}
onMounted(() => {
  // 直接刷新进入 P-06 时 checkedIds 未持久化，按已有游客购物车默认全选（US-06 语境）。
  if (cartStore.guestCart.length > 0 && cartStore.checkedIds.length === 0) {
    cartStore.initGuestChecked()
  }
  const checked = cartStore.guestCheckedView
  if (checked.length === 0) {
    ready.value = false
    return
  }
  orderStore.loadConfirmMock(checked)
  ready.value = true
})
function onSelectCoupon(couponId: string | null): void {
  orderStore.selectCouponMock(couponId)
}
function goCart(): void {
  void router.push({ name: 'P-04' })
}
function goShopping(): void {
  void router.push({ name: 'P-02' })
}
function onSubmit(): void {
  if (!ready.value) {
    showToast('没有可结算的商品')
    return
  }
  if (orderStore.submitting) return
  try {
    const result = orderStore.submitMock()
    void router.replace({ name: 'P-07', query: { orderSn: result.orderSn } })
  } catch (error) {
    showToast(error instanceof Error ? error.message : '提交失败，请重试')
  }
}
</script>

<style scoped lang="scss">
.confirm-page {
  padding-bottom: 88px;
}
.confirm-page__title {
  margin: 16px 0;
  font-size: 20px;
  line-height: 1.4;
  font-weight: 600;
  color: #1f2329;
}
.confirm-section {
  display: flex;
  flex-direction: column;
  gap: 12px;
  margin-top: 16px;
  padding: 16px;
  border: 1px solid #e5e6eb;
  border-radius: 12px;
  background: #fff;
}
.confirm-section__title {
  margin: 0;
  font-size: 18px;
  line-height: 1.4;
  font-weight: 600;
  color: #1f2329;
}
.confirm-section__note {
  margin: 0;
  font-size: 12px;
  color: #6b7280;
}
.confirm-items {
  display: flex;
  flex-direction: column;
  gap: 12px;
  margin: 0;
  padding: 0;
  list-style: none;
}
.confirm-item {
  display: flex;
  align-items: center;
  gap: 12px;
}
.confirm-item__media {
  flex: 0 0 auto;
  display: flex;
  align-items: center;
  justify-content: center;
  width: 64px;
  height: 64px;
  border-radius: 8px;
  overflow: hidden;
  background: #f7f8fa;
}
.confirm-item__image {
  width: 100%;
  height: 100%;
  object-fit: cover;
}
.confirm-item__placeholder {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 100%;
  height: 100%;
  background: linear-gradient(135deg, #f7f8fa, #e5e6eb);
  color: #6b7280;
  font-size: 12px;
}
.confirm-item__info {
  display: flex;
  flex: 1 1 auto;
  min-width: 0;
  flex-direction: column;
  gap: 4px;
}
.confirm-item__name {
  font-size: 14px;
  font-weight: 600;
  color: #1f2329;
}
.confirm-item__sku {
  font-size: 12px;
  color: #6b7280;
}
.confirm-item__subtotal {
  flex: 0 0 auto;
  font-size: 14px;
}
.confirm-summary {
  display: flex;
  flex-direction: column;
  gap: 12px;
  margin-top: 16px;
  padding: 16px;
  border: 1px solid #e5e6eb;
  border-radius: 12px;
  background: #fff;
}
.confirm-summary__row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  font-size: 14px;
  color: #1f2329;
}
.confirm-summary__row--payable {
  padding-top: 12px;
  border-top: 1px solid #e5e6eb;
  font-weight: 600;
}
.confirm-summary__discount {
  color: #e8552d;
}
.confirm-summary__note {
  margin: 0;
  font-size: 12px;
  color: #6b7280;
}
.confirm-actions {
  display: flex;
  gap: 12px;
  margin-top: 16px;
}
.confirm-actions__back, .confirm-actions__submit {
  min-height: 44px;
  border-radius: 8px;
  font-size: 14px;
  font-weight: 600;
  cursor: pointer;
}
.confirm-actions__back {
  flex: 0 0 auto;
  padding: 0 24px;
  border: 1px solid #e5e6eb;
  background: #fff;
  color: #1f2329;
}
.confirm-actions__submit {
  flex: 1 1 auto;
  border: 0;
  background: #e8552d;
  color: #fff;
}
.confirm-actions__submit:hover:not(:disabled) {
  background: #c8431f;
}
.confirm-actions__submit:disabled {
  background: #b8bcc4;
  cursor: not-allowed;
}
.confirm-toast {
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
