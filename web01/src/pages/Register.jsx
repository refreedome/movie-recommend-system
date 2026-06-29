import { useState } from 'react'
import { Card, Form, Input, Button, Alert, Space, Typography } from 'antd'
import { useNavigate, Link } from 'react-router-dom'
import { useAuth } from '../context/AuthContext'
import { UserAddOutlined } from '@ant-design/icons'

const { Title, Text } = Typography

function Register() {
  const [loading, setLoading] = useState(false)
  const [error, setError] = useState('')
  const [success, setSuccess] = useState('')
  const navigate = useNavigate()
  const { register } = useAuth()
  
  const handleSubmit = async (values) => {
    setLoading(true)
    setError('')
    setSuccess('')
    
    try {
      await register(values.username, values.password, values.email, values.phone)
      setSuccess('注册成功，正在跳转到登录页面...')
      setTimeout(() => {
        navigate('/login')
      }, 1500)
    } catch (error) {
      setError(error.message || '注册失败，请稍后重试')
    } finally {
      setLoading(false)
    }
  }

  return (
    <div style={{ maxWidth: 420, margin: '40px auto' }}>
      <div style={{
        background: 'linear-gradient(135deg, #1a1a2e 0%, #16213e 50%, #0f3460 100%)',
        borderRadius: '20px 20px 0 0',
        padding: '32px 24px',
        textAlign: 'center',
      }}>
        <Title level={3} style={{ color: '#fff', marginBottom: 8 }}>
          <UserAddOutlined style={{ marginRight: 8 }} />
          创建账号
        </Title>
        <Text style={{ color: 'rgba(255,255,255,0.6)', fontSize: 14 }}>注册后即可享受个性化电影推荐</Text>
      </div>
      <Card style={{ borderRadius: '0 0 20px 20px', borderTop: 0 }}>
        {error && <Alert message={error} type="error" style={{ marginBottom: 20, borderRadius: 12 }} />}
        {success && <Alert message={success} type="success" style={{ marginBottom: 20, borderRadius: 12 }} />}
        <Form onFinish={handleSubmit} layout="vertical" style={{ marginTop: 8 }}>
          <Form.Item 
            name="username" 
            label="用户名"
            rules={[{ required: true, message: '请输入用户名' }]}
          >
            <Input placeholder="请输入用户名" style={{ borderRadius: 12 }} />
          </Form.Item>
          
          <Form.Item 
            name="email" 
            label="邮箱"
            rules={[{ required: true, message: '请输入邮箱' }, { type: 'email', message: '请输入有效的邮箱地址' }]}
          >
            <Input placeholder="请输入邮箱" style={{ borderRadius: 12 }} />
          </Form.Item>
          
          <Form.Item 
            name="phone" 
            label="手机号"
            rules={[{ pattern: /^1[3-9]\d{9}$/, message: '请输入有效的手机号' }]}
          >
            <Input placeholder="请输入手机号（选填）" style={{ borderRadius: 12 }} />
          </Form.Item>
          
          <Form.Item 
            name="password" 
            label="密码"
            rules={[{ required: true, message: '请输入密码' }, { min: 6, message: '密码长度至少为6位' }]}
          >
            <Input.Password placeholder="请输入密码" style={{ borderRadius: 12 }} />
          </Form.Item>
          
          <Form.Item>
            <Button 
              type="primary" 
              htmlType="submit" 
              loading={loading} 
              block
              style={{ 
                borderRadius: 20, 
                height: 44, 
                fontWeight: 600,
                fontSize: 15,
              }}
            >
              注册
            </Button>
          </Form.Item>
          
          <div style={{ textAlign: 'center' }}>
            已有账号？ <Link to="/login" style={{ fontWeight: 600 }}>立即登录</Link>
          </div>
        </Form>
      </Card>
    </div>
  )
}

export default Register