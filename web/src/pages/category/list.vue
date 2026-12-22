<template>
  <main class="guoba-page list-page">
    <h1 class="list-page__title">分类 / 搜索</h1>
    <SearchBar v-model="keywordInput" @search="onSearch" />
    <section class="list-block" aria-labelledby="list-category-title">
      <h2 id="list-category-title" class="list-block__title">逛分类</h2>
      <CategoryNav :categories="MOCK_CATEGORIES" @select="onCategory" />
    </section>
    <section class="list-block" aria-labelledby="list-products-title">
      <div class="list-block__head">
        <h2 id="list-products-title" class="list-block__title">商品列表</h2>
        <span v-if="!loading" class="list-block__count">共 {{ searchStore.total }} 件</span>
      </div>
      <div v-if="hasError" class="list-error" role="alert">
        <p class="list-error__message">{{ errorMessage || '加载失败，请重试' }}</p>
        <p v-if="errorTraceId" class="list-error__trace">traceId：{{ errorTraceId }}</p>
        <div class="list-error__actions">
          <button type="button" class="list-error__button list-error__button--primary" @click="loadList">重试</button>
          <button type="button" class="list-error__button" @click="goBack">返回</button>
        </div>
        <p class="list-error__note">当前为本地 mock 数据，上方错误仅为接口未就绪提示，不影响浏览。</p>
      </div>
      <ul v-if="loading" class="list-grid" aria-label="商品列表加载中">
        <li v-for="n in 4" :key="n" class="list-skeleton" aria-hidden="true">
          <span class="list-skeleton__media"></span>
          <span class="list-skeleton__line"></span>
          <span class="list-skeleton__line list-skeleton__line--short"></span>
        </li>
      </ul>
      <template v-else>
        <ul v-if="searchStore.list.length" class="list-grid">
          <ProductCard v-for="item in searchStore.list" :key="item.spuId" :item="item" @open="goProduct" />
        </ul>
        <EmptyState
          v-else
          title="没有找到相关商品"
          description="换个关键词或分类试试，也可以清空筛选条件查看全部商品"
          action-text="清空筛选条件"
          @action="clearFilters"
        />
      </template>
      <nav v-if="!loading && totalPages > 1" class="pagination" aria-label="分页">
        <button type="button" class="pagination__button" :disabled="searchStore.pageNum <= 1"
                @click="goPage(searchStore.pageNum - 1)"> 上一页
        </button>
        <span class="pagination__info">{{ searchStore.pageNum }} / {{ totalPages }}</span>
        <button type="button" class="pagination__button" :disabled="searchStore.pageNum >= totalPages"
                @click="goPage(searchStore.pageNum + 1)"> 下一页
        </button>
      </nav>
    </section>
  </main>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useSearchStore } from '@/stores/search'
import { MOCK_CATEGORIES } from '@/mock/products'
import CategoryNav from '@/components/business/CategoryNav.vue'
import ProductCard from '@/components/business/ProductCard.vue'
import SearchBar from '@/components/business/SearchBar.vue'
import EmptyState from '@/components/business/EmptyState.vue'

/** P-02 分类/搜索列表：BFF 实测 503，列表一律用本地 mock 渲染（03-04 §7 联调前占位）。
 * 真实接口调用仅用于演示错误态；渲染源固定为 search store 的 mock 结果，不阻塞页面。
 * 字段按 INF-05 list[]（03-03 §4.2），图片走 /img 读链路（03-02 §7.4）。 */
const route = useRoute()
const router = useRouter()
const searchStore = useSearchStore()
const PAGE_SIZE = 4
const keywordInput = ref('')
const loading = ref(true)
const hasError = ref(false)
const errorMessage = ref('')
const errorTraceId = ref('')
const totalPages = computed(() => Math.max(1, Math.ceil(searchStore.total / PAGE_SIZE)))

function extractTraceId(error: unknown): string {
  if (error && typeof error === 'object' && typeof (error as { traceId?: unknown }).traceId === 'string') {
    return (error as { traceId: string }).traceId
  }
  return ''
}

async function loadList(): Promise<void> {
  loading.value = true
  hasError.value = false
  errorMessage.value = ''
  errorTraceId.value = ''
  try {
    // 保留真实接口调用以展示 503 错误态（03-05 §5.2）；不作为渲染源。
    await searchStore.search()
  } catch (error) {
    hasError.value = true
    errorMessage.value = error instanceof Error ? error.message : String(error)
    errorTraceId.value = extractTraceId(error)
  } finally {
    searchStore.searchMock()
    loading.value = false
  }
}
onMounted(() => {
  const category = typeof route.query.categoryId === 'string' ? route.query.categoryId : null
  const keyword = typeof route.query.keyword === 'string' ? route.query.keyword : ''
  keywordInput.value = keyword
  searchStore.categoryId = category
  searchStore.keyword = keyword
  searchStore.pageNum = 1
  searchStore.pageSize = PAGE_SIZE
  void loadList()
})
function applyFilters(patch: { categoryId?: string | null; keyword?: string }): void {
  if (patch.categoryId !== undefined) searchStore.categoryId = patch.categoryId
  if (patch.keyword !== undefined) {
    searchStore.keyword = patch.keyword
    keywordInput.value = patch.keyword
  }
  searchStore.pageNum = 1
  searchStore.searchMock()
  const query: Record<string, string> = {}
  if (searchStore.categoryId) query.categoryId = searchStore.categoryId
  if (searchStore.keyword) query.keyword = searchStore.keyword
  void router.replace({ name: 'P-02', query })
}
function onSearch(keyword: string): void {
  applyFilters({ keyword })
}
function onCategory(categoryId: string): void {
  applyFilters({ categoryId })
}
function clearFilters(): void {
  applyFilters({ categoryId: null, keyword: '' })
}
function goPage(page: number): void {
  if (page < 1 || page > totalPages.value) return
  searchStore.pageNum = page
  searchStore.searchMock()
}
function goProduct(spuId: string): void {
  void router.push({ name: 'P-03', query: { spuId } })
}
function goBack(): void {
  router.back()
}
</script>

<style scoped lang="scss">
.list-page {
  padding-bottom: 88px; /* 为固定 TabBar 预留（03-05 §4.5） */
}
.list-page__title {
  margin: 16px 0 0;
  font-size: 20px;
  line-height: 1.4;
  font-weight: 600;
  color: #1f2329;
}
.list-block {
  margin-top: 16px;
}
.list-block__head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
}
.list-block__title {
  margin: 0 0 12px;
  font-size: 18px;
  line-height: 1.4;
  font-weight: 600;
  color: #1f2329;
}
.list-block__count {
  font-size: 12px;
  color: #6b7280;
}
.list-grid {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
  margin: 0;
  padding: 0;
  list-style: none;
}
.list-grid > li {
  flex: 0 0 100%;
}
@media (min-width: 768px) {
  .list-grid > li {
    flex-basis: calc(50% - 6px);
  }
}
@media (min-width: 1024px) {
  .list-grid > li {
    flex-basis: calc(25% - 9px);
  }
}
.list-skeleton {
  padding: 16px;
  border: 1px solid #e5e6eb;
  border-radius: 12px;
  background: #fff;
}
.list-skeleton__media, .list-skeleton__line {
  display: block;
  background: linear-gradient(90deg, #f7f8fa, #e5e6eb, #f7f8fa);
  background-size: 200% 100%;
  animation: list-shimmer 1.2s ease-in-out infinite;
}
.list-skeleton__media {
  height: 96px;
  border-radius: 8px;
}
.list-skeleton__line {
  height: 14px;
  margin-top: 12px;
  border-radius: 4px;
}
.list-skeleton__line--short {
  width: 60%;
}
@keyframes list-shimmer {
  0% {
    background-position: 200% 0;
  }
  100% {
    background-position: -200% 0;
  }
}
@media (prefers-reduced-motion: reduce) {
  .list-skeleton__media, .list-skeleton__line {
    animation: none;
  }
}
.list-error {
  margin-bottom: 12px;
  padding: 16px;
  border: 1px solid #d93026;
  border-radius: 12px;
  background: #fff;
}
.list-error__message {
  margin: 0;
  font-size: 14px;
  color: #d93026;
}
.list-error__trace {
  margin: 4px 0 0;
  font-size: 12px;
  color: #6b7280;
}
.list-error__note {
  margin: 8px 0 0;
  font-size: 12px;
  color: #6b7280;
}
.list-error__actions {
  display: flex;
  gap: 12px;
  margin-top: 12px;
}
.list-error__button {
  min-height: 44px;
  padding: 0 16px;
  border: 1px solid #e5e6eb;
  border-radius: 8px;
  background: #fff;
  color: #1f2329;
  font-size: 14px;
  cursor: pointer;
}
.list-error__button--primary {
  border: 0;
  background: #e8552d;
  color: #fff;
}
.pagination {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 16px;
  margin-top: 24px;
}
.pagination__button {
  min-height: 44px;
  padding: 0 16px;
  border: 1px solid #e5e6eb;
  border-radius: 8px;
  background: #fff;
  color: #1f2329;
  font-size: 14px;
  cursor: pointer;
}
.pagination__button:hover:not(:disabled) {
  border-color: #e8552d;
  color: #e8552d;
}
.pagination__button:disabled {
  color: #b8bcc4;
  cursor: not-allowed;
}
.pagination__info {
  font-size: 14px;
  color: #6b7280;
}
</style>
