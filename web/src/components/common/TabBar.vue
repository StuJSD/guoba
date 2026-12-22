<template>
  <nav class="guoba-tabbar" aria-label="主导航">
    <RouterLink v-for="tab in tabs" :key="tab.to" :to="tab.to" class="guoba-tabbar__item">
      {{ tab.label }}
    </RouterLink>
  </nav>
</template>

<script setup lang="ts">
/** 03-04 §4：tabBar 四项由布局组件表达；仅在前台 tab 页显示。 */
const tabs = [
  { label: '首页', to: '/pages/index/index' },
  { label: '分类', to: '/pages/category/list' },
  { label: '购物车', to: '/pages/cart/index' },
  { label: '我的', to: '/pages/user/profile' },
] as const
</script>
