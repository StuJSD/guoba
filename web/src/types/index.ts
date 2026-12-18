/** 只放传输层骨架；业务 DTO 定义在对应 api 端点模块中。 */

/** 统一响应结构（03-07 §6：code = 0 为成功）。 */
export interface ApiResult<T = unknown> {
  code: number
  message: string
  data: T
  traceId?: string
  timestamp?: string
}

/** query 值允许数组；序列化规则见 api/http/query.ts（默认 brackets）。 */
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
