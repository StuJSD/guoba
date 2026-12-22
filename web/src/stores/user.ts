import { defineStore } from 'pinia'
import { computed, ref } from 'vue'
import { login, logout, type LoginPayload, type LoginResult } from '@/api/auth'
import { fetchProfile, type UserProfile } from '@/api/user'
import { useCartStore } from '@/stores/cart'
import { getLocal, removeLocal, setLocal, STORAGE_KEYS } from '@/utils/storage'
import { MOCK_DEMO_TOKEN, MOCK_PROFILE } from '@/mock/products'

/** user：Token、会员信息、登录/退出、401 清理、登录守卫判定（03-04 §6.2）。 */
export const useUserStore = defineStore('user', () => {
  const token = ref<string>(getLocal<string>(STORAGE_KEYS.token, ''))
  const memberId = ref<string | null>(null)
  const profile = ref<UserProfile | null>(null)
  const isLoggedIn = computed(() => !!token.value)

  function setSession(session: { token: string; memberId: string }): void {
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

  /**
   * 本地演示登录（BFF 实测 503，非真实认证）：直接写入 mock token 与 memberId，
   * 不调用真实 login/register 接口，避免阻塞页面；真实 signIn/signOut 方法签名保持不变。
   * 注释标明来源：mock 会话，仅用于本地链路演示，不宣称已联调后端。
   */
  function mockSignInDemo(): void {
    token.value = MOCK_DEMO_TOKEN
    memberId.value = MOCK_PROFILE.memberId
    setLocal(STORAGE_KEYS.token, MOCK_DEMO_TOKEN)
    profile.value = {
      memberId: MOCK_PROFILE.memberId,
      level: MOCK_PROFILE.level,
      levelName: MOCK_PROFILE.levelName,
    }
  }

  /** mock 会员信息（INF-15 字段），非真实接口返回；不覆盖真实 loadProfile。 */
  function loadMockProfile(): UserProfile {
    profile.value = {
      memberId: memberId.value ?? MOCK_PROFILE.memberId,
      level: MOCK_PROFILE.level,
      levelName: MOCK_PROFILE.levelName,
    }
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
    mockSignInDemo,
    loadMockProfile,
  }
})
