<template>
  <li class="cart-item" :class="{ 'cart-item--invalid': !item.valid }">
    <label class="cart-item__check">
      <input
        type="checkbox"
        :checked="item.checked"
        :aria-label="`选择 ${item.title}`"
        @change="onToggle"
      />
    </label>

    <span class="cart-item__media">
      <img
        v-if="item.imageUrl && !imageFailed"
        class="cart-item__image"
        :src="item.imageUrl"
        :alt="item.title"
        @error="imageFailed = true"
      />
      <span v-else class="cart-item__placeholder" aria-hidden="true">锅巴</span>
    </span>

    <div class="cart-item__body">
      <div class="cart-item__title-row">
        <span class="cart-item__promo">超级立减</span>
        <p class="cart-item__title">{{ item.title }}</p>
      </div>
      <p class="cart-item__sku">颜色分类：{{ item.skuLabel }}</p>
      <div class="cart-item__tags">
        <span>信用卡支付</span>
        <span>88VIP退货包运费</span>
      </div>
      <p v-if="!item.valid" class="cart-item__warning">库存不足，可售仅 {{ item.available }} 件</p>
    </div>

    <div class="cart-item__price">
      <p class="cart-item__price-main"><span>券后</span><PriceText :value="item.unitPrice" /></p>
      <p class="cart-item__price-sub">优惠前 ¥{{ item.unitPrice }}</p>
    </div>

    <div class="cart-item__qty">
      <QtyStepper
        :model-value="item.qty"
        :max="Math.max(1, item.available)"
        @update:model-value="onQty"
      />
    </div>

    <div class="cart-item__ops">
      <button type="button" @click="emit('favorite', item.skuId)">移入收藏</button>
      <button type="button" @click="emit('remove', item.skuId)">删除</button>
    </div>
  </li>
</template>

<script setup lang="ts">
import { ref, watch } from 'vue'
import type { GuestCartViewItem } from '@/types'
import QtyStepper from './QtyStepper.vue'
import PriceText from './PriceText.vue'

/** P-04 购物车条目：淘宝风格店铺商品行，勾选/数量/删除/收藏抛事件给页面。 */
const props = defineProps<{
  item: GuestCartViewItem
}>()

const emit = defineEmits<{
  toggle: [skuId: string, checked: boolean]
  updateQty: [skuId: string, qty: number]
  remove: [skuId: string]
  favorite: [skuId: string]
}>()

const imageFailed = ref(false)
watch(
  () => props.item.imageUrl,
  () => { imageFailed.value = false },
)

function onToggle(event: Event): void {
  emit('toggle', props.item.skuId, (event.target as HTMLInputElement).checked)
}

function onQty(qty: number): void {
  emit('updateQty', props.item.skuId, qty)
}
</script>

<style scoped lang="scss">
.cart-item {
  display: grid;
  grid-template-columns: 28px 88px minmax(0, 1fr) 118px 86px 68px;
  align-items: center;
  gap: 12px;
  padding: 18px 12px;
  border-bottom: 1px solid #f0f0f0;
  background: #fff;

  &:last-child {
    border-bottom: 0;
  }

  &--invalid {
    background: #fafafa;
  }
}

.cart-item__check {
  display: flex;
  align-items: center;
  justify-content: center;

  input {
    width: 16px;
    height: 16px;
    accent-color: #ff5000;
    cursor: pointer;
  }
}

.cart-item__media {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 88px;
  height: 88px;
  border: 1px solid #f0f0f0;
  border-radius: 4px;
  overflow: hidden;
  background: #f7f8fa;
}

.cart-item__image {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.cart-item__placeholder {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 100%;
  height: 100%;
  background: linear-gradient(135deg, #fff3eb, #ffe0d0);
  color: #e8552d;
  font-size: 14px;
  font-weight: 700;
}

.cart-item__body {
  display: flex;
  min-width: 0;
  flex-direction: column;
  gap: 6px;
}

.cart-item__title-row {
  display: flex;
  align-items: flex-start;
  gap: 6px;
}

.cart-item__promo {
  flex: 0 0 auto;
  margin-top: 1px;
  padding: 1px 4px;
  border-radius: 2px;
  background: #ff5000;
  color: #fff;
  font-size: 10px;
  line-height: 1.4;
}

.cart-item__title {
  margin: 0;
  color: #333;
  font-size: 13px;
  font-weight: 600;
  line-height: 1.45;
}

.cart-item__sku {
  margin: 0;
  color: #999;
  font-size: 12px;
}

.cart-item__tags {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;

  span {
    padding: 1px 5px;
    border: 1px solid #ffb88c;
    border-radius: 2px;
    color: #ff5000;
    font-size: 11px;
    line-height: 1.4;
  }
}

.cart-item__warning {
  margin: 0;
  color: #d93026;
  font-size: 12px;
}

.cart-item__price {
  text-align: right;
}

.cart-item__price-main {
  margin: 0;
  color: #ff5000;
  font-size: 12px;

  span {
    margin-right: 2px;
    font-size: 11px;
  }
}

.cart-item__price-sub {
  margin: 4px 0 0;
  color: #999;
  font-size: 11px;
  text-decoration: line-through;
}

.cart-item__qty {
  display: flex;
  justify-content: center;
}

.cart-item__ops {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 6px;

  button {
    padding: 0;
    border: 0;
    background: transparent;
    color: #999;
    font-size: 12px;
    cursor: pointer;

    &:hover {
      color: #ff5000;
    }
  }
}

@media (max-width: 900px) {
  .cart-item {
    grid-template-columns: 24px 72px minmax(0, 1fr);
    gap: 10px;
  }

  .cart-item__media {
    width: 72px;
    height: 72px;
  }

  .cart-item__price,
  .cart-item__qty,
  .cart-item__ops {
    grid-column: 3;
    justify-content: flex-start;
    text-align: left;
  }

  .cart-item__ops {
    flex-direction: row;
    gap: 16px;
  }
}
</style>
