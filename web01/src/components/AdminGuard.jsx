import { Navigate, Outlet } from 'react-router-dom'
import { Spin } from 'antd'
import { useAuth } from '../context/AuthContext'

function AdminGuard() {
  const { isAdmin, isLoading, isAuthenticated } = useAuth()

  if (isLoading) {
    return (
      <div style={{ textAlign: 'center', padding: 120 }}>
        <Spin size="large" tip="验证管理员身份..." />
      </div>
    )
  }

  if (!isAdmin) {
    // 已登录但非管理员 → 跳转首页；未登录 → 跳转登录页
    return <Navigate to={isAuthenticated ? '/' : '/login'} replace />
  }

  return <Outlet />
}

export default AdminGuard
