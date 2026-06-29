import { useState, useEffect, useRef, useCallback } from 'react'
import { useNavigate } from 'react-router-dom'
import { Row, Col, Card, Button, Input, Spin, Typography, Tag, message, Empty, Avatar } from 'antd'
import { HeartOutlined, FrownOutlined, SearchOutlined, PlayCircleOutlined, ReloadOutlined, StarOutlined, RightOutlined, AppstoreOutlined } from '@ant-design/icons'
import { recommendationApi, feedbackApi, movieApi, listApi } from '../api'
import { useAuth } from '../context/AuthContext'

const { Text, Title } = Typography

const genreMap = {
  'Drama': '剧情', 'Comedy': '喜剧', 'Action': '动作', 'Romance': '爱情',
  'Thriller': '惊悚', 'Horror': '恐怖', 'Adventure': '冒险', 'Crime': '犯罪',
  'Sci-Fi': '科幻', 'Fantasy': '奇幻', 'Animation': '动画', 'Mystery': '悬疑',
  'Documentary': '纪录片', 'War': '战争', 'Musical': '音乐剧', 'Western': '西部',
  'IMAX': 'IMAX', 'Film-Noir': '黑色电影', 'Children': '儿童',
}
const genreColors = {
  'Drama': '#8B5CF6', 'Comedy': '#F59E0B', 'Action': '#EF4444', 'Romance': '#EC4899',
  'Thriller': '#6366F1', 'Horror': '#1F2937', 'Adventure': '#10B981', 'Crime': '#6B7280',
  'Sci-Fi': '#3B82F6', 'Fantasy': '#A855F7', 'Animation': '#F97316', 'Mystery': '#8B5CF6',
  'Documentary': '#14B8A6', 'War': '#78716C', 'Musical': '#E879F9', 'Western': '#92400E',
  'IMAX': '#2563EB', 'Film-Noir': '#374151', 'Children': '#34D399',
}

const genres = [
  { key: 'Action', name: '动作', icon: '🥊', color: '#EF4444' },
  { key: 'Comedy', name: '喜剧', icon: '😄', color: '#F59E0B' },
  { key: 'Drama', name: '剧情', icon: '🎭', color: '#8B5CF6' },
  { key: 'Sci-Fi', name: '科幻', icon: '🚀', color: '#3B82F6' },
  { key: 'Horror', name: '恐怖', icon: '😱', color: '#1F2937' },
  { key: 'Romance', name: '爱情', icon: '❤️', color: '#EC4899' },
  { key: 'Animation', name: '动画', icon: '🎨', color: '#F97316' },
  { key: 'Mystery', name: '悬疑', icon: '🔍', color: '#8B5CF6' },
  { key: 'Thriller', name: '惊悚', icon: '😰', color: '#6366F1' },
  { key: 'Adventure', name: '冒险', icon: '🗺️', color: '#10B981' },
  { key: 'Crime', name: '犯罪', icon: '🔫', color: '#6B7280' },
  { key: 'Fantasy', name: '奇幻', icon: '🧙', color: '#A855F7' },
  { key: 'Documentary', name: '纪录片', icon: '📹', color: '#14B8A6' },
  { key: 'War', name: '战争', icon: '⚔️', color: '#78716C' },
  { key: 'Musical', name: '音乐剧', icon: '🎵', color: '#E879F9' },
  { key: 'Western', name: '西部', icon: '🤠', color: '#92400E' },
  { key: 'Film-Noir', name: '黑色电影', icon: '🌑', color: '#374151' },
  { key: 'Children', name: '儿童', icon: '🧸', color: '#34D399' },
  { key: 'IMAX', name: 'IMAX', icon: '🎬', color: '#2563EB' },
]

function Home() {
  const [recommendedMovies, setRecommendedMovies] = useState([])
  const [moreRecommendations, setMoreRecommendations] = useState([])
  const [showMoreRecs, setShowMoreRecs] = useState(false)
  const [loadingMore, setLoadingMore] = useState(false)
  const [featuredLists, setFeaturedLists] = useState([])
  const [newReleases, setNewReleases] = useState([])
  const [loading, setLoading] = useState(true)
  const [searchText, setSearchText] = useState('')
  const [suggestions, setSuggestions] = useState([])
  const [showSuggestions, setShowSuggestions] = useState(false)
  const searchRef = useRef(null)
  const debounceTimer = useRef(null)
  const [refreshing, setRefreshing] = useState(false)
  const { isAuthenticated } = useAuth()
  const navigate = useNavigate()

  const toUiMovie = (m, reason, reasonSource) => ({
    id: m.id,
    title: m.title,
    rating: m.rating != null ? Number((m.rating * 2).toFixed(1)) : 0,
    year: m.releaseDate ? Number(String(m.releaseDate).substring(0, 4)) : undefined,
    releaseDate: m.releaseDate,
    genres: (m.genres ? String(m.genres).split('|') : []),
    poster: m.poster || 'https://via.placeholder.com/300x450?text=No+Poster',
    recommendationReason: reason,
    reasonSource: reasonSource || 'preference'
  })

  useEffect(() => {
    const fetchRecommendations = async () => {
      setLoading(true)
      try {
        const [recResult, latestResult] = await Promise.allSettled([
          isAuthenticated
            ? recommendationApi.getPersonalWithReason(12)
            : recommendationApi.getHotRecommendations(12),
          movieApi.getLatestMovies(4),
        ])

        // 推荐区：已登录用个性化，未登录用热门
        if (recResult.status === 'fulfilled' && recResult.value) {
          const list = Array.isArray(recResult.value) ? recResult.value : []
          if (isAuthenticated) {
            setRecommendedMovies(list.map(m => toUiMovie(m.movie || m, m.reason || '基于您的观影偏好推荐', m.reasonSource)))
          } else {
            setRecommendedMovies(list.map(m => toUiMovie(m, '热门推荐')))
          }
        } else if (!isAuthenticated) {
          // 未登录且热门失败
          setRecommendedMovies([])
        } else {
          // 已登录但个性化失败，用热门降级
          try {
            const hot = await recommendationApi.getHotRecommendations(8)
            setRecommendedMovies((Array.isArray(hot) ? hot : []).map(m => toUiMovie(m, '热门推荐')))
          } catch {
            setRecommendedMovies([])
          }
        }

        // 最新上映
        if (latestResult.status === 'fulfilled' && latestResult.value) {
          const latest = Array.isArray(latestResult.value) ? latestResult.value : []
          setNewReleases(latest.map(m => toUiMovie(m)))
        }

        // 热门影单
        try { setFeaturedLists(await listApi.getFeaturedLists(4)) } catch(e) {}
      } catch (error) {
        console.error('Failed to fetch recommendations:', error)
      } finally {
        setLoading(false)
      }
    }
    fetchRecommendations()
  }, [isAuthenticated])

  const handleFeedback = async (movieId, type) => {
    if (!isAuthenticated) {
      message.warning('请先登录后再操作')
      return
    }
    try {
      await feedbackApi.submitFeedback(movieId, type)
      if (type === 'dislike') {
        setRecommendedMovies(prev => prev.filter(movie => movie.id !== movieId))
      }
      message.success(type === 'like' ? '已反馈喜欢' : '已移除该推荐')
    } catch (error) {
      message.error('操作失败')
    }
  }

  // 提取电影标题（去掉末尾的年份括号）
  const cleanTitle = (title) => {
    if (!title) return title
    return title.replace(/\s*\(\d{4}\)\s*$/, '')
  }

  // 搜索建议：输入防抖 300ms
  const fetchSuggestions = useCallback(async (text) => {
    if (!text || text.trim().length < 2) {
      setSuggestions([])
      setShowSuggestions(false)
      return
    }
    try {
      const data = await movieApi.suggestMovies(text.trim(), 6)
      const list = Array.isArray(data) ? data : []
      setSuggestions(list)
      setShowSuggestions(list.length > 0)
    } catch {
      setSuggestions([])
    }
  }, [])

  const handleSearchInputChange = (e) => {
    const val = e.target.value
    setSearchText(val)
    if (debounceTimer.current) clearTimeout(debounceTimer.current)
    debounceTimer.current = setTimeout(() => {
      fetchSuggestions(val)
    }, 300)
  }

  const handleSuggestionClick = (item) => {
    setShowSuggestions(false)
    setSuggestions([])
    navigate(`/movie/${item.id}`)
  }

  // 点击外部关闭建议
  useEffect(() => {
    const handleClickOutside = (e) => {
      if (searchRef.current && !searchRef.current.contains(e.target)) {
        setShowSuggestions(false)
      }
    }
    document.addEventListener('mousedown', handleClickOutside)
    return () => document.removeEventListener('mousedown', handleClickOutside)
  }, [])

  const handleSearch = (value) => {
    setShowSuggestions(false)
    if (value && value.trim()) {
      navigate(`/explore?search=${encodeURIComponent(value.trim())}`)
    }
  }

  const handleRefreshRecommendations = async () => {
    setRefreshing(true)
    try {
      const seed = Date.now()
      if (isAuthenticated) {
        const data = await recommendationApi.getPersonalWithReason(8, seed)
        const list = Array.isArray(data) ? data : []
        setRecommendedMovies(list.map(m => toUiMovie(m.movie || m, m.reason || '换一批推荐', m.reasonSource)))
      } else {
        const list = await recommendationApi.getHotRecommendations(8)
        setRecommendedMovies((Array.isArray(list) ? list : []).map(m => toUiMovie(m, '换一批推荐')))
      }
    } catch (error) {
      console.error('Failed to refresh recommendations:', error)
      setRecommendedMovies([])
    } finally {
      setRefreshing(false)
    }
  }

  const handleMoreRecommendations = async () => {
    if (showMoreRecs) {
      setShowMoreRecs(false)
      setMoreRecommendations([])
      return
    }
    setLoadingMore(true)
    try {
      const seed = Date.now()
      if (isAuthenticated) {
        const data = await recommendationApi.getPersonalWithReason(20, seed)
        const list = Array.isArray(data) ? data : []
        setMoreRecommendations(list.map(m => toUiMovie(m.movie || m, m.reason || '混合推荐', m.reasonSource)))
      } else {
        const list = await recommendationApi.getHotRecommendations(20)
        setMoreRecommendations((Array.isArray(list) ? list : []).map(m => toUiMovie(m, '混合推荐')))
      }
      setShowMoreRecs(true)
    } catch (error) {
      console.error('Failed to load more recommendations:', error)
      message.error('加载更多推荐失败')
    } finally {
      setLoadingMore(false)
    }
  }

  const renderRatingTag = (rating) => {
    if (!rating || rating === 0) return <Tag style={{ color: '#999' }}>暂无评分</Tag>
    const color = rating >= 8 ? '#52c41a' : rating >= 6 ? '#faad14' : '#ff4d4f'
    return <Tag color={color} style={{ fontWeight: 600, fontSize: 12 }}>{rating.toFixed(1)} 分</Tag>
  }

  if (loading) {
    return <div style={{ textAlign: 'center', padding: 100 }}><Spin size="large" /></div>
  }

  return (
    <div style={{ maxWidth: 1200, margin: '0 auto' }}>
      {/* 英雄区 */}
      <div style={{
        background: 'linear-gradient(135deg, #1a1a2e 0%, #16213e 50%, #0f3460 100%)',
        borderRadius: 24,
        padding: '60px 40px',
        marginBottom: 24,
        textAlign: 'center',
        boxShadow: '0 12px 40px rgba(0,0,0,0.3)',
        border: '1px solid rgba(255,255,255,0.08)',
        position: 'relative',
        overflow: 'hidden',
      }}>
        <div style={{
          position: 'absolute', top: 0, left: 0, right: 0, bottom: 0,
          background: 'radial-gradient(circle at 30% 40%, rgba(229,34,7,0.1) 0%, transparent 60%), radial-gradient(circle at 70% 60%, rgba(37,99,235,0.1) 0%, transparent 60%)',
          pointerEvents: 'none',
        }} />
        <div style={{ position: 'relative', zIndex: 1 }}>
          <Title level={1} style={{ color: '#fff', marginBottom: 12, fontSize: 42, fontWeight: 800, letterSpacing: 2 }}>
            发现你的下一部好电影
          </Title>
          <Text style={{ color: 'rgba(255,255,255,0.6)', fontSize: 17, display: 'block', marginBottom: 32 }}>
            基于你的观影喜好，智能推荐精准匹配
          </Text>
          <div ref={searchRef} style={{ position: 'relative', maxWidth: 560, margin: '0 auto' }}>
            <Input.Search
              placeholder="搜索电影名称、导演、演员"
              value={searchText}
              onChange={handleSearchInputChange}
              onSearch={handleSearch}
              onFocus={() => { if (suggestions.length > 0) setShowSuggestions(true) }}
              size="large"
              style={{ marginBottom: 0 }}
              allowClear
              enterButton={<span><SearchOutlined /> 搜索</span>}
            />
            {showSuggestions && suggestions.length > 0 && (
              <div style={{
                position: 'absolute', top: '100%', left: 0, right: 0, zIndex: 1000,
                background: '#1e293b', borderRadius: '0 0 12px 12px',
                boxShadow: '0 8px 24px rgba(0,0,0,0.4)', border: '1px solid rgba(255,255,255,0.1)', borderTop: 'none',
                overflow: 'hidden', maxHeight: 400, overflowY: 'auto',
              }}>
                {suggestions.map(item => (
                  <div key={item.id} onClick={() => handleSuggestionClick(item)}
                    style={{ display: 'flex', alignItems: 'center', padding: '10px 16px', cursor: 'pointer', borderBottom: '1px solid rgba(255,255,255,0.05)' }}
                    onMouseEnter={e => e.currentTarget.style.background = 'rgba(255,255,255,0.08)'}
                    onMouseLeave={e => e.currentTarget.style.background = 'transparent'}
                  >
                    <img src={item.poster} alt="" style={{ width: 36, height: 54, borderRadius: 4, objectFit: 'cover', marginRight: 12, background: '#333' }} />
                    <div style={{ flex: 1, minWidth: 0 }}>
                      <div style={{ color: '#fff', fontSize: 14, fontWeight: 500, whiteSpace: 'nowrap', overflow: 'hidden', textOverflow: 'ellipsis' }}>{cleanTitle(item.title)}</div>
                      <div style={{ color: 'rgba(255,255,255,0.45)', fontSize: 12, marginTop: 2 }}>
                        {item.year && <span>{item.year}</span>}
                        {item.rating > 0 && <span style={{ marginLeft: 8 }}>⭐ {(item.rating * 2).toFixed(1)}</span>}
                      </div>
                    </div>
                  </div>
                ))}
              </div>
            )}
          </div>
          <div style={{ marginTop: 32 }}>
            <Button
              size="large"
              icon={<PlayCircleOutlined />}
              onClick={() => navigate('/explore')}
              style={{
                borderRadius: 24, padding: '8px 32px', height: 48, fontWeight: 600,
                background: 'rgba(229,34,7,0.15)', border: '1px solid rgba(229,34,7,0.4)', color: '#fff',
              }}
            >
              开始探索
            </Button>
          </div>
        </div>
      </div>

      {/* 推荐区：猜你喜欢 / 热门推荐 */}
      <div style={{ marginBottom: 40 }}>
        <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 20 }}>
          <div style={{ display: 'flex', alignItems: 'center', gap: 10 }}>
            <StarOutlined style={{ color: '#e52207', fontSize: 22 }} />
            <Title level={3} style={{ margin: 0 }}>
              {isAuthenticated ? '猜你喜欢' : '热门推荐'}
            </Title>
            {!isAuthenticated && (
              <Tag color="blue" style={{ marginLeft: 8, fontSize: 12 }}>登录后获取个性化推荐</Tag>
            )}
          </div>
          <div style={{ display: 'flex', gap: 8 }}>
            <Button
              type="link"
              icon={<RightOutlined />}
              onClick={handleMoreRecommendations}
              loading={loadingMore}
            >
              {showMoreRecs ? '收起推荐' : '更多推荐'}
            </Button>
            <Button
              icon={<ReloadOutlined spin={refreshing} />}
              onClick={handleRefreshRecommendations}
              loading={refreshing}
              style={{ borderRadius: 20 }}
            >
              换一批
            </Button>
          </div>
        </div>
        {recommendedMovies.length > 0 ? (
          <Row gutter={[16, 20]}>
            {recommendedMovies.map((movie) => (
              <Col key={movie.id} xs={12} sm={8} md={6} lg={6} xl={4}>
                <Card
                  className="movie-card"
                  bodyStyle={{ padding: 0 }}
                  onClick={() => navigate(`/movie/${movie.id}`)}
                >
                  <div style={{ position: 'relative', overflow: 'hidden' }}>
                    <img src={movie.poster} alt={movie.title} className="movie-poster" />
                    {/* 播放图标遮罩 */}
                    <div className="play-overlay">
                      <div className="play-icon">
                        <PlayCircleOutlined style={{ fontSize: 22, color: '#e52207' }} />
                      </div>
                    </div>
                    {/* 评分徽标 */}
                    {movie.rating > 0 && (
                      <div className="movie-rating-badge">⭐ {movie.rating.toFixed(1)}</div>
                    )}
                  </div>
                  <div style={{ padding: '8px 10px 10px' }}>
                    <div className="movie-title">{cleanTitle(movie.title)}</div>
                    <div style={{ fontSize: 12, color: '#999', marginTop: 4 }}>
                      {movie.year}{movie.genres.length > 0 && ` · ${movie.genres.slice(0, 2).map(g => genreMap[g] || g).join('/')}`}
                    </div>
                    {movie.recommendationReason && (
                      <div style={{ marginTop: 6, padding: '2px 8px', background: 'rgba(229,34,7,0.06)', borderRadius: 8, fontSize: 11, color: '#e52207' }}>
                        💡 {movie.recommendationReason}
                      </div>
                    )}
                    <div style={{ display: 'flex', gap: 6, marginTop: 8 }}>
                      <Button size="small" icon={<HeartOutlined />} onClick={(e) => { e.stopPropagation(); handleFeedback(movie.id, 'like') }} style={{ flex: 1, borderRadius: 12, fontSize: 11 }}>喜欢</Button>
                      <Button size="small" icon={<FrownOutlined />} onClick={(e) => { e.stopPropagation(); handleFeedback(movie.id, 'dislike') }} style={{ flex: 1, borderRadius: 12, fontSize: 11 }}>不感兴趣</Button>
                    </div>
                  </div>
                </Card>
              </Col>
            ))}
          </Row>
        ) : (
          <Card style={{ textAlign: 'center', padding: 40, borderRadius: 16 }}>
            <Empty description="暂无推荐，试试换一批" />
            <Button type="primary" onClick={handleRefreshRecommendations} style={{ marginTop: 16, borderRadius: 20 }}>换一批</Button>
          </Card>
        )}

        {/* 更多推荐展开区 */}
        {showMoreRecs && moreRecommendations.length > 0 && (
          <div style={{ marginTop: 24 }}>
            <div style={{ display: 'flex', alignItems: 'center', gap: 8, marginBottom: 16 }}>
              <StarOutlined style={{ color: '#3B82F6', fontSize: 18 }} />
              <Title level={4} style={{ margin: 0, color: '#3B82F6' }}>更多混合推荐</Title>
              <Tag color="blue">基于协同过滤 + 内容推荐</Tag>
            </div>
            <Row gutter={[16, 20]}>
              {moreRecommendations.map((movie) => (
                <Col key={movie.id} xs={12} sm={8} md={6} lg={6} xl={4}>
                  <Card
                    className="movie-card"
                    bodyStyle={{ padding: 0 }}
                    onClick={() => navigate(`/movie/${movie.id}`)}
                  >
                    <div style={{ position: 'relative', overflow: 'hidden' }}>
                      <img src={movie.poster} alt={movie.title} className="movie-poster" />
                      <div className="play-overlay">
                        <div className="play-icon">
                          <PlayCircleOutlined style={{ fontSize: 22, color: '#e52207' }} />
                        </div>
                      </div>
                      {movie.rating > 0 && (
                        <div className="movie-rating-badge">⭐ {movie.rating.toFixed(1)}</div>
                      )}
                    </div>
                    <div style={{ padding: '8px 10px 10px' }}>
                      <div className="movie-title">{cleanTitle(movie.title)}</div>
                      <div style={{ fontSize: 12, color: '#999', marginTop: 4 }}>
                        {movie.year}{movie.genres.length > 0 && ` · ${movie.genres.slice(0, 2).map(g => genreMap[g] || g).join('/')}`}
                      </div>
                      {movie.recommendationReason && (
                        <div style={{ marginTop: 6, padding: '2px 8px', background: 'rgba(59,130,246,0.06)', borderRadius: 8, fontSize: 11, color: '#3B82F6' }}>
                          💡 {movie.recommendationReason}
                        </div>
                      )}
                      <div style={{ display: 'flex', gap: 6, marginTop: 8 }}>
                        <Button size="small" icon={<HeartOutlined />} onClick={(e) => { e.stopPropagation(); handleFeedback(movie.id, 'like') }} style={{ flex: 1, borderRadius: 12, fontSize: 11 }}>喜欢</Button>
                        <Button size="small" icon={<FrownOutlined />} onClick={(e) => { e.stopPropagation(); handleFeedback(movie.id, 'dislike') }} style={{ flex: 1, borderRadius: 12, fontSize: 11 }}>不感兴趣</Button>
                      </div>
                    </div>
                  </Card>
                </Col>
              ))}
            </Row>
          </div>
        )}
      </div>

      {/* 分类浏览 — 横向滚动 */}
      <div style={{ marginBottom: 40 }}>
        <div style={{ display: 'flex', alignItems: 'center', gap: 10, marginBottom: 20 }}>
          <AppstoreOutlined style={{ color: '#8B5CF6', fontSize: 22 }} />
          <Title level={3} style={{ margin: 0 }}>分类浏览</Title>
        </div>
        <div style={{ position: 'relative' }}>
          <div style={{
            display: 'flex',
            gap: 14,
            overflowX: 'auto',
            paddingBottom: 8,
            scrollBehavior: 'smooth',
            WebkitOverflowScrolling: 'touch',
            scrollbarWidth: 'thin',
          }}>
            {genres.map((genre) => (
              <div
                key={genre.key}
                onClick={() => navigate(`/explore?genre=${encodeURIComponent(genre.key)}`)}
                style={{
                  flexShrink: 0,
                  width: 96,
                  textAlign: 'center',
                  padding: '16px 8px',
                  borderRadius: 16,
                  background: '#fff',
                  border: `1px solid #e0e0e0`,
                  cursor: 'pointer',
                  transition: 'all 0.25s',
                  boxShadow: '0 2px 8px rgba(0,0,0,0.06)',
                }}
                onMouseEnter={(e) => { e.currentTarget.style.transform = 'translateY(-4px)'; e.currentTarget.style.borderColor = genre.color; e.currentTarget.style.boxShadow = `0 6px 20px ${genre.color}22` }}
                onMouseLeave={(e) => { e.currentTarget.style.transform = 'none'; e.currentTarget.style.borderColor = '#e0e0e0'; e.currentTarget.style.boxShadow = '0 2px 8px rgba(0,0,0,0.06)' }}
              >
                <div style={{ fontSize: 30, marginBottom: 4 }}>{genre.icon}</div>
                <div style={{ fontWeight: 600, color: '#333', fontSize: 13 }}>{genre.name}</div>
              </div>
            ))}
            {/* 探索全部入口 */}
            <div
              onClick={() => navigate('/explore')}
              style={{
                flexShrink: 0,
                width: 96,
                textAlign: 'center',
                padding: '16px 8px',
                borderRadius: 16,
                background: 'linear-gradient(135deg, #8B5CF6 0%, #6366F1 100%)',
                cursor: 'pointer',
                transition: 'all 0.25s',
                boxShadow: '0 2px 8px rgba(139,92,246,0.2)',
              }}
              onMouseEnter={(e) => { e.currentTarget.style.transform = 'translateY(-4px)'; e.currentTarget.style.boxShadow = '0 6px 20px rgba(139,92,246,0.35)' }}
              onMouseLeave={(e) => { e.currentTarget.style.transform = 'none'; e.currentTarget.style.boxShadow = '0 2px 8px rgba(139,92,246,0.2)' }}
            >
              <div style={{ fontSize: 22, marginBottom: 4 }}>🔍</div>
              <div style={{ fontWeight: 600, color: '#fff', fontSize: 13 }}>探索全部</div>
            </div>
          </div>
        </div>
      </div>

      {/* 热门影单 */}
      {featuredLists.length > 0 && (
        <div style={{ marginBottom: 40 }}>
          <div style={{ display: 'flex', alignItems: 'center', gap: 10, marginBottom: 20 }}>
            <AppstoreOutlined style={{ color: '#8B5CF6', fontSize: 22 }} />
            <Title level={3} style={{ margin: 0 }}>🔥 热门影单</Title>
            <Button type="link" onClick={() => navigate('/lists/discover')}>发现更多 →</Button>
          </div>
          <Row gutter={[16, 16]}>
            {featuredLists.map(l => (
              <Col key={l.id} xs={24} sm={12} md={6}>
                <Card
                  hoverable
                  style={{ borderRadius: 16, height: '100%', overflow: 'hidden', border: '1px solid var(--border-color)', background: 'var(--bg-secondary)' }}
                  bodyStyle={{ padding: 20 }}
                  onClick={() => l.shareCode ? navigate('/share/' + l.shareCode) : navigate('/list/' + l.id)}
                >
                  <div style={{ display: 'flex', alignItems: 'flex-start', justifyContent: 'space-between' }}>
                    <div style={{ width: 48, height: 48, borderRadius: 12, background: 'linear-gradient(135deg, #667eea, #764ba2)', display: 'flex', alignItems: 'center', justifyContent: 'center', fontSize: 24, flexShrink: 0 }}>
                      📋
                    </div>
                    <Tag color={l.type === 'public' ? 'orange' : 'green'} style={{ borderRadius: 10, margin: 0, fontSize: 11 }}>
                      {l.type === 'public' ? '公开' : '共享'}
                    </Tag>
                  </div>
                  <div style={{ fontWeight: 700, fontSize: 15, margin: '12px 0 4px', overflow: 'hidden', textOverflow: 'ellipsis', whiteSpace: 'nowrap' }}>
                    {l.name}
                  </div>
                  <div style={{ fontSize: 12, color: 'var(--text-tertiary)', marginBottom: 12, lineHeight: 1.5, height: 36, overflow: 'hidden', display: '-webkit-box', WebkitLineClamp: 2, WebkitBoxOrient: 'vertical' }}>
                    {l.description || '影单分享'}
                  </div>
                  <div style={{ display: 'flex', alignItems: 'center', gap: 8, fontSize: 12, color: 'var(--text-secondary)', paddingTop: 8, borderTop: '1px solid var(--border-color-light)' }}>
                    <Avatar size={22} style={{ backgroundColor: '#8B5CF6', fontSize: 10, flexShrink: 0 }}>{l.ownerName?.charAt(0)}</Avatar>
                    <span style={{ overflow: 'hidden', textOverflow: 'ellipsis', whiteSpace: 'nowrap' }}>{l.ownerName}</span>
                    <span style={{ marginLeft: 'auto', color: '#e52207', fontWeight: 600, flexShrink: 0 }}>🎬 {l.movieCount || 0}部</span>
                  </div>
                </Card>
              </Col>
            ))}
          </Row>
        </div>
      )}

      {/* 最新上映 */}
      {newReleases.length > 0 && (
        <div style={{ marginBottom: 40 }}>
          <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 20 }}>
            <div style={{ display: 'flex', alignItems: 'center', gap: 10 }}>
              <PlayCircleOutlined style={{ color: '#10B981', fontSize: 22 }} />
              <Title level={3} style={{ margin: 0 }}>最新上映</Title>
            </div>
            <Button type="link" icon={<RightOutlined />} onClick={() => navigate('/explore?sort=year&dir=desc')}>查看更多</Button>
          </div>
          <Row gutter={[16, 16]}>
            {newReleases.map((movie) => (
              <Col key={movie.id} xs={24} sm={12}>
                <Card
                  style={{ cursor: 'pointer', borderRadius: 16 }}
                  onClick={() => navigate(`/movie/${movie.id}`)}
                >
                  <div style={{ display: 'flex', gap: 16, alignItems: 'center' }}>
                    <img src={movie.poster} alt={movie.title} style={{ width: 80, height: 120, objectFit: 'cover', borderRadius: 8, flexShrink: 0 }} />
                    <div style={{ flex: 1 }}>
                      <div style={{ fontSize: 17, fontWeight: 700, marginBottom: 6 }}>{cleanTitle(movie.title)}</div>
                      <div style={{ display: 'flex', gap: 8, alignItems: 'center', marginBottom: 6 }}>
                        {renderRatingTag(movie.rating)}
                        <span style={{ fontSize: 13, color: '#999' }}>{movie.year}</span>
                      </div>
                      <div style={{ fontSize: 13, color: '#999' }}>上映：{movie.releaseDate || '-'}</div>
                      {movie.genres.length > 0 && (
                        <div style={{ display: 'flex', gap: 4, marginTop: 6, flexWrap: 'wrap' }}>
                          {movie.genres.slice(0, 3).map(g => (
                            <Tag key={g} style={{ fontSize: 11, padding: '0 6px', borderRadius: 10, margin: 0, color: genreColors[g] || '#666', background: `${genreColors[g] || '#d9d9d9'}11`, border: `1px solid ${genreColors[g] || '#d9d9d9'}33` }}>{genreMap[g] || g}</Tag>
                          ))}
                        </div>
                      )}
                    </div>
                  </div>
                </Card>
              </Col>
            ))}
          </Row>
        </div>
      )}
    </div>
  )
}

export default Home
