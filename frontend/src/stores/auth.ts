import { defineStore } from 'pinia'
import { computed, ref } from 'vue'
import { login as loginApi, fetchMe as fetchMeApi } from '@/api/auth'
import { TOKEN_KEY, USER_KEY, type UserInfo } from '@/utils/constants'

function readStoredUser(): UserInfo | null {
  const raw = sessionStorage.getItem(USER_KEY)
  if (!raw) return null
  try {
    return JSON.parse(raw) as UserInfo
  } catch {
    return null
  }
}

export const useAuthStore = defineStore('auth', () => {
  const token = ref<string>(sessionStorage.getItem(TOKEN_KEY) ?? '')
  const user = ref<UserInfo | null>(readStoredUser())

  const isLoggedIn = computed(() => !!token.value)
  const role = computed(() => user.value?.role ?? null)

  async function login(username: string, password: string) {
    const res = await loginApi({ username, password })
    token.value = res.token
    user.value = res.user
    sessionStorage.setItem(TOKEN_KEY, res.token)
    sessionStorage.setItem(USER_KEY, JSON.stringify(res.user))
    return res
  }

  async function fetchMe() {
    const info: UserInfo = await fetchMeApi()
    user.value = info
    sessionStorage.setItem(USER_KEY, JSON.stringify(info))
    return info
  }

  function logout() {
    token.value = ''
    user.value = null
    sessionStorage.removeItem(TOKEN_KEY)
    sessionStorage.removeItem(USER_KEY)
  }

  return { token, user, isLoggedIn, role, login, fetchMe, logout }
})