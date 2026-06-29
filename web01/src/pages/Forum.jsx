import { useState, useEffect } from 'react'
import { useNavigate } from 'react-router-dom'
import { Card, Button, Typography, Tag, Avatar, List, Spin, Select, message, Empty } from 'antd'
import { PlusOutlined, LikeOutlined, MessageOutlined, FireOutlined, ClockCircleOutlined, ArrowLeftOutlined } from '@ant-design/icons'
import { squarePostApi } from '../api'
import { useAuth } from '../context/AuthContext'

const { Title } = Typography
const postTypeLabels = { recommend: '🎯 推荐', ask: '❓ 求推荐', discuss: '💬 讨论', review: '📝 影评' }
const postTypeColors = { recommend: 'red', ask: 'blue', discuss: 'purple', review: 'green' }

function Forum() {
  const [posts, setPosts] = useState([])
  const [loading, setLoading] = useState(true)
  const [sortBy, setSortBy] = useState('latest')
  const [postType, setPostType] = useState(null)
  const navigate = useNavigate()
  const { isAuthenticated } = useAuth()

  const load = async () => {
    setLoading(true)
    try {
      const data = await squarePostApi.list(0, 50, postType)
      let list = data?.posts || []
      if (sortBy === 'hot') list = [...list].sort((a, b) => (b.likes || 0) - (a.likes || 0))
      setPosts(list)
    } catch(e) {}
    setLoading(false)
  }

  useEffect(() => { load() }, [postType, sortBy])

  return (
    <div style={{ maxWidth: 800, margin: '0 auto' }}>
      {/* 顶部 */}
      <div style={{
        display: 'flex', justifyContent: 'space-between', alignItems: 'center',
        marginBottom: 24, paddingBottom: 16, borderBottom: '1px solid var(--border-color)'
      }}>
        <div style={{ display: 'flex', alignItems: 'center', gap: 12 }}>
          <Button icon={<ArrowLeftOutlined />} onClick={() => navigate('/square')} style={{ borderRadius: 20 }}>广场</Button>
          <div>
            <Title level={2} style={{ margin: 0, color: 'var(--text-primary)' }}>🎬 影迷茶话会</Title>
            <div style={{ color: 'var(--text-tertiary)', fontSize: 13, marginTop: 4 }}>
              分享你的电影观点，发现更多好电影
            </div>
          </div>
        </div>
        <Button
          type="primary" size="large" icon={<PlusOutlined />}
          onClick={() => isAuthenticated ? navigate('/forum/new') : message.warning('请先登录')}
          style={{ borderRadius: 20, height: 44, padding: '0 28px' }}
        >
          发布帖子
        </Button>
      </div>

      {/* 筛选栏 */}
      <div style={{ display: 'flex', gap: 10, marginBottom: 20, flexWrap: 'wrap', alignItems: 'center' }}>
        <Select
          value={sortBy}
          onChange={setSortBy}
          style={{ width: 140, borderRadius: 16 }}
          options={[
            { value: 'latest', label: <span><ClockCircleOutlined /> 最新发布</span> },
            { value: 'hot', label: <span><FireOutlined /> 最热讨论</span> },
          ]}
        />
        <div style={{ display: 'flex', gap: 6 }}>
          {[{ k: null, v: '全部' }, ...Object.entries(postTypeLabels).map(([k, v]) => ({ k, v }))].map(t => (
            <Button
              key={t.k || 'all'}
              size="small"
              type={postType === t.k ? 'primary' : 'default'}
              onClick={() => setPostType(t.k)}
              style={{ borderRadius: 16 }}
            >
              {t.v}
            </Button>
          ))}
        </div>
      </div>

      {/* 帖子列表 */}
      {loading ? <Spin size="large" style={{ display: 'block', padding: 80 }} /> :
        posts.length === 0 ? <Empty description="暂无帖子" /> :
        <List
          dataSource={posts}
          renderItem={p => (
            <Card
              key={p.id}
              hoverable
              style={{ marginBottom: 12, borderRadius: 16, background: 'var(--bg-secondary)', border: '1px solid var(--border-color)' }}
              bodyStyle={{ padding: '16px 20px' }}
              onClick={() => navigate(`/forum/${p.id}`)}
            >
              <div style={{ display: 'flex', alignItems: 'flex-start', gap: 12 }}>
                <Avatar size={40} style={{ backgroundColor: p.isAnonymous ? '#555' : '#8B5CF6', flexShrink: 0 }}>
                  {p.username?.charAt(0)}
                </Avatar>
                <div style={{ flex: 1, minWidth: 0 }}>
                  <div style={{ display: 'flex', alignItems: 'center', gap: 8, marginBottom: 6 }}>
                    <Tag color={postTypeColors[p.postType] || 'default'} style={{ borderRadius: 10, margin: 0 }}>
                      {postTypeLabels[p.postType] || p.postType}
                    </Tag>
                    <span style={{ fontWeight: 600, fontSize: 16, color: 'var(--text-primary)' }}>{p.title}</span>
                  </div>
                  <div style={{
                    color: 'var(--text-secondary)', fontSize: 14, lineHeight: 1.6,
                    overflow: 'hidden', textOverflow: 'ellipsis',
                    display: '-webkit-box', WebkitLineClamp: 2, WebkitBoxOrient: 'vertical',
                    marginBottom: 8
                  }}>
                    {p.content}
                  </div>
                  <div style={{ display: 'flex', gap: 16, color: 'var(--text-tertiary)', fontSize: 12 }}>
                    <span style={{cursor:"pointer"}} onClick={(e)=>{e.stopPropagation();navigate("/profile?userId="+p.userId+"&tab=posts")}}>@{p.username}</span>
                    <span>{p.createdAt ? new Date(p.createdAt).toLocaleDateString('zh-CN') : ''}</span>
                    <span><LikeOutlined /> {p.likes || 0}</span>
                    <span><MessageOutlined /> {p.commentCount || 0}</span>
                  </div>
                </div>
              </div>
            </Card>
          )}
        />
      }
    </div>
  )
}

export default Forum
