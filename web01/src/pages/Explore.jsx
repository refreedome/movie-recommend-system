import { useState, useEffect, useCallback, useRef } from 'react'
import { useSearchParams, useNavigate } from 'react-router-dom'
import { Row, Col, Card, Input, Button, Space, Typography, Spin, Empty, Tag, message } from 'antd'
import { SearchOutlined, AppstoreOutlined, StarOutlined, CalendarOutlined, SortAscendingOutlined, SortDescendingOutlined, PlayCircleOutlined } from '@ant-design/icons'
import { movieApi } from '../api'

const { Title, Text } = Typography

// 类型中英文映射（按常见度排序）
const genreMap = {
  'Drama': '剧情',
  'Comedy': '喜剧',
  'Action': '动作',
  'Romance': '爱情',
  'Thriller': '惊悚',
  'Horror': '恐怖',
  'Adventure': '冒险',
  'Crime': '犯罪',
  'Sci-Fi': '科幻',
  'Fantasy': '奇幻',
  'Animation': '动画',
  'Mystery': '悬疑',
  'Documentary': '纪录片',
  'War': '战争',
  'Musical': '音乐剧',
  'Western': '西部',
  'IMAX': 'IMAX',
  'Film-Noir': '黑色电影',
  'Children': '儿童',
}

// 类型图标映射
const genreIcons = {
  'Drama': '🎭',
  'Comedy': '😂',
  'Action': '💥',
  'Romance': '💕',
  'Thriller': '😰',
  'Horror': '👻',
  'Adventure': '🗺️',
  'Crime': '🔫',
  'Sci-Fi': '🚀',
  'Fantasy': '🧙',
  'Animation': '🎨',
  'Mystery': '🔍',
  'Documentary': '📹',
  'War': '⚔️',
  'Musical': '🎵',
  'Western': '🤠',
  'IMAX': '🎬',
  'Film-Noir': '🌑',
  'Children': '🧸',
}

const genreList = Object.keys(genreMap)

// 类型颜色映射
const genreColors = {
  'Drama': '#8B5CF6',
  'Comedy': '#F59E0B',
  'Action': '#EF4444',
  'Romance': '#EC4899',
  'Thriller': '#6366F1',
  'Horror': '#1F2937',
  'Adventure': '#10B981',
  'Crime': '#6B7280',
  'Sci-Fi': '#3B82F6',
  'Fantasy': '#A855F7',
  'Animation': '#F97316',
  'Mystery': '#8B5CF6',
  'Documentary': '#14B8A6',
  'War': '#78716C',
  'Musical': '#E879F9',
  'Western': '#92400E',
  'IMAX': '#2563EB',
  'Film-Noir': '#374151',
  'Children': '#34D399',
}

function Explore() {
  const [searchParams, setSearchParams] = useSearchParams()
  const navigate = useNavigate()
  const [movies, setMovies] = useState([])
  const [loading, setLoading] = useState(true)
  const [searchText, setSearchText] = useState(searchParams.get('search') || '')
  const [genre, setGenre] = useState(searchParams.get('genre') || 'all')
  const [tag, setTag] = useState(searchParams.get('tag') || '')
  const [sortBy, setSortBy] = useState(searchParams.get('sort') || 'rating')
  const [sortDirection, setSortDirection] = useState(searchParams.get('dir') || 'desc')
  const [page, setPage] = useState(0)
  const [totalElements, setTotalElements] = useState(0)
  const [hasMore, setHasMore] = useState(true)
  const pageSize = 48

  const [suggestions, setSuggestions] = useState([])
  const [showSuggestions, setShowSuggestions] = useState(false)
  const [suggestionLoading, setSuggestionLoading] = useState(false)
  const searchRef = useRef(null)
  const debounceTimer = useRef(null)

  // 生成评分标签
  const renderRatingTag = (rating) => {
    if (!rating || rating === 0) return <Tag style={{ color: '#999' }}>暂无评分</Tag>
    const color = rating >= 8 ? '#52c41a' : rating >= 6 ? '#faad14' : '#ff4d4f'
    return <Tag color={color} style={{ fontWeight: 600, fontSize: 13 }}>{rating.toFixed(1)} 分</Tag>
  }

  const fetchMovies = useCallback(async (reset = false) => {
    setLoading(true)
    try {
      const currentPage = reset ? 0 : page
      const backendGenre = genre === 'all' ? '' : genre
      const keyword = searchText || ''
      const currentTag = tag || ''
      const data = await movieApi.getMovies(keyword, backendGenre, '', currentPage, pageSize, currentTag, sortBy, sortDirection)
      const list = data?.content || (Array.isArray(data) ? data : [])
      const total = data?.totalElements ?? 0
      const mapped = list.map(m => ({
        id: m.id,
        title: m.title,
        rating: m.rating != null ? Number((m.rating * 2).toFixed(1)) : 0,
        year: m.releaseDate ? Number(String(m.releaseDate).substring(0, 4)) : undefined,
        genres: (m.genres ? String(m.genres).split('|') : []),
        poster: m.poster
      }))
      if (reset) {
        setMovies(mapped)
        setPage(1)
      } else {
        setMovies(prev => [...prev, ...mapped])
        setPage(currentPage + 1)
      }
      setTotalElements(total)
      setHasMore((reset ? mapped.length : [...movies, ...mapped].length) < total)
    } catch (err) {
      console.error('Failed to fetch movies:', err)
      if (reset) setMovies([])
    } finally {
      setLoading(false)
    }
  }, [page, genre, searchText, tag, sortBy, sortDirection])

  // 初始化：从 URL 参数获取搜索条件
  useEffect(() => {
    const initialGenre = searchParams.get('genre')
    const initialSearch = searchParams.get('search')
    const initialTag = searchParams.get('tag')
    if (initialGenre && initialGenre !== 'all') {
      setGenre(initialGenre)
    }
    if (initialSearch) {
      setSearchText(initialSearch)
    }
    if (initialTag) {
      setTag(initialTag)
    }
  }, [])

  // 当筛选条件或排序变化时重新加载
  useEffect(() => {
    setPage(0)
    fetchMovies(true)
  }, [genre, tag, sortBy, sortDirection])

  // 搜索建议：输入防抖 300ms
  const fetchSuggestions = useCallback(async (text) => {
    if (!text || text.trim().length < 2) {
      setSuggestions([])
      setShowSuggestions(false)
      return
    }
    setSuggestionLoading(true)
    try {
      const data = await movieApi.suggestMovies(text.trim(), 6)
      const list = Array.isArray(data) ? data : []
      setSuggestions(list)
      setShowSuggestions(list.length > 0)
    } catch {
      setSuggestions([])
    } finally {
      setSuggestionLoading(false)
    }
  }, [])

  const handleSearchInputChange = (e) => {
    const val = e.target.value
    setSearchText(val)
    // 防抖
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

  // 提取电影标题（去掉末尾的年份括号）
  const cleanTitle = (title) => {
    if (!title) return title
    return title.replace(/\s*\(\d{4}\)\s*$/, '')
  }

  const handleSearch = () => {
    setPage(0)
    setTag('')
    setShowSuggestions(false)
    fetchMovies(true)
    const params = {}
    if (searchText) params.search = searchText
    if (genre !== 'all') params.genre = genre
    setSearchParams(params)
  }

  const handleLoadMore = () => {
    fetchMovies(false)
  }

  // 排序由后端处理，直接使用 movies
  const sortedMovies = movies

  // 获取类型中文名
  const getGenreLabel = (g) => genreMap[g] || g

  return (
    <div style={{ maxWidth: 1200, margin: '0 auto' }}>
      {/* 搜索栏 */}
      <div style={{
        background: 'linear-gradient(135deg, #1a1a2e 0%, #16213e 50%, #0f3460 100%)',
        borderRadius: 20,
        padding: '40px 32px',
        marginBottom: 32,
        boxShadow: '0 12px 40px rgba(0,0,0,0.3)',
        border: '1px solid rgba(255,255,255,0.08)',
      }}>
        <Title level={2} style={{ color: '#fff', marginBottom: 8 }}>
          <AppstoreOutlined style={{ marginRight: 12 }} />
          探索电影
        </Title>
        <Text style={{ color: 'rgba(255,255,255,0.6)', fontSize: 15, marginBottom: 24, display: 'block' }}>
          按类型、评分或年份发现好电影
        </Text>

        <div ref={searchRef} style={{ position: 'relative' }}>
          <Input.Search
            placeholder="搜索电影名称、导演、演员..."
            value={searchText}
            onChange={handleSearchInputChange}
            onSearch={handleSearch}
            onFocus={() => { if (suggestions.length > 0) setShowSuggestions(true) }}
            size="large"
            style={{ marginBottom: 0 }}
            allowClear
            enterButton={<span><SearchOutlined /> 搜索</span>}
            loading={suggestionLoading}
          />
          {/* 搜索建议下拉 */}
          {showSuggestions && suggestions.length > 0 && (
            <div style={{
              position: 'absolute',
              top: '100%',
              left: 0,
              right: 0,
              zIndex: 1000,
              background: '#1e293b',
              borderRadius: '0 0 12px 12px',
              boxShadow: '0 8px 24px rgba(0,0,0,0.4)',
              border: '1px solid rgba(255,255,255,0.1)',
              borderTop: 'none',
              overflow: 'hidden',
              maxHeight: 420,
              overflowY: 'auto',
            }}>
              {suggestions.map(item => (
                <div
                  key={item.id}
                  onClick={() => handleSuggestionClick(item)}
                  style={{
                    display: 'flex',
                    alignItems: 'center',
                    padding: '10px 16px',
                    cursor: 'pointer',
                    transition: 'background 0.15s',
                    borderBottom: '1px solid rgba(255,255,255,0.05)',
                  }}
                  onMouseEnter={e => e.currentTarget.style.background = 'rgba(255,255,255,0.08)'}
                  onMouseLeave={e => e.currentTarget.style.background = 'transparent'}
                >
                  <img
                    src={item.poster}
                    alt=""
                    style={{
                      width: 36,
                      height: 54,
                      borderRadius: 4,
                      objectFit: 'cover',
                      marginRight: 12,
                      background: '#333',
                    }}
                  />
                  <div style={{ flex: 1, minWidth: 0 }}>
                    <div style={{ color: '#fff', fontSize: 14, fontWeight: 500, whiteSpace: 'nowrap', overflow: 'hidden', textOverflow: 'ellipsis' }}>
                      {cleanTitle(item.title)}
                    </div>
                    <div style={{ color: 'rgba(255,255,255,0.45)', fontSize: 12, marginTop: 2 }}>
                      {item.year && <span>{item.year}</span>}
                      {item.rating > 0 && <span style={{ marginLeft: 8 }}>⭐ {(item.rating * 2).toFixed(1)}</span>}
                      {item.genres && <span style={{ marginLeft: 8 }}>{item.genres.split('|').slice(0, 2).map(g => genreMap[g] || g).join(' / ')}</span>}
                    </div>
                  </div>
                </div>
              ))}
            </div>
          )}
        </div>
        <div style={{ marginBottom: 20, marginTop: 16 }}>
          <Text style={{ color: 'rgba(255,255,255,0.5)', fontSize: 13, marginBottom: 10, display: 'block' }}>电影类型</Text>
          <div style={{ display: 'flex', flexWrap: 'wrap', gap: 8 }}>
            <Tag
              style={{
                cursor: 'pointer',
                padding: '6px 16px',
                borderRadius: 20,
                fontSize: 14,
                border: genre === 'all' ? '2px solid #e52207' : '1px solid rgba(255,255,255,0.2)',
                background: genre === 'all' ? 'rgba(229,34,7,0.2)' : 'rgba(255,255,255,0.08)',
                color: genre === 'all' ? '#fff' : 'rgba(255,255,255,0.7)',
                fontWeight: genre === 'all' ? 600 : 400,
                transition: 'all 0.2s',
              }}
              onClick={() => { setGenre('all'); setTag('') }}
            >
              全部
            </Tag>
            {genreList.map(g => (
              <Tag
                key={g}
                style={{
                  cursor: 'pointer',
                  padding: '6px 16px',
                  borderRadius: 20,
                  fontSize: 14,
                  border: genre === g ? `2px solid ${genreColors[g] || '#e52207'}` : '1px solid rgba(255,255,255,0.2)',
                  background: genre === g ? `${genreColors[g] || '#e52207'}33` : 'rgba(255,255,255,0.08)',
                  color: genre === g ? '#fff' : 'rgba(255,255,255,0.7)',
                  fontWeight: genre === g ? 600 : 400,
                  transition: 'all 0.2s',
                }}
                onClick={() => { setGenre(g); setTag('') }}
              >
                {genreIcons[g]} {getGenreLabel(g)}
              </Tag>
            ))}
          </div>
        </div>

        {/* 排序控制 */}
        <div style={{ display: 'flex', gap: 8, alignItems: 'center', flexWrap: 'wrap' }}>
          <Text style={{ color: 'rgba(255,255,255,0.5)', fontSize: 13, marginRight: 4 }}>排序</Text>
          {[
            { key: 'rating', label: '评分', icon: <StarOutlined /> },
            { key: 'year', label: '年份', icon: <CalendarOutlined /> },
            { key: 'title', label: '标题', icon: <AppstoreOutlined /> },
          ].map(item => (
            <Tag
              key={item.key}
              style={{
                cursor: 'pointer',
                padding: '4px 14px',
                borderRadius: 16,
                fontSize: 13,
                border: sortBy === item.key ? '1px solid #e52207' : '1px solid rgba(255,255,255,0.15)',
                background: sortBy === item.key ? 'rgba(229,34,7,0.2)' : 'rgba(255,255,255,0.06)',
                color: sortBy === item.key ? '#fff' : 'rgba(255,255,255,0.6)',
                fontWeight: sortBy === item.key ? 600 : 400,
                transition: 'all 0.2s',
              }}
              onClick={() => setSortBy(item.key)}
            >
              {item.icon} {item.label}
            </Tag>
          ))}
          <Tag
            style={{
              cursor: 'pointer',
              padding: '4px 14px',
              borderRadius: 16,
              fontSize: 13,
              border: '1px solid rgba(255,255,255,0.15)',
              background: 'rgba(255,255,255,0.06)',
              color: 'rgba(255,255,255,0.6)',
              transition: 'all 0.2s',
            }}
            onClick={() => setSortDirection(d => d === 'desc' ? 'asc' : 'desc')}
          >
            {sortDirection === 'desc' ? <SortDescendingOutlined /> : <SortAscendingOutlined />}
            {sortDirection === 'desc' ? '从高到低' : '从低到高'}
          </Tag>
        </div>
      </div>

      {/* 结果统计 */}
      <div style={{
        marginBottom: 20,
        display: 'flex',
        justifyContent: 'space-between',
        alignItems: 'center',
      }}>
        <Text style={{ color: '#888', fontSize: 14 }}>
          {tag && (
            <span>
              <Tag color="purple" style={{ marginRight: 8, cursor: 'pointer' }} closable onClose={() => { setTag(''); setSearchParams({}) }}>
                {tag === 'hidden-gems' ? '💎 冷门佳片' : tag === 'classics' ? '📽️ 经典重温' : tag === 'top-animation' ? '🎨 高分动画' : tag}
              </Tag>
            </span>
          )}
          {genre !== 'all' && (
            <span>
              <Tag color={genreColors[genre]} style={{ marginRight: 8 }}>
                {genreIcons[genre]} {getGenreLabel(genre)}
              </Tag>
            </span>
          )}
          共 <b style={{ color: '#333' }}>{totalElements}</b> 部电影
        </Text>
      </div>

      {/* 电影列表 */}
      {loading && movies.length === 0 ? (
        <div style={{ textAlign: 'center', padding: 100 }}>
          <Spin size="large" />
        </div>
      ) : sortedMovies.length > 0 ? (
        <>
          <Row gutter={[16, 20]}>
            {sortedMovies.map((movie) => (
              <Col key={movie.id} xs={12} sm={8} md={6} lg={4} xl={4}>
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
                    <div style={{ display: 'flex', flexWrap: 'wrap', gap: 4, marginTop: 6 }}>
                      {movie.genres.slice(0, 3).map(g => (
                        <Tag
                          key={g}
                          style={{
                            fontSize: 11,
                            padding: '0 6px',
                            borderRadius: 10,
                            margin: 0,
                            border: `1px solid ${genreColors[g] || '#d9d9d9'}44`,
                            color: genreColors[g] || '#666',
                            background: `${genreColors[g] || '#d9d9d9'}11`,
                          }}
                        >
                          {getGenreLabel(g)}
                        </Tag>
                      ))}
                    {movie.genres.length > 3 && (
                      <Tag style={{ fontSize: 11, padding: '0 6px', borderRadius: 10, margin: 0, color: '#aaa' }}>
                        +{movie.genres.length - 3}
                      </Tag>
                    )}
                  </div>
                  <div style={{ fontSize: 12, color: '#999', marginTop: 4 }}>{movie.year}</div>
                </div>
                </Card>
              </Col>
            ))}
          </Row>
          {hasMore && (
            <div style={{ textAlign: 'center', marginTop: 32 }}>
              <Button
                size="large"
                onClick={handleLoadMore}
                loading={loading}
                style={{
                  borderRadius: 24,
                  padding: '8px 40px',
                  height: 48,
                  fontWeight: 600,
                }}
              >
                加载更多
              </Button>
            </div>
          )}
        </>
      ) : (
        <Empty
          description="没有找到匹配的电影"
          style={{ padding: '80px 0' }}
        />
      )}
    </div>
  )
}

export default Explore
