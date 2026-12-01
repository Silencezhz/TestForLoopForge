import { beforeEach, describe, expect, it } from 'vitest'
import { clearAuth, getStoredUser, getToken, saveAuth } from './storage'
import type { UserInfo } from '../api/auth'

const user: UserInfo = { id: 1, username: 'admin', displayName: '管理员', roles: ['ADMIN'] }

describe('storage', () => {
  beforeEach(() => {
    window.localStorage.clear()
    window.sessionStorage.clear()
  })

  it('saves to sessionStorage when rememberMe is false', () => {
    saveAuth('tok', user, false)
    expect(window.sessionStorage.getItem('admin.token')).toBe('tok')
    expect(window.localStorage.getItem('admin.token')).toBeNull()
  })

  it('saves to localStorage when rememberMe is true', () => {
    saveAuth('tok', user, true)
    expect(window.localStorage.getItem('admin.token')).toBe('tok')
    expect(window.sessionStorage.getItem('admin.token')).toBeNull()
  })

  it('clears both storages', () => {
    window.localStorage.setItem('admin.token', 'a')
    window.sessionStorage.setItem('admin.token', 'b')
    clearAuth()
    expect(window.localStorage.getItem('admin.token')).toBeNull()
    expect(window.sessionStorage.getItem('admin.token')).toBeNull()
  })

  it('getToken prefers existing token', () => {
    window.sessionStorage.setItem('admin.token', 'session-tok')
    expect(getToken()).toBe('session-tok')
  })

  it('getStoredUser parses stored user', () => {
    window.sessionStorage.setItem('admin.user', JSON.stringify(user))
    expect(getStoredUser()).toEqual(user)
  })
})
