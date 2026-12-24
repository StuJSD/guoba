<template>
  <form class="auth-form" novalidate @submit.prevent="onSubmit">
    <div v-if="mode === 'register'" class="auth-form__mode-tip">
      注册新账号 <button type="button" class="auth-form__back-login" @click="switchMode('login')">返回登录</button>
    </div>

    <div class="auth-form__field" :class="{ 'auth-form__field--error': errors.phone }">
      <label class="auth-form__sr-only" for="auth-phone">账号名/邮箱/手机号</label>
      <input
        id="auth-phone"
        v-model="phone"
        class="auth-form__input"
        type="text"
        autocomplete="username"
        placeholder="账号名/邮箱/手机号"
        :aria-invalid="!!errors.phone"
        @input="errors.phone = ''"
      />
      <p v-if="errors.phone" class="auth-form__error" role="alert">{{ errors.phone }}</p>
    </div>

    <div v-if="method === 'password' || mode === 'register'" class="auth-form__field" :class="{ 'auth-form__field--error': errors.password }">
      <label class="auth-form__sr-only" for="auth-password">请输入登录密码</label>
      <input
        id="auth-password"
        v-model="password"
        class="auth-form__input"
        type="password"
        :autocomplete="mode === 'register' ? 'new-password' : 'current-password'"
        placeholder="请输入登录密码"
        :aria-invalid="!!errors.password"
        @input="errors.password = ''"
      />
      <button
        v-if="mode === 'login'"
        type="button"
        class="auth-form__forgot"
        @click="hint = '忘记密码：请在锅巴APP中通过手机号找回（本地演示）'"
      >
        忘记密码
      </button>
      <p v-if="errors.password" class="auth-form__error" role="alert">{{ errors.password }}</p>
    </div>

    <div v-if="method === 'sms' || mode === 'register'" class="auth-form__field" :class="{ 'auth-form__field--error': errors.captcha }">
      <label class="auth-form__sr-only" for="auth-captcha">验证码</label>
      <div class="auth-form__captcha-row">
        <input
          id="auth-captcha"
          v-model="captcha"
          class="auth-form__input"
          type="text"
          inputmode="numeric"
          maxlength="6"
          autocomplete="off"
          :placeholder="mode === 'register' ? '请输入验证码' : '请输入短信验证码'"
          :aria-invalid="!!errors.captcha"
          @input="errors.captcha = ''"
        />
        <button type="button" class="auth-form__captcha-btn" @click="sendCaptcha">获取验证码</button>
      </div>
      <p v-if="errors.captcha" class="auth-form__error" role="alert">{{ errors.captcha }}</p>
      <p v-if="captchaHint" class="auth-form__hint" role="status">{{ captchaHint }}</p>
    </div>

    <button type="submit" class="auth-form__submit">
      {{ mode === 'register' ? '注册并登录' : '登 录' }}
    </button>

    <div class="auth-form__extra">
      <div class="auth-form__thirdparty">
        <button
          type="button"
          class="auth-form__third-btn auth-form__third-btn--alipay"
          aria-label="支付宝登录"
          @click="onThirdParty('支付宝')"
        >
          支
        </button>
        <button
          type="button"
          class="auth-form__third-btn auth-form__third-btn--wechat"
          aria-label="微信登录"
          @click="onThirdParty('微信')"
        >
          微
        </button>
        <button type="button" class="auth-form__extra-link" @click="hint = '请在锅巴APP中找回账号（本地演示）'">忘记账号</button>
        <span class="auth-form__extra-sep">|</span>
        <button type="button" class="auth-form__extra-link" @click="switchMode('register')">免费注册</button>
      </div>

      <label class="auth-form__agreement">
        <input v-model="agreed" type="checkbox" />
        <span>
          已阅读并同意以下协议：<a href="javascript:void(0)" @click.prevent>锅巴平台服务协议</a>、<a href="javascript:void(0)" @click.prevent>隐私政策</a>、<a href="javascript:void(0)" @click.prevent>法律声明</a>、<a href="javascript:void(0)" @click.prevent>支付宝及客户服务协议</a>
        </span>
      </label>
      <p v-if="hint" class="auth-form__hint" role="status">{{ hint }}</p>
    </div>
  </form>
</template>

<script setup lang="ts">
import { reactive, ref, watch } from 'vue'

/** P-05 登录/注册表单：淘宝风格卡片内表单，支持密码/短信登录与注册，提交与演示登录抛事件给页面。 */
type Mode = 'login' | 'register'

const props = withDefaults(defineProps<{ method?: 'password' | 'sms' }>(), { method: 'password' })
const emit = defineEmits<{
  submit: [payload: { mode: Mode; phone: string; password: string }]
  demoLogin: []
}>()

const mode = ref<Mode>('login')
const phone = ref('')
const password = ref('')
const captcha = ref('')
const agreed = ref(true)
const errors = reactive({ phone: '', password: '', captcha: '' })
const captchaHint = ref('')
const hint = ref('')

watch(() => props.method, () => {
  clearErrors()
  hint.value = ''
})

function switchMode(next: Mode): void {
  mode.value = next
  clearErrors()
  hint.value = ''
}

function clearErrors(): void {
  errors.phone = ''
  errors.password = ''
  errors.captcha = ''
}

/** 演示验证码（本地 mock，非真实短信），仅用于表单完整演示。 */
function sendCaptcha(): void {
  if (!/^1\d{10}$/.test(phone.value)) {
    errors.phone = '请输入正确的 11 位手机号'
    return
  }
  captcha.value = '123456'
  captchaHint.value = '演示验证码：123456（本地 mock，非真实短信）'
}

function validate(): boolean {
  clearErrors()
  hint.value = ''
  let firstInvalid = ''
  if (!/^1\d{10}$/.test(phone.value)) {
    errors.phone = '请输入正确的 11 位手机号'
    firstInvalid = 'phone'
  }
  if ((props.method === 'password' || mode.value === 'register') && (password.value.length < 6 || password.value.length > 20)) {
    errors.password = '密码长度需为 6～20 位'
    if (!firstInvalid) firstInvalid = 'password'
  }
  if ((props.method === 'sms' || mode.value === 'register') && !captcha.value) {
    errors.captcha = '请输入验证码'
    if (!firstInvalid) firstInvalid = 'captcha'
  }
  if (firstInvalid) {
    const el = document.getElementById(`auth-${firstInvalid}`)
    el?.focus()
    return false
  }
  if (!agreed.value) {
    hint.value = '请先阅读并同意相关协议'
    return false
  }
  return true
}

function onThirdParty(name: string): void {
  hint.value = `${name}快捷登录需接入真实授权，当前为本地演示`
}

function onSubmit(): void {
  if (!validate()) return
  emit('submit', { mode: mode.value, phone: phone.value, password: password.value })
}
</script>

<style scoped lang="scss">
.auth-form {
  display: flex;
  flex-direction: column;
  gap: 16px;
  margin-top: 18px;
}

.auth-form__sr-only {
  position: absolute;
  width: 1px;
  height: 1px;
  overflow: hidden;
  clip: rect(0, 0, 0, 0);
  white-space: nowrap;
}

.auth-form__mode-tip {
  display: flex;
  align-items: center;
  gap: 8px;
  color: #6b7280;
  font-size: 13px;
}

.auth-form__back-login {
  padding: 0;
  border: 0;
  background: transparent;
  color: #e8552d;
  font-size: 13px;
  cursor: pointer;
}

.auth-form__field {
  position: relative;
  display: flex;
  flex-direction: column;
  gap: 4px;

  &--error .auth-form__input {
    border-color: #d93026;
    background: #fff6f5;
  }
}

.auth-form__input {
  width: 100%;
  height: 44px;
  padding: 0 14px;
  border: 1px solid #e8e8e8;
  border-radius: 4px;
  background: #f7f8fa;
  color: #1f2329;
  font-size: 14px;
  transition: border-color 0.15s, background 0.15s;

  &::placeholder {
    color: #9ca3af;
  }

  &:focus {
    border-color: #e8552d;
    background: #fff;
    outline: none;
  }
}

.auth-form__forgot {
  position: absolute;
  top: 13px;
  right: 14px;
  padding: 0;
  border: 0;
  background: transparent;
  color: #6b7280;
  font-size: 12px;
  cursor: pointer;

  &:hover {
    color: #e8552d;
  }
}

.auth-form__error {
  margin: 0;
  font-size: 12px;
  color: #d93026;
}

.auth-form__hint {
  margin: 0;
  font-size: 12px;
  color: #b26a00;
}

.auth-form__captcha-row {
  display: flex;
  gap: 10px;

  .auth-form__input {
    flex: 1 1 auto;
    min-width: 0;
  }
}

.auth-form__captcha-btn {
  flex: 0 0 auto;
  min-width: 112px;
  border: 1px solid #f5c9b8;
  border-radius: 4px;
  background: #fff5f1;
  color: #e8552d;
  font-size: 13px;
  cursor: pointer;

  &:hover {
    background: #ffe9e0;
  }
}

.auth-form__submit {
  height: 44px;
  border: 0;
  border-radius: 4px;
  background: #ff5000;
  color: #fff;
  font-size: 16px;
  font-weight: 700;
  letter-spacing: 4px;
  cursor: pointer;

  &:hover {
    background: #e8552d;
  }
}

.auth-form__extra {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.auth-form__thirdparty {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 12px;
}

.auth-form__third-btn {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 22px;
  height: 22px;
  border: 0;
  border-radius: 50%;
  color: #fff;
  font-size: 11px;
  font-weight: 700;
  cursor: pointer;

  &--alipay {
    background: #1677ff;
  }

  &--wechat {
    background: #07c160;
  }
}

.auth-form__extra-link {
  padding: 0;
  border: 0;
  background: transparent;
  color: #6b7280;
  font-size: 12px;
  cursor: pointer;

  &:hover {
    color: #e8552d;
  }
}

.auth-form__extra-sep {
  color: #d9d9d9;
}

.auth-form__agreement {
  display: flex;
  align-items: flex-start;
  gap: 6px;
  color: #9ca3af;
  font-size: 11px;
  line-height: 1.6;
  cursor: pointer;

  input {
    margin-top: 2px;
    accent-color: #ff5000;
  }

  a {
    color: #e8552d;
    text-decoration: none;

    &:hover {
      text-decoration: underline;
    }
  }
}
</style>
