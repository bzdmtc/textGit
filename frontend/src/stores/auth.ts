//先登录，拿到“身份证”,[登录状态]
import { computed, ref } from 'vue'
import { defineStore } from 'pinia'
import { authApi } from '@/api/auth'
import { ACCESS_TOKEN_KEY, REFRESH_TOKEN_KEY, clearTokens, readToken, writeToken } from '@/api/http'
import type { MeResponse, TokenResponse } from '@/types'

export const useAuthStore = defineStore('auth', () => {
  const accessToken = ref(readToken(ACCESS_TOKEN_KEY))
  const refreshToken = ref(readToken(REFRESH_TOKEN_KEY))
  const me = ref<MeResponse | null>(null)
  const loading = ref(false)

  const isLoggedIn = computed(() => Boolean(accessToken.value))
  const rights = computed(() => me.value?.rights ?? {})
  const menus = computed(() => me.value?.menus ?? [])
  const displayName = computed(() => me.value?.user.realname || me.value?.user.nickname || me.value?.user.account || '')

  function hasPriv(module: string, method: string) {
    return Boolean(rights.value[module]?.includes(method))
  }

  /** 有后台菜单时取第一个可访问的后台页面；否则回前台首页。 */
  const adminHomePath = computed(() => {
    if (hasPriv('admin', 'access')) return '/admin/dashboard'
    const menu = menus.value.find((item) => item.path?.startsWith('/admin'))
    return menu?.path || '/'
  })

  function setSession(data: TokenResponse) {  // 第 0 步：登录成功后保存 token 和用户信息
    accessToken.value = data.accessToken
    refreshToken.value = data.refreshToken
    me.value = data.me
    writeToken(ACCESS_TOKEN_KEY, data.accessToken)
    writeToken(REFRESH_TOKEN_KEY, data.refreshToken)
  }

  function clearSession() {
    accessToken.value = ''
    refreshToken.value = ''
    me.value = null
    clearTokens()
  }

  async function fetchMe() {
    if (!accessToken.value) return null
    const response = await authApi.me()
    me.value = response.data.data
    return me.value
  }

  async function loginByAccount(account: string, password: string, captcha?: { id: string; code: string }) {  // 第 0 步：登录成功后保存 JWT 和用户信息
    loading.value = true
    try {
      const response = await authApi.login({
        account,
        password,
        captchaId: captcha?.id,
        captchaCode: captcha?.code,
      })
      setSession(response.data.data)
    } finally {
      loading.value = false
    }
  }

  async function loginByEmail(email: string, code: string, captcha?: { id: string; code: string }) {
    loading.value = true
    try {
      const response = await authApi.loginByEmail({
        email,
        code,
        captchaId: captcha?.id,
        captchaCode: captcha?.code,
      })
      setSession(response.data.data)
    } finally {
      loading.value = false
    }
  }

  async function register(payload: {
    target: string
    code: string
    password?: string
    nickname?: string
  }) {
    loading.value = true
    try {
      const response = await authApi.register(payload)
      setSession(response.data.data)
    } finally {
      loading.value = false
    }
  }

  async function logout() {
    try {
      if (accessToken.value) {
        await authApi.logout()
      }
    } finally {
      clearSession()
    }
  }

  return {
    accessToken,
    refreshToken,
    me,
    loading,
    isLoggedIn,
    rights,
    menus,
    displayName,
    hasPriv,
    adminHomePath,
    setSession,
    clearSession,
    fetchMe,
    loginByAccount,
    loginByEmail,
    register,
    logout,
  }
})
