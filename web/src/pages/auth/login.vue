<template>
  <main class="guoba-page login-page">
    <h1 class="login-page__title">欢迎来到锅巴</h1>
    <p class="login-page__subtitle">登录后即可结算、查看订单与会员信息</p>

    <AuthForm @submit="onSubmit" @demo-login="onDemoLogin" />

    <p class="login-page__notice">当前为本地演示环境：接口未就绪，登录态为 mock，不代表真实认证。</p>

    <div v-if="toast" class="login-page__toast" role="status">{{ toast }}</div>
  </main>
</template>

<script setup lang="ts">
import { ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useUserStore } from '@/stores/user'
import { redirectAfterLogin } from '@/utils/guard'
import AuthForm from '@/components/business/AuthForm.vue'

/** P-05 登录/注册（03-05 §2 / §5.2）：表单校验 + 注册切换 + 表单错误 + 本地演示登录入口。
 * BFF 实测 503，登录/注册统一写 mock 会话（user store 的 mockSignInDemo），
 * 不调用真实接口阻塞页面；真实 signIn/signOut 接口方法在 store 中保留，非真实认证。
 * 登录成功后走 redirectAfterLogin 回跳（保留原占位回跳逻辑）。 */
const route = useRoute()
const router = useRouter()
const userStore = useUserStore()

const toast = ref('')
let toastTimer: ReturnType<typeof setTimeout> | undefined

function showToast(message: string): void {
  toast.value = message
  if (toastTimer) clearTimeout(toastTimer)
  toastTimer = setTimeout(() => { toast.value = '' }, 2200)
}

/** 登录成功统一回跳：与占位实现一致，保留 redirectAfterLogin 原样。 */
function onLoginSuccess(): void {
  redirectAfterLogin(router, route.query.redirect)
}

/** 表单提交（登录/注册）：BFF 503，写 mock 会话后回跳；注册同样用 mock，不调真实接口。 */
function onSubmit(_payload: { mode: 'login' | 'register'; phone: string; password: string }): void {
  userStore.mockSignInDemo()
  showToast(_payload.mode === 'register' ? '注册成功（本地 mock）' : '登录成功（本地 mock）')
  setTimeout(onLoginSuccess, 400)
}

/** 本地演示登录：直接注入 mock token/memberId 后回跳，非真实认证。 */
function onDemoLogin(): void {
  userStore.mockSignInDemo()
  showToast('已注入本地 mock 会话（非真实认证）')
  setTimeout(onLoginSuccess, 400)
}

defineExpose({ onLoginSuccess })
</script>

<style scoped lang="scss">
.login-page {
  max-width: 480px;
  padding-top: 24px;
}
.login-page__title {
  margin: 0;
  font-size: 20px;
  line-height: 1.4;
  font-weight: 600;
  color: #1f2329;
}
.login-page__subtitle {
  margin: 8px 0 0;
  font-size: 14px;
  color: #6b7280;
}
.login-page__notice {
  margin: 16px 0 0;
  font-size: 12px;
  line-height: 1.5;
  color: #6b7280;
  text-align: center;
}
.login-page__toast {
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
