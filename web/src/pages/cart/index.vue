<template>
  <main class="guoba-page cart-page">
    <h1 class="cart-page__title">购物车</h1>
    <p class="cart-page__guest-tip">游客购物车保存在本机，登录后结算。</p>
    <EmptyState
      v-if="items.length === 0"
      title="购物车还是空的"
      description="去挑选喜欢的商品，加入后再回来结算"
      action-text="去加购"
      @action="goShopping"
    />
    <template v-else>
      <div class="cart-toolbar">
        <label class="cart-toolbar__check">
          <input
            type="checkbox"
            :checked="allChecked"
            aria-label="全选"
            @change="onCheckAll"
          />
          <span>全选</span>
        </label>
        <span class="cart-toolbar__count">共 {{ cartStore.guestCount }} 件</span>
      </div>
      <ul class="cart-list">
        <CartItem
          v-for="item in items"
          :key="item.skuId"
          :item="item"
          @toggle="onToggle"
          @update-qty="onQty"
          @remove="onRemove"
        />
      </ul>
      <div class="cart-summary">
        <div class="cart-summary__row">
          <span>已选 {{ checkedQty }} 件</span>
          <span>合计 <PriceText :value="total" size="large" /></span>
        </div>
        <p class="cart-summary__note">金额为 mock 展示值，实际应付以服务端重算为准（US-07）。</p>
        <button type="button" class="cart-summary__checkout" @click="checkout">
          结算（请先登录）
        </button>
      </div>
    </template>
    <div v-if="toast" class="cart-toast" role="status">{{ toast }}</div>
  </main>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { useCartStore } from '@/stores/cart'
import CartItem from '@/components/business/CartItem.vue'
import EmptyState from '@/components/business/EmptyState.vue'
import PriceText from '@/components/business/PriceText.vue'

/** P-04 购物车：BFF 实测 503，游客购物车一律用 cart store 的 guestCart + 本地 mock 展示（03-04 §7）。
 * 勾选 / 数量 / 删除 / 合计均走 cart store 的 mock 方法；真实接口方法保持不变。 */
const router = useRouter()
const cartStore = useCartStore()
const toast = ref('')
let toastTimer: ReturnType<typeof setTimeout> | undefined
const items = computed(() => cartStore.guestCartView)
const allChecked = computed(() => items.value.length > 0 && items.value.every((item) => item.checked))
const checkedQty = computed(() => cartStore.guestCheckedView.reduce((sum, item) => sum + item.qty, 0))
const total = computed(() => cartStore.guestTotal)
onMounted(() => {
  if (cartStore.guestCart.length > 0 && cartStore.checkedIds.length === 0) {
    cartStore.initGuestChecked()
  }
})

function showToast(message: string): void {
  toast.value = message
  if (toastTimer) clearTimeout(toastTimer)
  toastTimer = setTimeout(() => { toast.value = '' }, 2200)
}
function onToggle(skuId: string, checked: boolean): void {
  cartStore.setGuestChecked(skuId, checked)
}
function onQty(skuId: string, qty: number): void {
  const ok = cartStore.updateGuestQty(skuId, qty)
  if (!ok) {
    const item = items.value.find((candidate) => candidate.skuId === skuId)
    showToast(`库存不足，可售仅 ${item?.available ?? 0} 件`)
  }
}
function onRemove(skuId: string): void {
  cartStore.removeGuestItem(skuId)
  showToast('已删除')
}
function onCheckAll(event: Event): void {
  cartStore.checkAllGuest((event.target as HTMLInputElement).checked)
}
function goShopping(): void {
  void router.push({ name: 'P-02' })
}
function checkout(): void {
  if (checkedQty.value === 0) {
    showToast('请先勾选商品')
    return
  }
  // 真实结算需登录（03-05 §3.1）；本批不做登录态结算，仅带 redirect 跳 P-05。
  void router.push({ name: 'P-05', query: { redirect: '/pages/order/confirm' } })
}
</script>

<style scoped lang="scss">
.cart-page {
  padding-bottom: 88px;
}
.cart-page__title {
  margin: 16px 0 8px;
  font-size: 20px;
  line-height: 1.4;
  font-weight: 600;
  color: #1f2329;
}
.cart-page__guest-tip {
  margin: 0 0 16px;
  padding: 10px 12px;
  border-radius: 8px;
  background: #fff5f1;
  font-size: 12px;
  color: #b26a00;
}
.cart-toolbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 12px;
  padding: 0 4px;
}
.cart-toolbar__check {
  display: flex;
  align-items: center;
  gap: 8px;
  min-height: 44px;
  font-size: 14px;
  color: #1f2329;
}
.cart-toolbar__check input {
  width: 20px;
  height: 20px;
  accent-color: #e8552d;
}
.cart-toolbar__count {
  font-size: 12px;
  color: #6b7280;
}
.cart-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
  margin: 0;
  padding: 0;
  list-style: none;
}
.cart-summary {
  display: flex;
  flex-direction: column;
  gap: 12px;
  margin-top: 16px;
  padding: 16px;
  border: 1px solid #e5e6eb;
  border-radius: 12px;
  background: #fff;
}
.cart-summary__row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  font-size: 14px;
  color: #1f2329;
}
.cart-summary__note {
  margin: 0;
  font-size: 12px;
  color: #6b7280;
}
.cart-summary__checkout {
  min-height: 44px;
  border: 0;
  border-radius: 8px;
  background: #e8552d;
  color: #fff;
  font-size: 14px;
  font-weight: 600;
  cursor: pointer;
}
.cart-summary__checkout:hover {
  background: #c8431f;
}
.cart-toast {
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
