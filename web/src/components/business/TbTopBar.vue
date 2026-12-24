<template>
  <div class="tb-topbar">
    <div class="tb-topbar__inner">
      <div v-if="variant !== 'login'" class="tb-topbar__group">
        <span class="tb-topbar__item tb-topbar__region">中国大陆<i class="tb-caret" /></span>
        <span class="tb-topbar__divider" />
        <template v-if="!userStore.isLoggedIn">
          <RouterLink :to="{ name: 'P-05' }" class="tb-topbar__item tb-topbar__login">你好，请登录</RouterLink>
          <RouterLink :to="{ name: 'P-05' }" class="tb-topbar__item tb-topbar__link">免费注册</RouterLink>
        </template>
        <span v-else class="tb-topbar__item tb-topbar__login">锅巴用户</span>
        <span class="tb-topbar__divider" />
        <span class="tb-topbar__item tb-topbar__link">网页无障碍</span>
      </div>
      <div v-else class="tb-topbar__group">
        <span class="tb-topbar__item tb-topbar__link">网站无障碍</span>
      </div>

      <div class="tb-topbar__group">
        <template v-if="variant !== 'login'">
          <RouterLink :to="{ name: 'P-01' }" class="tb-topbar__item tb-topbar__link">锅巴网首页</RouterLink>
          <RouterLink :to="{ name: 'P-08' }" class="tb-topbar__item tb-topbar__link">已买到的宝贝</RouterLink>
          <RouterLink :to="{ name: 'P-09' }" class="tb-topbar__item tb-topbar__link">我的锅巴<i class="tb-caret" /></RouterLink>
          <RouterLink :to="{ name: 'P-04' }" class="tb-topbar__item tb-topbar__link">
            购物车<strong class="tb-topbar__count">{{ cartStore.guestCount }}</strong><i class="tb-caret" />
          </RouterLink>
          <RouterLink :to="{ name: 'P-09' }" class="tb-topbar__item tb-topbar__link">收藏夹<i class="tb-caret" /></RouterLink>
          <span class="tb-topbar__item tb-topbar__link">免费开店<i class="tb-caret" /></span>
          <span class="tb-topbar__item tb-topbar__link">商家中心<i class="tb-caret" /></span>
          <span class="tb-topbar__item tb-topbar__link">帮助中心<i class="tb-caret" /></span>
        </template>
        <span class="tb-topbar__item tb-topbar__link">登录页面改进建议</span>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { useCartStore } from '@/stores/cart'
import { useUserStore } from '@/stores/user'

withDefaults(defineProps<{ variant?: 'default' | 'login' }>(), { variant: 'default' })

const userStore = useUserStore()
const cartStore = useCartStore()
</script>

<style scoped lang="scss">
.tb-topbar {
  height: 32px;
  background: #fff;
  border-bottom: 1px solid #eee;
  color: #6b7280;
  font-size: 12px;

  &__inner {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 12px;
    max-width: 1360px;
    height: 32px;
    margin: 0 auto;
    padding: 0 16px;
  }

  &__group {
    display: flex;
    align-items: center;
    gap: 12px;
    white-space: nowrap;
  }

  &__item {
    display: inline-flex;
    align-items: center;
    color: #6b7280;
    text-decoration: none;
    cursor: pointer;

    &:hover {
      color: #e8552d;
    }
  }

  &__login {
    color: #e8552d;
  }

  &__region {
    color: #333;
  }

  &__count {
    margin: 0 3px;
    color: #e8552d;
    font-weight: 700;
  }

  &__divider {
    width: 1px;
    height: 12px;
    background: #e5e6eb;
  }
}

.tb-caret {
  display: inline-block;
  width: 0;
  height: 0;
  margin-left: 4px;
  vertical-align: middle;
  border-top: 4px solid currentColor;
  border-right: 4px solid transparent;
  border-left: 4px solid transparent;
  opacity: 0.65;
}

@media (max-width: 900px) {
  .tb-topbar__group:first-child {
    display: none;
  }
}
</style>
