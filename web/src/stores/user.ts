import { defineStore } from 'pinia'
import { computed, ref } from 'vue'
import { login, logout, type LoginPayload, type LoginResult } from '@/api/auth'
import { fetchProfile, type UserProfile } from '@/api/user'
import { useCartStore } from '@/stores/cart'
import { getLocal, removeLocal, setLocal, STORAGE_KEYS } from '@/utils/storage'

/** user：Token、会员信息、登录/退出、401 清理、登录守卫判定（03-04 §6.2）。 */
export const useUserStore = defineStore('user', () => {
  const token = ref<string>(getLocal<string>(STORAGE_KEYS.token, ''))
  const memberId = ref<number | null>(null)
  const profile = ref<UserProfile | null>(null)
  const isLoggedIn = computed(() => !!token.value)

  function setSession(session: { token: string; memberId: number }): void {
    token.value = session.token
    memberId.value = session.memberId
    setLocal(STORAGE_KEYS.token, session.token)
  }

  function clearSession(): void {
    token.value = ''
    memberId.value = null
    profile.value = null
    removeLocal(STORAGE_KEYS.token)
  }

  async function signIn(payload: LoginPayload): Promise<LoginResult> {
    const result = await login(payload)
    setSession({ token: result.token, memberId: result.memberId })
    // 登录成功触发游客购物车合并；合并失败由 cart store 保留本地副本（03-04 §5.3）。
    await useCartStore().mergeGuestCart()
    return result
  }

  async function signOut(): Promise<void> {
    try {
      await logout()
    } finally {
      clearSession()
    }
  }

  async function loadProfile(): Promise<UserProfile> {
    profile.value = await fetchProfile()
    return profile.value
  }

  return {
    token,
    memberId,
    profile,
    isLoggedIn,
    setSession,
    clearSession,
    signIn,
    signOut,
    loadProfile,
  }
})
