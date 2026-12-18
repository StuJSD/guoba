import { defineStore } from 'pinia'
import { ref } from 'vue'
import { fetchProductDetail, type ProductDetail } from '@/api/product'

/** product：SPU 详情、SKU 展示值、当前选中 SKU（03-04 §6.2）。 */
export const useProductStore = defineStore('product', () => {
  const detail = ref<ProductDetail | null>(null)
  const selectedSkuId = ref<number | null>(null)
  const loading = ref(false)

  async function loadDetail(spuId: number | string): Promise<void> {
    loading.value = true
    try {
      detail.value = await fetchProductDetail(spuId)
      selectedSkuId.value = null
    } finally {
      loading.value = false
    }
  }

  function selectSku(skuId: number | null): void {
    selectedSkuId.value = skuId
  }

  function reset(): void {
    detail.value = null
    selectedSkuId.value = null
  }

  return { detail, selectedSkuId, loading, loadDetail, selectSku, reset }
})
