import axios, { type AxiosError, type InternalAxiosRequestConfig } from 'axios'
import { ElMessage } from 'element-plus'
import type { ApiResponse, TokenResponse } from '@/types'

const baseURL = '/api/v1'

export const ACCESS_TOKEN_KEY = 'smart_learning_access_token'
export const REFRESH_TOKEN_KEY = 'smart_learning_refresh_token'

// 每个标签页独立保存登录态：新窗口/新标签页默认是未登录，
// 同一个标签页刷新仍然保持登录。这样演示管理员/老师/学生互不覆盖。
export function readToken(key: string): string {
  const current = window.sessionStorage.getItem(key)
  if (current) {
    return current
  }
  const legacy = window.localStorage.getItem(key)
  if (legacy) {
    window.sessionStorage.setItem(key, legacy)
    window.localStorage.removeItem(key)
    return legacy
  }
  return ''
}

export function writeToken(key: string, value: string) {  // 第 0 步：把 JWT 存到当前标签页的 sessionStorage
  window.sessionStorage.setItem(key, value)
  window.localStorage.removeItem(key)
}

export function clearTokens() {
  window.sessionStorage.removeItem(ACCESS_TOKEN_KEY)
  window.sessionStorage.removeItem(REFRESH_TOKEN_KEY)
  window.localStorage.removeItem(ACCESS_TOKEN_KEY)
  window.localStorage.removeItem(REFRESH_TOKEN_KEY)
}

const http = axios.create({ baseURL, timeout: 15000 })

http.interceptors.request.use((config: InternalAxiosRequestConfig) => {  // 第 0 步：统一给 REST 请求加 JWT
  const token = readToken(ACCESS_TOKEN_KEY)
  if (token) {
    config.headers.Authorization = `Bearer ${token}`
  }
  return config
})

let refreshing: Promise<string | null> | null = null

async function refreshAccessToken(): Promise<string | null> {
  const refreshToken = readToken(REFRESH_TOKEN_KEY)
  if (!refreshToken) return null
  if (!refreshing) {
    refreshing = axios
      .post<ApiResponse<TokenResponse>>(`${baseURL}/auth/refresh`, { refreshToken })
      .then((response) => {
        const data = response.data.data
        writeToken(ACCESS_TOKEN_KEY, data.accessToken)
        writeToken(REFRESH_TOKEN_KEY, data.refreshToken)
        return data.accessToken
      })
      .catch(() => {
        clearTokens()
        return null
      })
      .finally(() => {
        refreshing = null
      })
  }
  return refreshing
}

http.interceptors.response.use(
  (response) => response,
  async (error: AxiosError<ApiResponse<unknown>>) => {
    const status = error.response?.status
    const original = error.config as (InternalAxiosRequestConfig & { _retried?: boolean }) | undefined
    const isAuthEndpoint = original?.url?.includes('/auth/login')
      || original?.url?.includes('/auth/refresh')
      || original?.url?.includes('/auth/sms')
      || original?.url?.includes('/auth/email')

    if (status === 401 && original && !original._retried && !isAuthEndpoint) {
      original._retried = true
      const token = await refreshAccessToken()
      if (token) {
        original.headers.Authorization = `Bearer ${token}`
        return http(original)
      }
      window.location.href = '/login'
    }

    const message = error.response?.data?.message || error.message || '请求失败'
    if (status !== 401 || isAuthEndpoint) {
      ElMessage.error(message)
    }
    return Promise.reject(error)
  },
)

export default http
