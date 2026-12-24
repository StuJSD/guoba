<template>
  <main class="tb-cart-page">
    <header class="tb-cart-header">
      <div class="tb-cart-header__inner">
        <div class="tb-cart-header__brand">
          <RouterLink :to="{ name: 'P-01' }" class="tb-cart-header__logo">锅巴商城</RouterLink>
          <h1 class="tb-cart-header__title">购物车</h1>
          <span class="tb-cart-header__slogan">购好礼 券后低至7.7折起</span>
        </div>
        <form class="tb-cart-header__search" role="search" @submit.prevent="onSearchSubmit">
          <input v-model="keyword" type="search" placeholder="搜索购物车内的商品" aria-label="搜索商品" />
          <button type="submit" class="tb-cart-header__camera" aria-label="搜同款">
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" aria-hidden="true">
              <path d="M4 8h3l1.5-2h7L17 8h3v11H4V8Z" />
              <circle cx="12" cy="13" r="3.2" />
            </svg>
          </button>
          <button type="submit" class="tb-cart-header__submit">搜锅巴</button>
        </form>
      </div>
    </header>

    <div class="tb-cart-main">
      <div class="tb-cart-main__inner">
        <div class="tb-cart-content">
          <nav class="tb-cart-promos" aria-label="优惠分类">
            <button
              v-for="promo in promos"
              :key="promo"
              type="button"
              class="tb-cart-promos__item"
              :class="{ 'tb-cart-promos__item--active': activePromo === promo }"
              @click="onPromo(promo)"
            >
              <i v-if="promo === '全部商品'" class="tb-cart-promos__grid" />
              <i v-else-if="promo === '加购券'" class="tb-cart-promos__gift" />
              <i v-else-if="promo === '官方立减'" class="tb-cart-promos__bolt" />
              <i v-else-if="promo === '超级立减'" class="tb-cart-promos__down" />
              <i v-else-if="promo === '降价'" class="tb-cart-promos__drop" />
              <i v-else class="tb-cart-promos__group" />
              {{ promo }}<template v-if="promo === '全部商品'">({{ items.length }})</template>
            </button>
          </nav>

          <div class="tb-cart-toolbar">
            <label class="tb-cart-toolbar__check">
              <input
                type="checkbox"
                :checked="allChecked"
                :disabled="items.length === 0"
                aria-label="全选"
                @change="onCheckAll"
              />
              <span>全选</span>
            </label>
            <button type="button" class="tb-cart-toolbar__link" @click="onFavoriteAll">移入收藏</button>
            <button type="button" class="tb-cart-toolbar__link" @click="onRemoveChecked">删除</button>
            <span class="tb-cart-toolbar__sep" />
            <select v-model="categoryFilter" class="tb-cart-toolbar__select" aria-label="分类筛选">
              <option value="">分类</option>
              <option value="all">全部分类</option>
            </select>
            <select v-model="statusFilter" class="tb-cart-toolbar__select" aria-label="状态筛选">
              <option value="">状态</option>
              <option value="valid">可售</option>
              <option value="invalid">库存不足</option>
            </select>
            <div class="tb-cart-toolbar__search">
              <input v-model="filterKeyword" type="search" placeholder="搜索购物车内商品" aria-label="搜索购物车内商品" />
              <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" aria-hidden="true">
                <circle cx="11" cy="11" r="7" />
                <path d="m16 16 5 5" />
              </svg>
            </div>
          </div>

          <EmptyState
            v-if="items.length === 0"
            title="购物车还是空的"
            description="去挑选喜欢的商品，加入后再回来结算"
            action-text="去加购"
            @action="goShopping"
          />
          <template v-else>
            <section class="tb-cart-shop" aria-label="店铺商品">
              <header class="tb-cart-shop__head">
                <label class="tb-cart-shop__check">
                  <input
                    type="checkbox"
                    :checked="allChecked"
                    aria-label="选择本店全部商品"
                    @change="onCheckAll"
                  />
                </label>
                <span class="tb-cart-shop__tmall">天猫</span>
                <span class="tb-cart-shop__name">锅巴 旗舰店</span>
                <span class="tb-cart-shop__verified" aria-label="认证店铺">✓</span>
                <span class="tb-cart-shop__promo">满 39 元包邮 · 88VIP 退货包运费</span>
              </header>
              <ul v-if="visibleItems.length" class="tb-cart-shop__list">
                <CartItem
                  v-for="item in visibleItems"
                  :key="item.skuId"
                  :item="item"
                  @toggle="onToggle"
                  @update-qty="onQty"
                  @remove="onRemove"
                  @favorite="onFavorite"
                />
              </ul>
              <p v-else class="tb-cart-shop__empty">没有符合筛选条件的商品</p>
            </section>
            <p class="tb-cart-main__tip">金额为本地 mock 展示值，实际应付以服务端重算为准（US-07）。</p>
          </template>
        </div>

        <aside class="tb-checkout" aria-label="结算明细">
          <div class="tb-checkout__card">
            <h2 class="tb-checkout__title">结算明细</h2>
            <div v-if="checkedQty === 0" class="tb-checkout__empty">
              <span class="tb-checkout__cart-icon" aria-hidden="true">
                <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.6">
                  <path d="M3 5h2l2.2 10h10.4L20 8H6M9 20h.01M17 20h.01" />
                </svg>
                <em>空</em>
              </span>
              <p>选择商品查看实际支付价格</p>
            </div>
            <div v-else class="tb-checkout__detail">
              <p>已选商品 <strong>{{ checkedQty }}</strong> 件</p>
              <p>商品金额 <strong>¥{{ total }}</strong></p>
              <p>优惠 <strong>-¥0.00</strong></p>
            </div>
            <div class="tb-checkout__total">
              <span>合计：</span>
              <strong>¥{{ total }}</strong>
            </div>
            <button type="button" class="tb-checkout__btn" @click="checkout">
              结算
            </button>
          </div>
        </aside>
      </div>
    </div>

    <TbDock />
    <div v-if="toast" class="tb-cart-toast" role="status">{{ toast }}</div>
  </main>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { useCartStore } from '@/stores/cart'
import CartItem from '@/components/business/CartItem.vue'
import EmptyState from '@/components/business/EmptyState.vue'
import TbDock from '@/components/business/TbDock.vue'

/** P-04 购物车：淘宝风格店铺分组 + 结算明细栏。
 * BFF 实测 503，游客购物车一律用 cart store 的 guestCart + 本地 mock 展示（03-04 §7）。 */
const router = useRouter()
const cartStore = useCartStore()
const toast = ref('')
const keyword = ref('')
const filterKeyword = ref('')
const categoryFilter = ref('')
const statusFilter = ref('')
const activePromo = ref('全部商品')
const promos = ['全部商品', '加购券', '官方立减', '超级立减', '降价', '分组']
let toastTimer: ReturnType<typeof setTimeout> | undefined

const items = computed(() => cartStore.guestCartView)
const visibleItems = computed(() =>
  items.value.filter((item) => {
    if (filterKeyword.value && !item.title.includes(filterKeyword.value.trim()) && !item.skuLabel.includes(filterKeyword.value.trim())) return false
    if (statusFilter.value === 'valid' && !item.valid) return false
    if (statusFilter.value === 'invalid' && item.valid) return false
    return true
  }),
)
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
function onRemoveChecked(): void {
  const checked = items.value.filter((item) => item.checked)
  if (checked.length === 0) {
    showToast('请先勾选要删除的商品')
    return
  }
  checked.forEach((item) => cartStore.removeGuestItem(item.skuId))
  showToast(`已删除 ${checked.length} 件商品`)
}
function onFavorite(skuId: string): void {
  void skuId
  showToast('已移入收藏夹（本地演示）')
}
function onFavoriteAll(): void {
  const checked = items.value.filter((item) => item.checked)
  if (checked.length === 0) {
    showToast('请先勾选要收藏的商品')
    return
  }
  showToast(`已移入收藏夹 ${checked.length} 件（本地演示）`)
}
function onCheckAll(event: Event): void {
  cartStore.checkAllGuest((event.target as HTMLInputElement).checked)
}
function onPromo(promo: string): void {
  activePromo.value = promo
  if (promo !== '全部商品') showToast(`${promo}：当前为本地演示优惠标签`)
}
function onSearchSubmit(): void {
  filterKeyword.value = keyword.value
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
.tb-cart-page {
  min-height: calc(100vh - 32px);
  padding-bottom: 48px;
  background: #f5f5f5;
  color: #333;
}

.tb-cart-header {
  background: linear-gradient(90deg, #ffe4d8 0%, #ffd9cb 52%, #fff0e9 100%);

  &__inner {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 24px;
    max-width: 1360px;
    margin: 0 auto;
    padding: 18px 16px 20px;
  }

  &__brand {
    display: flex;
    align-items: baseline;
    gap: 12px;
  }

  &__logo {
    color: #e8552d;
    font-size: 28px;
    font-weight: 800;
    letter-spacing: 1px;
    text-decoration: none;
  }

  &__title {
    margin: 0;
    color: #333;
    font-size: 22px;
    font-weight: 700;
  }

  &__slogan {
    color: #e84326;
    font-size: 16px;
    font-weight: 700;
  }

  &__search {
    display: flex;
    align-items: center;
    width: 320px;
    height: 36px;
    border: 2px solid #ff5000;
    border-radius: 18px;
    background: #fff;
    overflow: hidden;

    input {
      flex: 1 1 auto;
      min-width: 0;
      height: 100%;
      padding: 0 12px;
      border: 0;
      outline: none;
      font-size: 12px;

      &::placeholder {
        color: #b8bcc4;
      }
    }
  }

  &__camera {
    display: inline-flex;
    align-items: center;
    padding: 0 8px;
    border: 0;
    background: transparent;
    color: #e8552d;
    cursor: pointer;

    svg {
      width: 16px;
      height: 16px;
    }
  }

  &__submit {
    width: 66px;
    height: 100%;
    border: 0;
    background: #ff5000;
    color: #fff;
    font-size: 13px;
    font-weight: 700;
    cursor: pointer;

    &:hover {
      background: #e8552d;
    }
  }
}

.tb-cart-main {
  &__inner {
    display: grid;
    grid-template-columns: minmax(0, 1fr) 250px;
    align-items: start;
    gap: 14px;
    max-width: 1360px;
    margin: 0 auto;
    padding: 14px 16px 0;
  }

  &__tip {
    margin: 12px 0 0;
    color: #999;
    font-size: 11px;
    text-align: center;
  }
}

.tb-cart-content {
  min-width: 0;
}

.tb-cart-promos {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 22px;
  padding: 0 4px 12px;
  border-bottom: 2px solid #ff5000;

  &__item {
    display: inline-flex;
    align-items: center;
    gap: 5px;
    padding: 0;
    border: 0;
    background: transparent;
    color: #333;
    font-size: 14px;
    font-weight: 600;
    cursor: pointer;

    &:hover,
    &--active {
      color: #ff5000;
    }
  }

  &__grid,
  &__gift,
  &__bolt,
  &__down,
  &__drop,
  &__group {
    display: inline-block;
    width: 12px;
    height: 12px;
    border-radius: 2px;
    background: #ff5000;
  }

  &__gift {
    border-radius: 2px 2px 0 0;
    background: #e84326;
  }

  &__bolt {
    background: #ffb300;
  }

  &__down {
    background: #d93026;
  }

  &__drop {
    background: #f5a524;
  }

  &__group {
    background: #e8552d;
  }
}

.tb-cart-toolbar {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 12px;
  margin-top: 14px;
  padding: 10px 12px;
  border: 1px solid #eee;
  border-radius: 6px;
  background: #fff;

  &__check {
    display: inline-flex;
    align-items: center;
    gap: 6px;
    font-size: 13px;
    cursor: pointer;

    input {
      width: 16px;
      height: 16px;
      accent-color: #ff5000;
    }
  }

  &__link {
    padding: 0;
    border: 0;
    background: transparent;
    color: #666;
    font-size: 12px;
    cursor: pointer;

    &:hover {
      color: #ff5000;
    }
  }

  &__sep {
    width: 1px;
    height: 14px;
    background: #e8e8e8;
  }

  &__select {
    height: 28px;
    padding: 0 8px;
    border: 1px solid #e5e5e5;
    border-radius: 4px;
    background: #fff;
    color: #666;
    font-size: 12px;
  }

  &__search {
    display: flex;
    align-items: center;
    width: 178px;
    height: 28px;
    margin-left: auto;
    padding: 0 8px;
    border: 1px solid #e5e5e5;
    border-radius: 14px;
    background: #fafafa;

    input {
      flex: 1 1 auto;
      min-width: 0;
      border: 0;
      outline: none;
      background: transparent;
      font-size: 12px;
    }

    svg {
      width: 14px;
      height: 14px;
      color: #999;
    }
  }
}

.tb-cart-shop {
  margin-top: 14px;
  border: 1px solid #eee;
  border-radius: 6px;
  background: #fff;
  overflow: hidden;

  &__head {
    display: flex;
    align-items: center;
    gap: 8px;
    padding: 12px;
    background: #fff;
    border-bottom: 1px solid #f0f0f0;
  }

  &__check input {
    width: 16px;
    height: 16px;
    vertical-align: middle;
    accent-color: #ff5000;
  }

  &__tmall {
    padding: 1px 5px;
    border-radius: 2px;
    background: #ff0036;
    color: #fff;
    font-size: 11px;
    font-weight: 700;
  }

  &__name {
    color: #333;
    font-size: 13px;
    font-weight: 700;
  }

  &__verified {
    display: inline-flex;
    align-items: center;
    justify-content: center;
    width: 14px;
    height: 14px;
    border-radius: 50%;
    background: #1677ff;
    color: #fff;
    font-size: 10px;
  }

  &__promo {
    margin-left: auto;
    color: #ff5000;
    font-size: 11px;
  }

  &__empty {
    margin: 0;
    padding: 36px 0;
    color: #999;
    font-size: 13px;
    text-align: center;
  }
}

.tb-checkout {
  position: sticky;
  top: 16px;

  &__card {
    padding: 16px;
    border: 1px solid #eee;
    border-radius: 6px;
    background: #fff;
    box-shadow: 0 2px 10px rgba(0, 0, 0, 0.03);
  }

  &__title {
    margin: 0 0 18px;
    color: #333;
    font-size: 15px;
    font-weight: 700;
  }

  &__empty {
    display: flex;
    flex-direction: column;
    align-items: center;
    padding: 28px 0 32px;
    color: #999;
    font-size: 12px;
    text-align: center;

    p {
      margin: 14px 0 0;
      color: #ff5000;
      font-size: 13px;
      font-weight: 600;
    }
  }

  &__cart-icon {
    position: relative;
    display: inline-flex;
    align-items: center;
    justify-content: center;
    width: 60px;
    height: 60px;
    border-radius: 50%;
    background: #f5f5f5;
    color: #c9cdd4;

    svg {
      width: 34px;
      height: 34px;
    }

    em {
      position: absolute;
      top: 4px;
      right: 4px;
      display: inline-flex;
      align-items: center;
      justify-content: center;
      width: 18px;
      height: 18px;
      border-radius: 50%;
      background: #f5a524;
      color: #fff;
      font-size: 10px;
      font-style: normal;
      font-weight: 700;
    }
  }

  &__detail {
    display: flex;
    flex-direction: column;
    gap: 8px;
    padding-bottom: 14px;
    color: #666;
    font-size: 12px;

    p {
      display: flex;
      justify-content: space-between;
      margin: 0;
    }

    strong {
      color: #333;
    }
  }

  &__total {
    display: flex;
    align-items: baseline;
    justify-content: flex-end;
    gap: 6px;
    padding: 12px 0 16px;
    border-top: 1px solid #f0f0f0;
    color: #333;
    font-size: 13px;

    strong {
      color: #ff5000;
      font-size: 22px;
      font-weight: 700;
    }
  }

  &__btn {
    width: 100%;
    height: 38px;
    border: 0;
    border-radius: 19px;
    background: linear-gradient(90deg, #ff9000, #ff5000);
    color: #fff;
    font-size: 15px;
    font-weight: 700;
    cursor: pointer;

    &:hover {
      background: linear-gradient(90deg, #ff8000, #e84326);
    }
  }
}

.tb-cart-toast {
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

@media (max-width: 1080px) {
  .tb-cart-main__inner {
    grid-template-columns: minmax(0, 1fr);
  }

  .tb-checkout {
    position: static;
  }
}

@media (max-width: 720px) {
  .tb-cart-header__inner {
    flex-direction: column;
    align-items: stretch;
    gap: 12px;
  }

  .tb-cart-header__search {
    width: 100%;
  }

  .tb-cart-header__slogan {
    display: none;
  }
}
</style>
