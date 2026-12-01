import axios, { AxiosError } from 'axios'
import { clearAuth, getToken } from '../auth/storage'

export const http = axios.create({
  baseURL: '/api',
  timeout: 10000,
})

http.interceptors.request.use((config) => {
  const token = getToken()
  if (token) {
    config.headers.Authorization = `Bearer ${token}`
  }
  return config
})

http.interceptors.response.use(
  (response) => response,
  (error: AxiosError<{ code?: string; message?: string }>) => {
    const status = error.response?.status
    const isLoginRequest = error.config?.url === '/auth/login'
    // 登录接口自身的 401（凭据错误）不触发全局清理与跳转
    if (status === 401 && !isLoginRequest) {
      clearAuth()
      if (window.location.pathname !== '/login') {
        const redirect = encodeURIComponent(window.location.pathname + window.location.search)
        window.location.assign(`/login?redirect=${redirect}`)
      }
    }
    return Promise.reject(error)
  },
)
