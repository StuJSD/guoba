<template>
  <li class="cart-item">
    <label class="cart-item__check">
      <input
        type="checkbox"
        :checked="item.checked"
        :aria-label="`选择 ${item.title}`"
        @change="onToggle"
      />
      <span class="cart-item__check-label">选择</span>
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
      <div class="cart-item__head">
        <p class="cart-item__title">{{ item.title }}</p>
        <button
          type="button"
          class="cart-item__remove"
          :aria-label="`删除 ${item.title}`"
          @click="emit('remove', item.skuId)"
        >
          删除
        </button>
      </div>
      <p class="cart-item__sku">{{ item.skuLabel }} · 单价 <PriceText :value="item.unitPrice" /></p>
      <p v-if="!item.valid" class="cart-item__warning">库存不足，可售仅 {{ item.available }} 件</p>
      <div class="cart-item__footer">
        <QtyStepper
          :model-value="item.qty"
          :max="Math.max(1, item.available)"
          @update:model-value="onQty"
        />
        <span class="cart-item__subtotal">小计 <PriceText :value="item.subtotal" /></span>
      </div>
    </div>
  </li>
</template>

<script setup lang="ts">
import { ref, watch } from 'vue'
import type { GuestCartViewItem } from '@/types'
import QtyStepper from './QtyStepper.vue'
import PriceText from './PriceText.vue'

/** P-04 购物车条目：纯展示组件，勾选/数量/删除抛事件给页面。 */
const props = defineProps<{
  item: GuestCartViewItem
}>()

const emit = defineEmits<{
  toggle: [skuId: string, checked: boolean]
  updateQty: [skuId: string, qty: number]
  remove: [skuId: string]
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
  display: flex;
  align-items: flex-start;
  gap: 12px;
  padding: 16px;
  border: 1px solid #e5e6eb;
  border-radius: 12px;
  background: #fff;
}
.cart-item__check {
  display: flex;
  align-items: center;
  gap: 4px;
  min-height: 44px;
  color: #6b7280;
  font-size: 12px;
}
.cart-item__check input {
  width: 20px;
  height: 20px;
  accent-color: #e8552d;
}
.cart-item__media {
  flex: 0 0 auto;
  display: flex;
  align-items: center;
  justify-content: center;
  width: 88px;
  height: 88px;
  border-radius: 8px;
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
  background: linear-gradient(135deg, #f7f8fa, #e5e6eb);
  color: #6b7280;
  font-size: 14px;
  font-weight: 600;
}
.cart-item__body {
  display: flex;
  flex: 1 1 auto;
  min-width: 0;
  flex-direction: column;
  gap: 8px;
}
.cart-item__head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 8px;
}
.cart-item__title {
  margin: 0;
  font-size: 14px;
  line-height: 1.5;
  font-weight: 600;
  color: #1f2329;
}
.cart-item__remove {
  flex: 0 0 auto;
  min-height: 44px;
  padding: 0 8px;
  border: 0;
  background: transparent;
  color: #6b7280;
  font-size: 12px;
  cursor: pointer;
}
.cart-item__remove:hover {
  color: #d93026;
}
.cart-item__sku {
  margin: 0;
  font-size: 12px;
  color: #6b7280;
}
.cart-item__warning {
  margin: 0;
  font-size: 12px;
  color: #d93026;
}
.cart-item__footer {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  flex-wrap: wrap;
}
.cart-item__subtotal {
  font-size: 14px;
  color: #1f2329;
}
</style>
