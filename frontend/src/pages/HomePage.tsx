import { useNavigate } from 'react-router-dom'
import { logout as apiLogout } from '../api/auth'
import { useAuth } from '../auth/AuthContext'

export default function HomePage() {
  const auth = useAuth()
  const navigate = useNavigate()

  async function handleLogout() {
    try {
      await apiLogout()
    } catch {
      // 无论成功失败都清理本地登录态
    }
    auth.logout()
    navigate('/login', { replace: true })
  }

  return (
    <div>
      <h1>后台管理系统</h1>
      {auth.user && <p>欢迎，{auth.user.displayName || auth.user.username}</p>}
      <button onClick={handleLogout}>退出登录</button>
    </div>
  )
}
