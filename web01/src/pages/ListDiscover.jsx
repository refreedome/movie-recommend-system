import { useState, useEffect } from 'react'
import { useNavigate } from 'react-router-dom'
import { Card, Row, Col, Input, Typography, Button, Spin, Empty, Tag, Avatar, message } from 'antd'
import { SearchOutlined, ArrowLeftOutlined, TeamOutlined, RightOutlined } from '@ant-design/icons'
import { listApi } from '../api'
import { useAuth } from '../context/AuthContext'

const { Title } = Typography

function ListDiscover() {
  const navigate = useNavigate()
  const { isAuthenticated } = useAuth()
  const [lists, setLists] = useState([])
  const [loading, setLoading] = useState(true)
  const [keyword, setKeyword] = useState('')

  useEffect(() => {
    load()
  }, [])

  const load = async () => {
    setLoading(true)
    try {
      // 获取所有公开+共享影单（通过featured端点获取更多）
      const data = await listApi.getFeaturedLists(50)
      const filtered = (data || []).filter(l => l.type !== 'private')
      setLists(filtered)
    } catch(e) {}
    setLoading(false)
  }

  const filtered = keyword.trim()
    ? lists.filter(l => l.name.toLowerCase().includes(keyword.toLowerCase()) || (l.ownerName || '').toLowerCase().includes(keyword.toLowerCase()))
    : lists

  return (
    <div style={{ maxWidth: 1200, margin: '0 auto' }}>
      <div style={{ display: 'flex', alignItems: 'center', gap: 12, marginBottom: 24 }}>
        <Button icon={<ArrowLeftOutlined />} onClick={() => navigate(-1)} style={{ borderRadius: 20 }}>返回</Button>
        <div>
          <Title level={2} style={{ margin: 0 }}>📋 发现影单</Title>
          <div style={{ color: 'var(--text-tertiary)', fontSize: 13, marginTop: 4 }}>
            浏览社区成员分享的影单，发现更多好电影
          </div>
        </div>
      </div>

      <Input
        prefix={<SearchOutlined style={{ color: 'var(--text-tertiary)' }} />}
        placeholder="搜索影单名称或创建者..."
        value={keyword}
        onChange={e => setKeyword(e.target.value)}
        style={{ borderRadius: 16, marginBottom: 24, maxWidth: 400 }}
        allowClear
      />

      {loading ? <Spin style={{ display: 'block', padding: 60 }} /> : filtered.length === 0 ? (
        <Empty description={keyword ? '没有找到匹配的影单' : '暂无公开影单'} />
      ) : (
        <Row gutter={[16, 16]}>
          {filtered.map(l => (
            <Col key={l.id} xs={24} sm={12} md={8} lg={6}>
              <Card
                hoverable
                style={{ borderRadius: 16, height: '100%' }}
                bodyStyle={{ padding: 20 }}
                onClick={() => {
                  if (l.shareCode) navigate('/share/' + l.shareCode)
                  else navigate('/list/' + l.id)
                }}
              >
                <div style={{ fontSize: 32, marginBottom: 12 }}>📋</div>
                <div style={{ fontWeight: 700, fontSize: 16, marginBottom: 6, overflow: 'hidden', textOverflow: 'ellipsis', whiteSpace: 'nowrap' }}>
                  {l.name}
                </div>
                {l.description && (
                  <div style={{ fontSize: 13, color: 'var(--text-secondary)', marginBottom: 10, lineHeight: 1.5, overflow: 'hidden', textOverflow: 'ellipsis', display: '-webkit-box', WebkitLineClamp: 2, WebkitBoxOrient: 'vertical' }}>
                    {l.description}
                  </div>
                )}
                <div style={{ display: 'flex', alignItems: 'center', gap: 6, fontSize: 12, color: 'var(--text-tertiary)' }}>
                  <Avatar size={20} style={{ backgroundColor: '#8B5CF6', fontSize: 10 }}>{l.ownerName?.charAt(0)}</Avatar>
                  <span>{l.ownerName}</span>
                  <span>·</span>
                  <TeamOutlined />
                  <span>{l.members ? l.members.split(',').filter(Boolean).length + 1 : 1}</span>
                  <span>·</span>
                  <span>🎬 {l.movieCount || 0}部</span>
                </div>
                <div style={{ marginTop: 12, display: 'flex', gap: 4 }}>
                  <Tag color={l.type === 'public' ? 'orange' : 'green'} style={{ borderRadius: 10, margin: 0 }}>
                    {l.type === 'public' ? '公开' : '共享'}
                  </Tag>
                </div>
              </Card>
            </Col>
          ))}
        </Row>
      )}
    </div>
  )
}

export default ListDiscover
