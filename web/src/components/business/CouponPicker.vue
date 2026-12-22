<template>
  <section class="coupon-picker" aria-label="优惠券">
    <h2 class="coupon-picker__title">优惠券</h2>

    <button
      type="button"
      class="coupon-picker__option"
      :class="{ 'coupon-picker__option--selected': selectedId === null }"
      @click="emit('select', null)"
    >
      <span class="coupon-picker__radio" aria-hidden="true"></span>
      <span class="coupon-picker__name">不使用优惠券</span>
    </button>

    <button
      v-for="coupon in coupons"
      :key="coupon.couponId"
      type="button"
      class="coupon-picker__option"
      :class="{
        'coupon-picker__option--selected': selectedId === coupon.couponId,
        'coupon-picker__option--disabled': !isUsable(coupon),
      }"
      :disabled="!isUsable(coupon)"
      @click="emit('select', coupon.couponId)"
    >
      <span class="coupon-picker__radio" aria-hidden="true"></span>
      <span class="coupon-picker__body">
        <span class="coupon-picker__name">{{ coupon.title }}</span>
        <span v-if="reasonOf(coupon)" class="coupon-picker__reason">{{ reasonOf(coupon) }}</span>
      </span>
      <span class="coupon-picker__discount"><PriceText :value="coupon.discount" /></span>
    </button>

    <p class="coupon-picker__note">券为本地 mock 演示数据；是否可用与抵扣以服务端重算为准。</p>
  </section>
</template>

<script setup lang="ts">
import type { MockCouponView } from '@/types'
import { couponUsable } from '@/mock/products'
import PriceText from './PriceText.vue'

/** 优惠券选择：纯展示组件，券可用态由商品小计与门槛判定（US-08），选择抛事件给页面。 */
const props = defineProps<{
  coupons: MockCouponView[]
  selectedId: string | null
  goodsAmount: string
}>()

const emit = defineEmits<{
  select: [couponId: string | null]
}>()

function isUsable(coupon: MockCouponView): boolean {
  return couponUsable(coupon, props.goodsAmount)
}

function reasonOf(coupon: MockCouponView): string {
  if (!coupon.usable) return coupon.reason || '不可用'
  return isUsable(coupon) ? '' : `满 ${coupon.threshold} 可用`
}
</script>

<style scoped lang="scss">
.coupon-picker {
  display: flex;
  flex-direction: column;
  gap: 8px;
  padding: 16px;
  border: 1px solid #e5e6eb;
  border-radius: 12px;
  background: #fff;
}
.coupon-picker__title {
  margin: 0 0 4px;
  font-size: 18px;
  font-weight: 600;
  color: #1f2329;
}
.coupon-picker__option {
  display: flex;
  align-items: center;
  gap: 12px;
  min-height: 44px;
  padding: 8px 12px;
  border: 1px solid #e5e6eb;
  border-radius: 8px;
  background: #fff;
  text-align: left;
  cursor: pointer;
}
.coupon-picker__option--selected {
  border-color: #e8552d;
  background: #fff5f1;
}
.coupon-picker__option--disabled {
  background: #f7f8fa;
  color: #b8bcc4;
  cursor: not-allowed;
}
.coupon-picker__radio {
  flex: 0 0 auto;
  width: 20px;
  height: 20px;
  border: 2px solid #e5e6eb;
  border-radius: 50%;
  background: #fff;
}
.coupon-picker__option--selected .coupon-picker__radio {
  border: 6px solid #e8552d;
}
.coupon-picker__body {
  display: flex;
  flex: 1 1 auto;
  min-width: 0;
  flex-direction: column;
  gap: 2px;
}
.coupon-picker__name {
  font-size: 14px;
  color: #1f2329;
}
.coupon-picker__option--disabled .coupon-picker__name {
  color: #b8bcc4;
}
.coupon-picker__reason {
  font-size: 12px;
  color: #6b7280;
}
.coupon-picker__discount {
  flex: 0 0 auto;
}
.coupon-picker__note {
  margin: 4px 0 0;
  font-size: 12px;
  color: #6b7280;
}
</style>
