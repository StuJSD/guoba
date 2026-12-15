import { createSSRApp } from 'vue'
import { createPinia } from 'pinia'
import App from './App.vue'
import './styles/index.scss'
import { setGuestCartMergeHook } from '@/api/request'
import { useCartStore } from '@/stores/cart'

export function createApp() {
  const app = createSSRApp(App)
  const pinia = createPinia()
  app.use(pinia)
  // 登录成功后由请求层触发游客购物车合并（03-04 §5.3）
  setGuestCartMergeHook(() => useCartStore().mergeGuestCart())
  return { app }
}
