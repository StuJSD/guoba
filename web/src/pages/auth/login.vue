<template>
  <main class="tb-login-page">
    <div class="tb-login-page__inner">
      <RouterLink :to="{ name: 'P-01' }" class="tb-login-logo" aria-label="锅巴商城首页">
        <span class="tb-login-logo__cn">锅巴商城</span>
        <span class="tb-login-logo__en">GUOBA MALL</span>
      </RouterLink>

      <section class="tb-login-card" aria-label="登录">
        <div class="tb-login-card__qr">
          <h2 class="tb-login-card__qr-title">手机扫码登录</h2>
          <div class="tb-qr" aria-label="扫码登录二维码（演示）">
            <svg viewBox="0 0 21 21" class="tb-qr__svg" aria-hidden="true">
              <rect width="21" height="21" fill="#fff" />
              <rect
                v-for="(cell, index) in qrCells"
                :key="index"
                :x="cell.x"
                :y="cell.y"
                width="1"
                height="1"
                fill="#111"
              />
            </svg>
            <span class="tb-qr__badge">锅巴</span>
          </div>
          <p class="tb-login-card__qr-tip">打开锅巴APP—点击左上角扫一扫</p>
          <button type="button" class="tb-login-card__qr-help" @click="showToast('打开锅巴APP，点击左上角扫一扫即可登录（本地演示）')">
            怎么扫码登录？
          </button>
        </div>

        <div class="tb-login-card__divider" aria-hidden="true" />

        <div class="tb-login-card__panel">
          <div class="tb-login-card__tabs" role="tablist" aria-label="登录方式">
            <button
              type="button"
              class="tb-login-card__tab"
              :class="{ 'tb-login-card__tab--active': method === 'password' }"
              role="tab"
              :aria-selected="method === 'password'"
              @click="method = 'password'"
            >
              密码登录
            </button>
            <button
              type="button"
              class="tb-login-card__tab"
              :class="{ 'tb-login-card__tab--active': method === 'sms' }"
              role="tab"
              :aria-selected="method === 'sms'"
              @click="method = 'sms'"
            >
              短信登录
            </button>
            <button type="button" class="tb-login-card__enterprise" @click="showToast('企业采购需接入真实企业账号（本地演示）')">
              锅巴企业购登录 ›
            </button>
          </div>

          <AuthForm :method="method" @submit="onSubmit" @demo-login="onDemoLogin" />
        </div>
      </section>

      <div class="tb-login-page__demo">
        <button type="button" class="tb-login-page__demo-btn" @click="onDemoLogin">
          本地演示登录（mock）
        </button>
        <span>后端未就绪，可一键注入本地会话体验下单与订单流程</span>
      </div>
    </div>

    <div v-if="toast" class="tb-login-page__toast" role="status">{{ toast }}</div>
  </main>
</template>

<script setup lang="ts">
import { computed, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useUserStore } from '@/stores/user'
import { redirectAfterLogin } from '@/utils/guard'
import AuthForm from '@/components/business/AuthForm.vue'

/** P-05 登录/注册：淘宝风格扫码 + 密码/短信登录卡片。
 * BFF 503，提交与演示登录统一写 mock 会话（user store 的 mockSignInDemo），
 * 不调用真实接口阻塞页面；登录成功后走 redirectAfterLogin 回跳。 */
const route = useRoute()
const router = useRouter()
const userStore = useUserStore()
const method = ref<'password' | 'sms'>('password')
const toast = ref('')
let toastTimer: ReturnType<typeof setTimeout> | undefined

const qrCells = computed(() => {
  const cells: Array<{ x: number; y: number }> = []
  const inFinder = (x: number, y: number): boolean =>
    (x < 7 && y < 7) || (x >= 14 && y < 7) || (x < 7 && y >= 14)
  for (let y = 0; y < 21; y += 1) {
    for (let x = 0; x < 21; x += 1) {
      if (inFinder(x, y)) continue
      if (x >= 8 && x <= 12 && y >= 8 && y <= 12) continue
      if ((x * 7 + y * 13 + x * y + (x ^ y)) % 3 === 0) cells.push({ x, y })
    }
  }
  return cells
})

function showToast(message: string): void {
  toast.value = message
  if (toastTimer) clearTimeout(toastTimer)
  toastTimer = setTimeout(() => { toast.value = '' }, 2200)
}

function onLoginSuccess(): void {
  redirectAfterLogin(router, route.query.redirect)
}

function onSubmit(payload: { mode: 'login' | 'register'; phone: string; password: string }): void {
  userStore.mockSignInDemo()
  showToast(payload.mode === 'register' ? '注册成功（本地 mock）' : '登录成功（本地 mock）')
  setTimeout(onLoginSuccess, 400)
}

function onDemoLogin(): void {
  userStore.mockSignInDemo()
  showToast('已注入本地 mock 会话（非真实认证）')
  setTimeout(onLoginSuccess, 400)
}

defineExpose({ onLoginSuccess })
</script>

<style scoped lang="scss">
.tb-login-page {
  min-height: calc(100vh - 32px);
  padding-bottom: 48px;
  background: #f5f5f5;
  color: #333;

  &__inner {
    max-width: 1200px;
    margin: 0 auto;
    padding: 0 16px;
  }
}

.tb-login-logo {
  display: inline-flex;
  flex-direction: column;
  align-items: flex-start;
  margin-top: 24px;
  text-decoration: none;

  &__cn {
    color: #e8552d;
    font-size: 28px;
    font-weight: 800;
    line-height: 1.1;
    letter-spacing: 1px;
  }

  &__en {
    margin-top: 3px;
    color: #e8552d;
    font-size: 12px;
    font-weight: 700;
    letter-spacing: 1.5px;
  }
}

.tb-login-card {
  display: grid;
  grid-template-columns: minmax(0, 1fr) 1px minmax(0, 1fr);
  max-width: 760px;
  margin: 56px auto 0;
  padding: 40px 0 52px;
  border-radius: 10px;
  background: #fff;
  box-shadow: 0 8px 28px rgba(0, 0, 0, 0.05);

  &__qr {
    display: flex;
    flex-direction: column;
    align-items: center;
    justify-content: center;
    padding: 0 24px;
    text-align: center;
  }

  &__qr-title {
    margin: 0 0 26px;
    font-size: 16px;
    font-weight: 600;
    color: #333;
  }

  &__qr-tip {
    margin: 18px 0 0;
    color: #999;
    font-size: 11px;
  }

  &__qr-help {
    margin-top: 42px;
    padding: 0;
    border: 0;
    background: transparent;
    color: #999;
    font-size: 12px;
    cursor: pointer;

    &:hover {
      color: #e8552d;
    }
  }

  &__divider {
    background: #f0f0f0;
  }

  &__panel {
    padding: 0 40px;
  }

  &__tabs {
    display: flex;
    align-items: center;
    gap: 22px;
    padding-top: 10px;
  }

  &__tab {
    position: relative;
    padding: 0 0 10px;
    border: 0;
    background: transparent;
    color: #333;
    font-size: 16px;
    font-weight: 600;
    cursor: pointer;

    &--active {
      color: #ff5000;
    }

    &--active::after {
      position: absolute;
      right: 0;
      bottom: 0;
      left: 0;
      height: 2px;
      background: #ff5000;
      content: '';
    }
  }

  &__enterprise {
    margin-left: auto;
    padding: 0 0 10px;
    border: 0;
    background: transparent;
    color: #666;
    font-size: 11px;
    cursor: pointer;

    &:hover {
      color: #e8552d;
    }
  }
}

.tb-qr {
  position: relative;
  display: flex;
  align-items: center;
  justify-content: center;
  width: 176px;
  height: 176px;
  padding: 8px;
  border: 1px solid #e8e8e8;
  background: #fff;

  &__svg {
    width: 100%;
    height: 100%;
    shape-rendering: crispEdges;
  }

  &__badge {
    position: absolute;
    display: flex;
    align-items: center;
    justify-content: center;
    width: 36px;
    height: 36px;
    border: 2px solid #fff;
    border-radius: 8px;
    background: #ff5000;
    color: #fff;
    font-size: 11px;
    font-weight: 700;
  }
}

.tb-login-page__demo {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 8px;
  margin-top: 20px;
  color: #9ca3af;
  font-size: 12px;
}

.tb-login-page__demo-btn {
  padding: 6px 16px;
  border: 1px solid #f5c9b8;
  border-radius: 16px;
  background: #fff5f1;
  color: #e8552d;
  font-size: 12px;
  cursor: pointer;

  &:hover {
    background: #ffe9e0;
  }
}

.tb-login-page__toast {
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

@media (max-width: 720px) {
  .tb-login-card {
    grid-template-columns: minmax(0, 1fr);
    margin-top: 32px;
    padding: 28px 0;

    &__qr {
      padding-bottom: 28px;
    }

    &__qr-help {
      margin-top: 16px;
    }

    &__divider {
      height: 1px;
    }

    &__panel {
      padding: 24px 24px 0;
    }
  }
}
</style>
