import { beforeEach, describe, expect, it, vi } from 'vitest'
import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { MemoryRouter } from 'react-router-dom'
import LoginPage, { mapError } from './LoginPage'
import { AuthProvider } from '../auth/AuthContext'
import * as authApi from '../api/auth'

vi.mock('../api/auth', () => ({
  login: vi.fn(),
  logout: vi.fn(),
  me: vi.fn(),
}))

const mockedLogin = vi.mocked(authApi.login)

function renderPage() {
  return render(
    <MemoryRouter initialEntries={['/login']}>
      <AuthProvider>
        <LoginPage />
      </AuthProvider>
    </MemoryRouter>,
  )
}

describe('LoginPage', () => {
  beforeEach(() => {
    vi.clearAllMocks()
    window.localStorage.clear()
    window.sessionStorage.clear()
  })

  it('renders form fields', () => {
    renderPage()
    expect(screen.getByLabelText('用户名')).toBeInTheDocument()
    expect(screen.getByLabelText('密码')).toBeInTheDocument()
    expect(screen.getByRole('button', { name: '登录' })).toBeInTheDocument()
  })

  it('shows client-side error for empty fields', async () => {
    const user = userEvent.setup()
    renderPage()
    await user.click(screen.getByRole('button', { name: '登录' }))
    expect(screen.getByRole('alert')).toHaveTextContent('用户名和密码不能为空')
  })

  it('disables submit button while pending', async () => {
    let resolve!: (value: unknown) => void
    mockedLogin.mockImplementation(
      () =>
        new Promise((r) => {
          resolve = r
        }),
    )
    const user = userEvent.setup()
    renderPage()
    await user.type(screen.getByLabelText('用户名'), 'admin')
    await user.type(screen.getByLabelText('密码'), 'Admin@123456')
    await user.click(screen.getByRole('button', { name: '登录' }))
    expect(screen.getByRole('button')).toBeDisabled()
    resolve({
      token: 't',
      expiresIn: 7200,
      user: { id: 1, username: 'admin', displayName: '管理员', roles: ['ADMIN'] },
    })
  })

  it('shows server error above form', async () => {
    mockedLogin.mockRejectedValue({
      response: {
        status: 401,
        data: { code: 'AUTH_INVALID_CREDENTIALS', message: '账号或密码错误' },
        headers: {},
      },
    })
    const user = userEvent.setup()
    renderPage()
    await user.type(screen.getByLabelText('用户名'), 'admin')
    await user.type(screen.getByLabelText('密码'), 'wrong')
    await user.click(screen.getByRole('button', { name: '登录' }))
    expect(await screen.findByRole('alert')).toHaveTextContent('账号或密码错误')
  })

  it('maps 429 error to retry message', () => {
    const result = mapError({
      response: {
        status: 429,
        data: { code: 'AUTH_TOO_MANY_ATTEMPTS' },
        headers: { 'retry-after': '900' },
      },
    })
    expect(result).toContain('15 分钟后重试')
  })
})
