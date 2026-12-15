import { createApp } from 'vue'
import { createPinia } from 'pinia'
import App from './App.vue'
import router from './router'
import { installRouterGuard } from './router/guard'
import { setGuestCartMergeHook, setSessionExpiredRedirect } from './api/request'
import { useCartStore } from './stores/cart'
import './styles/index.scss'

const app = createApp(App)
const pinia = createPinia()

app.use(pinia)
installRouterGuard(router)

// 登录成功后合并游客购物车（03-04 §5.3）；合并失败由 cart store 保留本地副本。
setGuestCartMergeHook(() => useCartStore().mergeGuestCart())
// 401 / 40101 会话失效时用 router.replace 跳 P-05，避免 api 层依赖 router 实例。
setSessionExpiredRedirect((url) => router.replace(url))

app.use(router)
app.mount('#app')
