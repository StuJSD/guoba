<script setup lang="ts">
import { useRoute, useRouter } from 'vue-router'
import { redirectAfterLogin } from '@/utils/guard'

// P-05 登录/注册占位：回跳入口保留，表单与业务实现不在本轮范围。
const route = useRoute()
const router = useRouter()

function onLoginSuccess(): void {
  redirectAfterLogin(router, route.query.redirect)
}

defineExpose({ onLoginSuccess })
</script>

<template>
  <div class="guoba-page">
    <span>P-05 登录 / 注册（占位）</span>
  </div>
</template>
