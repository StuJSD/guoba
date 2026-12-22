import { defineStore } from 'pinia'
import { computed, ref } from 'vue'
import { fetchProducts, type ProductItem, type ProductQuery } from '@/api/product'
import type { PageResult } from '@/types'
import { MOCK_PRODUCTS } from '@/mock/products'

/** search：关键词、分类筛选、分页、列表与空态标记（03-04 §6.2）。 */
export const useSearchStore = defineStore('search', () => {
  const keyword = ref('')
  const categoryId = ref<string | null>(null)
  const pageNum = ref(1)
  const pageSize = ref(20)
  const list = ref<ProductItem[]>([])
  const total = ref(0)
  const loading = ref(false)
  const empty = computed(() => !loading.value && list.value.length === 0)

  function setKeyword(value: string): void {
    keyword.value = value
    pageNum.value = 1
  }

  function setCategory(value: string | null): void {
    categoryId.value = value
    pageNum.value = 1
  }

  function buildQuery(): ProductQuery {
    return {
      keyword: keyword.value || undefined,
      categoryId: categoryId.value ?? undefined,
      pageNum: pageNum.value,
      pageSize: pageSize.value,
    }
  }

  async function search(resetPage = true): Promise<void> {
    if (resetPage) pageNum.value = 1
    loading.value = true
    try {
      const result: PageResult<ProductItem> = await fetchProducts(buildQuery())
      list.value = result.list ?? []
      total.value = result.total ?? 0
    } finally {
      loading.value = false
    }
  }

  async function loadMore(): Promise<void> {
    pageNum.value += 1
    loading.value = true
    try {
      const result: PageResult<ProductItem> = await fetchProducts(buildQuery())
      list.value = [...list.value, ...(result.list ?? [])]
      total.value = result.total ?? 0
    } finally {
      loading.value = false
    }
  }

  /**
   * mock 搜索（03-04 §7 联调前占位）：BFF 实测 503，列表改由本地 MOCK_PRODUCTS 渲染。
   * 关键词模糊匹配 + categoryId 过滤（一级分类用前缀匹配覆盖二级）+ 本地分页；
   * 零结果走 EmptyState，不调用真实接口。真实接口方法 search / loadMore 保持不变。
   */
  function searchMock(): void {
    const kw = keyword.value.trim().toLowerCase()
    const filtered = MOCK_PRODUCTS.filter((item) => {
      const categoryMatch =
        !categoryId.value ||
        item.categoryId === categoryId.value ||
        item.categoryId.startsWith(categoryId.value)
      const keywordMatch = !kw || item.title.toLowerCase().includes(kw)
      return categoryMatch && keywordMatch
    })
    total.value = filtered.length
    const start = (pageNum.value - 1) * pageSize.value
    list.value = filtered.slice(start, start + pageSize.value)
  }

  function reset(): void {
    keyword.value = ''
    categoryId.value = null
    pageNum.value = 1
    list.value = []
    total.value = 0
  }

  return {
    keyword,
    categoryId,
    pageNum,
    pageSize,
    list,
    total,
    loading,
    empty,
    setKeyword,
    setCategory,
    search,
    loadMore,
    searchMock,
    reset,
  }
})
