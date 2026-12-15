const PREFIX = 'guoba:'

export function getLocal<T>(key: string, fallback: T): T {
  try {
    const raw = uni.getStorageSync(`${PREFIX}${key}`)
    return raw ? (JSON.parse(raw) as T) : fallback
  } catch {
    return fallback
  }
}

export function setLocal<T>(key: string, value: T): void {
  try {
    uni.setStorageSync(`${PREFIX}${key}`, JSON.stringify(value))
  } catch {
    // 存储不可用时降级为内存态
  }
}

export function removeLocal(key: string): void {
  try {
    uni.removeStorageSync(`${PREFIX}${key}`)
  } catch {
    // ignore
  }
}

export const STORAGE_KEYS = {
  guestCart: 'guestCart',
  token: 'token',
} as const
