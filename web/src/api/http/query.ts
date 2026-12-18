import type { QueryValue } from '@/types'

export type ArrayFormat = 'brackets' | 'repeat' | 'comma'

/** 03-03 §4.1 使用 cartItemIds[]，因此默认按 brackets 序列化。 */
export const QUERY_ARRAY_FORMAT: ArrayFormat = 'brackets'

function encode(value: string | number | boolean): string {
  return encodeURIComponent(String(value))
}

export function serializeQuery(
  params?: Record<string, QueryValue>,
  arrayFormat: ArrayFormat = QUERY_ARRAY_FORMAT,
): string {
  if (!params) return ''

  const pairs: string[] = []

  for (const [key, value] of Object.entries(params)) {
    if (value === undefined || value === null || value === '') continue

    if (Array.isArray(value)) {
      const items = value.filter(
        (item): item is string | number => item !== undefined && item !== null && item !== '',
      )
      if (items.length === 0) continue

      if (arrayFormat === 'comma') {
        pairs.push(`${encodeURIComponent(key)}=${items.map(encode).join(',')}`)
        continue
      }

      const name = arrayFormat === 'brackets' ? `${key}[]` : key
      for (const item of items) {
        pairs.push(`${encodeURIComponent(name)}=${encode(item)}`)
      }
      continue
    }

    pairs.push(`${encodeURIComponent(key)}=${encode(value)}`)
  }

  return pairs.join('&')
}
