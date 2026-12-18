/** 写操作幂等键骨架；提交订单的重试沿用由 order store 负责。 */
export function createIdempotencyKey(scope = 'web'): string {
  return `idem-${scope}-${Date.now().toString(36)}-${Math.random().toString(36).slice(2, 10)}`
}
