<template>
  <main class="guoba-page detail-page">
    <nav class="detail-breadcrumb" aria-label="面包屑">
      <button type="button" class="detail-breadcrumb__link" @click="goList">商品列表</button>
      <span aria-hidden="true">/</span> <span>商品详情</span>
    </nav>
    <div v-if="loading" class="detail-skeleton" aria-label="商品详情加载中">
      <span class="detail-skeleton__media"></span>
      <span class="detail-skeleton__line"></span>
      <span class="detail-skeleton__line detail-skeleton__line--short"></span>
    </div>
    <div v-else-if="!mockDetail" class="detail-missing" role="alert">
      <p class="detail-missing__title">商品不存在或已下架</p>
      <p class="detail-missing__desc">换个商品看看，或返回列表重新选择</p>
      <button type="button" class="detail-back" @click="goList">返回列表</button>
    </div>
    <template v-else>
      <div v-if="hasError" class="detail-error" role="alert">
        <p class="detail-error__message">{{ errorMessage || '加载失败，请重试' }}</p>
        <p v-if="errorTraceId" class="detail-error__trace">traceId：{{ errorTraceId }}</p>
        <div class="detail-error__actions">
          <button type="button" class="detail-back" @click="loadDetail">重试</button>
          <button type="button" class="detail-back detail-back--plain" @click="goBack">返回</button>
        </div>
        <p class="detail-error__note">当前为本地 mock 数据，上方错误仅为接口未就绪提示，不影响浏览。</p>
      </div>
      <section class="detail-main">
        <div class="detail-main__media">
          <img
            v-if="displayImage && !imageFailed"
            class="detail-main__image"
            :src="displayImage"
            :alt="mockDetail.title"
            @error="imageFailed = true"
          />
          <span v-else class="detail-main__placeholder" aria-hidden="true">锅巴</span>
        </div>
        <div class="detail-main__info">
          <h1 class="detail-main__title">{{ mockDetail.title }}</h1>
          <p class="detail-main__subtitle">{{ selectedSku ? selectedSku.label : '请选择规格' }}</p>
          <div class="detail-main__price">
            <PriceText :value="displayPrice" size="large" />
          </div>
          <p class="detail-main__stock"> 可售库存：<strong>{{ selectedSku?.available ?? 0 }}</strong> 件 </p>
          <SkuSelector :skus="skus" :selected-sku-id="productStore.selectedSkuId" @select="selectSku" />
          <div class="detail-main__qty">
            <span>数量</span>
            <QtyStepper v-model="qty" :max="selectedSku?.available ?? 0" @over-limit="onOverLimit" />
          </div>
          <p v-if="!purchasable" class="detail-main__soldout">该规格已售罄，请选择其他规格</p>
          <div class="detail-main__actions">
            <button type="button" class="detail-addcart" :disabled="!purchasable" @click="addToCart"> 加入购物车
            </button>
            <button type="button" class="detail-gotocart" @click="goCart">去购物车</button>
          </div>
        </div>
      </section>
      <section class="detail-desc" aria-labelledby="detail-desc-title">
        <h2 id="detail-desc-title" class="detail-desc__title">图文详情</h2>
        <p class="detail-desc__text">{{ mockDetail.description }}</p>
        <p class="detail-desc__note">图片与文案均为本地 mock 演示数据，不代表后端返回。</p>
      </section>
    </template>
    <div v-if="toast" class="detail-toast" role="status">{{ toast }}</div>
  </main>
</template>

<script setup lang="ts">
import { computed, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useProductStore } from '@/stores/product'
import { useCartStore } from '@/stores/cart'
import { findMockDetail, type MockSku } from '@/mock/products'
import SkuSelector from '@/components/business/SkuSelector.vue'
import QtyStepper from '@/components/business/QtyStepper.vue'
import PriceText from '@/components/business/PriceText.vue'

/** P-03 商品详情：BFF 实测 503，详情一律用本地 mock 渲染（03-04 §7 联调前占位）。
 * 真实接口调用仅用于演示错误态；渲染源固定为 mock。
 * SKU 切换 / 零库存置灰 / 超库存拦截按 US-03、US-05 实现。 */
const route = useRoute()
const router = useRouter()
const productStore = useProductStore()
const cartStore = useCartStore()
const loading = ref(true)
const hasError = ref(false)
const errorMessage = ref('')
const errorTraceId = ref('')
const qty = ref(1)
const toast = ref('')
const imageFailed = ref(false)
let toastTimer: ReturnType<typeof setTimeout> | undefined
const spuId = computed(() => (typeof route.query.spuId === 'string' ? route.query.spuId : ''))
const mockDetail = computed(() => findMockDetail(spuId.value))
const skus = computed<MockSku[]>(() => mockDetail.value?.skus ?? [])
const selectedSku = computed<MockSku | null>(() => skus.value.find((sku) => sku.skuId === productStore.selectedSkuId) ?? null,)
const purchasable = computed(() => !!selectedSku.value && selectedSku.value.onSale && selectedSku.value.available > 0,)
const displayImage = computed(() => selectedSku.value?.imageUrl ?? mockDetail.value?.imageUrl ?? '')
const displayPrice = computed(() => selectedSku.value?.price ?? mockDetail.value?.displayPrice ?? '0.00')

function extractTraceId(error: unknown): string {
  if (error && typeof error === 'object' && typeof (error as { traceId?: unknown }).traceId === 'string') {
    return (error as { traceId: string }).traceId
  }
  return ''
}

async function loadDetail(): Promise<void> {
  loading.value = true
  hasError.value = false
  errorMessage.value = ''
  errorTraceId.value = ''
  imageFailed.value = false
  try {
    // 保留真实接口调用以展示 503 错误态；不作为渲染源。
    await productStore.loadDetail(spuId.value)
  } catch (error) {
    hasError.value = true
    errorMessage.value = error instanceof Error ? error.message : String(error)
    errorTraceId.value = extractTraceId(error)
  } finally {
    productStore.loadMockDetail(spuId.value)
    qty.value = 1
    loading.value = false
  }
}
onMounted(() => { void loadDetail() })
watch(
  () => productStore.selectedSkuId,
  () => {
    qty.value = 1
    imageFailed.value = false
  },
)
watch(displayImage, () => { imageFailed.value = false })
function showToast(message: string): void {
  toast.value = message
  if (toastTimer) clearTimeout(toastTimer)
  toastTimer = setTimeout(() => { toast.value = '' }, 2200)
}
function selectSku(skuId: string): void {
  productStore.selectSku(skuId)
}
function onOverLimit(max: number): void {
  showToast(`库存不足，可售仅 ${max} 件`)
}
function addToCart(): void {
  const sku = selectedSku.value
  if (!sku) return
  if (!purchasable.value) {
    showToast('该规格已售罄')
    return
  }
  if (qty.value > sku.available) {
    showToast(`库存不足，可售仅 ${sku.available} 件`)
    return
  }
  const result = cartStore.addGuestItemMock({ skuId: sku.skuId, qty: qty.value })
  if (!result.ok) {
    showToast(result.message)
    return
  }
  // 03-05 §3.3：游客写本地 guestCart → 提示登录后可结算 → P-04。
  showToast(`${result.message}，登录后可结算`)
  setTimeout(() => { void router.push({ name: 'P-04' }) }, 700)
}
function goList(): void {
  void router.push({ name: 'P-02' })
}
function goCart(): void {
  void router.push({ name: 'P-04' })
}
function goBack(): void {
  router.back()
}
</script>

<style scoped lang="scss">
.detail-page {
  padding-bottom: 88px;
}
.detail-breadcrumb {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-top: 16px;
  font-size: 12px;
  color: #6b7280;
}
.detail-breadcrumb__link {
  min-height: 44px;
  padding: 0 4px;
  border: 0;
  background: transparent;
  color: #6b7280;
  font-size: 12px;
  cursor: pointer;
}
.detail-breadcrumb__link:hover {
  color: #e8552d;
}
.detail-main {
  display: flex;
  flex-direction: column;
  gap: 16px;
  margin-top: 16px;
}
@media (min-width: 768px) {
  .detail-main {
    flex-direction: row;
    align-items: flex-start;
  }
}
.detail-main__media {
  flex: 0 0 auto;
  display: flex;
  align-items: center;
  justify-content: center;
  width: 100%;
  height: 280px;
  border-radius: 12px;
  overflow: hidden;
  background: #f7f8fa;
}
@media (min-width: 768px) {
  .detail-main__media {
    width: 46%;
  }
}
.detail-main__image {
  width: 100%;
  height: 100%;
  object-fit: cover;
}
.detail-main__placeholder {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 100%;
  height: 100%;
  background: linear-gradient(135deg, #f7f8fa, #e5e6eb);
  color: #6b7280;
  font-size: 20px;
  font-weight: 600;
}
.detail-main__info {
  display: flex;
  flex: 1 1 auto;
  min-width: 0;
  flex-direction: column;
  gap: 16px;
}
.detail-main__title {
  margin: 0;
  font-size: 20px;
  line-height: 1.4;
  font-weight: 600;
  color: #1f2329;
}
.detail-main__subtitle {
  margin: 0;
  font-size: 14px;
  color: #6b7280;
}
.detail-main__price {
  padding: 12px 16px;
  border-radius: 8px;
  background: #fff5f1;
}
.detail-main__stock {
  margin: 0;
  font-size: 14px;
  color: #1f2329;
}
.detail-main__qty {
  display: flex;
  align-items: center;
  gap: 16px;
  font-size: 14px;
  color: #1f2329;
}
.detail-main__soldout {
  margin: 0;
  padding: 8px 12px;
  border-radius: 8px;
  background: #fff5f1;
  font-size: 12px;
  color: #d93026;
}
.detail-main__actions {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
}
.detail-addcart, .detail-gotocart, .detail-back {
  min-height: 44px;
  padding: 0 24px;
  border-radius: 8px;
  font-size: 14px;
  font-weight: 600;
  cursor: pointer;
}
.detail-addcart {
  flex: 1 1 200px;
  border: 0;
  background: #e8552d;
  color: #fff;
}
.detail-addcart:hover:not(:disabled) {
  background: #c8431f;
}
.detail-addcart:disabled {
  background: #b8bcc4;
  color: #fff;
  cursor: not-allowed;
}
.detail-gotocart {
  border: 1px solid #e8552d;
  background: #fff;
  color: #e8552d;
}
.detail-back {
  border: 0;
  background: #e8552d;
  color: #fff;
}
.detail-back--plain {
  border: 1px solid #e5e6eb;
  background: #fff;
  color: #1f2329;
}
.detail-desc {
  margin-top: 16px;
  padding: 16px;
  border: 1px solid #e5e6eb;
  border-radius: 12px;
  background: #fff;
}
.detail-desc__title {
  margin: 0 0 12px;
  font-size: 18px;
  line-height: 1.4;
  font-weight: 600;
  color: #1f2329;
}
.detail-desc__text {
  margin: 0;
  font-size: 14px;
  line-height: 1.5;
  color: #1f2329;
}
.detail-desc__note {
  margin: 8px 0 0;
  font-size: 12px;
  color: #6b7280;
}
.detail-skeleton {
  display: flex;
  flex-direction: column;
  gap: 12px;
  margin-top: 16px;
  padding: 16px;
  border: 1px solid #e5e6eb;
  border-radius: 12px;
  background: #fff;
}
.detail-skeleton__media, .detail-skeleton__line {
  display: block;
  background: linear-gradient(90deg, #f7f8fa, #e5e6eb, #f7f8fa);
  background-size: 200% 100%;
  animation: detail-shimmer 1.2s ease-in-out infinite;
}
.detail-skeleton__media {
  height: 280px;
  border-radius: 8px;
}
.detail-skeleton__line {
  height: 14px;
  border-radius: 4px;
}
.detail-skeleton__line--short {
  width: 60%;
}
@keyframes detail-shimmer {
  0% {
    background-position: 200% 0;
  }
  100% {
    background-position: -200% 0;
  }
}
@media (prefers-reduced-motion: reduce) {
  .detail-skeleton__media, .detail-skeleton__line {
    animation: none;
  }
}
.detail-error, .detail-missing {
  margin-top: 16px;
  padding: 16px;
  border: 1px solid #d93026;
  border-radius: 12px;
  background: #fff;
}
.detail-error__message, .detail-missing__title {
  margin: 0;
  font-size: 14px;
  color: #d93026;
}
.detail-error__trace {
  margin: 4px 0 0;
  font-size: 12px;
  color: #6b7280;
}
.detail-error__note, .detail-missing__desc {
  margin: 8px 0 0;
  font-size: 12px;
  color: #6b7280;
}
.detail-error__actions {
  display: flex;
  gap: 12px;
  margin-top: 12px;
}
.detail-toast {
  position: fixed;
  left: 50%;
  bottom: 96px;
  transform: translateX(-50%);
  max-width: calc(100% - 32px);
  padding: 10px 16px;
  border-radius: 8px;
  background: rgba(31, 35, 41, 0.9);
  color: #fff;
  font-size: 14px;
  text-align: center;
  z-index: 20;
}
</style>
