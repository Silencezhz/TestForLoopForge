import { useState, type FormEvent } from 'react'
import { useLocation, useNavigate } from 'react-router-dom'
import { login as apiLogin } from '../api/auth'
import { useAuth } from '../auth/AuthContext'

interface ApiErrorLike {
  response?: {
    status?: number
    data?: { code?: string; message?: string }
    headers?: Record<string, string | undefined>
  }
}

export function mapError(err: unknown): string {
  const e = err as ApiErrorLike
  const status = e.response?.status
  const code = e.response?.data?.code
  const message = e.response?.data?.message

  if (status === 429) {
    const retryAfter = e.response?.headers?.['retry-after']
    const minutes = retryAfter ? Math.max(1, Math.ceil(Number(retryAfter) / 60)) : 15
    return `尝试次数过多，请 ${minutes} 分钟后重试`
  }
  if (code === 'AUTH_INVALID_CREDENTIALS' || status === 401) {
    return '账号或密码错误'
  }
  if (code === 'AUTH_BAD_REQUEST' || status === 400) {
    return '用户名和密码不能为空'
  }
  if (message) {
    return message
  }
  return '系统繁忙，请稍后再试'
}

export default function LoginPage() {
  const [username, setUsername] = useState('')
  const [password, setPassword] = useState('')
  const [rememberMe, setRememberMe] = useState(false)
  const [error, setError] = useState('')
  const [pending, setPending] = useState(false)

  const auth = useAuth()
  const navigate = useNavigate()
  const location = useLocation()

  function redirectTarget(): string {
    const param = new URLSearchParams(location.search).get('redirect')
    if (param && param.startsWith('/') && !param.startsWith('//')) {
      return param
    }
    return '/'
  }

  async function handleSubmit(e: FormEvent) {
    e.preventDefault()
    if (pending) {
      return
    }
    if (!username.trim() || !password) {
      setError('用户名和密码不能为空')
      return
    }
    setError('')
    setPending(true)
    try {
      const resp = await apiLogin(username, password, rememberMe)
      auth.login(resp.token, resp.user, rememberMe)
      navigate(redirectTarget(), { replace: true })
    } catch (err) {
      setError(mapError(err))
    } finally {
      setPending(false)
    }
  }

  return (
    <div className="login-page">
      <form onSubmit={handleSubmit} noValidate>
        {error && (
          <div role="alert" className="login-error">
            {error}
          </div>
        )}

        <div>
          <label htmlFor="username">用户名</label>
          <input
            id="username"
            name="username"
            value={username}
            onChange={(e) => setUsername(e.target.value)}
            autoFocus
            aria-invalid={Boolean(error)}
          />
        </div>

        <div>
          <label htmlFor="password">密码</label>
          <input
            id="password"
            name="password"
            type="password"
            value={password}
            onChange={(e) => setPassword(e.target.value)}
            aria-invalid={Boolean(error)}
          />
        </div>

        <div>
          <label>
            <input
              type="checkbox"
              checked={rememberMe}
              onChange={(e) => setRememberMe(e.target.checked)}
            />
            记住我
          </label>
        </div>

        <button type="submit" disabled={pending}>
          {pending ? '登录中…' : '登录'}
        </button>
      </form>
    </div>
  )
}
