import { createContext, useContext, useEffect, useState, type ReactNode } from 'react'
import { me } from '../api/auth'
import { clearAuth, getStoredUser, getToken, saveAuth } from './storage'
import type { UserInfo } from '../api/auth'

interface AuthContextValue {
  user: UserInfo | null
  loading: boolean
  login: (token: string, user: UserInfo, rememberMe: boolean) => void
  logout: () => void
}

const AuthContext = createContext<AuthContextValue | null>(null)

export function AuthProvider({ children }: { children: ReactNode }) {
  const [user, setUser] = useState<UserInfo | null>(() => getStoredUser())
  const [loading, setLoading] = useState<boolean>(() => Boolean(getToken()))

  useEffect(() => {
    let cancelled = false
    async function restore() {
      const token = getToken()
      if (!token) {
        setUser(null)
        setLoading(false)
        return
      }
      try {
        const current = await me()
        if (!cancelled) {
          setUser(current)
        }
      } catch {
        clearAuth()
        if (!cancelled) {
          setUser(null)
        }
      } finally {
        if (!cancelled) {
          setLoading(false)
        }
      }
    }
    void restore()
    return () => {
      cancelled = true
    }
  }, [])

  function login(token: string, u: UserInfo, rememberMe: boolean) {
    saveAuth(token, u, rememberMe)
    setUser(u)
  }

  function logout() {
    clearAuth()
    setUser(null)
  }

  return (
    <AuthContext.Provider value={{ user, loading, login, logout }}>
      {children}
    </AuthContext.Provider>
  )
}

// eslint-disable-next-line react-refresh/only-export-components
export function useAuth(): AuthContextValue {
  const ctx = useContext(AuthContext)
  if (!ctx) {
    throw new Error('useAuth must be used within an AuthProvider')
  }
  return ctx
}
