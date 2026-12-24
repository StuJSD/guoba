<template>
  <li class="tb-order-card">
    <header class="tb-order-card__head">
      <span class="tb-order-card__date">{{ order.createdAt }}</span>
      <span class="tb-order-card__sn">订单号: {{ order.orderSn }}</span>
      <span class="tb-order-card__shop"><i class="tb-order-card__tmall">淘</i> 锅巴 旗舰店</span>
      <button type="button" class="tb-order-card__detail" @click="emit('view', order.orderSn)">订单详情 ›</button>
      <span class="tb-order-card__status">{{ order.statusText }} ›</span>
    </header>

    <ul class="tb-order-card__items" aria-label="订单商品">
      <li v-for="item in order.items" :key="item.skuId" class="tb-order-card__item">
        <span class="tb-order-card__media">
          <img
            v-if="item.imageUrl && !imageFailed[item.skuId]"
            class="tb-order-card__image"
            :src="item.imageUrl"
            :alt="item.title"
            @error="onImageError(item.skuId)"
          />
          <span v-else class="tb-order-card__placeholder" aria-hidden="true">锅巴</span>
        </span>
        <span class="tb-order-card__info">
          <span class="tb-order-card__title">{{ item.title }}</span>
          <span class="tb-order-card__sku">颜色分类：锅巴原味 · {{ item.qty }} 件 · 单价 <PriceText :value="item.unitPrice" /></span>
          <span class="tb-order-card__links">
            <button type="button" @click="emit('rebuy', item.skuId)">退款</button>
            <button type="button" @click="emit('rebuy', item.skuId)">加入购物车</button>
          </span>
        </span>
        <span class="tb-order-card__amount"><PriceText :value="item.subtotal" /></span>
      </li>
    </ul>

    <footer class="tb-order-card__foot">
      <span class="tb-order-card__channel">手机订单</span>
      <div class="tb-order-card__summary">
        <span class="tb-order-card__payable">
          实付款 <PriceText :value="order.payableAmount" size="large" />
          <small>含运费 ¥0.00</small>
        </span>
        <div class="tb-order-card__actions">
          <button type="button" class="tb-order-card__btn tb-order-card__btn--primary" @click="emit('rebuy', order.items[0]?.skuId ?? '')">
            再买一次
          </button>
          <button type="button" class="tb-order-card__btn" @click="showLocalTip('修改地址')">修改地址</button>
          <button type="button" class="tb-order-card__btn" @click="showLocalTip('催发货')">催发货</button>
          <template v-if="order.status === 'PENDING_PAYMENT'">
            <button type="button" class="tb-order-card__btn" @click="emit('cancel', order.orderSn)">取消订单</button>
            <button type="button" class="tb-order-card__btn tb-order-card__btn--primary" @click="emit('pay', order.orderSn)">立即付款</button>
          </template>
        </div>
      </div>
    </footer>

    <div class="tb-order-card__likes" aria-label="猜你喜欢">
      <span class="tb-order-card__likes-label">
        <i aria-hidden="true">♥</i>
        常买常逛<br />推荐可买商品
      </span>
      <div class="tb-order-card__likes-scroll">
        <div v-for="like in likeItems" :key="like.name" class="tb-order-card__like">
          <span class="tb-order-card__like-img" :style="{ background: like.bg }">{{ like.emoji }}</span>
          <strong>¥{{ like.price }}</strong>
          <small>最近浏览</small>
        </div>
      </div>
    </div>
    <p v-if="tip" class="tb-order-card__tip" role="status">{{ tip }}</p>
  </li>
</template>

<script setup lang="ts">
import { ref } from 'vue'
import type { MockOrderView } from '@/types'
import PriceText from './PriceText.vue'

/** 订单卡片：淘宝风格订单行，支付/取消/查看/再次购买抛事件给页面（03-05 §6.1）。 */
defineProps<{
  order: MockOrderView
}>()

const emit = defineEmits<{
  pay: [orderSn: string]
  cancel: [orderSn: string]
  view: [orderSn: string]
  rebuy: [skuId: string]
}>()

const imageFailed = ref<Record<string, boolean>>({})
const tip = ref('')
let tipTimer: ReturnType<typeof setTimeout> | undefined

const likeItems = [
  { name: '手工锅巴', price: '2.01', bg: 'linear-gradient(135deg, #d9f3c8, #b7e39a)', emoji: '🍘' },
  { name: '麻辣锅巴', price: '2.60', bg: 'linear-gradient(135deg, #3b2b22, #6c4b39)', emoji: '🌶️' },
  { name: '香脆薯片', price: '9.90', bg: 'linear-gradient(135deg, #2b2b2b, #5c4735)', emoji: '🥔' },
  { name: '每日坚果', price: '39.90', bg: 'linear-gradient(135deg, #f5e6d3, #e5c9a8)', emoji: '🥜' },
  { name: '零食礼包', price: '59.90', bg: 'linear-gradient(135deg, #dbeafe, #bfdbfe)', emoji: '🎁' },
]

function onImageError(skuId: string): void {
  imageFailed.value[skuId] = true
}

function showLocalTip(action: string): void {
  tip.value = `${action}需接入真实订单服务（本地演示）`
  if (tipTimer) clearTimeout(tipTimer)
  tipTimer = setTimeout(() => { tip.value = '' }, 2000)
}
</script>

<style scoped lang="scss">
.tb-order-card {
  border: 1px solid #e8e8e8;
  border-radius: 4px;
  background: #fff;
  overflow: hidden;
}

.tb-order-card__head {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 14px;
  padding: 10px 14px;
  background: #f7f7f7;
  color: #666;
  font-size: 12px;
}

.tb-order-card__date {
  color: #333;
  font-weight: 600;
}

.tb-order-card__sn {
  color: #666;
}

.tb-order-card__shop {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  color: #333;
}

.tb-order-card__tmall {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 15px;
  height: 15px;
  border-radius: 2px;
  background: #ff5000;
  color: #fff;
  font-size: 10px;
  font-style: normal;
}

.tb-order-card__detail {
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

.tb-order-card__status {
  margin-left: auto;
  color: #ff5000;
  font-weight: 600;
}

.tb-order-card__items {
  margin: 0;
  padding: 0;
  list-style: none;
}

.tb-order-card__item {
  display: grid;
  grid-template-columns: 84px minmax(0, 1fr) 100px;
  align-items: center;
  gap: 12px;
  padding: 14px;
  border-bottom: 1px solid #f0f0f0;
}

.tb-order-card__media {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 84px;
  height: 84px;
  border: 1px solid #f0f0f0;
  border-radius: 3px;
  overflow: hidden;
  background: #f7f8fa;
}

.tb-order-card__image {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.tb-order-card__placeholder {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 100%;
  height: 100%;
  background: linear-gradient(135deg, #fff3eb, #ffe0d0);
  color: #e8552d;
  font-size: 12px;
  font-weight: 700;
}

.tb-order-card__info {
  display: flex;
  min-width: 0;
  flex-direction: column;
  gap: 5px;
}

.tb-order-card__title {
  color: #333;
  font-size: 13px;
  font-weight: 600;
  line-height: 1.45;
}

.tb-order-card__sku {
  color: #999;
  font-size: 11px;
}

.tb-order-card__links {
  display: flex;
  gap: 14px;

  button {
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

.tb-order-card__amount {
  text-align: right;
}

.tb-order-card__foot {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  padding: 12px 14px;
}

.tb-order-card__channel {
  color: #999;
  font-size: 11px;
}

.tb-order-card__summary {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 18px;
  margin-left: auto;
}

.tb-order-card__payable {
  display: flex;
  align-items: baseline;
  gap: 4px;
  color: #666;
  font-size: 12px;

  small {
    margin-left: 4px;
    color: #999;
    font-size: 11px;
  }
}

.tb-order-card__actions {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.tb-order-card__btn {
  height: 28px;
  padding: 0 12px;
  border: 1px solid #d9d9d9;
  border-radius: 14px;
  background: #fff;
  color: #666;
  font-size: 12px;
  cursor: pointer;

  &:hover {
    border-color: #ff5000;
    color: #ff5000;
  }

  &--primary {
    border-color: #ff5000;
    background: #ff5000;
    color: #fff;

    &:hover {
      background: #e84326;
      color: #fff;
    }
  }
}

.tb-order-card__likes {
  display: flex;
  align-items: stretch;
  gap: 12px;
  padding: 10px 14px;
  border-top: 1px solid #f0f0f0;
  background: #fff;
}

.tb-order-card__likes-label {
  display: flex;
  flex: 0 0 96px;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  border-radius: 4px;
  background: #fff5f1;
  color: #ff5000;
  font-size: 11px;
  line-height: 1.4;
  text-align: center;

  i {
    font-size: 16px;
    font-style: normal;
  }
}

.tb-order-card__likes-scroll {
  display: flex;
  flex: 1 1 auto;
  gap: 12px;
  overflow-x: auto;
}

.tb-order-card__like {
  display: flex;
  flex: 0 0 88px;
  flex-direction: column;
  gap: 2px;
  font-size: 11px;

  strong {
    color: #ff5000;
    font-size: 12px;
  }

  small {
    color: #999;
    font-size: 10px;
  }
}

.tb-order-card__like-img {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 88px;
  height: 88px;
  border-radius: 3px;
  font-size: 30px;
}

.tb-order-card__tip {
  margin: 0;
  padding: 0 14px 10px;
  color: #b26a00;
  font-size: 11px;
}

@media (max-width: 720px) {
  .tb-order-card__item {
    grid-template-columns: 64px minmax(0, 1fr);
  }

  .tb-order-card__media {
    width: 64px;
    height: 64px;
  }

  .tb-order-card__amount {
    grid-column: 2;
    text-align: left;
  }
}
</style>
