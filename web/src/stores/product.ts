import { defineStore } from 'pinia'
import { ref } from 'vue'
import { fetchProductDetail, type ProductDetail } from '@/api/product'
import { findMockDetail } from '@/mock/products'

/** product：SPU 详情、SKU 展示值、当前选中 SKU（03-04 §6.2）。 */
export const useProductStore = defineStore('product', () => {
  const detail = ref<ProductDetail | null>(null)
  const selectedSkuId = ref<string | null>(null)
  const loading = ref(false)

  async function loadDetail(spuId: string): Promise<void> {
    loading.value = true
    try {
      detail.value = await fetchProductDetail(spuId)
      selectedSkuId.value = null
    } finally {
      loading.value = false
    }
  }

  /**
   * mock 详情（03-04 §7 联调前占位）：BFF 实测 503，detail 改由本地 MOCK_DETAILS 填充。
   * 只写 INF-06 契约字段；规格名/图片等展示扩展由页面从 mock 读取。
   * 默认选中第一个可售 SKU，零库存 SKU 不默认选中（US-03）。真实接口方法 loadDetail 保持不变。
   */
  function loadMockDetail(spuId: string): void {
    const mock = findMockDetail(spuId)
    if (!mock) {
      detail.value = null
      selectedSkuId.value = null
      return
    }
    detail.value = {
      spuId: mock.spuId,
      title: mock.title,
      displayPrice: mock.displayPrice,
      skus: mock.skus.map(({ skuId, specs, price, available, onSale }) => ({
        skuId,
        specs,
        price,
        available,
        onSale,
      })),
    }
    const firstAvailable = mock.skus.find((sku) => sku.onSale && sku.available > 0)
    selectedSkuId.value = firstAvailable?.skuId ?? mock.skus[0]?.skuId ?? null
  }

  function selectSku(skuId: string | null): void {
    selectedSkuId.value = skuId
  }

  function reset(): void {
    detail.value = null
    selectedSkuId.value = null
  }

  return { detail, selectedSkuId, loading, loadDetail, loadMockDetail, selectSku, reset }
})
