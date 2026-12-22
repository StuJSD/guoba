<template>
  <main class="home-page guoba-page">
    <AppHeader @search="goSearch" />
    <section class="home-section" aria-labelledby="home-category-title">
      <h2 id="home-category-title" class="home-section__title">逛分类</h2>
      <CategoryNav :categories="categories" @select="goCategory" />
    </section>
    <section class="home-section" aria-labelledby="home-recommend-title">
      <h2 id="home-recommend-title" class="home-section__title">为你推荐</h2>
      <div v-if="hasError" class="home-error" role="alert">
        <p class="home-error__message">{{ errorMessage || '加载失败，请重试' }}</p>
        <p v-if="errorTraceId" class="home-error__trace">traceId：{{ errorTraceId }}</p>
        <div class="home-error__actions">
          <button type="button" class="home-error__retry" @click="loadHome">重试</button>
          <button type="button" class="home-error__back" @click="goBack">返回</button>
        </div>
      </div>
      <ul v-if="loading" class="home-product-list" aria-label="推荐商品加载中">
        <li v-for="n in 4" :key="n" class="home-skeleton" aria-hidden="true">
          <span class="home-skeleton__media"></span>
          <span class="home-skeleton__line"></span>
          <span class="home-skeleton__line home-skeleton__line--short"></span>
        </li>
      </ul>
      <ul v-else-if="recommendItems.length" class="home-product-list">
        <ProductCard v-for="item in recommendItems" :key="item.spuId" :item="item" @open="goProduct" />
      </ul>
      <div v-else class="home-empty" role="status">
        <p class="home-empty__title">暂无推荐商品</p>
        <p class="home-empty__desc">换个分类看看，也许有你喜欢的</p>
        <button type="button" class="home-empty__action" @click="goFirstCategory">去逛分类</button>
      </div>
    </section>
  </main>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { fetchHome } from '@/api/product'
import type { HomeCategoryNode, HomeRecommendItem } from '@/types'
import AppHeader from '@/components/business/AppHeader.vue'
import CategoryNav from '@/components/business/CategoryNav.vue'
import ProductCard from '@/components/business/ProductCard.vue'

/** P-01 首页：前端先着，用本地 mock 渲染真实首页内容。
 * INF-04 的 categories 树节点结构与 recommendSpuIds 元素类型尚未定稿，
 * 以下 mock 仅结构自洽，不代表后端返回，也不宣称已联调真实后端；
 * 待 03-03 定稿后再把数据源替换为 fetchHome 的真实出参。 */
/** 一级/二级分类树：categoryId 为展示占位（Long ID 按十进制字符串，03-03 §2.7）。 */
const MOCK_CATEGORIES: HomeCategoryNode[] = [
  {
    categoryId: '1001',
    name: '零食',
    children: [
      { categoryId: '100101', name: '锅巴' },
      { categoryId: '100102', name: '薯片' },
      { categoryId: '100103', name: '辣条' },
    ],
  },
  {
    categoryId: '1002',
    name: '坚果炒货',
    children: [
      { categoryId: '100201', name: '瓜子' },
      { categoryId: '100202', name: '每日坚果' },
    ],
  },
  {
    categoryId: '1003',
    name: '饮料冲调',
    children: [
      { categoryId: '100301', name: '茶饮' },
      { categoryId: '100302', name: '咖啡' },
    ],
  },
  {
    categoryId: '1004',
    name: '粮油调味',
    children: [
      { categoryId: '100401', name: '食用油' },
      { categoryId: '100402', name: '调味品' },
    ],
  },
]
/** 字段取自 INF-05 list[]（03-03 §4.2）；spuId 顺序对应 INF-04 recommendSpuIds 的占位。
 * mock 图片路径来自对象存储读链路（bucket guoba-images，路径规范 03-02 §7.4），
 * 经 Nginx /img/ 同源反代读取，非 INF-04 接口返回；换环境只需保证 /img 前缀可达。 */
const MOCK_RECOMMEND_PRODUCTS: HomeRecommendItem[] = [
  {
    spuId: '2001',
    title: '锅巴原味 108g',
    displayPrice: '9.90',
    imageUrl: '/img/1/sku/2001/main.jpg',
  },
  {
    spuId: '2002',
    title: '锅巴麻辣味 108g',
    displayPrice: '12.90',
    imageUrl: '/img/1/sku/2002/main.jpg',
  },
  { spuId: '2003', title: '香脆薯片 100g', displayPrice: '8.90', imageUrl: '/img/1/sku/2003/main.webp' },
  {
    spuId: '2004',
    title: '每日坚果 30g×7',
    displayPrice: '39.90',
    imageUrl: '/img/1/sku/2004/main.webp',
  },
]
const router = useRouter()
const loading = ref(true)
const hasError = ref(false)
const errorMessage = ref('')
const errorTraceId = ref('')
const categories = ref<HomeCategoryNode[]>([])
const recommendItems = ref<HomeRecommendItem[]>([])

/** 03-05 §5.2：错误态展示 traceId（若响应返回）；ApiError 与普通 Error 均安全取值。 */
function extractTraceId(error: unknown): string {
  if (error && typeof error === 'object' && typeof (error as { traceId?: unknown }).traceId === 'string') {
    return (error as { traceId: string }).traceId
  }
  return ''
}

async function loadHome(): Promise<void> {
  loading.value = true
  hasError.value = false
  errorMessage.value = ''
  errorTraceId.value = ''
  try {
    // 保留 INF-04 调用；字段未定稿，暂不解析其返回值作为渲染源。
    await fetchHome()
  } catch (error) {
    hasError.value = true
    errorMessage.value = error instanceof Error ? error.message : String(error)
    errorTraceId.value = extractTraceId(error)
  } finally {
    // mock 占位与接口状态无关：接口未就绪时首页四类元素仍可见。
    categories.value = MOCK_CATEGORIES
    recommendItems.value = MOCK_RECOMMEND_PRODUCTS
    loading.value = false
  }
}
onMounted(loadHome)
/** 03-04 §4：P-02 带 categoryId / keyword，P-03 带 spuId；query 参数名与路由表一致。 */
function goCategory(categoryId: string): void {
  router.push({ name: 'P-02', query: { categoryId } })
}
function goSearch(keyword: string): void {
  router.push({ name: 'P-02', query: { keyword } })
}
function goProduct(spuId: string): void {
  router.push({ name: 'P-03', query: { spuId } })
}
function goFirstCategory(): void {
  const first = MOCK_CATEGORIES[0]
  if (first) goCategory(first.categoryId)
}
function goBack(): void {
  router.back()
}
</script>

<style scoped lang="scss">
/* 页面容器 .guoba-page 提供 1200px 居中；此处为固定 TabBar 预留底部空间。 */
.home-page {
  padding-bottom: 88px;
}
.home-section {
  margin-top: 16px;
}
.home-section__title {
  margin: 0 0 12px;
  font-size: 18px;
  line-height: 1.4;
  font-weight: 600;
  color: #1f2329;
}
/* 商品列表：Flex + 断点（03-05 §4.4/§4.5），间距按 4px 栅格。 */
.home-product-list {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
  margin: 0;
  padding: 0;
  list-style: none;
}
.home-product-list > li {
  flex: 0 0 100%;
}
@media (min-width: 768px) {
  .home-product-list > li {
    flex-basis: calc(50% - 6px);
  }
}
@media (min-width: 1024px) {
  .home-product-list > li {
    flex-basis: calc(25% - 9px);
  }
}
/* 加载态：长列表骨架屏（03-05 §5.2），动效支持减少。 */
.home-skeleton {
  padding: 16px;
  border: 1px solid #e5e6eb;
  border-radius: 12px;
  background: #fff;
}
.home-skeleton__media, .home-skeleton__line {
  display: block;
  background: linear-gradient(90deg, #f7f8fa, #e5e6eb, #f7f8fa);
  background-size: 200% 100%;
  animation: home-shimmer 1.2s ease-in-out infinite;
}
.home-skeleton__media {
  height: 96px;
  border-radius: 8px;
}
.home-skeleton__line {
  height: 14px;
  margin-top: 12px;
  border-radius: 4px;
}
.home-skeleton__line--short {
  width: 60%;
}
@keyframes home-shimmer {
  0% {
    background-position: 200% 0;
  }
  100% {
    background-position: -200% 0;
  }
}
@media (prefers-reduced-motion: reduce) {
  .home-skeleton__media, .home-skeleton__line {
    animation: none;
  }
}
/* 错误态：页内错误块 + 重试/返回 + traceId（03-05 §5.2）。 */
.home-error {
  margin-bottom: 12px;
  padding: 16px;
  border: 1px solid #d93026;
  border-radius: 12px;
  background: #fff;
}
.home-error__message {
  margin: 0;
  color: #d93026;
  font-size: 14px;
}
.home-error__trace {
  margin: 4px 0 0;
  color: #6b7280;
  font-size: 12px;
}
.home-error__actions {
  display: flex;
  gap: 12px;
  margin-top: 12px;
}
.home-error__retry, .home-error__back, .home-empty__action {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  min-height: 44px;
  padding: 0 16px;
  border-radius: 8px;
  font-size: 14px;
  cursor: pointer;
}
.home-error__retry {
  border: 0;
  background: #e8552d;
  color: #fff;
}
.home-error__back {
  border: 1px solid #e5e6eb;
  background: #fff;
  color: #1f2329;
}
/* 空态：推荐列表为空时的居中提示（03-05 §5.2）。 */
.home-empty {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 8px;
  padding: 32px 16px;
  border: 1px dashed #e5e6eb;
  border-radius: 12px;
  background: #fff;
}
.home-empty__title {
  margin: 0;
  font-size: 14px;
  font-weight: 600;
  color: #1f2329;
}
.home-empty__desc {
  margin: 0;
  font-size: 12px;
  color: #6b7280;
}
.home-empty__action {
  margin-top: 4px;
  border: 0;
  background: #e8552d;
  color: #fff;
}
</style>
