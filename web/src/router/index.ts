import { createRouter, createWebHistory, type RouteRecordRaw } from 'vue-router'

/** 03-04 §4：P-01～P-09，路径带前导 /；tabBar 四项由 App.vue + TabBar.vue 表达。 */
const routes: RouteRecordRaw[] = [
  {
    path: '/pages/index/index',
    name: 'P-01',
    component: () => import('@/pages/index/index.vue'),
    meta: { title: '首页', tabBar: true },
  },
  {
    path: '/pages/category/list',
    name: 'P-02',
    component: () => import('@/pages/category/list.vue'),
    meta: { title: '分类 / 搜索列表', tabBar: true },
  },
  {
    path: '/pages/product/detail',
    name: 'P-03',
    component: () => import('@/pages/product/detail.vue'),
    meta: { title: '商品详情' },
  },
  {
    path: '/pages/cart/index',
    name: 'P-04',
    component: () => import('@/pages/cart/index.vue'),
    meta: { title: '购物车', tabBar: true },
  },
  {
    path: '/pages/auth/login',
    name: 'P-05',
    component: () => import('@/pages/auth/login.vue'),
    meta: { title: '登录 / 注册' },
  },
  {
    path: '/pages/order/confirm',
    name: 'P-06',
    component: () => import('@/pages/order/confirm.vue'),
    meta: { title: '订单确认', requiresAuth: true },
  },
  {
    path: '/pages/order/result',
    name: 'P-07',
    component: () => import('@/pages/order/result.vue'),
    meta: { title: '订单提交结果' },
  },
  {
    path: '/pages/order/list',
    name: 'P-08',
    component: () => import('@/pages/order/list.vue'),
    meta: { title: '订单列表', requiresAuth: true },
  },
  {
    path: '/pages/user/profile',
    name: 'P-09',
    component: () => import('@/pages/user/profile.vue'),
    meta: { title: '个人中心', tabBar: true, requiresAuth: true },
  },
  { path: '/', redirect: '/pages/index/index' },
  { path: '/:pathMatch(.*)*', redirect: '/pages/index/index' },
]

const router = createRouter({
  history: createWebHistory(import.meta.env.BASE_URL),
  routes,
})

export { routes }
export default router
