// 只放传输层骨架；业务 DTO 待 03-03 定稿类型落盘后补充，本轮不手写业务字段。

/** 统一响应结构（03-07 §6：code = 0 为成功）。 */
export interface ApiResult<T = unknown> {
  code: number
  message: string
  data: T
  traceId?: string
  timestamp?: string
}

export type RequestMethod = 'GET' | 'POST' | 'PUT' | 'PATCH' | 'DELETE'

/** query 值允许数组（如 cartItemIds[]），与 request.ts 的序列化保持一致。 */
export type QueryValue = string | number | boolean | null | undefined | Array<string | number>

export interface PageQuery {
  pageNum?: number
  pageSize?: number
}

/** 03-07 §6 分页响应五字段。 */
export interface PageResult<T = unknown> {
  list: T[]
  total: number
  pageNum: number
  pageSize: number
  pages: number
}
