import { useState, useEffect } from 'react'
import { useParams, useNavigate } from 'react-router-dom'
import { Card, Button, Typography, Tag, Avatar, Input, Divider, Spin, message, Popconfirm } from 'antd'
import { ArrowLeftOutlined, LikeOutlined, MessageOutlined, SendOutlined, DeleteOutlined } from '@ant-design/icons'
import { squarePostApi } from '../api'
import { useAuth } from '../context/AuthContext'

const { Title, Text } = Typography
const postTypeLabels = { recommend: '🎯 推荐', ask: '❓ 求推荐', discuss: '💬 讨论', review: '📝 影评' }
const postTypeColors = { recommend: 'red', ask: 'blue', discuss: 'purple', review: 'green' }

function ForumDetail() {
  const { id } = useParams()
  const { isAuthenticated, user } = useAuth()
  const navigate = useNavigate()
  const [post, setPost] = useState(null)
  const [loading, setLoading] = useState(true)
  const [commentText, setCommentText] = useState('')
  const [submitting, setSubmitting] = useState(false)

  const load = async () => {
    setLoading(true)
    try { setPost(await squarePostApi.detail(id)) } catch(e) { message.error('帖子不存在') }
    setLoading(false)
  }

  useEffect(() => { load() }, [id])

  const handleLike = async () => {
    try { await squarePostApi.like(id); load() } catch(e) {}
  }

  const handleComment = async () => {
    if (!isAuthenticated) return message.warning('请先登录')
    if (!commentText.trim()) return
    setSubmitting(true)
    try {
      await squarePostApi.comment(id, { content: commentText.trim(), isAnonymous: false })
      setCommentText('')
      load()
    } catch(e) { message.error('评论失败') }
    setSubmitting(false)
  }

  if (loading) return <Spin size="large" style={{ display: 'block', padding: 80 }} />
  if (!post) return <div style={{ textAlign: 'center', padding: 80, color: 'var(--text-tertiary)' }}>帖子不存在</div>

  return (
    <div style={{ maxWidth: 760, margin: '0 auto' }}>
      {/* 返回 */}
      <Button icon={<ArrowLeftOutlined />} onClick={() => navigate('/forum')} style={{ borderRadius: 20, marginBottom: 20 }}>
        返回广场
      </Button>

      {/* 帖子正文 */}
      <Card style={{
        borderRadius: 16, marginBottom: 20, background: 'var(--bg-secondary)',
        border: '1px solid var(--border-color)'
      }}>
        <div style={{ display: 'flex', alignItems: 'center', gap: 10, marginBottom: 16 }}>
          <Avatar size={44} style={{ backgroundColor: post.isAnonymous ? '#555' : '#8B5CF6', fontSize: 18 }}>
            {post.username?.charAt(0)}
          </Avatar>
          <div>
            <div style={{ fontWeight: 600, fontSize: 14, color: 'var(--text-primary)' }}>{post.username}</div>
            <div style={{ fontSize: 12, color: 'var(--text-tertiary)' }}>
              {post.createdAt ? new Date(post.createdAt).toLocaleString('zh-CN') : ''}
            </div>
          </div>
          <Tag color={postTypeColors[post.postType] || 'default'} style={{ borderRadius: 10, marginLeft: 'auto' }}>
            {postTypeLabels[post.postType] || post.postType}
          </Tag>
        </div>

        <Title level={3} style={{ marginBottom: 12, color: 'var(--text-primary)' }}>{post.title}</Title>
        <div style={{
          color: 'var(--text-secondary)', fontSize: 15, lineHeight: 2,
          whiteSpace: 'pre-wrap', marginBottom: 20
        }}>
          {post.content}
        </div>

        {post.movie && (
          <Card
            size="small" hoverable
            style={{ marginBottom: 16, borderRadius: 12, background: 'var(--bg-tertiary)' }}
            onClick={() => navigate(`/movie/${post.movie.id}`)}
          >
            <div style={{ display: 'flex', gap: 12, alignItems: 'center' }}>
              <img src={post.movie.poster} alt="" style={{ width: 48, height: 72, objectFit: 'cover', borderRadius: 6 }} />
              <div>
                <div style={{ fontWeight: 600 }}>{post.movie.title}</div>
                <div style={{ fontSize: 12, color: '#feca57' }}>⭐ {post.movie.rating}</div>
              </div>
            </div>
          </Card>
        )}

        <div style={{ display: 'flex', gap: 20, alignItems: 'center' }}>
          <Button icon={<LikeOutlined />} onClick={handleLike} style={{ borderRadius: 16 }}>
            {post.likes || 0} 赞
          </Button>
          <span style={{ color: 'var(--text-tertiary)' }}>
            <MessageOutlined /> {post.comments?.length || 0} 条评论
          </span>
        </div>
      </Card>

      {/* 评论区 */}
      <Card title={`评论 (${post.comments?.length || 0})`} style={{ borderRadius: 16, background: 'var(--bg-secondary)' }}>
        {post.comments?.map(c => (
          <div key={c.id} style={{
            display: 'flex', gap: 10, padding: '12px 0',
            borderBottom: '1px solid var(--border-color-light)'
          }}>
            <Avatar size={32} style={{ backgroundColor: '#8B5CF6', flexShrink: 0 }}>
              {c.username?.charAt(0)}
            </Avatar>
            <div style={{ flex: 1 }}>
              <div style={{ display: 'flex', alignItems: 'center', gap: 8 }}>
                <span style={{ fontWeight: 500, color: 'var(--text-primary)', fontSize: 13 }}>{c.username}</span>
                <span style={{ color: 'var(--text-tertiary)', fontSize: 11 }}>
                  {c.createdAt ? new Date(c.createdAt).toLocaleString('zh-CN') : ''}
                </span>
              </div>
              <div style={{ color: 'var(--text-secondary)', fontSize: 14, marginTop: 4, lineHeight: 1.6 }}>{c.content}</div>
            </div>
          </div>
        ))}
        {(!post.comments || post.comments.length === 0) && (
          <div style={{ textAlign: 'center', padding: 24, color: 'var(--text-tertiary)' }}>暂无评论</div>
        )}

        {isAuthenticated && (
          <div style={{ display: 'flex', gap: 10, marginTop: 20, paddingTop: 16, borderTop: '1px solid var(--border-color)' }}>
            <Input
              placeholder="写下你的评论..."
              value={commentText}
              onChange={e => setCommentText(e.target.value)}
              onPressEnter={handleComment}
              style={{ borderRadius: 20 }}
            />
            <Button type="primary" icon={<SendOutlined />} onClick={handleComment} loading={submitting} style={{ borderRadius: 20 }}>
              发送
            </Button>
          </div>
        )}
        {!isAuthenticated && (
          <div style={{ textAlign: 'center', padding: 12, color: 'var(--text-tertiary)' }}>
            <Button type="link" onClick={() => navigate('/login')}>登录后发表评论</Button>
          </div>
        )}
      </Card>
    </div>
  )
}

export default ForumDetail
