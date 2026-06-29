import { useState, useEffect } from 'react'
import { Link, Outlet, useNavigate, useLocation } from 'react-router-dom'
import { Menu, Layout, Button, Avatar, Dropdown, Badge } from 'antd'
import { HomeOutlined, UserOutlined, LoginOutlined, AppstoreOutlined, LogoutOutlined, SearchOutlined, FireOutlined, SettingOutlined, DashboardOutlined, BellOutlined, BulbOutlined } from '@ant-design/icons'
import { useAuth } from '../context/AuthContext'
import { notificationApi, messageApi } from '../api'
import AIAssistant from './AIAssistant'
import FriendPanel from './FriendPanel'

const { Header, Content, Footer } = Layout

function LayoutComponent() {
  const [current, setCurrent] = useState('home')
  const [unreadTotal, setUnreadTotal] = useState(0)
  const [darkMode, setDarkMode] = useState(() => localStorage.getItem('theme') === 'dark')
  const navigate = useNavigate()
  const location = useLocation()
  const { user, isAuthenticated, isAdmin, logout } = useAuth()

  useEffect(() => {
    document.body.setAttribute('data-theme', darkMode ? 'dark' : 'light')
    localStorage.setItem('theme', darkMode ? 'dark' : 'light')
  }, [darkMode])

  const toggleTheme = () => setDarkMode(prev => !prev)

  useEffect(() => {
    if (!isAuthenticated) return
    const fetchUnread = () => {
      messageApi.getUnreadCount().then(c => setUnreadTotal(c || 0)).catch(() => {})
    }
    fetchUnread()
    const timer = setInterval(fetchUnread, 5000)
    // 监听好友面板的已读事件
    const onRead = () => fetchUnread()
    window.addEventListener('messages-read', onRead)
    return () => {
      clearInterval(timer)
      window.removeEventListener('messages-read', onRead)
    }
  }, [isAuthenticated])
  
  // 根据当前路由更新导航栏选中状态
  useEffect(() => {
    const path = location.pathname
    if (path === '/') {
      setCurrent('home')
    } else if (path === '/explore') {
      setCurrent('explore')
    } else if (path === '/lists') {
      setCurrent('lists')
    } else if (path === '/square') {
      setCurrent('square')
    } else if (path === '/profile') {
      setCurrent('profile')
    }
  }, [location.pathname])
  
  const handleMenuClick = (e) => {
    setCurrent(e.key)
  }
  
  const handleLogout = () => {
    logout()
    navigate('/login')
  }
  
  const menuItems = [
    { 
      key: 'home', 
      label: <Link to="/" style={{ color: 'var(--text-secondary)' }}>首页</Link>, 
      icon: <HomeOutlined />,
      style: {
        marginRight: 24,
        transition: 'all 0.3s ease',
        position: 'relative'
      }
    },
    { 
      key: 'explore', 
      label: <Link to="/explore" style={{ color: 'var(--text-secondary)' }}>探索</Link>, 
      icon: <SearchOutlined />,
      style: {
        marginRight: 24,
        transition: 'all 0.3s ease',
        position: 'relative'
      }
    },
    { 
      key: 'lists', 
      label: <Link to="/lists" style={{ color: 'var(--text-secondary)' }}>影单</Link>, 
      icon: <AppstoreOutlined />,
      style: {
        marginRight: 24,
        transition: 'all 0.3s ease',
        position: 'relative'
      }
    },
    {
      key: 'square',
      label: <Link to="/square" style={{ color: 'var(--text-secondary)' }}>广场</Link>,
      icon: <FireOutlined />
    },
    {
      key: 'profile',
      label: <Link to="/profile" style={{ color: 'var(--text-secondary)' }}>个人中心</Link>,
      icon: <UserOutlined />
    }
  ]
  
  const userMenu = (
    <Menu>
      {isAdmin ? (
        <>
          <Menu.Item key="admin-dashboard" icon={<DashboardOutlined />}>
            <Link to="/admin">管理后台</Link>
          </Menu.Item>
          <Menu.Divider />
          <Menu.Item key="logout" icon={<LogoutOutlined />} onClick={handleLogout}>
            退出登录
          </Menu.Item>
        </>
      ) : (
        <>
          <Menu.Item key="profile" icon={<UserOutlined />}>
            <Link to="/profile">个人中心</Link>
          </Menu.Item>
          <Menu.Item key="settings" icon={<SettingOutlined />}>
            <Link to="/profile">设置</Link>
          </Menu.Item>
          <Menu.Divider />
          <Menu.Item key="logout" icon={<LogoutOutlined />} onClick={handleLogout}>
            退出登录
          </Menu.Item>
        </>
      )}
    </Menu>
  )

  return (
    <Layout className="layout">
      <Header style={{ 
        display: 'flex', 
        alignItems: 'center', 
        justifyContent: 'space-between', 
        padding: '0 32px', 
        backgroundColor: 'var(--bg-secondary)', 
        boxShadow: '0 2px 8px rgba(0, 0, 0, 0.1)',
        position: 'sticky',
        top: 0,
        zIndex: 100,
        borderBottom: '1px solid var(--border-color)'
      }}>
        <div style={{ display: 'flex', alignItems: 'center' }}>
          <h1 className="site-title">电影推荐</h1>
          <Menu 
            mode="horizontal" 
            selectedKeys={[current]} 
            onClick={handleMenuClick} 
            items={menuItems}
            style={{ 
              borderBottom: 0, 
              backgroundColor: 'transparent',
              fontSize: 14,
              fontWeight: 600,
              letterSpacing: '0.5px'
            }}
            theme="light"
          />
        </div>
        <div style={{ display: 'flex', alignItems: 'center', gap: 20 }}>
          {isAdmin && (
            <Button
              type="text"
              icon={<DashboardOutlined />}
              style={{
                color: 'var(--text-secondary)',
                fontSize: 14,
                fontWeight: 600,
                letterSpacing: '0.5px',
              }}
            >
              <Link to="/admin" style={{ color: 'var(--text-secondary)' }}>管理后台</Link>
            </Button>
          )}
          {isAuthenticated && (
            <Badge count={unreadTotal} size="small" offset={[-2, 2]}>
              <Button
                type="text"
                icon={<BellOutlined style={{ fontSize: 18 }} />}
                title="消息"
                style={{ color: 'var(--text-secondary)' }}
                onClick={() => document.querySelector('.friend-panel-toggle')?.click()}
              />
            </Badge>
          )}
          <Button
            type="text"
            icon={<BulbOutlined style={{ fontSize: 18, color: darkMode ? '#feca57' : 'var(--text-secondary)' }} />}
            onClick={toggleTheme}
            title={darkMode ? '切换亮色模式' : '切换暗色模式'}
          />
          {isAuthenticated && user ? (
            <Dropdown overlay={userMenu} trigger={['click']}>
              <div style={{
                display: 'flex',
                alignItems: 'center',
                gap: 10,
                cursor: 'pointer',
                padding: '6px 14px 6px 6px',
                borderRadius: 40,
                background: 'linear-gradient(135deg, rgba(229,34,7,0.08) 0%, rgba(255,255,255,0.9) 100%)',
                border: '1px solid rgba(229,34,7,0.15)',
                transition: 'all 0.3s ease',
                boxShadow: '0 1px 4px rgba(0,0,0,0.06)'
              }}
                onMouseEnter={e => {
                  e.currentTarget.style.boxShadow = '0 2px 12px rgba(229,34,7,0.15)'
                  e.currentTarget.style.borderColor = 'rgba(229,34,7,0.35)'
                  e.currentTarget.style.background = 'linear-gradient(135deg, rgba(229,34,7,0.12) 0%, rgba(255,255,255,0.95) 100%)'
                }}
                onMouseLeave={e => {
                  e.currentTarget.style.boxShadow = '0 1px 4px rgba(0,0,0,0.06)'
                  e.currentTarget.style.borderColor = 'rgba(229,34,7,0.15)'
                  e.currentTarget.style.background = 'linear-gradient(135deg, rgba(229,34,7,0.08) 0%, rgba(255,255,255,0.9) 100%)'
                }}
              >
                <Avatar size={32} style={{
                  backgroundColor: '#e52207',
                  boxShadow: '0 2px 8px rgba(229,34,7,0.25)',
                  fontWeight: 700,
                  fontSize: 14
                }}>{user.username.charAt(0)}</Avatar>
                <span style={{
                  fontWeight: 600,
                  fontFamily: 'var(--font-family-body)',
                  fontSize: 14,
                  color: 'var(--text-primary)',
                  letterSpacing: '0.3px'
                }}>{user.nickname || user.username}</span>
                {isAdmin && (
                  <span style={{
                    background: 'linear-gradient(135deg, #e52207, #ff6b35)',
                    color: '#fff',
                    fontSize: 11,
                    padding: '1px 8px',
                    borderRadius: 10,
                    fontWeight: 700,
                    letterSpacing: 0.5,
                  }}>管理员</span>
                )}
              </div>
            </Dropdown>
          ) : (
            <>
              <Button 
                type="link" 
                icon={<LoginOutlined />} 
                style={{ 
                  color: 'var(--text-secondary)',
                  fontSize: 14,
                  fontWeight: 600,
                  letterSpacing: '0.5px',
                  transition: 'all 0.3s ease'
                }}
              >
                <Link to="/login" style={{ color: 'var(--text-secondary)' }}>登录</Link>
              </Button>
              <Button 
                type="primary" 
                style={{ 
                  backgroundColor: 'var(--primary)', 
                  borderColor: 'var(--primary)',
                  borderRadius: '24px',
                  padding: '8px 24px',
                  fontWeight: 600,
                  letterSpacing: '0.5px',
                  boxShadow: '0 2px 8px rgba(229, 34, 7, 0.2)',
                  transition: 'all 0.3s ease'
                }}
              >
                <Link to="/register" style={{ color: 'white' }}>注册</Link>
              </Button>
            </>
          )}
        </div>
      </Header>
      <Content style={{ 
        padding: '60px 0', 
        minHeight: 'calc(100vh - 160px)', 
        backgroundColor: 'var(--bg-primary)',
        position: 'relative'
      }}>
        <div className="container">
          <Outlet />
        </div>
      </Content>
      <Footer style={{ 
        textAlign: 'center', 
        backgroundColor: 'var(--bg-secondary)', 
        borderTop: '1px solid var(--border-color)', 
        color: 'var(--text-tertiary)',
        padding: '32px 0',
        fontSize: 14,
        letterSpacing: '0.5px',
        fontFamily: 'var(--font-family)'
      }}>
        电影推荐系统 ©{new Date().getFullYear()} 版权所有
      </Footer>
      <AIAssistant />
      <FriendPanel />
    </Layout>
  )
}

export default LayoutComponent