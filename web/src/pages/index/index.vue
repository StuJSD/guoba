<script setup lang="ts">
// P-01 首页：联调后端 GET /api/hello/world，验证前后端接口链路。
import { onMounted, ref } from 'vue'
import { request } from '@/api/request'

const greeting = ref('加载中…')
const errorMessage = ref('')

onMounted(async () => {
  try {
    // 统一响应结构 { code, message, data }；request 返回 data，即 "Hello World"。
    greeting.value = await request<string>({
      url: '/hello/world',
      method: 'GET',
      skipAuth: true,
    })
  } catch (error) {
    errorMessage.value = error instanceof Error ? error.message : String(error)
    greeting.value = '请求失败'
  }
})
</script>

<template>
  <div class="guoba-page">
    <p>P-01 首页 · 前后端接口联调</p>
    <p>hello/world 返回：{{ greeting }}</p>
    <p v-if="errorMessage" class="api-error">{{ errorMessage }}</p>
  </div>
</template>

<style scoped lang="scss">
.api-error {
  color: #c62828;
}
</style>
