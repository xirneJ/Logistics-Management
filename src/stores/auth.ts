import { defineStore } from 'pinia'
import { computed, ref } from 'vue'
import { authApi, type ServerUser } from '@/api'
import { clearToken, getCachedUser, getToken, setCachedUser, setToken } from '@/api/request'

/** 登录态与当前用户信息（真实后端 JWT） */
export const useAuthStore = defineStore('auth', () => {
  const user = ref<ServerUser | null>(getCachedUser<ServerUser>())
  const loading = ref(false)

  const isLogin = computed(() => !!getToken())
  const roles = computed(() => user.value?.roles || [])
  const isAdmin = computed(() => roles.value.includes('ADMIN'))
  const isCourier = computed(() => roles.value.includes('COURIER'))
  const displayName = computed(() => user.value?.realName || user.value?.username || '未登录')

  async function login(username: string, password: string) {
    loading.value = true
    try {
      const res = await authApi.login(username, password)
      setToken(res.token)
      setCachedUser(res.user)
      user.value = res.user
      return res.user
    } finally {
      loading.value = false
    }
  }

  async function fetchProfile() {
    if (!getToken()) return null
    try {
      const u = await authApi.profile()
      user.value = u
      setCachedUser(u)
      return u
    } catch {
      return null
    }
  }

  async function logout() {
    try {
      await authApi.logout()
    } catch {
      // 忽略退出时的网络异常
    }
    clearToken()
    user.value = null
  }

  return { user, loading, isLogin, roles, isAdmin, isCourier, displayName, login, fetchProfile, logout }
})
