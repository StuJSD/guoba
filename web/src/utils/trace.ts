/** 每次请求生成；响应返回 traceId 时以响应值为准（03-04 §5.1）。 */
export function createTraceId(): string {
  return `trace-${Date.now().toString(36)}-${Math.random().toString(36).slice(2, 10)}`
}
