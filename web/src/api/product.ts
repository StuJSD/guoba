import { request } from './request'
import type { PageResult } from '@/types'

export type ProductSortBy = 'default' | 'price' | 'sale'

export interface ProductQuery {
  categoryId?: string
  keyword?: string
  pageNum?: number
  pageSize?: number
  sortBy?: ProductSortBy
  order?: 'asc' | 'desc'
}

/** INF-04：categories 的树节点结构与 recommendSpuIds 元素类型尚未定稿。 */
export interface HomeResult {
  categories: unknown[]
  recommendSpuIds: unknown[]
}

export interface ProductSpec {
  key: string
  value: string
}

export interface ProductSku {
  skuId: string
  specs: ProductSpec[]
  price: string
  available: number
  onSale: boolean
}

/** INF-05 list[] 明细（03-03 §4.2）。 */
export interface ProductItem {
  spuId: string
  title: string
  displayPrice: string
  primarySkuId: string
  imageUrl: string
}

/** INF-06 明细（03-03 §4.2）。 */
export interface ProductDetail {
  spuId: string
  title: string
  displayPrice: string
  skus: ProductSku[]
}

export function fetchHome(): Promise<HomeResult> {
  return request<HomeResult>({ url: '/bff/v1/home', method: 'GET', skipAuth: true })
}

export function fetchProducts(params: ProductQuery): Promise<PageResult<ProductItem>> {
  return request<PageResult<ProductItem>>({
    url: '/bff/v1/products',
    method: 'GET',
    skipAuth: true,
    params,
  })
}

export function fetchProductDetail(spuId: string): Promise<ProductDetail> {
  return request<ProductDetail>({
    url: `/bff/v1/products/${encodeURIComponent(String(spuId))}`,
    method: 'GET',
    skipAuth: true,
  })
}
