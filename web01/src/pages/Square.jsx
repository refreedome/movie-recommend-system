import { useEffect, useState } from 'react'
import { useNavigate } from 'react-router-dom'
import { Card, Tag, Row, Col, Button, Typography, Spin, Avatar, List, Statistic, message, Divider, Input, Modal, Select, Tooltip } from 'antd'
import {
  LikeOutlined, BookOutlined, FireOutlined, MessageOutlined,
  EyeOutlined, TeamOutlined, StarOutlined, BulbOutlined,
  HistoryOutlined, PlaySquareOutlined, RightOutlined,
  DownOutlined, UpOutlined, EditOutlined, SendOutlined
} from '@ant-design/icons'
import { squareApi, squarePostApi } from '../api'
import { useAuth } from '../context/AuthContext'

const { Title, Text, Paragraph } = Typography

// 类型中英文映射
const genreMap = {
  'Drama': '剧情', 'Comedy': '喜剧', 'Action': '动作', 'Romance': '爱情',
  'Thriller': '惊悚', 'Horror': '恐怖', 'Adventure': '冒险', 'Crime': '犯罪',
  'Sci-Fi': '科幻', 'Fantasy': '奇幻', 'Animation': '动画', 'Mystery': '悬疑',
  'Documentary': '纪录片', 'War': '战争', 'Musical': '音乐剧', 'Western': '西部',
  'IMAX': 'IMAX', 'Film-Noir': '黑色电影', 'Children': '儿童',
}

function Square() {
  const [hotTags, setHotTags] = useState([])
  const [topMovies, setTopMovies] = useState([])
  const [rankingPeriod, setRankingPeriod] = useState('all')
  const [recentComments, setRecentComments] = useState([])
  const [showAllComments, setShowAllComments] = useState(false)
  const [platformStats, setPlatformStats] = useState(null)
  const [topics, setTopics] = useState([])
  const [pkCandidates, setPkCandidates] = useState(null)
  const [loading, setLoading] = useState(true)
  // 广场帖子
  const [posts, setPosts] = useState([])
  const [postsLoading, setPostsLoading] = useState(false)
  const [createModalOpen, _oldCreateModal] = useState(false)
  const [activePostType, setActivePostType] = useState(null)
  const [newPost, setNewPost] = useState({ title: '', content: '', postType: 'discuss', isAnonymous: false })
  const [detailPost, setDetailPost] = useState(null)
  const [detailModalOpen, setDetailModalOpen] = useState(false)
  const [commentText, setCommentText] = useState('')
  const { isAuthenticated } = useAuth()
  const navigate = useNavigate()

  const loadRanking = async (period = 'all') => {
    try { const d = await squarePostApi.ranking(period); setTopMovies(d?.movies || []) } catch(e) {}
  }

  const loadPosts = async (type) => {
    setActivePostType(type || null); setPostsLoading(true)
    try { const d = await squarePostApi.list(0, 20, type); setPosts(d?.posts || []) } catch(e) {}
    finally { setPostsLoading(false) }
  }
  useEffect(() => { loadPosts() }, [])
  const handleCreatePost = async () => {
    if (!isAuthenticated) return message.warning('请先登录')
    if (!newPost.title.trim()) return message.warning('请输入标题')
    try { await squarePostApi.create(newPost); message.success('发布成功'); _oldCreateModal(false); setNewPost({ title: '', content: '', postType: 'discuss', isAnonymous: false }); loadPosts(activePostType) } catch(e) { message.error('发布失败') }
  }
  const handleOpenDetail = async (postId) => {
    try { setDetailPost(await squarePostApi.detail(postId)); setDetailModalOpen(true) } catch(e) {}
  }
  const handlePostComment = async () => {
    if (!detailPost || !commentText.trim()) return
    try { await squarePostApi.comment(detailPost.id, { content: commentText, isAnonymous: false }); setCommentText(''); setDetailPost(await squarePostApi.detail(detailPost.id)) } catch(e) {}
  }
  const postTypeLabels = { recommend: '🎯 推荐', ask: '❓ 求推荐', discuss: '💬 讨论', review: '📝 影评' }
  const postTypeColors = { recommend: 'red', ask: 'blue', discuss: 'purple', review: 'green' }

  const loadPk = async () => {
    try {
      const data = await squareApi.pkCandidates()
      setPkCandidates(data)
    } catch (e) { /* ignore */ }
  }

  useEffect(() => {
    ;(async () => {
      setLoading(true)
      try {
        const results = await Promise.allSettled([
          squareApi.overview(),
          squareApi.recentComments(),
          squareApi.stats(),
          squareApi.topics()
        ])
        if (results[0].status === 'fulfilled') {
          const overviewData = results[0].value
          setHotTags(overviewData.hotTags || [])
          setTopMovies(overviewData.topMovies || [])
          loadRanking()
        }
        if (results[1].status === 'fulfilled') {
          setRecentComments(results[1].value || [])
        }
        if (results[2].status === 'fulfilled') {
          setPlatformStats(results[2].value || null)
        }
        if (results[3].status === 'fulfilled') {
          setTopics(results[3].value || [])
        }
      } catch (err) {
        console.error('Failed to load square:', err)
      } finally {
        setLoading(false)
      }
    })()
    loadPk()
  }, [])

  const handlePkVote = async (winnerId, loserId) => {
    if (!isAuthenticated) { message.warning('请先登录'); return }
    try {
      await squareApi.vote(winnerId, loserId)
      message.success('投票成功！')
      loadPk()
    } catch (e) {
      message.error('投票失败')
    }
  }

  const handleLike = async (movieId) => {
    if (!isAuthenticated) {
      message.warning('请先登录后再点赞')
      return
    }
    try {
      await squareApi.like(movieId)
      message.success('已点赞，你的偏好已记录')
    } catch (err) {
      message.error(err.message || '操作失败')
    }
  }

  const handleBookmark = async (movieId) => {
    if (!isAuthenticated) {
      message.warning('请先登录后再收藏')
      return
    }
    try {
      await squareApi.bookmark(movieId)
      message.success('已收藏，将优化你的推荐')
    } catch (err) {
      message.error(err.message || '操作失败')
    }
  }

  if (loading) {
    return <div style={{ textAlign: 'center', padding: 100 }}><Spin size="large" /></div>
  }

  const displayedComments = showAllComments ? recentComments : recentComments.slice(0, 10)
  const hasMoreComments = recentComments.length > 10

  return (
    <div style={{ maxWidth: 1200, margin: '0 auto' }}>
      {/* 快捷导航 */}
      <div style={{ display: 'flex', gap: 8, marginBottom: 24 }}>
        <Button onClick={() => navigate('/forum')} style={{ borderRadius: 16 }}>💬 影迷茶话会</Button>
        <Button onClick={() => navigate('/lists/discover')} style={{ borderRadius: 16 }}>📋 发现影单</Button>
      </div>
      {/* 广场头部 */}
      <div style={{
        background: 'linear-gradient(135deg, #0f2027 0%, #203a43 50%, #2c5364 100%)',
        borderRadius: 20,
        padding: '40px 32px',
        marginBottom: 32,
        boxShadow: '0 12px 40px rgba(0,0,0,0.3)',
        border: '1px solid rgba(255,255,255,0.08)',
        position: 'relative',
        overflow: 'hidden',
      }}>
        <div style={{
          position: 'absolute', top: 0, left: 0, right: 0, bottom: 0,
          background: 'radial-gradient(circle at 20% 50%, rgba(16,185,129,0.15) 0%, transparent 50%), radial-gradient(circle at 80% 50%, rgba(245,158,11,0.1) 0%, transparent 50%)',
          pointerEvents: 'none',
        }} />
        <div style={{ position: 'relative', zIndex: 1 }}>
          <Title level={2} style={{ color: '#fff', marginBottom: 8 }}>
            <FireOutlined style={{ marginRight: 12 }} />
            匿名兴趣广场
          </Title>
          <Text style={{ color: 'rgba(255,255,255,0.6)', fontSize: 15 }}>
            发现社区热门趋势，点赞收藏丰富你的兴趣画像
          </Text>
        </div>
      </div>

      {/* 平台数据看板 — 广场独有 */}
      {platformStats && (
        <Row gutter={[16, 16]} style={{ marginBottom: 32 }}>
          <Col xs={12} sm={6}>
            <Card style={{ borderRadius: 16, textAlign: 'center' }}>
              <Statistic title="电影总数" value={platformStats.totalMovies || 0} suffix="部" valueStyle={{ color: '#3B82F6', fontWeight: 700 }} prefix={<PlaySquareOutlined />} />
            </Card>
          </Col>
          <Col xs={12} sm={6}>
            <Card style={{ borderRadius: 16, textAlign: 'center' }}>
              <Statistic title="评分总数" value={platformStats.totalRatings || 0} suffix="条" valueStyle={{ color: '#F59E0B', fontWeight: 700 }} prefix={<StarOutlined />} />
            </Card>
          </Col>
          <Col xs={12} sm={6}>
            <Card style={{ borderRadius: 16, textAlign: 'center' }}>
              <Statistic title="注册用户" value={platformStats.totalUsers || 0} suffix="人" valueStyle={{ color: '#10B981', fontWeight: 700 }} prefix={<TeamOutlined />} />
            </Card>
          </Col>
          <Col xs={12} sm={6}>
            <Card style={{ borderRadius: 16, textAlign: 'center' }}>
              <Statistic title="评论总数" value={platformStats.totalComments || 0} suffix="条" valueStyle={{ color: '#8B5CF6', fontWeight: 700 }} prefix={<MessageOutlined />} />
            </Card>
          </Col>
        </Row>
      )}

      {/* 社区热门标签云 — 广场独有，可点击跳转探索 */}
      {hotTags.length > 0 && (
        <Card
          title={<span><BulbOutlined style={{ marginRight: 8, color: '#F59E0B' }} />社区热门标签</span>}
          style={{ marginBottom: 32, borderRadius: 16 }}
          extra={<Text style={{ color: 'var(--text-tertiary)', fontSize: 13 }}>点击标签探索相关电影</Text>}
        >
          <div style={{ display: 'flex', flexWrap: 'wrap', gap: 10 }}>
            {hotTags.map((t, idx) => {
              const size = Math.max(14, Math.min(22, 14 + (t.count || 0) * 2))
              const colors = ['#3B82F6', '#EF4444', '#10B981', '#F59E0B', '#8B5CF6', '#EC4899', '#06B6D4', '#F97316']
              const color = colors[idx % colors.length]
              return (
                <Tag
                  key={t.tag}
                  onClick={() => navigate(`/explore?genre=${encodeURIComponent(t.tag)}`)}
                  style={{
                    cursor: 'pointer',
                    fontSize: size,
                    padding: '6px 16px',
                    borderRadius: 20,
                    border: `1px solid ${color}44`,
                    color: color,
                    background: `${color}11`,
                    fontWeight: 600,
                    transition: 'all 0.2s',
                  }}
                >
                  {genreMap[t.tag] || t.tag}
                  <span style={{ fontSize: 12, opacity: 0.7, marginLeft: 4 }}>{t.count}</span>
                </Tag>
              )
            })}
          </div>
        </Card>
      )}

      {/* 话题专题推荐 — 广场独有，区别于首页的热门推荐 */}
      {topics.map(topic => (
        <Card
          key={topic.key}
          title={
            <span style={{ fontSize: 18 }}>
              {topic.icon} {topic.title}
              <Text style={{ fontSize: 13, color: 'var(--text-tertiary)', marginLeft: 12, fontWeight: 'normal' }}>{topic.description}</Text>
            </span>
          }
          style={{ marginBottom: 24, borderRadius: 16 }}
          extra={
            topic.movies && topic.movies.length > 0 ? (
              <Button type="link" icon={<RightOutlined />} onClick={() => {
                if (topic.key === 'top-animation') {
                  navigate('/explore?genre=Animation')
                } else if (topic.key === 'hidden-gems' || topic.key === 'classics') {
                  navigate(`/explore?tag=${topic.key}`)
                } else {
                  navigate('/explore')
                }
              }}>
                更多
              </Button>
            ) : null
          }
        >
          {(topic.movies || []).length > 0 ? (
            <Row gutter={[16, 16]}>
              {topic.movies.map(m => (
                <Col key={m.id} xs={8} sm={8} md={4}>
                  <div
                    style={{ cursor: 'pointer' }}
                    onClick={() => navigate(`/movie/${m.id}`)}
                  >
                    <img
                      src={m.poster || 'https://picsum.photos/seed/movie-default/200/300'}
                      alt={m.title}
                      style={{ width: '100%', aspectRatio: '2/3', objectFit: 'cover', borderRadius: 10, boxShadow: '0 2px 8px rgba(0,0,0,0.1)' }}
                    />
                    <div style={{ marginTop: 6, fontSize: 13, fontWeight: 600, overflow: 'hidden', textOverflow: 'ellipsis', whiteSpace: 'nowrap' }}>
                      {m.title}
                    </div>
                    <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginTop: 4 }}>
                      <span style={{ fontSize: 12, color: '#F59E0B', fontWeight: 600 }}>
                        ⭐ {m.rating ? (m.rating * 2).toFixed(1) : '-'}
                      </span>
                      <div style={{ display: 'flex', gap: 4 }}>
                        <Tooltip title="点赞后系统会记录你的偏好，优化推荐"><Button size="small" type="text" icon={<LikeOutlined />} onClick={(e) => { e.stopPropagation(); handleLike(m.id) }} style={{ fontSize: 12, padding: '0 4px' }} /></Tooltip>
                        <Tooltip title="收藏电影到你的收藏夹"><Button size="small" type="text" icon={<BookOutlined />} onClick={(e) => { e.stopPropagation(); handleBookmark(m.id) }} style={{ fontSize: 12, padding: '0 4px' }} /></Tooltip>
                      </div>
                    </div>
                  </div>
                </Col>
              ))}
            </Row>
          ) : (
            <div style={{ textAlign: 'center', padding: 20, color: 'var(--text-tertiary)' }}>暂无数据</div>
          )}
        </Card>
      ))}

      {/* 社区热评 Top20 — 按点赞数排序 */}
      <Card
        title={<span><MessageOutlined style={{ marginRight: 8, color: '#8B5CF6' }} />社区热评动态</span>}
        style={{ marginBottom: 32, borderRadius: 16 }}
        extra={<Text style={{ color: 'var(--text-tertiary)', fontSize: 13 }}>点赞最高的评论</Text>}
      >
        {recentComments.length > 0 ? (
          <>
          <List
            itemLayout="horizontal"
            dataSource={displayedComments}
            renderItem={c => (
              <List.Item
                style={{ cursor: 'pointer', padding: '12px 0' }}
                onClick={() => navigate(`/movie/${c.movieId}#comments`)}
              >
                <List.Item.Meta
                  avatar={
                    <div style={{ position: 'relative' }}>
                      <img
                        src={c.moviePoster || 'https://picsum.photos/seed/movie-default/60/90'}
                        alt={c.movieTitle}
                        style={{ width: 48, height: 72, objectFit: 'cover', borderRadius: 6, display: 'block' }}
                      />
                      <Avatar
                        size={22}
                        style={{
                          backgroundColor: '#8B5CF6',
                          position: 'absolute',
                          bottom: -4,
                          right: -4,
                          border: '2px solid #fff',
                          fontSize: 11,
                        }}
                      >
                        {(c.username || '匿').charAt(0)}
                      </Avatar>
                    </div>
                  }
                  title={
                    <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
                      <span>
                        <Text strong>{c.username || '匿名用户'}</Text>
                        <Text style={{ color: 'var(--text-tertiary)', fontSize: 12, marginLeft: 8 }}>评论了</Text>
                        <Text style={{ color: '#3B82F6', marginLeft: 4, fontWeight: 600 }}>{c.movieTitle}</Text>
                        {c.movieRating && (
                          <Tag color="orange" style={{ marginLeft: 8, fontSize: 11, padding: '0 6px', borderRadius: 10 }}>
                            ⭐ {(c.movieRating * 2).toFixed(1)}
                          </Tag>
                        )}
                      </span>
                      <Text style={{ fontSize: 12, color: '#bbb' }}>
                        {c.createdAt ? new Date(c.createdAt).toLocaleDateString() : ''}
                      </Text>
                    </div>
                  }
                  description={
                    <Paragraph ellipsis={{ rows: 2 }} style={{ marginBottom: 0, color: '#555', fontSize: 14, lineHeight: 1.6 }}>
                      {c.content}
                    </Paragraph>
                  }
                />
                <div style={{ marginLeft: 12, textAlign: 'center' }}>
                  <span style={{ fontSize: 12, color: 'var(--text-tertiary)' }}>
                    <LikeOutlined /> {c.likes || 0}
                  </span>
                </div>
              </List.Item>
            )}
          />
          {hasMoreComments && (
            <div style={{ textAlign: 'center', marginTop: 16 }}>
              <Button
                type="dashed"
                icon={showAllComments ? <UpOutlined /> : <DownOutlined />}
                onClick={() => setShowAllComments(!showAllComments)}
                style={{ borderRadius: 20, padding: '4px 32px' }}
              >
                {showAllComments ? '收起来' : `显示更多（共 ${recentComments.length} 条）`}
              </Button>
            </div>
          )}
          </>
        ) : (
          <div style={{ textAlign: 'center', padding: 40, color: 'var(--text-tertiary)' }}>
            <MessageOutlined style={{ fontSize: 32, marginBottom: 12, display: 'block' }} />
            暂无社区评论，去给电影留下第一条评论吧
          </div>
        )}
      </Card>

      {/* 广场高分榜 — 展示方式不同于首页热门推荐 */}
      {topMovies.length > 0 && (
        <Card
          title={<span><EyeOutlined style={{ marginRight: 8, color: '#EF4444' }} />广场高分榜</span>}
          style={{ borderRadius: 16 }}
          extra={
            <div style={{ display: 'flex', gap: 4 }}>
              {[{k:'week',v:'周榜'},{k:'month',v:'月榜'},{k:'year',v:'年榜'},{k:'all',v:'总榜'}].map(t => (
                <Button key={t.k} size="small" type={rankingPeriod===t.k?'primary':'default'} onClick={()=>{setRankingPeriod(t.k);loadRanking(t.k)}} style={{borderRadius:12,fontSize:12}}>{t.v}</Button>
              ))}
            </div>
          }
        >
          <Row gutter={[12, 16]}>
            {topMovies.slice(0, 10).map((m, idx) => (
              <Col key={m.id} xs={12} sm={8} md={Math.floor(24/5)} lg={4} xl={4}>
                <Card
                  hoverable
                  size="small"
                  style={{ borderRadius: 12, overflow: 'hidden', height: '100%' }}
                  bodyStyle={{ padding: '6px 8px 8px' }}
                  onClick={() => navigate(`/movie/${m.id}`)}
                >
                  <div style={{ position: 'relative' }}>
                    <img
                      src={m.poster || 'https://picsum.photos/seed/movie-default/300/450'}
                      alt={m.title}
                      style={{ width: '100%', aspectRatio: '2/3', objectFit: 'cover', borderRadius: 8, display: 'block' }}
                    />
                    <div style={{
                      position: 'absolute', top: 6, left: 6,
                      background: idx < 3 ? 'linear-gradient(135deg, #EF4444, #F59E0B)' : 'rgba(0,0,0,0.7)',
                      color: '#fff', fontWeight: 700, padding: '2px 10px',
                      borderRadius: 10, fontSize: 13
                    }}>
                      {idx + 1}
                    </div>
                  </div>
                  <div style={{ marginTop: 6, fontSize: 13, fontWeight: 600, overflow: 'hidden', textOverflow: 'ellipsis', whiteSpace: 'nowrap' }}>
                    {m.title}
                  </div>
                  <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginTop: 4 }}>
                    <span style={{ fontSize: 12, color: '#F59E0B', fontWeight: 600 }}>
                      ⭐ {m.rating ? (m.rating * 2).toFixed(1) : '-'}
                    </span>
                  </div>
                </Card>
              </Col>
            ))}
          </Row>
        </Card>
      )}

      {/* 广场讨论区 */}
      <Card
        title={<span><MessageOutlined /> 影迷茶话会</span>}
        extra={
          <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
            {['recommend', 'ask', 'discuss', 'review'].map(t => (
              <Button key={t} size="small" type={activePostType===t?'primary':'default'} onClick={()=>loadPosts(t)} style={{borderRadius:16}}>{postTypeLabels[t]}</Button>
            ))}
            <Button size="small" onClick={()=>navigate('/forum')} style={{borderRadius:16}}>更多帖子 →</Button>
            <Button type="primary" size="small" icon={<EditOutlined/>} onClick={()=>navigate("/forum/new")} style={{borderRadius:16}}>发帖</Button>
          </div>
        }
        style={{ borderRadius: 16, marginBottom: 24 }}
      >
        {postsLoading ? <Spin style={{display:'block',padding:40}}/> : (
          <List dataSource={posts} renderItem={p=>(
            <List.Item key={p.id} style={{cursor:'pointer',padding:'12px 0'}} onClick={()=>navigate('/forum/'+p.id)}
              actions={[
                <Button key="like" type="text" icon={<LikeOutlined/>} onClick={e=>{e.stopPropagation();squarePostApi.like(p.id).then(()=>loadPosts(activePostType))}}>{p.likes||0}</Button>,
                <span key="cmt"><MessageOutlined/> {p.commentCount||0}</span>
              ]}
            >
              <List.Item.Meta
                avatar={<Avatar style={{backgroundColor:p.isAnonymous?'#999':'#8B5CF6'}}>{p.username?.charAt(0)}</Avatar>}
                title={<span><Tag color={postTypeColors[p.postType]||'default'} style={{marginRight:8}}>{postTypeLabels[p.postType]||p.postType}</Tag>{p.title}</span>}
                description={<div><div style={{color:'var(--text-secondary)',marginBottom:4}}>{p.content}</div><span style={{fontSize:12,color:'var(--text-tertiary)'}}>{p.username} · {p.createdAt?new Date(p.createdAt).toLocaleDateString('zh-CN'):''}</span>{p.movie&&<Tag color="orange" style={{marginLeft:8,fontSize:11}}>🎬 {p.movie.title}</Tag>}</div>}
              />
            </List.Item>
          )} locale={{emptyText:'暂无帖子，来发第一个吧'}}/>
        )}
      </Card>

      {/* 发帖弹窗 */}
      <Modal title="发布帖子" open={createModalOpen} onCancel={()=>_oldCreateModal(false)} onOk={handleCreatePost} okText="发布">
        <div style={{display:'flex',flexDirection:'column',gap:12}}>
          <Select value={newPost.postType} onChange={v=>setNewPost({...newPost,postType:v})}>
            {Object.entries(postTypeLabels).map(([k,v])=><Select.Option key={k} value={k}>{v}</Select.Option>)}
          </Select>
          <Input placeholder="标题" value={newPost.title} onChange={e=>setNewPost({...newPost,title:e.target.value})}/>
          <Input.TextArea rows={4} placeholder="分享你的电影观点..." value={newPost.content} onChange={e=>setNewPost({...newPost,content:e.target.value})}/>
          <Button type="link" onClick={()=>setNewPost({...newPost,isAnonymous:!newPost.isAnonymous})}>{newPost.isAnonymous?'🕶️ 匿名发布':'👤 实名发布'}</Button>
        </div>
      </Modal>

      {/* 帖子详情弹窗 */}
      <Modal title={detailPost?.title} open={detailModalOpen} onCancel={()=>setDetailModalOpen(false)} footer={null} width={640}>
        {detailPost&&<div>
          <div style={{display:'flex',alignItems:'center',gap:8,marginBottom:12}}>
            <Avatar style={{backgroundColor:detailPost.isAnonymous?'#999':'#8B5CF6'}}>{detailPost.username?.charAt(0)}</Avatar>
            <span style={{fontWeight:600}}>{detailPost.username}</span>
            <Tag color={postTypeColors[detailPost.postType]}>{postTypeLabels[detailPost.postType]}</Tag>
          </div>
          <div style={{whiteSpace:'pre-wrap',lineHeight:1.8,marginBottom:16}}>{detailPost.content}</div>
          {detailPost.movie&&<Card size="small" style={{marginBottom:16,borderRadius:12,cursor:'pointer'}} onClick={()=>navigate('/movie/'+detailPost.movie.id)}>
            <div style={{display:'flex',gap:12,alignItems:'center'}}>
              <img src={detailPost.movie.poster} alt="" style={{width:40,height:60,objectFit:'cover',borderRadius:4}}/>
              <div><div style={{fontWeight:600}}>{detailPost.movie.title}</div><div style={{fontSize:12,color:'#feca57'}}>⭐ {detailPost.movie.rating}</div></div>
            </div>
          </Card>}
          <Divider/>
          <div style={{fontWeight:600,marginBottom:12}}>评论 ({detailPost.comments?.length||0})</div>
          {detailPost.comments?.map(c=><div key={c.id} style={{display:'flex',gap:8,marginBottom:12}}>
            <Avatar size={28} style={{backgroundColor:'#8B5CF6',flexShrink:0}}>{c.username?.charAt(0)}</Avatar>
            <div><div style={{fontSize:12,color:'var(--text-tertiary)'}}>{c.username} · {c.createdAt?new Date(c.createdAt).toLocaleString('zh-CN'):''}</div><div>{c.content}</div></div>
          </div>)}
          <div style={{display:'flex',gap:8,marginTop:12}}>
            <Input placeholder="写评论..." value={commentText} onChange={e=>setCommentText(e.target.value)} onPressEnter={handlePostComment}/>
            <Button icon={<SendOutlined/>} onClick={handlePostComment} type="primary">发送</Button>
          </div>
        </div>}
      </Modal>

      {/* 影片PK */}
      {pkCandidates && pkCandidates.movieA && pkCandidates.movieB && (
        <Card title={<span>🎬 影片PK · 选出你的最爱</span>} style={{ borderRadius: 16 }}>
          <Row gutter={24} style={{ textAlign: 'center' }}>
            <Col span={12} style={{ cursor: 'pointer' }} onClick={() => handlePkVote(pkCandidates.movieA.id, pkCandidates.movieB.id)}>
              <Card hoverable style={{ borderRadius: 12, height: '100%' }}>
                <img src={pkCandidates.movieA.poster || '/placeholder.jpg'} alt={pkCandidates.movieA.title}
                  style={{ width: 120, height: 180, objectFit: 'cover', borderRadius: 8, marginBottom: 12 }}
                  onError={e => { e.target.src = '/placeholder.jpg' }}
                />
                <div style={{ fontWeight: 600, fontSize: 15 }}>{pkCandidates.movieA.title}</div>
                <div style={{ color: '#F59E0B', marginTop: 4 }}>
                  ⭐ {pkCandidates.movieA.rating ? (pkCandidates.movieA.rating * 2).toFixed(1) : '-'}
                </div>
                <Button type="primary" size="large" style={{ marginTop: 12, borderRadius: 20 }}>👈 选这个</Button>
              </Card>
            </Col>
            <Col span={12} style={{ cursor: 'pointer' }} onClick={() => handlePkVote(pkCandidates.movieB.id, pkCandidates.movieA.id)}>
              <Card hoverable style={{ borderRadius: 12, height: '100%' }}>
                <img src={pkCandidates.movieB.poster || '/placeholder.jpg'} alt={pkCandidates.movieB.title}
                  style={{ width: 120, height: 180, objectFit: 'cover', borderRadius: 8, marginBottom: 12 }}
                  onError={e => { e.target.src = '/placeholder.jpg' }}
                />
                <div style={{ fontWeight: 600, fontSize: 15 }}>{pkCandidates.movieB.title}</div>
                <div style={{ color: '#F59E0B', marginTop: 4 }}>
                  ⭐ {pkCandidates.movieB.rating ? (pkCandidates.movieB.rating * 2).toFixed(1) : '-'}
                </div>
                <Button type="primary" size="large" style={{ marginTop: 12, borderRadius: 20 }}>👉 选这个</Button>
              </Card>
            </Col>
          </Row>
          <div style={{ textAlign: 'center', marginTop: 16 }}>
            <Button onClick={loadPk} style={{ borderRadius: 20 }}>🔄 换一组</Button>
          </div>
        </Card>
      )}
    </div>
  )
}

export default Square
