import type { UserInfo } from '../api/auth'

const TOKEN_KEY = 'admin.token'
const USER_KEY = 'admin.user'

/**
 * 保存登录态：rememberMe=true 用 localStorage，否则用 sessionStorage；写入前清空另一侧。
 */
export function saveAuth(token: string, user: UserInfo, rememberMe: boolean): void {
  clearAuth()
  const store = rememberMe ? window.localStorage : window.sessionStorage
  store.setItem(TOKEN_KEY, token)
  store.setItem(USER_KEY, JSON.stringify(user))
}

export function getToken(): string | null {
  return window.localStorage.getItem(TOKEN_KEY) ?? window.sessionStorage.getItem(TOKEN_KEY)
}

export function getStoredUser(): UserInfo | null {
  const raw = window.localStorage.getItem(USER_KEY) ?? window.sessionStorage.getItem(USER_KEY)
  if (!raw) {
    return null
  }
  try {
    return JSON.parse(raw) as UserInfo
  } catch {
    return null
  }
}

export function clearAuth(): void {
  window.localStorage.removeItem(TOKEN_KEY)
  window.localStorage.removeItem(USER_KEY)
  window.sessionStorage.removeItem(TOKEN_KEY)
  window.sessionStorage.removeItem(USER_KEY)
}
