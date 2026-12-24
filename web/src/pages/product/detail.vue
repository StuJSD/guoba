<template>
  <div class="tb-detail-page">
    <header class="tb-detail-header">
      <div class="tb-detail-header__inner">
        <RouterLink :to="{ name: 'P-01' }" class="tb-detail-header__logo">锅巴商城</RouterLink>
        <form class="tb-detail-header__search" role="search" @submit.prevent="onSearch">
          <input v-model="searchKeyword" type="search" :placeholder="mockDetail?.title || '搜索锅巴商品'" aria-label="搜索商品" />
          <button type="submit" class="tb-detail-header__camera" aria-label="搜同款">
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" aria-hidden="true">
              <path d="M4 8h3l1.5-2h7L17 8h3v11H4V8Z" />
              <circle cx="12" cy="13" r="3.2" />
            </svg>
          </button>
          <button type="submit" class="tb-detail-header__submit">搜索</button>
          <button type="button" class="tb-detail-header__shop" @click="goList">搜本店</button>
        </form>
      </div>
    </header>

    <div v-if="loading" class="tb-detail-skeleton" aria-label="商品详情加载中">
      <span class="tb-detail-skeleton__media" />
      <span class="tb-detail-skeleton__line" />
      <span class="tb-detail-skeleton__line tb-detail-skeleton__line--short" />
    </div>
    <div v-else-if="!mockDetail" class="tb-detail-missing" role="alert">
      <p class="tb-detail-missing__title">商品不存在或已下架</p>
      <p class="tb-detail-missing__desc">换个商品看看，或返回列表重新选择</p>
      <button type="button" class="tb-detail-back" @click="goList">返回列表</button>
    </div>
    <template v-else>
      <div v-if="hasError" class="tb-detail-error" role="alert">
        <p class="tb-detail-error__message">{{ errorMessage || '加载失败，请重试' }}</p>
        <p v-if="errorTraceId" class="tb-detail-error__trace">traceId：{{ errorTraceId }}</p>
        <div class="tb-detail-error__actions">
          <button type="button" class="tb-detail-back" @click="loadDetail">重试</button>
          <button type="button" class="tb-detail-back tb-detail-back--plain" @click="goBack">返回</button>
        </div>
        <p class="tb-detail-error__note">当前为本地 mock 数据，上方错误仅为接口未就绪提示，不影响浏览。</p>
      </div>

      <div class="tb-detail-wrap">
        <div class="tb-detail-grid">
          <div class="tb-detail-left">
            <section class="tb-shop-bar" aria-label="店铺信息">
              <div class="tb-shop-bar__avatar">锅巴</div>
              <div class="tb-shop-bar__info">
                <div class="tb-shop-bar__name">
                  <span class="tb-shop-bar__tmall">天猫</span>
                  <strong>锅巴 旗舰店</strong>
                  <span class="tb-shop-bar__stars" aria-label="评分 4.8">★★★★★ 4.8</span>
                </div>
                <p class="tb-shop-bar__tags">88VIP 好评率 98% · 平均 10 小时发货</p>
              </div>
              <div class="tb-shop-bar__actions">
                <button type="button" @click="showToast('客服系统需接入真实服务（本地演示）')">客服</button>
                <button type="button" @click="goList">进店</button>
              </div>
            </section>

            <section class="tb-product" aria-label="商品主信息">
              <div class="tb-gallery">
                <ul class="tb-gallery__thumbs">
                  <li v-for="sku in skus" :key="sku.skuId">
                    <button
                      type="button"
                      class="tb-gallery__thumb"
                      :class="{ 'tb-gallery__thumb--active': displayImage === sku.imageUrl && sku.imageUrl }"
                      @click="selectSku(sku.skuId)"
                    >
                      <img v-if="sku.imageUrl" :src="sku.imageUrl" :alt="sku.label" />
                    </button>
                  </li>
                </ul>
                <div class="tb-gallery__stage">
                  <img
                    v-if="displayImage && !imageFailed"
                    class="tb-gallery__image"
                    :src="displayImage"
                    :alt="mockDetail.title"
                    @error="imageFailed = true"
                  />
                  <span v-else class="tb-gallery__placeholder" aria-hidden="true">锅巴</span>
                  <div class="tb-gallery__caption">
                    <span>视频</span><span>图像</span><span>参数</span>
                  </div>
                </div>
              </div>

              <div class="tb-buy">
                <div class="tb-buy__price-card">
                  <div class="tb-buy__price-left">
                    <p class="tb-buy__price-main">券后 <strong>¥{{ displayPrice }}</strong></p>
                    <p class="tb-buy__price-origin">优惠前 ¥{{ originalPrice }}</p>
                  </div>
                  <div class="tb-buy__price-right">
                    <strong>超级爆款</strong>
                    <span>官方推荐 爆款好价</span>
                  </div>
                </div>

                <div class="tb-buy__discount">
                  <span>已享受：超级立减、淘金币抵扣、88VIP 退货包运费</span>
                  <i aria-hidden="true">›</i>
                </div>
                <p class="tb-buy__coupon">可再享：3期免息 · 每满300减30</p>

                <ul class="tb-buy__services" aria-label="服务保障">
                  <li>预计明天发货 · 48小时内发货 · 顺丰包邮</li>
                  <li>7天价保 · 退货宝 · 88VIP退货包运费 · 假一赔四 · 7天无理由</li>
                  <li>信用卡支付</li>
                </ul>

                <h1 class="tb-buy__title">{{ mockDetail.title }}</h1>

                <SkuSelector :skus="skus" :selected-sku-id="productStore.selectedSkuId" @select="selectSku" />

                <div class="tb-buy__qty">
                  <span>数量</span>
                  <QtyStepper v-model="qty" :max="selectedSku?.available ?? 0" @over-limit="onOverLimit" />
                  <em>即将售罄</em>
                  <span class="tb-buy__stock">可售库存：{{ selectedSku?.available ?? 0 }} 件</span>
                </div>
                <p v-if="!purchasable" class="tb-buy__soldout">该规格已售罄，请选择其他规格</p>

                <div class="tb-buy__actions">
                  <button type="button" class="tb-buy__addcart" :disabled="!purchasable" @click="addToCart">
                    加入购物车
                  </button>
                  <button type="button" class="tb-buy__buynow" :disabled="!purchasable" @click="buyNow">
                    立即购买
                  </button>
                  <button type="button" class="tb-buy__fav" :class="{ 'tb-buy__fav--active': favorited }" @click="favorited = !favorited">
                    <span aria-hidden="true">{{ favorited ? '★' : '☆' }}</span>
                    收藏
                  </button>
                </div>
              </div>
            </section>

            <section class="tb-detail-content" aria-label="商品详情内容">
              <nav class="tb-detail-tabs" aria-label="详情导航">
                <button
                  v-for="tab in detailTabs"
                  :key="tab"
                  type="button"
                  class="tb-detail-tabs__item"
                  :class="{ 'tb-detail-tabs__item--active': activeDetailTab === tab }"
                  @click="activeDetailTab = tab"
                >
                  {{ tab }}
                </button>
              </nav>

              <div v-if="activeDetailTab === '用户评价'" class="tb-detail-block">
                <h2 class="tb-detail-block__title">用户评价 (2.3万+)</h2>
                <ul class="tb-reviews">
                  <li>
                    <span class="tb-reviews__avatar">锅</span>
                    <div>
                      <p class="tb-reviews__user">锅巴***88 <em>★★★★★</em></p>
                      <p class="tb-reviews__text">香脆可口，独立包装方便携带，回购多次了，物流也很快！</p>
                      <p class="tb-reviews__sku">规格：{{ selectedSku?.label ?? '原味锅巴' }}</p>
                    </div>
                  </li>
                  <li>
                    <span class="tb-reviews__avatar">锅</span>
                    <div>
                      <p class="tb-reviews__user">锅巴***12 <em>★★★★★</em></p>
                      <p class="tb-reviews__text">性价比很高，办公室解馋必备，包装严实没有破损。</p>
                      <p class="tb-reviews__sku">规格：{{ selectedSku?.label ?? '原味锅巴' }}</p>
                    </div>
                  </li>
                </ul>
              </div>

              <div v-else-if="activeDetailTab === '参数信息'" class="tb-detail-block">
                <h2 class="tb-detail-block__title">参数信息</h2>
                <dl class="tb-params">
                  <div><dt>品牌</dt><dd>锅巴 / Guoba</dd></div>
                  <div><dt>保质期</dt><dd>180 天</dd></div>
                  <div><dt>颗粒类型</dt><dd>手工大米 / 糯米</dd></div>
                  <div><dt>成色</dt><dd>全新</dd></div>
                  <div><dt>型号</dt><dd>锅巴旗舰款 108g</dd></div>
                  <div><dt>适用对象</dt><dd>休闲零食 / 办公解馋</dd></div>
                  <div><dt>生产企业</dt><dd>锅巴食品有限公司</dd></div>
                  <div><dt>颜色分类</dt><dd>{{ selectedSku?.label ?? '原味' }}</dd></div>
                </dl>
              </div>

              <div v-else class="tb-detail-block">
                <h2 class="tb-detail-block__title">图文详情</h2>
                <div class="tb-promo-banner">
                  <p class="tb-promo-banner__tag">店铺活动</p>
                  <h3>家电数码消费券 <span>12月20日-12月25日可用</span></h3>
                  <div class="tb-promo-banner__coupons">
                    <div v-for="coupon in promoCoupons" :key="coupon.amount">
                      <strong>¥{{ coupon.amount }}</strong>
                      <span>满¥{{ coupon.threshold }}可用</span>
                    </div>
                  </div>
                </div>
                <p class="tb-detail-block__desc">{{ mockDetail.description }}</p>
                <p class="tb-detail-block__note">图片与文案均为本地 mock 演示数据，不代表后端返回。</p>
              </div>
            </section>
          </div>

          <aside class="tb-detail-side" aria-label="采购优选与快捷下单">
            <div class="tb-pick">
              <h2 class="tb-pick__title">采购优选</h2>
              <p class="tb-pick__goods">{{ mockDetail.title }}</p>
              <p class="tb-pick__price">券后 <strong>¥{{ displayPrice }}</strong> <span>优惠前 ¥{{ originalPrice }}</span></p>
              <ul class="tb-pick__list">
                <li v-for="sku in skus" :key="sku.skuId">
                  <button type="button" @click="selectSku(sku.skuId)">
                    <img v-if="sku.imageUrl" :src="sku.imageUrl" :alt="sku.label" />
                    <span>{{ sku.label }}</span>
                  </button>
                </li>
              </ul>
              <div class="tb-pick__meta">
                <p>数量</p>
                <QtyStepper v-model="qty" :max="selectedSku?.available ?? 0" @over-limit="onOverLimit" />
                <p>即将售罄</p>
                <p>配送服务 <span>商品满足要求后可选</span></p>
                <p>保障服务 <span>7天无理由 · 退货宝</span></p>
              </div>
              <div class="tb-pick__actions">
                <button type="button" class="tb-pick__addcart" :disabled="!purchasable" @click="addToCart">加入购物车</button>
                <button type="button" class="tb-pick__buynow" :disabled="!purchasable" @click="buyNow">立即购买</button>
                <button type="button" class="tb-pick__fav" @click="favorited = !favorited">
                  <span aria-hidden="true">{{ favorited ? '★' : '☆' }}</span><small>收藏</small>
                </button>
              </div>
            </div>
          </aside>
        </div>
      </div>
    </template>

    <TbDock />
    <div v-if="toast" class="tb-detail-toast" role="status">{{ toast }}</div>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useProductStore } from '@/stores/product'
import { useCartStore } from '@/stores/cart'
import { findMockDetail, type MockSku } from '@/mock/products'
import SkuSelector from '@/components/business/SkuSelector.vue'
import QtyStepper from '@/components/business/QtyStepper.vue'
import TbDock from '@/components/business/TbDock.vue'

/** P-03 商品详情：淘宝风格图集 + 促销价 + 颜色分类 + 参数/图文详情。
 * BFF 实测 503，详情一律用本地 mock 渲染（03-04 §7 联调前占位）；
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
const favorited = ref(false)
const searchKeyword = ref('')
const activeDetailTab = ref('参数信息')
const detailTabs = ['用户评价', '参数信息', '图文详情', '本店推荐', '看了又看']
const promoCoupons = [
  { amount: 500, threshold: 5000 },
  { amount: 300, threshold: 3000 },
  { amount: 150, threshold: 1500 },
]
let toastTimer: ReturnType<typeof setTimeout> | undefined

const spuId = computed(() => (typeof route.query.spuId === 'string' ? route.query.spuId : ''))
const mockDetail = computed(() => findMockDetail(spuId.value))
const skus = computed<MockSku[]>(() => mockDetail.value?.skus ?? [])
const selectedSku = computed<MockSku | null>(() => skus.value.find((sku) => sku.skuId === productStore.selectedSkuId) ?? null)
const purchasable = computed(() => !!selectedSku.value && selectedSku.value.onSale && selectedSku.value.available > 0)
const displayImage = computed(() => selectedSku.value?.imageUrl ?? mockDetail.value?.imageUrl ?? '')
const displayPrice = computed(() => selectedSku.value?.price ?? mockDetail.value?.displayPrice ?? '0.00')
const originalPrice = computed(() => (Number(displayPrice.value) + 10).toFixed(2))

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
function onSearch(): void {
  void router.push({ name: 'P-02', query: { keyword: searchKeyword.value.trim() || undefined } })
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
function buyNow(): void {
  if (!purchasable.value) {
    showToast('该规格已售罄')
    return
  }
  addToCart()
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
.tb-detail-page {
  min-height: calc(100vh - 32px);
  padding-bottom: 48px;
  background: #f5f5f5;
  color: #333;
}

.tb-detail-header {
  background: #fff;

  &__inner {
    display: flex;
    align-items: center;
    gap: 32px;
    max-width: 1360px;
    margin: 0 auto;
    padding: 16px;
  }

  &__logo {
    color: #e8552d;
    font-size: 26px;
    font-weight: 800;
    letter-spacing: 1px;
    text-decoration: none;
  }

  &__search {
    display: flex;
    align-items: center;
    width: 440px;
    height: 36px;
    border: 2px solid #e8552d;
    border-radius: 2px;
    background: #fff;

    input {
      flex: 1 1 auto;
      min-width: 0;
      height: 100%;
      padding: 0 10px;
      border: 0;
      outline: none;
      font-size: 12px;
    }
  }

  &__camera {
    display: inline-flex;
    align-items: center;
    padding: 0 8px;
    border: 0;
    background: transparent;
    color: #e8552d;
    cursor: pointer;

    svg {
      width: 16px;
      height: 16px;
    }
  }

  &__submit {
    width: 64px;
    height: 100%;
    border: 0;
    background: #e8552d;
    color: #fff;
    font-size: 13px;
    font-weight: 700;
    cursor: pointer;
  }

  &__shop {
    width: 62px;
    height: 100%;
    border: 0;
    border-left: 1px solid #f5c9b8;
    background: #fff5f1;
    color: #e8552d;
    font-size: 12px;
    cursor: pointer;
  }
}

.tb-detail-wrap {
  max-width: 1360px;
  margin: 0 auto;
  padding: 14px 16px 0;
}

.tb-detail-grid {
  display: grid;
  grid-template-columns: minmax(0, 1fr) 296px;
  align-items: start;
  gap: 14px;
}

.tb-detail-left {
  min-width: 0;
}

.tb-shop-bar {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-bottom: 12px;
  padding: 10px 14px;
  border: 1px solid #eee;
  border-radius: 4px;
  background: #fff;

  &__avatar {
    display: flex;
    align-items: center;
    justify-content: center;
    width: 36px;
    height: 36px;
    border-radius: 4px;
    background: linear-gradient(135deg, #ff7a00, #e8552d);
    color: #fff;
    font-size: 12px;
    font-weight: 700;
  }

  &__info {
    min-width: 0;
  }

  &__name {
    display: flex;
    align-items: center;
    gap: 6px;
    font-size: 13px;

    strong {
      color: #333;
    }
  }

  &__tmall {
    padding: 1px 4px;
    border-radius: 2px;
    background: #ff0036;
    color: #fff;
    font-size: 10px;
  }

  &__stars {
    color: #ff5000;
    font-size: 11px;
  }

  &__tags {
    margin: 2px 0 0;
    color: #999;
    font-size: 11px;
  }

  &__actions {
    display: flex;
    gap: 8px;
    margin-left: auto;

    button {
      padding: 5px 12px;
      border: 1px solid #e5e5e5;
      border-radius: 14px;
      background: #fff;
      color: #666;
      font-size: 12px;
      cursor: pointer;

      &:hover {
        border-color: #ff5000;
        color: #ff5000;
      }
    }
  }
}

.tb-product {
  display: grid;
  grid-template-columns: 420px minmax(0, 1fr);
  gap: 16px;
  padding: 14px;
  border: 1px solid #eee;
  border-radius: 4px;
  background: #fff;
}

.tb-gallery {
  display: flex;
  gap: 10px;
  min-width: 0;

  &__thumbs {
    display: flex;
    flex: 0 0 56px;
    flex-direction: column;
    gap: 8px;
    margin: 0;
    padding: 0;
    list-style: none;
  }

  &__thumb {
    display: flex;
    align-items: center;
    justify-content: center;
    width: 56px;
    height: 56px;
    padding: 0;
    border: 2px solid #eee;
    border-radius: 3px;
    background: #fafafa;
    overflow: hidden;
    cursor: pointer;

    img {
      width: 100%;
      height: 100%;
      object-fit: cover;
    }

    &--active {
      border-color: #ff5000;
    }
  }

  &__stage {
    position: relative;
    flex: 1 1 auto;
    min-width: 0;
    height: 420px;
    border: 1px solid #f0f0f0;
    border-radius: 3px;
    overflow: hidden;
    background: #1a1a1a;
  }

  &__image {
    width: 100%;
    height: 100%;
    object-fit: contain;
  }

  &__placeholder {
    display: flex;
    align-items: center;
    justify-content: center;
    width: 100%;
    height: 100%;
    background: linear-gradient(135deg, #2b2b2b, #111);
    color: #ff7a00;
    font-size: 40px;
    font-weight: 800;
  }

  &__caption {
    position: absolute;
    right: 0;
    bottom: 0;
    left: 0;
    display: flex;
    justify-content: center;
    gap: 20px;
    padding: 8px 0;
    background: rgba(0, 0, 0, 0.45);
    color: #fff;
    font-size: 11px;
  }
}

.tb-buy {
  display: flex;
  min-width: 0;
  flex-direction: column;
  gap: 12px;

  &__price-card {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 12px;
    padding: 14px 16px;
    border-radius: 4px;
    background: linear-gradient(90deg, #ff2d2d, #ff6a00);
    color: #fff;
  }

  &__price-main {
    margin: 0;
    font-size: 12px;

    strong {
      font-size: 26px;
      font-weight: 800;
    }
  }

  &__price-origin {
    margin: 2px 0 0;
    color: #ffe0d0;
    font-size: 11px;
    text-decoration: line-through;
  }

  &__price-right {
    display: flex;
    flex-direction: column;
    align-items: center;
    padding: 4px 12px;
    border-radius: 4px;
    background: rgba(255, 255, 255, 0.18);
    text-align: center;

    strong {
      font-size: 13px;
    }

    span {
      font-size: 10px;
      opacity: 0.9;
    }
  }

  &__discount {
    display: flex;
    align-items: center;
    justify-content: space-between;
    padding: 8px 10px;
    border-radius: 3px;
    background: #fff5f1;
    color: #e8552d;
    font-size: 12px;
  }

  &__coupon {
    margin: 0;
    color: #ff5000;
    font-size: 12px;
  }

  &__services {
    display: flex;
    flex-direction: column;
    gap: 5px;
    margin: 0;
    padding: 0;
    list-style: none;
    color: #666;
    font-size: 11px;

    li::before {
      margin-right: 5px;
      content: '✓';
      color: #ff5000;
    }
  }

  &__title {
    margin: 0;
    color: #222;
    font-size: 16px;
    font-weight: 700;
    line-height: 1.5;
  }

  &__qty {
    display: flex;
    align-items: center;
    gap: 10px;
    color: #999;
    font-size: 12px;

    em {
      color: #ff5000;
      font-size: 11px;
      font-style: normal;
    }
  }

  &__stock {
    margin-left: auto;
    color: #999;
    font-size: 11px;
  }

  &__soldout {
    margin: 0;
    color: #d93026;
    font-size: 12px;
  }

  &__actions {
    display: flex;
    gap: 10px;
    margin-top: 4px;
  }

  &__addcart,
  &__buynow {
    flex: 1 1 0;
    height: 42px;
    border: 0;
    border-radius: 21px;
    color: #fff;
    font-size: 14px;
    font-weight: 700;
    cursor: pointer;

    &:disabled {
      background: #c9cdd4;
      cursor: not-allowed;
    }
  }

  &__addcart {
    background: linear-gradient(90deg, #ffb300, #ff9000);

    &:hover:not(:disabled) {
      background: linear-gradient(90deg, #ffa000, #ff8000);
    }
  }

  &__buynow {
    background: linear-gradient(90deg, #ff7a00, #ff5000);

    &:hover:not(:disabled) {
      background: linear-gradient(90deg, #ff6a00, #e84326);
    }
  }

  &__fav {
    display: flex;
    flex-direction: column;
    align-items: center;
    justify-content: center;
    min-width: 44px;
    border: 1px solid #e5e5e5;
    border-radius: 4px;
    background: #fff;
    color: #666;
    font-size: 12px;
    cursor: pointer;

    span {
      font-size: 16px;
      line-height: 1;
    }

    &--active {
      border-color: #ff5000;
      color: #ff5000;
    }
  }
}

.tb-detail-content {
  margin-top: 14px;
  border: 1px solid #eee;
  border-radius: 4px;
  background: #fff;
}

.tb-detail-tabs {
  display: flex;
  align-items: center;
  gap: 32px;
  padding: 0 20px;
  border-bottom: 1px solid #eee;

  &__item {
    min-height: 44px;
    padding: 0;
    border: 0;
    border-bottom: 2px solid transparent;
    background: transparent;
    color: #666;
    font-size: 13px;
    cursor: pointer;

    &--active {
      border-bottom-color: #ff5000;
      color: #ff5000;
      font-weight: 700;
    }
  }
}

.tb-detail-block {
  padding: 20px;

  &__title {
    margin: 0 0 16px;
    color: #333;
    font-size: 15px;
    font-weight: 700;
  }

  &__desc {
    margin: 16px 0 0;
    color: #555;
    font-size: 13px;
    line-height: 1.8;
  }

  &__note {
    margin: 8px 0 0;
    color: #999;
    font-size: 11px;
  }
}

.tb-params {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 12px 24px;
  margin: 0;

  div {
    display: flex;
    align-items: baseline;
    gap: 12px;
    padding-bottom: 10px;
    border-bottom: 1px dashed #f0f0f0;
    font-size: 12px;
  }

  dt {
    flex: 0 0 68px;
    color: #999;
  }

  dd {
    margin: 0;
    color: #333;
  }
}

.tb-reviews {
  display: flex;
  flex-direction: column;
  gap: 16px;
  margin: 0;
  padding: 0;
  list-style: none;

  li {
    display: flex;
    gap: 10px;
    padding-bottom: 16px;
    border-bottom: 1px dashed #f0f0f0;
  }

  &__avatar {
    display: inline-flex;
    flex: 0 0 auto;
    align-items: center;
    justify-content: center;
    width: 32px;
    height: 32px;
    border-radius: 50%;
    background: #ffe9e0;
    color: #e8552d;
    font-weight: 700;
  }

  &__user {
    margin: 0;
    color: #333;
    font-size: 12px;

    em {
      margin-left: 8px;
      color: #ff5000;
      font-style: normal;
    }
  }

  &__text {
    margin: 6px 0;
    color: #555;
    font-size: 13px;
  }

  &__sku {
    margin: 0;
    color: #999;
    font-size: 11px;
  }
}

.tb-promo-banner {
  padding: 18px 20px 20px;
  border-radius: 4px;
  background: linear-gradient(90deg, #ff2b60, #ff4d4f);
  color: #fff;

  &__tag {
    display: inline-block;
    margin: 0 0 8px;
    padding: 1px 8px;
    border-left: 3px solid #fff;
    font-size: 11px;
  }

  h3 {
    margin: 0 0 16px;
    font-size: 22px;
    font-weight: 800;

    span {
      margin-left: 8px;
      font-size: 13px;
      font-weight: 400;
    }
  }

  &__coupons {
    display: grid;
    grid-template-columns: repeat(3, minmax(0, 1fr));
    gap: 12px;

    div {
      display: flex;
      flex-direction: column;
      align-items: center;
      padding: 12px 8px;
      border-radius: 4px;
      background: #fff;
      color: #ff2b60;

      strong {
        font-size: 26px;
        line-height: 1.2;
      }

      span {
        font-size: 12px;
      }
    }
  }
}

.tb-detail-side {
  position: sticky;
  top: 14px;
}

.tb-pick {
  padding: 14px;
  border: 1px solid #eee;
  border-radius: 4px;
  background: #fff;

  &__title {
    margin: 0 0 10px;
    color: #1677ff;
    font-size: 14px;
    font-weight: 700;
  }

  &__goods {
    margin: 0;
    color: #333;
    font-size: 12px;
    font-weight: 600;
    line-height: 1.5;
  }

  &__price {
    margin: 6px 0 12px;
    color: #ff5000;
    font-size: 12px;

    strong {
      font-size: 18px;
    }

    span {
      margin-left: 6px;
      color: #999;
      font-size: 11px;
      text-decoration: line-through;
    }
  }

  &__list {
    display: flex;
    flex-direction: column;
    gap: 6px;
    margin: 0 0 14px;
    padding: 0;
    list-style: none;
  }

  &__list button {
    display: flex;
    align-items: center;
    gap: 6px;
    width: 100%;
    padding: 5px;
    border: 1px solid #f0f0f0;
    border-radius: 3px;
    background: #fafafa;
    color: #555;
    font-size: 11px;
    text-align: left;
    cursor: pointer;

    &:hover {
      border-color: #ff5000;
      color: #ff5000;
    }

    img {
      width: 30px;
      height: 30px;
      object-fit: cover;
      border-radius: 2px;
    }

    span {
      overflow: hidden;
      text-overflow: ellipsis;
      white-space: nowrap;
    }
  }

  &__meta {
    display: flex;
    flex-direction: column;
    gap: 8px;
    padding: 12px 0;
    border-top: 1px solid #f0f0f0;
    color: #999;
    font-size: 11px;

    p {
      margin: 0;
    }

    span {
      color: #666;
    }
  }

  &__actions {
    display: flex;
    gap: 6px;
    padding-top: 12px;
    border-top: 1px solid #f0f0f0;
  }

  &__addcart,
  &__buynow {
    flex: 1 1 0;
    height: 36px;
    border: 0;
    border-radius: 18px;
    color: #fff;
    font-size: 12px;
    font-weight: 700;
    cursor: pointer;

    &:disabled {
      background: #c9cdd4;
      cursor: not-allowed;
    }
  }

  &__addcart {
    background: linear-gradient(90deg, #ffb300, #ff9000);
  }

  &__buynow {
    background: linear-gradient(90deg, #ff7a00, #ff5000);
  }

  &__fav {
    display: flex;
    flex-direction: column;
    align-items: center;
    justify-content: center;
    width: 34px;
    border: 1px solid #e5e5e5;
    border-radius: 4px;
    background: #fff;
    color: #666;
    cursor: pointer;

    span {
      font-size: 15px;
      line-height: 1.1;
    }

    small {
      font-size: 10px;
    }
  }
}

.tb-detail-skeleton {
  display: flex;
  flex-direction: column;
  gap: 12px;
  max-width: 1360px;
  margin: 14px auto;
  padding: 16px;
  border: 1px solid #eee;
  border-radius: 4px;
  background: #fff;

  &__media,
  &__line {
    display: block;
    background: linear-gradient(90deg, #f5f5f5, #eaeaea, #f5f5f5);
    background-size: 200% 100%;
    animation: tb-shimmer 1.2s ease-in-out infinite;
  }

  &__media {
    height: 320px;
    border-radius: 4px;
  }

  &__line {
    height: 14px;
    border-radius: 3px;
  }

  &__line--short {
    width: 60%;
  }
}

@keyframes tb-shimmer {
  0% { background-position: 200% 0; }
  100% { background-position: -200% 0; }
}

.tb-detail-error,
.tb-detail-missing {
  max-width: 1360px;
  margin: 14px auto;
  padding: 16px;
  border: 1px solid #d93026;
  border-radius: 4px;
  background: #fff;

  p {
    margin: 0;
    color: #d93026;
    font-size: 13px;
  }
}

.tb-detail-back {
  height: 36px;
  padding: 0 16px;
  border: 0;
  border-radius: 18px;
  background: #ff5000;
  color: #fff;
  font-size: 13px;
  cursor: pointer;

  &--plain {
    border: 1px solid #e5e5e5;
    background: #fff;
    color: #333;
  }
}

.tb-detail-error__actions {
  display: flex;
  gap: 12px;
  margin-top: 12px;
}

.tb-detail-toast {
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

@media (max-width: 1100px) {
  .tb-detail-grid {
    grid-template-columns: minmax(0, 1fr);
  }

  .tb-detail-side {
    position: static;
  }
}

@media (max-width: 820px) {
  .tb-product {
    grid-template-columns: minmax(0, 1fr);
  }

  .tb-gallery {
    flex-direction: column;
  }

  .tb-gallery__thumbs {
    flex: 0 0 auto;
    flex-direction: row;
  }

  .tb-gallery__stage {
    height: 300px;
  }

  .tb-detail-header__inner {
    flex-direction: column;
    align-items: stretch;
    gap: 10px;
  }

  .tb-detail-header__search {
    width: 100%;
  }
}
</style>
