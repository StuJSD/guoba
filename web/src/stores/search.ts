import { defineStore } from 'pinia'
import { computed, ref } from 'vue'
import { fetchProducts, type ProductItem, type ProductQuery } from '@/api/product'
import type { PageResult } from '@/types'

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
    reset,
  }
})
