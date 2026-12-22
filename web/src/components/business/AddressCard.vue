<template>
  <section class="address-card" aria-label="收货地址">
    <div class="address-card__head">
      <span class="address-card__title">收货地址</span>
      <span class="address-card__tag">{{ address.tag }}</span>
    </div>
    <p class="address-card__line">
      <strong>{{ address.receiver }}</strong>
      <span class="address-card__phone">{{ address.phone }}</span>
    </p>
    <p class="address-card__detail">{{ address.detail }}</p>
    <p class="address-card__note">演示地址，来自本地 mock，非真实会员地址。</p>
  </section>
</template>

<script setup lang="ts">
import type { MockAddressView } from '@/types'

/** 收货地址卡片：展示 mock 地址（INF-11 只返回 addressId，明细为 mock 展示），纯展示组件。 */
withDefaults(
  defineProps<{
    address: MockAddressView
  }>(),
  {},
)
</script>

<style scoped lang="scss">
.address-card {
  display: flex;
  flex-direction: column;
  gap: 8px;
  padding: 16px;
  border: 1px solid #e5e6eb;
  border-radius: 12px;
  background: #fff;
}
.address-card__head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
}
.address-card__title {
  font-size: 18px;
  font-weight: 600;
  color: #1f2329;
}
.address-card__tag {
  padding: 2px 8px;
  border-radius: 8px;
  background: #fff5f1;
  color: #e8552d;
  font-size: 12px;
}
.address-card__line {
  display: flex;
  align-items: center;
  gap: 12px;
  margin: 0;
  font-size: 14px;
  color: #1f2329;
}
.address-card__phone {
  color: #6b7280;
  font-size: 12px;
}
.address-card__detail {
  margin: 0;
  font-size: 14px;
  line-height: 1.5;
  color: #1f2329;
}
.address-card__note {
  margin: 0;
  font-size: 12px;
  color: #6b7280;
}
</style>
