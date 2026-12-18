import { createApp } from 'vue'
import { createPinia } from 'pinia'
import App from './App.vue'
import router from './router'
import { installRouterGuard } from './router/guard'
import { installHttpClient } from './api/request'
import { buildLoginUrl, currentRoute, isLoginRoute } from './utils/guard'
import { createIdempotencyKey } from './utils/idempotency'
import { useUserStore } from './stores/user'
import './styles/index.scss'

const app = createApp(App)
const pinia = createPinia()

app.use(pinia)
installRouterGuard(router)
app.use(router)

// HTTP 客户端的依赖在应用层注入；api 层不直接依赖 store / router。
installHttpClient({
  baseURL: import.meta.env.VITE_API_BASE || '/api',
  getToken: () => useUserStore().token,
  createIdempotencyKey: () => createIdempotencyKey('http'),
  onUnauthorized: (_error, config) => {
    if (config.skipAuth || isLoginRoute(currentRoute())) return
    useUserStore().clearSession()
    return router.replace(buildLoginUrl(currentRoute()))
  },
})

app.mount('#app')
