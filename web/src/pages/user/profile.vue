<template>
  <main class="guoba-page profile-page">
    <h1 class="profile-page__title">个人中心</h1>
    <section class="profile-card" aria-label="会员信息">
      <div class="profile-card__avatar" aria-hidden="true">锅</div>
      <div class="profile-card__info">
        <p class="profile-card__name">锅巴用户</p>
        <p class="profile-card__member">会员 ID：{{ profile?.memberId ?? MOCK_PROFILE.memberId }}</p>
      </div>
      <span class="profile-card__level">{{ profile?.levelName ?? MOCK_PROFILE.levelName }}</span>
    </section>
    <ul class="profile-menu">
      <li>
        <button type="button" class="profile-menu__item" @click="onOrderEntry">
          <span class="profile-menu__label">我的订单</span>
          <span class="profile-menu__value"><span aria-hidden="true">›</span></span>
        </button>
      </li>
      <li>
        <button type="button" class="profile-menu__item" @click="onCouponEntry">
          <span class="profile-menu__label">我的优惠券</span>
          <span class="profile-menu__value">{{ MOCK_PROFILE.couponCount }} 张 <span aria-hidden="true">›</span></span>
        </button>
      </li>
      <li>
        <div class="profile-menu__item profile-menu__item--static">
          <span class="profile-menu__label">会员等级</span>
          <span class="profile-menu__value">{{ profile?.level ?? MOCK_PROFILE.level }} · {{ profile?.levelName ?? MOCK_PROFILE.levelName }}</span>
        </div>
      </li>
    </ul>
    <section class="profile-price" aria-label="会员价说明">
      <h2 class="profile-price__title">会员价说明</h2>
      <p class="profile-price__text">会员可在订单确认页使用可用优惠券，享受满减优惠；会员等级与券数量为本地 mock
        演示数据，不代表真实权益。</p>
    </section>
    <button type="button" class="profile-logout" @click="onLogout">退出登录</button>
    <p class="profile-page__note">当前为本地演示环境，会员信息为 mock，非真实认证。</p>
    <div v-if="toast" class="profile-page__toast" role="status">{{ toast }}</div>
  </main>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { useUserStore } from '@/stores/user'
import { MOCK_PROFILE } from '@/mock/products'

/** P-09 个人中心（需登录，路由守卫已拦截）：user store 的 mock 会员信息
 * （memberId/level/levelName）、优惠券入口（数量）、会员价说明、退出按钮。
 * BFF 503，会员信息为 mock，非真实接口返回；退出调 clearSession 跳 P-01。 */
const router = useRouter()
const userStore = useUserStore()
const toast = ref('')
let toastTimer: ReturnType<typeof setTimeout> | undefined
const profile = computed(() => userStore.profile)
onMounted(() => {
  // 真实接口未就绪，始终用 mock 会员信息填充；保留 loadProfile 真实方法供联调。
  userStore.loadMockProfile()
})
function showToast(message: string): void {
  toast.value = message
  if (toastTimer) clearTimeout(toastTimer)
  toastTimer = setTimeout(() => { toast.value = '' }, 2200)
}
function onOrderEntry(): void {
  void router.push({ name: 'P-08' })
}
function onCouponEntry(): void {
  showToast(`演示会员有 ${MOCK_PROFILE.couponCount} 张券（本地 mock，券明细接口待定稿）`)
}
function onLogout(): void {
  userStore.clearSession()
  showToast('已退出登录')
  setTimeout(() => { void router.replace({ name: 'P-01' }) }, 400)
}
</script>

<style scoped lang="scss">
.profile-page {
  max-width: 640px;
  padding-top: 24px;
}
.profile-page__title {
  margin: 0 0 16px;
  font-size: 20px;
  line-height: 1.4;
  font-weight: 600;
  color: #1f2329;
}
.profile-card {
  display: flex;
  align-items: center;
  gap: 16px;
  padding: 16px;
  border-radius: 12px;
  background: linear-gradient(135deg, #e8552d, #c8431f);
  color: #fff;
}
.profile-card__avatar {
  flex: 0 0 auto;
  display: flex;
  align-items: center;
  justify-content: center;
  width: 56px;
  height: 56px;
  border-radius: 50%;
  background: rgba(255, 255, 255, 0.2);
  font-size: 24px;
  font-weight: 600;
}
.profile-card__info {
  display: flex;
  flex: 1 1 auto;
  min-width: 0;
  flex-direction: column;
  gap: 4px;
}
.profile-card__name {
  margin: 0;
  font-size: 18px;
  font-weight: 600;
}
.profile-card__member {
  margin: 0;
  font-size: 12px;
  opacity: 0.9;
}
.profile-card__level {
  flex: 0 0 auto;
  padding: 4px 10px;
  border-radius: 8px;
  background: rgba(255, 255, 255, 0.2);
  font-size: 12px;
}
.profile-menu {
  display: flex;
  flex-direction: column;
  margin: 16px 0 0;
  padding: 0;
  border: 1px solid #e5e6eb;
  border-radius: 12px;
  background: #fff;
  list-style: none;
  overflow: hidden;
}
.profile-menu li + li {
  border-top: 1px solid #e5e6eb;
}
.profile-menu__item {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  width: 100%;
  min-height: 56px;
  padding: 0 16px;
  border: 0;
  background: #fff;
  text-align: left;
  cursor: pointer;
}
.profile-menu__item--static {
  cursor: default;
}
.profile-menu__item:not(.profile-menu__item--static):hover {
  background: #f7f8fa;
}
.profile-menu__label {
  font-size: 14px;
  color: #1f2329;
}
.profile-menu__value {
  font-size: 14px;
  color: #6b7280;
}
.profile-price {
  display: flex;
  flex-direction: column;
  gap: 8px;
  margin-top: 16px;
  padding: 16px;
  border: 1px solid #e5e6eb;
  border-radius: 12px;
  background: #fff;
}
.profile-price__title {
  margin: 0;
  font-size: 18px;
  font-weight: 600;
  color: #1f2329;
}
.profile-price__text {
  margin: 0;
  font-size: 12px;
  line-height: 1.5;
  color: #6b7280;
}
.profile-logout {
  width: 100%;
  min-height: 44px;
  margin-top: 16px;
  border: 1px solid #e5e6eb;
  border-radius: 8px;
  background: #fff;
  color: #d93026;
  font-size: 14px;
  font-weight: 600;
  cursor: pointer;
}
.profile-logout:hover {
  border-color: #d93026;
  background: #fdeceb;
}
.profile-page__note {
  margin: 16px 0 0;
  font-size: 12px;
  color: #6b7280;
  text-align: center;
}
.profile-page__toast {
  position: fixed;
  left: 50%;
  bottom: 96px;
  transform: translateX(-50%);
  max-width: calc(100% - 32px);
  padding: 10px 16px;
  border-radius: 8px;
  background: rgba(31, 35, 41, 0.9);
  color: #fff;
  font-size: 14px;
  text-align: center;
  z-index: 20;
}
</style>
