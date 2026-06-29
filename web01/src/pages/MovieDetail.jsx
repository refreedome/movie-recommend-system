import { useState, useEffect } from 'react'
import { useParams, useNavigate, useLocation } from 'react-router-dom'
import { Card, Row, Col, Button, Tag, Spin, Alert, Input, List, Avatar, Rate, message, Divider } from 'antd'
import { ArrowLeftOutlined, LikeOutlined, DislikeOutlined, StarOutlined, CalendarOutlined, UserOutlined, BookOutlined, ClockCircleOutlined, PlusOutlined, AppstoreOutlined } from '@ant-design/icons'
import { movieApi, recommendationApi, feedbackApi, similarMovieApi, watchlistApi, listApi } from '../api'
import { useAuth } from '../context/AuthContext'

const genreMap = {
  'Drama': '剧情', 'Comedy': '喜剧', 'Action': '动作', 'Romance': '爱情',
  'Thriller': '惊悚', 'Horror': '恐怖', 'Adventure': '冒险', 'Crime': '犯罪',
  'Sci-Fi': '科幻', 'Fantasy': '奇幻', 'Animation': '动画', 'Mystery': '悬疑',
  'Documentary': '纪录片', 'War': '战争', 'Musical': '音乐剧', 'Western': '西部',
  'IMAX': 'IMAX', 'Film-Noir': '黑色电影', 'Children': '儿童', 'Sport': '体育',
}
const genreColors = {
  'Drama': '#8B5CF6', 'Comedy': '#F59E0B', 'Action': '#EF4444', 'Romance': '#EC4899',
  'Thriller': '#6366F1', 'Horror': '#1F2937', 'Adventure': '#10B981', 'Crime': '#6B7280',
  'Sci-Fi': '#3B82F6', 'Fantasy': '#A855F7', 'Animation': '#F97316', 'Mystery': '#8B5CF6',
  'Documentary': '#14B8A6', 'War': '#78716C', 'Musical': '#E879F9', 'Western': '#92400E',
  'IMAX': '#2563EB', 'Film-Noir': '#374151', 'Children': '#34D399', 'Sport': '#059669',
}

function MovieDetail() {
  const { id } = useParams()
  const navigate = useNavigate()
  const location = useLocation()
  const { isAuthenticated } = useAuth()
  const [loading, setLoading] = useState(true)
  const [movie, setMovie] = useState(null)
  const [comments, setComments] = useState([])
  const [similar, setSimilar] = useState([])
  const [commentText, setCommentText] = useState('')
  const [myRating, setMyRating] = useState(0)
  const [submitting, setSubmitting] = useState(false)
  const [myLists, setMyLists] = useState([])
  const [showListPicker, setShowListPicker] = useState(false)

  const loadMyLists = async () => {
    if (!isAuthenticated) return
    try { setMyLists(await listApi.getMyLists()) } catch(e) {}
  }

  const handleAddToList = async (listId) => {
    try {
      await listApi.addListItem(listId, movie.id)
      message.success('已添加到影单')
      setShowListPicker(false)
    } catch(e) { message.error('添加失败') }
  }

  const load = async () => {
    setLoading(true)
    try {
      const [m, cs, hotsData] = await Promise.all([
        movieApi.getMovieById(id),
        movieApi.getComments(id),
        similarMovieApi.getSimilar(id, 6).catch(() => recommendationApi.getHotRecommendations(6))
      ])
      setMovie(m)
      setComments(cs || [])
      const hots = Array.isArray(hotsData) ? hotsData : []
      setSimilar(hots.filter(x => String(x.id) !== String(id)).slice(0, 4))
      // 获取当前用户评分
      if (isAuthenticated) {
        try {
          const myRate = await movieApi.getMyRating(id)
          setMyRating(myRate?.rating || 0)
        } catch (e) { /* 忽略 */ }
      }
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => {
    load()
  }, [id])

  // 从广场或外部跳转时，自动滚动到评论区
  useEffect(() => {
    if (!loading && location.hash === '#comments' && movie) {
      const el = document.getElementById('comments')
      if (el) {
        setTimeout(() => el.scrollIntoView({ behavior: 'smooth', block: 'start' }), 150)
      }
    }
  }, [loading, location.hash])

  if (loading) return <div style={{ textAlign: 'center', padding: 80 }}><Spin size="large" /></div>
  if (!movie) return <Alert type="warning" message="电影不存在" />

  const rating10 = movie.rating ? (movie.rating * 2).toFixed(1) : '0.0'

  return (
    <div style={{ maxWidth: 1200, margin: '0 auto' }}>
      <Button 
        icon={<ArrowLeftOutlined />} 
        onClick={() => navigate(-1)} 
        style={{ marginBottom: 16, borderRadius: 20 }}
      >
        返回
      </Button>
      <Card style={{ borderRadius: 20, overflow: 'hidden', position: 'relative' }}>
        {/* 加入影单 - 右上角浮层 */}
        {isAuthenticated && (
          <div style={{ position: 'absolute', top: 16, right: 20, zIndex: 10 }}>
            <Button icon={<AppstoreOutlined />} onClick={() => { loadMyLists(); setShowListPicker(!showListPicker) }}
              style={{ borderRadius: 16, boxShadow: '0 2px 8px rgba(0,0,0,0.15)' }}>
              加入影单
            </Button>
            {showListPicker && (
              <div style={{
                position: 'absolute', top: '100%', right: 0, width: 220, zIndex: 99999,
                background: 'var(--bg-secondary)', border: '1px solid var(--border-color)',
                borderRadius: 12, boxShadow: '0 8px 32px rgba(0,0,0,0.2)', marginTop: 4,
                maxHeight: 240, overflowY: 'auto'
              }}>
                {myLists.length === 0 ? (
                  <div style={{ padding: 12, color: 'var(--text-tertiary)', fontSize: 12, textAlign: 'center' }}>暂无影单</div>
                ) : myLists.map(l => (
                  <div key={l.id} onClick={() => handleAddToList(l.id)}
                    style={{ padding: '8px 14px', cursor: 'pointer', borderBottom: '1px solid var(--border-color-light)', fontSize: 13, color: 'var(--text-primary)' }}>
                    📋 {l.name}
                  </div>
                ))}
                <div onClick={() => { setShowListPicker(false); navigate('/lists') }}
                  style={{ padding: '8px 14px', cursor: 'pointer', color: '#e52207', fontWeight: 600, fontSize: 13, textAlign: 'center', borderTop: '1px solid var(--border-color)' }}>
                  <PlusOutlined /> 创建新影单
                </div>
              </div>
            )}
          </div>
        )}
        <Row gutter={32}>
          <Col xs={24} md={8}>
            <img 
              src={movie.poster || 'https://picsum.photos/seed/movie-default/300/450'} 
              alt={movie.title} 
              style={{ width: '100%', borderRadius: 12, boxShadow: '0 4px 16px rgba(0,0,0,0.15)' }} 
            />
            {isAuthenticated && (
              <div style={{ marginTop: 12, display: 'grid', gridTemplateColumns: '1fr 1fr', gap: 8 }}>
                <Button 
                  icon={<LikeOutlined />} 
                  onClick={async () => { 
                    if (!isAuthenticated) return message.warning('请先登录'); 
                    await feedbackApi.submitFeedback(movie.id, 'like'); 
                    message.success('已反馈喜欢') 
                  }}
                  style={{ borderRadius: 16 }}
                >
                  喜欢
                </Button>
                <Button
                  icon={<DislikeOutlined />}
                  onClick={async () => {
                    if (!isAuthenticated) return message.warning('请先登录');
                    await feedbackApi.submitFeedback(movie.id, 'dislike');
                    message.success('已反馈不感兴趣')
                  }}
                  style={{ borderRadius: 16 }}
                >
                  不感兴趣
                </Button>
                <Button
                  icon={<BookOutlined />}
                  onClick={async () => {
                    if (!isAuthenticated) return message.warning('请先登录');
                    try {
                      const inList = await watchlistApi.check(movie.id);
                      if (inList) { await watchlistApi.remove(movie.id); message.success('已移出想看') }
                      else { await watchlistApi.add(movie.id); message.success('已加入想看') }
                    } catch(e) { message.error('操作失败') }
                  }}
                  style={{ borderRadius: 16, gridColumn: '1 / -1' }}
                >
                  想看
                </Button>
              </div>
            )}
          </Col>
          <Col xs={24} md={16}>
            <h1 style={{ fontSize: 28, fontWeight: 700, marginBottom: 4 }}>{(movie.title || '').replace(/\s*\(\d{4}\)\s*$/, '')}</h1>
            <p style={{ color: 'var(--text-tertiary)', fontSize: 15, marginBottom: 16 }}>{(movie.originalTitle || movie.title || '').replace(/\s*\(\d{4}\)\s*$/, '')}</p>
            
            <div style={{ display: 'flex', alignItems: 'center', gap: 12, marginBottom: 16 }}>
              <Tag color="orange" style={{ fontSize: 16, padding: '4px 12px', fontWeight: 700, borderRadius: 12 }}>
                <StarOutlined /> {rating10}
              </Tag>
              <span style={{ color: 'var(--text-tertiary)', fontSize: 13 }}>{movie.ratingCount || 0}人评价</span>
            </div>

            {isAuthenticated && (
              <div style={{ marginBottom: 16, display: 'flex', alignItems: 'center', gap: 12, padding: '12px 16px', background: '#fafafa', borderRadius: 12 }}>
                <span style={{ fontWeight: 600 }}>我的评分：</span>
                <Rate
                  allowHalf
                  value={myRating}
                  onChange={async (value) => {
                    setSubmitting(true)
                    try {
                      await movieApi.rateMovie(movie.id, value)
                      setMyRating(value)
                      const updated = await movieApi.getMovieById(movie.id)
                      setMovie(updated)
                      message.success('评分成功')
                    } catch (err) {
                      message.error(err.message || '评分失败')
                    } finally {
                      setSubmitting(false)
                    }
                  }}
                  disabled={submitting}
                />
                <span style={{ color: 'var(--text-tertiary)' }}>{myRating} 星</span>
              </div>
            )}

            <div style={{ display: 'flex', flexDirection: 'column', gap: 8, marginBottom: 16 }}>
              <div><CalendarOutlined style={{ marginRight: 8, color: 'var(--text-tertiary)' }} />上映：{movie.releaseDate || '未知'}</div>
              <div><UserOutlined style={{ marginRight: 8, color: 'var(--text-tertiary)' }} />导演：{movie.director || '未知'}</div>
              {movie.actors && <div><UserOutlined style={{ marginRight: 8, color: 'var(--text-tertiary)' }} />主演：{movie.actors}</div>}
            </div>
            
            <div style={{ marginBottom: 16, display: 'flex', flexWrap: 'wrap', gap: 8 }}>
              {(movie.genres || '').split('|').filter(Boolean).map(g => (
                <Tag 
                  key={g} 
                  style={{ 
                    borderRadius: 16, 
                    padding: '2px 12px',
                    color: genreColors[g] || '#666', 
                    background: `${genreColors[g] || '#d9d9d9'}15`, 
                    border: `1px solid ${genreColors[g] || '#d9d9d9'}44`,
                    fontWeight: 500,
                  }}
                >
                  {genreMap[g] || g}
                </Tag>
              ))}
            </div>
            
            <Divider style={{ margin: '16px 0' }} />
            
            <div style={{ lineHeight: 1.8, color: '#555', fontSize: 15 }}>
              {movie.description || '暂无简介'}
            </div>
          </Col>
        </Row>
      </Card>

      <Card title="用户评论" id="comments" style={{ marginTop: 16, borderRadius: 16 }}>
        {isAuthenticated ? (
          <div style={{ display: 'flex', gap: 8, marginBottom: 16 }}>
            <Input 
              value={commentText} 
              onChange={(e) => setCommentText(e.target.value)} 
              placeholder="写下你的评论..." 
              style={{ borderRadius: 12 }}
            />
            <Button 
              type="primary" 
              onClick={async () => {
                if (!commentText.trim()) return message.warning('请输入评论内容')
                await movieApi.addComment(movie.id, commentText.trim())
                setCommentText('')
                await load()
                message.success('评论发布成功')
              }}
              style={{ borderRadius: 16 }}
            >
              发布
            </Button>
          </div>
        ) : (
          <div style={{ textAlign: 'center', padding: 12, color: 'var(--text-tertiary)', marginBottom: 12 }}>
            <Button type="link" onClick={() => navigate('/login')}>登录后可以发表评论</Button>
          </div>
        )}
        <List
          dataSource={comments}
          locale={{ emptyText: '暂无评论，来做第一个评论的人吧' }}
          renderItem={c => (
            <List.Item actions={[
              c.aiScore && <Tag color={c.aiScore >= 4 ? 'green' : c.aiScore >= 3 ? 'blue' : 'orange'} style={{ fontSize: 10 }}>🤖 {c.aiScore}星</Tag>,
              <Button key="like" type="link" onClick={async () => { await movieApi.likeComment(c.id); await load() }}>👍 {c.likes || 0}</Button>
            ]}>
              <List.Item.Meta
                avatar={<Avatar style={{ backgroundColor: '#8B5CF6' }}>{(c.username || '匿').charAt(0)}</Avatar>}
                title={<span>{c.username} <span style={{ fontSize: 12, color: 'var(--text-tertiary)' }}>{c.createdAt ? new Date(c.createdAt).toLocaleString() : ''}</span></span>}
                description={<>{c.content}{c.aiScoreReason && <div style={{ fontSize: 11, color: 'var(--text-tertiary)', marginTop: 2 }}>💬 {c.aiScoreReason}</div>}</>}
              />
            </List.Item>
          )}
        />
      </Card>

      <Card title="你可能还喜欢" style={{ marginTop: 16, borderRadius: 16 }}>
        <Row gutter={[16, 16]}>
          {similar.map(m => (
            <Col xs={12} md={6} key={m.id}>
              <div 
                style={{ cursor: 'pointer' }} 
                onClick={() => navigate(`/movie/${m.id}`)}
              >
                <img 
                  src={m.poster || 'https://picsum.photos/seed/movie-default/200/300'} 
                  alt={m.title} 
                  style={{ width: '100%', borderRadius: 10, boxShadow: '0 2px 8px rgba(0,0,0,0.1)' }} 
                />
                <div style={{ marginTop: 8, fontWeight: 600, fontSize: 14 }}>{(m.title || '').replace(/\s*\(\d{4}\)\s*$/, '')}</div>
                {m.rating && <div style={{ fontSize: 12, color: '#F59E0B', fontWeight: 600 }}>⭐ {(m.rating * 2).toFixed(1)}</div>}
              </div>
            </Col>
          ))}
        </Row>
      </Card>
    </div>
  )
}

export default MovieDetail
