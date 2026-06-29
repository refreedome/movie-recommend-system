import { useState, useRef } from 'react'
import { useNavigate } from 'react-router-dom'
import { Card, Button, Input, Typography, Select, Switch, message, Tag } from 'antd'
import { ArrowLeftOutlined, SendOutlined, SearchOutlined, CloseOutlined } from '@ant-design/icons'
import { squarePostApi, movieApi } from '../api'

const { Title } = Typography

function ForumPost() {
  const [title, setTitle] = useState('')
  const [content, setContent] = useState('')
  const [postType, setPostType] = useState('discuss')
  const [isAnonymous, setIsAnonymous] = useState(false)
  const [submitting, setSubmitting] = useState(false)
  const [movieSearch, setMovieSearch] = useState('')
  const [movieResults, setMovieResults] = useState([])
  const [selectedMovie, setSelectedMovie] = useState(null)
  const searchTimer = useRef(null)
  const navigate = useNavigate()

  const handleMovieSearch = (val) => {
    setMovieSearch(val)
    if (searchTimer.current) clearTimeout(searchTimer.current)
    if (val.length < 2) { setMovieResults([]); return }
    searchTimer.current = setTimeout(async () => {
      try { setMovieResults(await movieApi.suggestMovies(val, 6)) } catch(e) {}
    }, 300)
  }

  const handleSubmit = async () => {
    if (!title.trim()) return message.warning('请输入标题')
    if (!content.trim()) return message.warning('请输入内容')
    setSubmitting(true)
    try {
      await squarePostApi.create({ title: title.trim(), content: content.trim(), postType, isAnonymous, movieId: selectedMovie?.id })
      message.success('发布成功')
      navigate('/forum')
    } catch(e) { message.error('发布失败') }
    finally { setSubmitting(false) }
  }

  return (
    <div style={{ maxWidth: 700, margin: '0 auto' }}>
      <div style={{ display: 'flex', alignItems: 'center', gap: 16, marginBottom: 24 }}>
        <Button icon={<ArrowLeftOutlined />} onClick={() => navigate(-1)} style={{ borderRadius: 20 }}>
          返回
        </Button>
        <Title level={3} style={{ margin: 0 }}>发布帖子</Title>
      </div>

      <Card style={{ borderRadius: 16, background: 'var(--bg-secondary)' }}>
        <div style={{ display: 'flex', flexDirection: 'column', gap: 20 }}>
          <div>
            <div style={{ marginBottom: 8, fontWeight: 600, fontSize: 14, color: 'var(--text-primary)' }}>帖子类型</div>
            <Select
              value={postType}
              onChange={setPostType}
              style={{ width: 200 }}
              options={[
                { value: 'recommend', label: '🎯 电影推荐' },
                { value: 'ask', label: '❓ 求推荐' },
                { value: 'discuss', label: '💬 讨论' },
                { value: 'review', label: '📝 影评' },
              ]}
            />
          </div>

          <div>
            <div style={{ marginBottom: 8, fontWeight: 600, fontSize: 14, color: 'var(--text-primary)' }}>标题</div>
            <Input
              size="large"
              placeholder="给你的帖子起个吸引人的标题..."
              value={title}
              onChange={e => setTitle(e.target.value)}
              maxLength={100}
              showCount
              style={{ borderRadius: 12, fontSize: 15 }}
            />
          </div>

          <div>
            <div style={{ marginBottom: 8, fontWeight: 600, fontSize: 14, color: 'var(--text-primary)' }}>正文</div>
            <Input.TextArea
              rows={12}
              placeholder="分享你的电影观点、推荐理由、观影感受..."
              value={content}
              onChange={e => setContent(e.target.value)}
              maxLength={5000}
              showCount
              style={{ borderRadius: 12, fontSize: 14, lineHeight: 1.8 }}
            />
          </div>

          <div>
            <div style={{ marginBottom: 8, fontWeight: 600, fontSize: 14, color: 'var(--text-primary)' }}>关联电影（可选）</div>
            {selectedMovie ? (
              <div style={{ display: 'flex', alignItems: 'center', gap: 10, padding: '8px 12px', background: 'var(--bg-tertiary)', borderRadius: 12, marginBottom: 8 }}>
                <img src={selectedMovie.poster} alt="" style={{ width: 32, height: 48, objectFit: 'cover', borderRadius: 4 }} />
                <span style={{ flex: 1, fontWeight: 500 }}>{selectedMovie.title}</span>
                <Tag color="orange">⭐ {selectedMovie.rating}</Tag>
                <Button size="small" type="text" icon={<CloseOutlined />} onClick={() => setSelectedMovie(null)} />
              </div>
            ) : (
              <div style={{ position: 'relative' }}>
                <Input
                  prefix={<SearchOutlined style={{ color: 'var(--text-tertiary)' }} />}
                  placeholder="搜索电影名称关联到帖子..."
                  value={movieSearch}
                  onChange={e => handleMovieSearch(e.target.value)}
                  style={{ borderRadius: 12 }}
                />
                {movieResults.length > 0 && (
                  <div style={{ position: 'absolute', top: '100%', left: 0, right: 0, zIndex: 10, background: 'var(--bg-secondary)', border: '1px solid var(--border-color)', borderRadius: 12, boxShadow: '0 4px 16px rgba(0,0,0,0.15)', maxHeight: 240, overflowY: 'auto', marginTop: 4 }}>
                    {movieResults.map(m => (
                      <div key={m.id} onClick={() => { setSelectedMovie(m); setMovieSearch(''); setMovieResults([]) }}
                        style={{ display: 'flex', alignItems: 'center', gap: 10, padding: '8px 12px', cursor: 'pointer', borderBottom: '1px solid var(--border-color-light)' }}>
                        <img src={m.poster} alt="" style={{ width: 30, height: 45, objectFit: 'cover', borderRadius: 4 }} />
                        <div style={{ flex: 1 }}>
                          <div style={{ fontWeight: 500, fontSize: 13 }}>{m.title}</div>
                          <div style={{ fontSize: 11, color: 'var(--text-tertiary)' }}>{m.year} · ⭐ {m.rating}</div>
                        </div>
                      </div>
                    ))}
                  </div>
                )}
              </div>
            )}
          </div>

          <div style={{ display: 'flex', alignItems: 'center', gap: 10 }}>
            <span style={{ color: 'var(--text-secondary)' }}>匿名发布</span>
            <Switch checked={isAnonymous} onChange={setIsAnonymous} />
            <span style={{ color: 'var(--text-tertiary)', fontSize: 12 }}>
              {isAnonymous ? '你的用户名将显示为"匿名影迷"' : '将显示你的用户名'}
            </span>
          </div>

          <div style={{ display: 'flex', gap: 12, justifyContent: 'flex-end', paddingTop: 8, borderTop: '1px solid var(--border-color)' }}>
            <Button onClick={() => navigate(-1)} style={{ borderRadius: 20 }}>取消</Button>
            <Button
              type="primary" size="large" icon={<SendOutlined />}
              onClick={handleSubmit} loading={submitting}
              style={{ borderRadius: 20, padding: '0 32px' }}
            >
              发布
            </Button>
          </div>
        </div>
      </Card>
    </div>
  )
}

export default ForumPost
