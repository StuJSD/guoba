<template>
  <main class="tb-order-page">
    <header class="tb-order-header">
      <div class="tb-order-header__inner">
        <div class="tb-order-header__brand">
          <RouterLink :to="{ name: 'P-01' }" class="tb-order-header__logo">锅巴商城</RouterLink>
          <h1 class="tb-order-header__title">我的淘宝</h1>
        </div>
        <form class="tb-order-header__search" role="search" @submit.prevent="onSearch">
          <input v-model="keyword" type="search" placeholder="款式/订单号" aria-label="搜索订单" />
          <button type="submit" class="tb-order-header__camera" aria-label="搜同款">
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" aria-hidden="true">
              <path d="M4 8h3l1.5-2h7L17 8h3v11H4V8Z" />
              <circle cx="12" cy="13" r="3.2" />
            </svg>
          </button>
          <button type="submit" class="tb-order-header__submit">搜索</button>
        </form>
      </div>
    </header>

    <div class="tb-order-layout">
      <aside class="tb-order-nav" aria-label="我的淘宝导航">
        <p class="tb-order-nav__group">我的淘宝</p>
        <RouterLink :to="{ name: 'P-09' }" class="tb-order-nav__item">我的购物车</RouterLink>
        <div class="tb-order-nav__parent">
          <span>我的订单</span><i aria-hidden="true">⌃</i>
        </div>
        <ul class="tb-order-nav__sub">
          <li><span class="tb-order-nav__item tb-order-nav__item--active">已买到的宝贝</span></li>
          <li><button type="button" class="tb-order-nav__item" @click="showToast('我的拍卖为本地演示入口')">我的拍卖</button></li>
          <li><button type="button" class="tb-order-nav__item" @click="showToast('官方集运为本地演示入口')">官方集运</button></li>
        </ul>
        <p class="tb-order-nav__group">我的卡包</p>
        <button type="button" class="tb-order-nav__item" @click="showToast('宝贝收藏为本地演示入口')">
          宝贝收藏 <em>精品所选</em>
        </button>
        <button type="button" class="tb-order-nav__item" @click="showToast('关注店铺为本地演示入口')">
          关注店铺 <em>上新</em>
        </button>
        <button type="button" class="tb-order-nav__item" @click="showToast('我的足迹为本地演示入口')">我的足迹</button>
        <button type="button" class="tb-order-nav__item" @click="showToast('购买过的店铺为本地演示入口')">购买过的店铺</button>
        <p class="tb-order-nav__group">我的发票</p>
        <button type="button" class="tb-order-nav__item" @click="showToast('全部发票为本地演示入口')">全部发票</button>
      </aside>

      <section class="tb-order-main">
        <div class="tb-order-tabs">
          <StatusTabs :tabs="tabs" :active="activeTab" @change="onChangeTab" />
          <button type="button" class="tb-order-tabs__old" @click="showToast('已使用新版订单页（本地演示）')">
            切换旧版
          </button>
        </div>

        <div class="tb-order-filters">
          <select v-model="statusFilter" class="tb-order-filters__select" aria-label="订单类型">
            <option value="">全部</option>
            <option value="valid">有效订单</option>
          </select>
          <div class="tb-order-filters__search">
            <input
              v-model="filterKeyword"
              type="search"
              placeholder="商品标题/订单号/店铺名"
              aria-label="筛选订单"
            />
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" aria-hidden="true">
              <circle cx="11" cy="11" r="7" />
              <path d="m16 16 5 5" />
            </svg>
          </div>
          <button type="button" class="tb-order-filters__btn" @click="showToast('更多筛选条件为本地演示')">筛选</button>
          <button type="button" class="tb-order-filters__btn" @click="showToast('导出订单需接入真实服务（本地演示）')">
            导出订单
          </button>
          <button type="button" class="tb-order-filters__btn" @click="showToast('打印需接入真实服务（本地演示）')">打印</button>
          <div class="tb-order-filters__pager">
            <button type="button" disabled>‹ 上一页</button>
            <button type="button" disabled>下一页 ›</button>
          </div>
        </div>

        <div class="tb-order-thead" aria-hidden="true">
          <span>订单信息</span>
          <span>商品金额</span>
          <span>实付款</span>
          <span>交易操作</span>
        </div>

        <EmptyState
          v-if="orders.length === 0"
          title="暂无订单"
          :description="emptyDescription"
          action-text="去下单"
          @action="goShopping"
        />
        <ul v-else class="tb-order-list">
          <OrderCard
            v-for="order in orders"
            :key="order.orderSn"
            :order="order"
            @pay="onPay"
            @cancel="onCancel"
            @view="onView"
            @rebuy="onRebuy"
          />
        </ul>
        <p class="tb-order-main__note">订单来自本地 mock（含待付款/已付款/已完成），非真实服务端数据。</p>
      </section>
    </div>

    <TbDock />
    <div v-if="toast" class="tb-order-toast" role="status">{{ toast }}</div>
  </main>
</template>

<script setup lang="ts">
import { computed, onMounted, ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import { useCartStore } from '@/stores/cart'
import { useOrderStore } from '@/stores/order'
import StatusTabs from '@/components/business/StatusTabs.vue'
import OrderCard from '@/components/business/OrderCard.vue'
import EmptyState from '@/components/business/EmptyState.vue'
import TbDock from '@/components/business/TbDock.vue'
import type { MockOrderView } from '@/types'

/** P-08 我的订单：淘宝风格左侧账户菜单 + 订单状态筛选 + 订单卡片。
 * 状态筛选 / 支付 / 取消均走本地 mock，非真实接口（BFF 503）。 */
const router = useRouter()
const orderStore = useOrderStore()
const cartStore = useCartStore()
const tabs = [
  { value: 'ALL', label: '所有订单' },
  { value: 'PENDING_PAYMENT', label: '待付款' },
  { value: 'PAID', label: '待发货' },
  { value: 'SHIPPED', label: '待收货' },
  { value: 'COMPLETED', label: '待评价' },
  { value: 'WAIT_SHIP', label: '分期' },
  { value: 'CANCELLED', label: '回收站' },
]
const activeTab = ref<string>('ALL')
const statusFilter = ref('')
const keyword = ref('')
const filterKeyword = ref('')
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
  let list = orderStore.loadOrdersMock(activeTab.value === 'ALL' ? undefined : activeTab.value)
  if (statusFilter.value === 'valid') list = list.filter((order) => order.status !== 'CANCELLED')
  const kw = filterKeyword.value.trim().toLowerCase()
  orders.value = kw
    ? list.filter((order) =>
        order.orderSn.toLowerCase().includes(kw) ||
        order.items.some((item) => item.title.toLowerCase().includes(kw)),
      )
    : list
}
onMounted(load)
watch(statusFilter, load)
function onChangeTab(value: string): void {
  activeTab.value = value
  load()
}
function onSearch(): void {
  filterKeyword.value = keyword.value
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
function onRebuy(skuId: string): void {
  if (!skuId) {
    showToast('该商品暂不可再次购买')
    return
  }
  const result = cartStore.addGuestItemMock({ skuId, qty: 1 })
  showToast(result.ok ? '已加入购物车' : result.message)
  if (result.ok) void router.push({ name: 'P-04' })
}
function goShopping(): void {
  void router.push({ name: 'P-02' })
}
</script>

<style scoped lang="scss">
.tb-order-page {
  min-height: calc(100vh - 32px);
  padding-bottom: 48px;
  background: #f5f5f5;
  color: #333;
}

.tb-order-header {
  background: #fff;

  &__inner {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 24px;
    max-width: 1360px;
    margin: 0 auto;
    padding: 18px 16px;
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
    color: #e8552d;
    font-size: 22px;
    font-weight: 800;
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
  }
}

.tb-order-layout {
  display: grid;
  grid-template-columns: 160px minmax(0, 1fr);
  align-items: start;
  gap: 14px;
  max-width: 1360px;
  margin: 0 auto;
  padding: 14px 16px 0;
}

.tb-order-nav {
  display: flex;
  flex-direction: column;
  padding: 10px 0;
  border: 1px solid #eee;
  border-radius: 4px;
  background: #fff;

  &__group {
    margin: 8px 0 4px;
    padding: 0 16px;
    color: #999;
    font-size: 11px;
  }

  &__parent {
    display: flex;
    align-items: center;
    justify-content: space-between;
    padding: 8px 16px;
    color: #333;
    font-size: 13px;
    font-weight: 600;
  }

  &__sub {
    margin: 0;
    padding: 0;
    list-style: none;
  }

  &__item {
    display: flex;
    align-items: center;
    gap: 6px;
    width: 100%;
    min-height: 34px;
    padding: 6px 16px;
    border: 0;
    background: transparent;
    color: #555;
    font-size: 12px;
    text-align: left;
    text-decoration: none;
    cursor: pointer;

    &:hover,
    &--active {
      background: #fff3eb;
      color: #ff5000;
      font-weight: 600;
    }

    em {
      padding: 0 4px;
      border-radius: 2px;
      background: #ff5000;
      color: #fff;
      font-size: 9px;
      font-style: normal;
    }
  }
}

.tb-order-main {
  min-width: 0;
}

.tb-order-tabs {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  padding: 0 16px;
  border: 1px solid #eee;
  border-radius: 4px 4px 0 0;
  background: #fff;

  &__old {
    padding: 0;
    border: 0;
    background: transparent;
    color: #999;
    font-size: 11px;
    cursor: pointer;

    &:hover {
      color: #ff5000;
    }
  }
}

.tb-order-filters {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 10px;
  padding: 12px 16px;
  border: 1px solid #eee;
  border-top: 0;
  background: #fff;

  &__select {
    height: 28px;
    padding: 0 8px;
    border: 1px solid #e5e5e5;
    border-radius: 3px;
    background: #fff;
    color: #666;
    font-size: 12px;
  }

  &__search {
    display: flex;
    align-items: center;
    width: 220px;
    height: 28px;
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

  &__btn {
    height: 28px;
    padding: 0 10px;
    border: 1px solid #e5e5e5;
    border-radius: 3px;
    background: #fff;
    color: #666;
    font-size: 12px;
    cursor: pointer;

    &:hover {
      border-color: #ff5000;
      color: #ff5000;
    }
  }

  &__pager {
    display: flex;
    gap: 6px;
    margin-left: auto;

    button {
      height: 28px;
      padding: 0 10px;
      border: 1px solid #e5e5e5;
      border-radius: 3px;
      background: #fafafa;
      color: #bbb;
      font-size: 12px;
    }
  }
}

.tb-order-thead {
  display: grid;
  grid-template-columns: minmax(0, 1fr) 100px 140px 260px;
  gap: 12px;
  padding: 8px 16px;
  border: 1px solid #eee;
  border-top: 0;
  background: #fafafa;
  color: #999;
  font-size: 11px;

  span:not(:first-child) {
    text-align: right;
  }
}

.tb-order-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
  margin: 12px 0 0;
  padding: 0;
  list-style: none;
}

.tb-order-main__note {
  margin: 16px 0 0;
  color: #999;
  font-size: 11px;
  text-align: center;
}

.tb-order-toast {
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
  .tb-order-layout {
    grid-template-columns: minmax(0, 1fr);
  }

  .tb-order-nav {
    flex-direction: row;
    flex-wrap: wrap;
    align-items: center;
    gap: 4px;

    &__group,
    &__parent {
      display: none;
    }

    &__sub {
      display: flex;
    }
  }

  .tb-order-thead {
    display: none;
  }
}

@media (max-width: 720px) {
  .tb-order-header__inner {
    flex-direction: column;
    align-items: stretch;
    gap: 12px;
  }

  .tb-order-header__search {
    width: 100%;
  }
}
</style>
