<template>
  <li class="order-card">
    <header class="order-card__head">
      <span class="order-card__sn">订单号：{{ order.orderSn }}</span>
      <OrderStatusTag :status="order.status" :text="order.statusText" />
    </header>

    <ul class="order-card__items" aria-label="订单商品">
      <li v-for="item in order.items" :key="item.skuId" class="order-card__item">
        <span class="order-card__media">
          <img
            v-if="item.imageUrl && !imageFailed[item.skuId]"
            class="order-card__image"
            :src="item.imageUrl"
            :alt="item.title"
            @error="onImageError(item.skuId)"
          />
          <span v-else class="order-card__placeholder" aria-hidden="true">锅巴</span>
        </span>
        <span class="order-card__info">
          <span class="order-card__title">{{ item.title }}</span>
          <span class="order-card__sku">单价 <PriceText :value="item.unitPrice" /> · ×{{ item.qty }}</span>
        </span>
        <span class="order-card__subtotal"><PriceText :value="item.subtotal" /></span>
      </li>
    </ul>

    <footer class="order-card__foot">
      <span class="order-card__time">{{ order.createdAt }}</span>
      <span class="order-card__payable">
        实付 <PriceText :value="order.payableAmount" size="large" />
      </span>
    </footer>

    <div class="order-card__actions">
      <button type="button" class="order-card__btn order-card__btn--plain" @click="emit('view', order.orderSn)">
        查看订单
      </button>
      <template v-if="order.status === 'PENDING_PAYMENT'">
        <button type="button" class="order-card__btn order-card__btn--plain" @click="emit('cancel', order.orderSn)">
          取消订单
        </button>
        <button type="button" class="order-card__btn order-card__btn--primary" @click="emit('pay', order.orderSn)">
          支付
        </button>
      </template>
    </div>
  </li>
</template>

<script setup lang="ts">
import { ref } from 'vue'
import type { MockOrderView } from '@/types'
import PriceText from './PriceText.vue'
import OrderStatusTag from './OrderStatusTag.vue'

/** 订单卡片：纯展示组件，支付/取消/查看抛事件给页面（03-05 §6.1）。 */
const props = defineProps<{
  order: MockOrderView
}>()

const emit = defineEmits<{
  pay: [orderSn: string]
  cancel: [orderSn: string]
  view: [orderSn: string]
}>()

const imageFailed = ref<Record<string, boolean>>({})

function onImageError(skuId: string): void {
  imageFailed.value[skuId] = true
}
</script>

<style scoped lang="scss">
.order-card {
  display: flex;
  flex-direction: column;
  gap: 12px;
  padding: 16px;
  border: 1px solid #e5e6eb;
  border-radius: 12px;
  background: #fff;
}
.order-card__head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  padding-bottom: 12px;
  border-bottom: 1px solid #e5e6eb;
}
.order-card__sn {
  font-size: 12px;
  color: #6b7280;
}
.order-card__items {
  display: flex;
  flex-direction: column;
  gap: 12px;
  margin: 0;
  padding: 0;
  list-style: none;
}
.order-card__item {
  display: flex;
  align-items: center;
  gap: 12px;
}
.order-card__media {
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
.order-card__image {
  width: 100%;
  height: 100%;
  object-fit: cover;
}
.order-card__placeholder {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 100%;
  height: 100%;
  background: linear-gradient(135deg, #f7f8fa, #e5e6eb);
  color: #6b7280;
  font-size: 12px;
}
.order-card__info {
  display: flex;
  flex: 1 1 auto;
  min-width: 0;
  flex-direction: column;
  gap: 4px;
}
.order-card__title {
  font-size: 14px;
  font-weight: 600;
  color: #1f2329;
}
.order-card__sku {
  font-size: 12px;
  color: #6b7280;
}
.order-card__subtotal {
  flex: 0 0 auto;
  font-size: 14px;
}
.order-card__foot {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  padding-top: 12px;
  border-top: 1px solid #e5e6eb;
}
.order-card__time {
  font-size: 12px;
  color: #6b7280;
}
.order-card__payable {
  font-size: 12px;
  color: #6b7280;
}
.order-card__actions {
  display: flex;
  flex-wrap: wrap;
  justify-content: flex-end;
  gap: 12px;
}
.order-card__btn {
  min-height: 44px;
  padding: 0 16px;
  border-radius: 8px;
  font-size: 14px;
  cursor: pointer;
}
.order-card__btn--plain {
  border: 1px solid #e5e6eb;
  background: #fff;
  color: #1f2329;
}
.order-card__btn--plain:hover {
  border-color: #e8552d;
  color: #e8552d;
}
.order-card__btn--primary {
  border: 0;
  background: #e8552d;
  color: #fff;
  font-weight: 600;
}
.order-card__btn--primary:hover {
  background: #c8431f;
}
</style>
