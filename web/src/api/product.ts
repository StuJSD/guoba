import { request } from './request'
import type { PageResult, QueryValue } from '@/types'

export interface ProductQuery {
  [key: string]: QueryValue
  categoryId?: number
  keyword?: string
  pageNum?: number
  pageSize?: number
  sortBy?: string
  order?: 'asc' | 'desc'
}

/** INF-04 GET /bff/v1/home */
export function fetchHome(): Promise<unknown> {
  return request({ url: '/bff/v1/home', method: 'GET' })
}

/** INF-05 GET /bff/v1/products */
export function fetchProducts(params: ProductQuery): Promise<PageResult<unknown>> {
  return request<PageResult<unknown>>({ url: '/bff/v1/products', method: 'GET', params })
}

/** INF-06 GET /bff/v1/products/{spuId} */
export function fetchProductDetail(spuId: number | string): Promise<unknown> {
  return request({ url: `/bff/v1/products/${spuId}`, method: 'GET' })
}
