const PREFIX = 'guoba:'

/** 纯 Vue 端用 localStorage 取代 uni storage；guoba: 前缀与 STORAGE_KEYS 保持不变。 */
export function getLocal<T>(key: string, fallback: T): T {
  try {
    const raw = window.localStorage.getItem(`${PREFIX}${key}`)
    return raw ? (JSON.parse(raw) as T) : fallback
  } catch {
    return fallback
  }
}

export function setLocal<T>(key: string, value: T): void {
  try {
    window.localStorage.setItem(`${PREFIX}${key}`, JSON.stringify(value))
  } catch {
    // 存储不可用时降级为内存态（本轮只保留语义，不做完整 fallback 实现）
  }
}

export function removeLocal(key: string): void {
  try {
    window.localStorage.removeItem(`${PREFIX}${key}`)
  } catch {
    // ignore
  }
}

export const STORAGE_KEYS = {
  guestCart: 'guestCart',
  token: 'token',
} as const
