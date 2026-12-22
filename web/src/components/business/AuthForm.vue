<template>
  <form class="auth-form" novalidate @submit.prevent="onSubmit">
    <div class="auth-form__tabs" role="tablist" aria-label="登录或注册">
      <button
        type="button"
        class="auth-form__tab"
        :class="{ 'auth-form__tab--active': mode === 'login' }"
        role="tab"
        :aria-selected="mode === 'login'"
        @click="switchMode('login')"
      >
        登录
      </button>
      <button
        type="button"
        class="auth-form__tab"
        :class="{ 'auth-form__tab--active': mode === 'register' }"
        role="tab"
        :aria-selected="mode === 'register'"
        @click="switchMode('register')"
      >
        注册
      </button>
    </div>

    <div class="auth-form__field">
      <label class="auth-form__label" for="auth-phone">手机号</label>
      <input
        id="auth-phone"
        v-model="phone"
        class="auth-form__input"
        :class="{ 'auth-form__input--error': errors.phone }"
        type="tel"
        inputmode="numeric"
        maxlength="11"
        autocomplete="tel"
        placeholder="请输入 11 位手机号"
        :aria-invalid="!!errors.phone"
        @input="errors.phone = ''"
      />
      <p v-if="errors.phone" class="auth-form__error" role="alert">{{ errors.phone }}</p>
    </div>

    <div class="auth-form__field">
      <label class="auth-form__label" for="auth-password">密码</label>
      <input
        id="auth-password"
        v-model="password"
        class="auth-form__input"
        :class="{ 'auth-form__input--error': errors.password }"
        type="password"
        autocomplete="current-password"
        placeholder="6～20 位密码"
        :aria-invalid="!!errors.password"
        @input="errors.password = ''"
      />
      <p v-if="errors.password" class="auth-form__error" role="alert">{{ errors.password }}</p>
    </div>

    <div class="auth-form__field">
      <label class="auth-form__label" for="auth-captcha">验证码</label>
      <div class="auth-form__captcha-row">
        <input
          id="auth-captcha"
          v-model="captcha"
          class="auth-form__input"
          :class="{ 'auth-form__input--error': errors.captcha }"
          type="text"
          inputmode="numeric"
          maxlength="6"
          autocomplete="off"
          placeholder="请输入验证码"
          :aria-invalid="!!errors.captcha"
          @input="errors.captcha = ''"
        />
        <button type="button" class="auth-form__captcha-btn" @click="sendCaptcha">获取验证码</button>
      </div>
      <p v-if="errors.captcha" class="auth-form__error" role="alert">{{ errors.captcha }}</p>
      <p v-if="captchaHint" class="auth-form__hint" role="status">{{ captchaHint }}</p>
    </div>

    <button type="submit" class="auth-form__submit">
      {{ mode === 'login' ? '登录' : '注册并登录' }}
    </button>

    <div class="auth-form__demo">
      <p class="auth-form__demo-tip">后端未就绪，可用下方入口直接注入 mock 会话体验完整流程。</p>
      <button type="button" class="auth-form__demo-btn" @click="emit('demoLogin')">
        本地演示登录（mock）
      </button>
    </div>
  </form>
</template>

<script setup lang="ts">
import { reactive, ref } from 'vue'

/** P-05 登录/注册表单：纯展示 + 前端校验组件，提交与演示登录抛事件给页面（03-05 §6.1 / §5.2）。
 * 校验规则按 US-04 手机号密码与 §5.2 表单校验：错误挂在字段下方并标红。 */
type Mode = 'login' | 'register'

const emit = defineEmits<{
  submit: [payload: { mode: Mode; phone: string; password: string }]
  demoLogin: []
}>()

const mode = ref<Mode>('login')
const phone = ref('')
const password = ref('')
const captcha = ref('')
const errors = reactive({ phone: '', password: '', captcha: '' })
const captchaHint = ref('')

function switchMode(next: Mode): void {
  mode.value = next
  clearErrors()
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
  let firstInvalid = ''
  if (!/^1\d{10}$/.test(phone.value)) {
    errors.phone = '请输入正确的 11 位手机号'
    firstInvalid = 'phone'
  }
  if (password.value.length < 6 || password.value.length > 20) {
    errors.password = '密码长度需为 6～20 位'
    if (!firstInvalid) firstInvalid = 'password'
  }
  if (!captcha.value) {
    errors.captcha = '请输入验证码'
    if (!firstInvalid) firstInvalid = 'captcha'
  }
  if (firstInvalid) {
    const el = document.getElementById(`auth-${firstInvalid}`)
    el?.focus()
    return false
  }
  return true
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
  margin-top: 16px;
}
.auth-form__tabs {
  display: flex;
  border-bottom: 1px solid #e5e6eb;
}
.auth-form__tab {
  flex: 1 1 0;
  min-height: 44px;
  border: 0;
  border-bottom: 2px solid transparent;
  background: transparent;
  color: #6b7280;
  font-size: 14px;
  cursor: pointer;
}
.auth-form__tab--active {
  border-bottom-color: #e8552d;
  color: #e8552d;
  font-weight: 600;
}
.auth-form__field {
  display: flex;
  flex-direction: column;
  gap: 6px;
}
.auth-form__label {
  font-size: 12px;
  color: #6b7280;
}
.auth-form__input {
  width: 100%;
  height: 44px;
  padding: 0 12px;
  border: 1px solid #e5e6eb;
  border-radius: 8px;
  background: #fff;
  color: #1f2329;
  font-size: 14px;
}
.auth-form__input:focus {
  border-color: #e8552d;
  outline: none;
}
.auth-form__input--error {
  border-color: #d93026;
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
  gap: 8px;
}
.auth-form__captcha-row .auth-form__input {
  flex: 1 1 auto;
  min-width: 0;
}
.auth-form__captcha-btn {
  flex: 0 0 auto;
  min-width: 104px;
  min-height: 44px;
  padding: 0 12px;
  border: 1px solid #e8552d;
  border-radius: 8px;
  background: #fff;
  color: #e8552d;
  font-size: 12px;
  cursor: pointer;
}
.auth-form__submit {
  min-height: 44px;
  border: 0;
  border-radius: 8px;
  background: #e8552d;
  color: #fff;
  font-size: 14px;
  font-weight: 600;
  cursor: pointer;
}
.auth-form__submit:hover {
  background: #c8431f;
}
.auth-form__demo {
  display: flex;
  flex-direction: column;
  gap: 8px;
  margin-top: 4px;
  padding: 16px;
  border: 1px dashed #e8552d;
  border-radius: 12px;
  background: #fff5f1;
}
.auth-form__demo-tip {
  margin: 0;
  font-size: 12px;
  line-height: 1.5;
  color: #b26a00;
}
.auth-form__demo-btn {
  min-height: 44px;
  border: 0;
  border-radius: 8px;
  background: #e8552d;
  color: #fff;
  font-size: 14px;
  font-weight: 600;
  cursor: pointer;
}
.auth-form__demo-btn:hover {
  background: #c8431f;
}
</style>
