<template>
  <span class="status-tag" :class="`status-tag--${status}`">{{ text }}</span>
</template>

<script setup lang="ts">
import type { MockOrderStatus } from '@/types'

/** 订单状态标签：文字 + 颜色共同表达状态（03-05 §5.1 / §4.2），纯展示组件。 */
withDefaults(
  defineProps<{
    status: MockOrderStatus
    text: string
  }>(),
  {},
)
</script>

<style scoped lang="scss">
.status-tag {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  min-height: 28px;
  padding: 0 10px;
  border-radius: 8px;
  font-size: 12px;
  font-weight: 600;
  line-height: 1.4;

  &--PENDING_PAYMENT {
    background: #fff5f1;
    color: #b26a00; /* --color-warning */
  }
  &--PAID,
  &--WAIT_SHIP,
  &--SHIPPED {
    background: #eef4ff;
    color: #e8552d; /* --color-primary */
  }
  &--COMPLETED {
    background: #eaf5eb;
    color: #2e7d32; /* --color-success */
  }
  &--CANCELLED {
    background: #fdeceb;
    color: #d93026; /* --color-danger */
  }
}
</style>
