<template>
  <span class="price-text" :class="`price-text--${size}`">¥{{ value }}</span>
</template>

<script setup lang="ts">
/** 价格展示：纯展示组件，金额按十进制字符串原样渲染（03-04 §5.1 / US-07）。 */
withDefaults(
  defineProps<{
    value: string
    size?: 'normal' | 'large'
  }>(),
  { size: 'normal' },
)
</script>

<style scoped lang="scss">
.price-text {
  color: #e8552d;
  font-weight: 700;
  line-height: 1.2;
}
.price-text--normal {
  font-size: 14px;
}
.price-text--large {
  font-size: 20px;
}
</style>
