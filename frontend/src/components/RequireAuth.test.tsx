import { beforeEach, describe, expect, it, vi } from 'vitest'
import { render, screen } from '@testing-library/react'
import { MemoryRouter, Route, Routes } from 'react-router-dom'
import RequireAuth from './RequireAuth'
import { AuthProvider } from '../auth/AuthContext'
import * as authApi from '../api/auth'

vi.mock('../api/auth', () => ({
  login: vi.fn(),
  logout: vi.fn(),
  me: vi.fn(),
}))

function renderProtected() {
  return render(
    <MemoryRouter initialEntries={['/']}>
      <AuthProvider>
        <Routes>
          <Route path="/login" element={<div>login page</div>} />
          <Route
            path="/"
            element={
              <RequireAuth>
                <div>home</div>
              </RequireAuth>
            }
          />
        </Routes>
      </AuthProvider>
    </MemoryRouter>,
  )
}

describe('RequireAuth', () => {
  beforeEach(() => {
    vi.clearAllMocks()
    window.localStorage.clear()
    window.sessionStorage.clear()
  })

  it('redirects to login when unauthenticated', async () => {
    renderProtected()
    expect(await screen.findByText('login page')).toBeInTheDocument()
  })

  it('renders children when authenticated', async () => {
    vi.mocked(authApi.me).mockResolvedValue({
      id: 1,
      username: 'admin',
      displayName: '管理员',
      roles: ['ADMIN'],
    })
    window.sessionStorage.setItem('admin.token', 'tok')
    renderProtected()
    expect(await screen.findByText('home')).toBeInTheDocument()
  })
})
