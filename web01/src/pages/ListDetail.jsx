import { useState, useEffect, useRef, useCallback } from 'react'
import { useParams, useNavigate } from 'react-router-dom'
import { Card, Button, Row, Col, Space, Typography, Input, Modal, Avatar, Tag, List as AntList, Spin, Alert, Popconfirm, message, Badge, Empty, Select } from 'antd'
import { ArrowLeftOutlined, PlusOutlined, DeleteOutlined, SendOutlined, UserAddOutlined, TeamOutlined, DragOutlined, WifiOutlined, SearchOutlined, AppstoreOutlined, CheckOutlined } from '@ant-design/icons'
import { listApi, movieApi, shareApi } from '../api'
import { useAuth } from '../context/AuthContext'
import { Client } from '@stomp/stompjs'
import SockJS from 'sockjs-client'

const { Title, Paragraph } = Typography

function ListDetail() {
  const { id, shareCode } = useParams()
  const navigate = useNavigate()
  const { isAuthenticated, user: authUser } = useAuth()
  const [list, setList] = useState(null)
  const [loading, setLoading] = useState(true)
  const [isAddModalVisible, setIsAddModalVisible] = useState(false)
  const [isMemberModalVisible, setIsMemberModalVisible] = useState(false)
  const [browseMovies, setBrowseMovies] = useState([])
  const [browseLoading, setBrowseLoading] = useState(false)
  const [browsePage, setBrowsePage] = useState(0)
  const [browseTotal, setBrowseTotal] = useState(0)
  const [browseGenre, setBrowseGenre] = useState('')
  const [browseSortBy, setBrowseSortBy] = useState('rating')
  const [browseSearchText, setBrowseSearchText] = useState('')
  const browseSearchTimerRef = useRef(null)
  const [addingMovieId, setAddingMovieId] = useState(null)
  const existingMovieIds = useRef(new Set())
  const [memberUsername, setMemberUsername] = useState('')
  const [ownerUsername, setOwnerUsername] = useState('')
  const [memberUsers, setMemberUsers] = useState([])
  const [comment, setComment] = useState('')
  const [groupRecs, setGroupRecs] = useState([])
  const [onlineCount, setOnlineCount] = useState(0)
  const [wsConnected, setWsConnected] = useState(false)
  const stompClient = useRef(null)
  const dragItem = useRef(null)
  const dragOverItem = useRef(null)

  // 分享码加入
  const [isSharedView, setIsSharedView] = useState(false)
  const [shareListId, setShareListId] = useState(null)
  const [joinSuccess, setJoinSuccess] = useState(false)
  const [isMember, setIsMember] = useState(true) // 默认有权限，加载后判断

  // 检查是否为成员
  const checkMembership = (ownerId, members) => {
    if (!authUser) { setIsMember(false); return }
    if (authUser.id === ownerId) { setIsMember(true); return }
    const memberIds = members ? members.split(',').map(Number) : []
    setIsMember(memberIds.includes(authUser.id))
  }

  useEffect(() => {
    if (!shareCode) return
    setIsSharedView(true)
    shareApi.getByShareCode(shareCode).then(data => {
      setShareListId(data.id)
      setOwnerUsername(data.ownerUsername || '')
      setMemberUsers(data.memberUsers || [])
      checkMembership(data.ownerUserId, data.members)
      setList({
        ...data,
        movieCount: (data.movies || []).length,
        movies: (data.movies || []).map(x => ({
          itemId: x.itemId,
          id: x.id,
          title: x.title,
          rating: x.rating ? (x.rating * 2).toFixed(1) : '0.0',
          poster: x.poster
        })),
        comments: []
      })
    }).catch(() => message.error('影单不存在或链接已失效'))
  }, [shareCode, authUser])

  const handleJoinList = async () => {
    if (!isAuthenticated) return message.warning('请先登录')
    try {
      await shareApi.joinByShareCode(shareCode)
      setJoinSuccess(true)
      setIsMember(true)
      message.success('加入成功！')
    } catch(e) {
      const errMsg = e.message || '加入失败'
      if (errMsg.includes('自己')) message.warning('这是你创建的影单，无需加入。请复制链接分享给好友！')
      else if (errMsg.includes('已经')) message.info('你已经是该影单成员')
      else message.error(errMsg)
    }
  }

  const reload = async () => {
    const listId = shareListId || id
    if (!listId) return
    const data = await listApi.getListDetail(listId)
    setOwnerUsername(data.ownerUsername || '')
    setMemberUsers(data.memberUsers || [])
    checkMembership(data.list?.ownerUserId, data.list?.members)
    setList({
      ...data.list,
      movieCount: (data.movies || []).length,
      movies: (data.movies || []).map(x => ({
        itemId: x.itemId,
        id: x.movie.id,
        title: x.movie.title,
        rating: x.movie.rating ? (x.movie.rating * 2).toFixed(1) : '0.0',
        poster: x.movie.poster
      })),
      comments: data.comments || []
    })
    try {
      const recs = await listApi.getGroupRecommendations(listId, 8)
      setGroupRecs(Array.isArray(recs) ? recs : [])
    } catch (e) { /* 忽略 */ }
  }

  // WebSocket 连接
  useEffect(() => {
    if (!id) return
    const client = new Client({
      webSocketFactory: () => new SockJS('http://localhost:8081/ws'),
      reconnectDelay: 5000,
      onConnect: () => {
        setWsConnected(true)
        client.subscribe(`/topic/list/${id}`, (msg) => {
          const data = JSON.parse(msg.body)
          handleWsMessage(data)
        })
      },
      onDisconnect: () => setWsConnected(false),
      onStompError: () => setWsConnected(false)
    })
    client.activate()
    stompClient.current = client
    return () => { client.deactivate() }
  }, [id])

  // 处理 WebSocket 消息
  const handleWsMessage = useCallback((data) => {
    if (data.type === 'sort') {
      setList(prev => {
        if (!prev) return prev
        const orderMap = {}
        ;(data.itemOrders || []).forEach(o => { orderMap[o.itemId] = o.sortOrder })
        const sorted = [...prev.movies].sort((a, b) => {
          return (orderMap[a.itemId] ?? a.sortOrder ?? 0) - (orderMap[b.itemId] ?? b.sortOrder ?? 0)
        })
        return { ...prev, movies: sorted }
      })
    } else if (data.type === 'add') {
      reload() // 简单处理：重新加载
    } else if (data.type === 'remove') {
      setList(prev => prev ? { ...prev, movies: prev.movies.filter(m => m.itemId !== data.itemId) } : prev)
    } else if (data.type === 'comment') {
      setList(prev => prev ? {
        ...prev,
        comments: [...prev.comments, {
          id: data.commentId,
          userId: data.userId,
          username: data.username,
          content: data.content,
          createdAt: data.createdAt
        }]
      } : prev)
    }
  }, [])

  useEffect(() => {
    ;(async () => {
      setLoading(true)
      try { await reload() } finally { setLoading(false) }
    })()
  }, [id])

  // 更新已存在电影ID集合
  useEffect(() => {
    if (list?.movies) {
      existingMovieIds.current = new Set(list.movies.map(m => m.id))
    }
  }, [list?.movies])

  // 浏览电影库 — 直接传参避免闭包/执行顺序问题
  const fetchBrowseMovies = useCallback(async (reset = false, currentPage, overrideParams) => {
    const page = currentPage !== undefined ? currentPage : (reset ? 0 : browsePage)
    const keyword = overrideParams?.searchText || undefined
    const genre = overrideParams?.genre || undefined
    const sortBy = overrideParams?.sortBy || 'rating'
    setBrowseLoading(true)
    try {
      const data = await movieApi.getMovies(keyword, genre, '', page, 24, '', sortBy, 'desc')
      const lst = data?.content || []
      const total = data?.totalElements || 0
      const mapped = lst.map(m => ({
        id: m.id,
        title: m.title,
        year: m.releaseDate ? String(m.releaseDate).substring(0, 4) : '',
        rating: m.rating ? (m.rating * 2).toFixed(1) : '0.0',
        poster: m.poster,
        genres: m.genres ? String(m.genres).split('|').slice(0, 2).join(' / ') : ''
      }))
      if (reset) {
        setBrowseMovies(mapped)
        setBrowsePage(1)
      } else {
        setBrowseMovies(prev => [...prev, ...mapped])
        setBrowsePage(page + 1)
      }
      setBrowseTotal(total)
    } catch {
      if (reset) setBrowseMovies([])
    } finally {
      setBrowseLoading(false)
    }
  }, [browsePage])

  // 弹窗打开时、类型/排序变化时加载
  useEffect(() => {
    if (isAddModalVisible) {
      fetchBrowseMovies(true, 0, { genre: browseGenre, sortBy: browseSortBy, searchText: browseSearchText })
    }
  }, [isAddModalVisible, browseGenre, browseSortBy])

  // 搜索文本变化时防抖加载
  useEffect(() => {
    if (!isAddModalVisible) return
    if (browseSearchTimerRef.current) clearTimeout(browseSearchTimerRef.current)
    browseSearchTimerRef.current = setTimeout(() => {
      fetchBrowseMovies(true, 0, { genre: browseGenre, sortBy: browseSortBy, searchText: browseSearchText })
    }, 400)
    return () => { if (browseSearchTimerRef.current) clearTimeout(browseSearchTimerRef.current) }
  }, [browseSearchText])

  const handleSelectMovie = async (movieId) => {
    if (!isAuthenticated) { message.warning('请先登录'); return }
    setAddingMovieId(movieId)
    try {
      // 如果 WebSocket 已连接，通过 WebSocket 添加（后端会持久化并广播）
      if (stompClient.current?.connected) {
        stompClient.current.publish({
          destination: `/app/list/${id}/add`,
          body: JSON.stringify({ movieId, userId: authUser?.id })
        })
      } else {
        // 离线模式：通过 REST API 添加
        await listApi.addListItem(id, movieId)
      }
      await reload()
      message.success('添加成功')
    } catch (err) {
      message.error(err.message || '添加失败')
    } finally {
      setAddingMovieId(null)
    }
  }

  const handleDeleteMovie = async (itemId) => {
    // 如果 WebSocket 已连接，通过 WebSocket 删除（后端会持久化并广播）
    if (stompClient.current?.connected) {
      stompClient.current.publish({
        destination: `/app/list/${id}/remove`,
        body: JSON.stringify({ itemId })
      })
    } else {
      // 离线模式：通过 REST API 删除
      await listApi.removeListItem(id, itemId)
    }
    setList(prev => prev ? { ...prev, movies: prev.movies.filter(m => m.itemId !== itemId) } : prev)
  }

  const handleSubmitComment = async () => {
    if (!isAuthenticated) { message.warning('请先登录后再评论'); return }
    if (!comment) return
    const content = comment
    // 优先通过 WebSocket 发送（实时）
    if (stompClient.current?.connected && authUser?.id) {
      stompClient.current.publish({
        destination: `/app/list/${id}/comment`,
        body: JSON.stringify({ userId: authUser.id, content })
      })
      setComment('')
    } else {
      await listApi.addListComment(id, content)
      setComment('')
      await reload()
    }
  }

  const handleInviteMember = async () => {
    if (!memberUsername.trim()) return
    try {
      await listApi.addMember(id, memberUsername.trim())
      message.success('邀请成功')
      await reload()
      setIsMemberModalVisible(false)
      setMemberUsername('')
    } catch (err) { message.error(err.message || '邀请失败') }
  }

  const handleRemoveMember = async (mid) => {
    try {
      await listApi.removeMember(id, mid)
      message.success('已移除成员')
      await reload()
    } catch (err) { message.error(err.message || '移除失败') }
  }

  // 拖拽排序
  const handleDragStart = (index) => { dragItem.current = index }
  const handleDragEnter = (index) => { dragOverItem.current = index }
  const handleDragEnd = () => {
    if (dragItem.current === null || dragOverItem.current === null) return
    const updated = [...list.movies]
    const [dragged] = updated.splice(dragItem.current, 1)
    updated.splice(dragOverItem.current, 0, dragged)
    setList(prev => ({ ...prev, movies: updated }))

    // 发送排序到 WebSocket
    const itemOrders = updated.map((m, i) => ({ itemId: m.itemId, sortOrder: i }))
    if (stompClient.current?.connected) {
      stompClient.current.publish({
        destination: `/app/list/${id}/sort`,
        body: JSON.stringify({ itemOrders })
      })
    }
    dragItem.current = null
    dragOverItem.current = null
  }


  if (loading) return <div style={{ textAlign: 'center', padding: 100 }}><Spin size="large" /></div>
  if (!list) return <Alert message="影单不存在" type="warning" />

  return (
    <div>
      {/* 分享链接入口 — 加入或保存 */}
      {isSharedView && isAuthenticated && (
        authUser?.id === list?.ownerUserId ? (
          <Card style={{
            marginBottom: 20, borderRadius: 16,
            background: 'linear-gradient(135deg, rgba(59,130,246,0.08), rgba(139,92,246,0.08))',
            border: '1px solid rgba(59,130,246,0.2)',
          }}>
            <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', flexWrap: 'wrap', gap: 12 }}>
              <div>
                <div style={{ fontWeight: 700, fontSize: 16 }}>📋 这是你的影单预览</div>
                <div style={{ color: 'var(--text-secondary)', fontSize: 13 }}>
                  复制链接发送给好友，好友即可加入或创建同款影单
                </div>
              </div>
              <Button onClick={() => {
                navigator.clipboard?.writeText(window.location.href)
                message.success('链接已复制')
              }} style={{ borderRadius: 16 }}>📋 复制分享链接</Button>
            </div>
          </Card>
        ) : isMember ? (
          <Card style={{
            marginBottom: 20, borderRadius: 16,
            background: 'rgba(82,196,26,0.06)', border: '1px solid rgba(82,196,26,0.2)',
          }}>
            <div style={{ fontWeight: 600, color: '#52c41a' }}>✅ 你已是该影单成员，可以协作编辑</div>
          </Card>
        ) : (
          <Card style={{
            marginBottom: 20, borderRadius: 16,
            background: 'linear-gradient(135deg, rgba(229,34,7,0.08), rgba(139,92,246,0.08))',
            border: '1px solid rgba(229,34,7,0.2)',
          }}>
            <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', flexWrap: 'wrap', gap: 12 }}>
              <div>
                <div style={{ fontWeight: 700, fontSize: 16, marginBottom: 4 }}>
                  📋 好友通过链接分享给你一个影单
                </div>
                <div style={{ color: 'var(--text-secondary)', fontSize: 13 }}>
                  你可以加入此影单与好友协作编辑，或保存为你的私有影单
                </div>
              </div>
              <div style={{ display: 'flex', gap: 8 }}>
                {joinSuccess ? (
                  <Tag color="green" style={{ fontSize: 14, padding: '4px 16px' }}>✅ 已加入</Tag>
                ) : (
                  <Button type="primary" size="large" onClick={handleJoinList} style={{ borderRadius: 16 }}>
                    加入影单
                  </Button>
                )}
                <Button size="large" onClick={() => navigate('/lists?copyFrom=' + shareCode)} style={{ borderRadius: 16 }}>
                  创建同款
                </Button>
              </div>
            </div>
          </Card>
        )
      )}
      {isSharedView && !isAuthenticated && (
        <Card style={{ marginBottom: 20, borderRadius: 16, background: 'var(--bg-secondary)', textAlign: 'center', padding: 24 }}>
          <div style={{ fontWeight: 600, fontSize: 16, marginBottom: 8 }}>📋 好友分享了一个影单给你</div>
          <div style={{ color: 'var(--text-secondary)', marginBottom: 12 }}>登录后可以加入影单或保存到你的收藏</div>
          <Button type="primary" size="large" onClick={() => navigate('/login')} style={{ borderRadius: 16 }}>登录查看</Button>
        </Card>
      )}
      {/* 非成员查看影单：显示加入按钮 */}
      {!isSharedView && isAuthenticated && !isMember && list && (
        <Card style={{
          marginBottom: 20, borderRadius: 16,
          background: 'linear-gradient(135deg, rgba(229,34,7,0.08), rgba(139,92,246,0.08))',
          border: '1px solid rgba(229,34,7,0.2)',
        }}>
          <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', flexWrap: 'wrap', gap: 12 }}>
            <div>
              <div style={{ fontWeight: 700, fontSize: 16 }}>📋 你正在查看他人的影单</div>
              <div style={{ color: 'var(--text-secondary)', fontSize: 13 }}>加入后可协作编辑和评论</div>
            </div>
            <Button type="primary" size="large"
              onClick={async () => {
                if (!list.shareCode) return message.warning('该影单暂不支持加入')
                try {
                  await shareApi.joinByShareCode(list.shareCode)
                  setIsMember(true)
                  message.success('加入成功！')
                } catch(e) { message.error('加入失败') }
              }}
              style={{ borderRadius: 16 }}>
              {joinSuccess ? '✅ 已加入' : '加入影单'}
            </Button>
          </div>
        </Card>
      )}

      <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 20 }}>
        <Button icon={<ArrowLeftOutlined />} onClick={() => navigate('/lists')}>返回影单列表</Button>
        <Badge status={wsConnected ? 'success' : 'default'} text={wsConnected ? '实时协同已连接' : '离线模式'} />
      </div>

      <Card style={{ marginBottom: 24 }}>
        <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'flex-start', flexWrap: 'wrap', gap: 16 }}>
          <div style={{ flex: 1, minWidth: 200 }}>
            <div style={{ display: 'flex', alignItems: 'center', gap: 12, marginBottom: 8 }}>
              <Title level={2} style={{ margin: 0 }}>{list.name}</Title>
              <Tag color={list.type === 'private' ? 'blue' : list.type === 'shared' ? 'green' : 'orange'}>
                {list.type === 'private' ? '私有' : list.type === 'shared' ? '共享' : '公开'}
              </Tag>
            </div>
            <Paragraph style={{ margin: '4px 0' }}>{list.description}</Paragraph>
            <span style={{ color: 'var(--text-tertiary)' }}>包含 {list.movieCount} 部电影</span>
          </div>
          <div style={{ display: 'flex', gap: 8, flexShrink: 0 }}>
            {isMember && <Button type="primary" icon={<PlusOutlined />} onClick={() => { if (!isAuthenticated) { message.warning('请先登录'); return } setIsAddModalVisible(true) }}>添加电影</Button>}
            <Button icon={<UserAddOutlined />} onClick={() => { if (!isAuthenticated) { message.warning('请先登录'); return } setIsMemberModalVisible(true) }}>邀请成员</Button>
          </div>
        </div>
      </Card>

      {/* 成员管理 */}
      <Card title={<span><TeamOutlined /> 影单成员</span>} style={{ marginBottom: 24 }}>
        <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap', alignItems: 'center' }}>
          <Tag color="blue" style={{ fontSize: 14, padding: '4px 12px' }}>创建者: @{ownerUsername || list.ownerUserId}</Tag>
          {memberUsers.map(mu => (
            <Tag key={mu.id} closable onClose={() => handleRemoveMember(mu.id)} style={{ fontSize: 14, padding: '4px 12px' }}>
              成员: @{mu.username}
            </Tag>
          ))}
          {memberUsers.length === 0 && <span style={{ color: 'var(--text-tertiary)' }}>暂无其他成员</span>}
        </div>
      </Card>

      {/* 电影列表（支持拖拽排序） */}
      <Card title={<span><DragOutlined /> 电影列表 <span style={{ fontSize: 12, color: 'var(--text-tertiary)', fontWeight: 'normal' }}>拖拽可排序</span></span>} style={{ marginBottom: 24 }}>
        <AntList
          itemLayout="horizontal"
          dataSource={list.movies}
          renderItem={(movie, index) => (
            <AntList.Item
              draggable
              onDragStart={() => handleDragStart(index)}
              onDragEnter={() => handleDragEnter(index)}
              onDragEnd={handleDragEnd}
              onDragOver={(e) => e.preventDefault()}
              onClick={() => navigate(`/movie/${movie.id}`)}
              style={{ cursor: 'grab', padding: '8px 12px', borderBottom: '1px solid #f0f0f0' }}
              actions={[
                <span key="drag" style={{ cursor: 'grab', color: 'var(--text-tertiary)' }}><DragOutlined /></span>,
                <Popconfirm key="delete" title="确定删除?" onConfirm={(e) => { e?.stopPropagation?.(); handleDeleteMovie(movie.itemId || movie.id) }}>
                  <Button danger icon={<DeleteOutlined />} size="small" onClick={(e) => e.stopPropagation()} />
                </Popconfirm>
              ]}
            >
              <AntList.Item.Meta
                avatar={<img src={movie.poster || 'https://picsum.photos/seed/movie-default/60/90'} alt={movie.title} style={{ width: 60, height: 90, objectFit: 'cover', borderRadius: 4 }} />}
                title={<div>{index + 1}. {movie.title} <Tag color="orange">⭐ {movie.rating}</Tag></div>}
              />
            </AntList.Item>
          )}
        />
      </Card>

      {/* 群体推荐 */}
      {groupRecs.length > 0 && (
        <Card title="群体推荐 — 基于成员融合兴趣" style={{ marginBottom: 24 }}>
          <Row gutter={12}>
            {groupRecs.map(m => (
              <Col xs={12} md={6} lg={3} key={m.id} style={{ marginBottom: 12 }}>
                <div style={{ cursor: 'pointer' }} onClick={() => navigate(`/movie/${m.id}`)}>
                  <img src={m.poster || 'https://picsum.photos/seed/movie-default/200/300'} alt={m.title} style={{ width: '100%', borderRadius: 6 }} />
                  <div style={{ marginTop: 4, fontSize: 13, overflow: 'hidden', textOverflow: 'ellipsis', whiteSpace: 'nowrap' }}>{m.title}</div>
                  <div style={{ fontSize: 12, color: 'var(--text-tertiary)' }}>⭐ {m.rating ? (m.rating * 2).toFixed(1) : '-'}</div>
                </div>
              </Col>
            ))}
          </Row>
        </Card>
      )}

      {/* 讨论区（实时评论） */}
      <Card title={<span><WifiOutlined /> 讨论区 {wsConnected && <Tag color="green" style={{ marginLeft: 8 }}>实时</Tag>}</span>}>
        <AntList
          dataSource={list.comments}
          renderItem={(c) => (
            <AntList.Item>
              <AntList.Item.Meta
                avatar={<Avatar>{(c.username || '匿').charAt(0)}</Avatar>}
                title={<div style={{ display: 'flex', justifyContent: 'space-between' }}><span>{c.username}</span><span style={{ fontSize: 12, color: 'var(--text-secondary)' }}>{c.createdAt ? new Date(c.createdAt).toLocaleString() : ''}</span></div>}
                description={<p>{c.content}</p>}
              />
            </AntList.Item>
          )}
        />
        {isMember ? (
          <div style={{ marginTop: 20, display: 'flex', gap: 10 }}>
            <Input placeholder="写下你的评论..." value={comment} onChange={(e) => setComment(e.target.value)} style={{ flex: 1 }} onPressEnter={handleSubmitComment} />
            <Button type="primary" icon={<SendOutlined />} onClick={handleSubmitComment}>发送</Button>
          </div>
        ) : (
          <div style={{ textAlign: 'center', padding: 12, color: 'var(--text-tertiary)', fontSize: 13 }}>加入影单后可以参与讨论</div>
        )}
      </Card>

      <Modal
        title="添加电影到影单"
        open={isAddModalVisible}
        onCancel={() => { setIsAddModalVisible(false); setBrowseSearchText(''); setBrowseGenre(''); setBrowseSortBy('rating') }}
        footer={null}
        width={800}
        styles={{ body: { maxHeight: '70vh', overflowY: 'auto' } }}
      >
        {/* 搜索和筛选 */}
        <div style={{ display: 'flex', gap: 8, marginBottom: 16, flexWrap: 'wrap', alignItems: 'center' }}>
          <Input
            prefix={<SearchOutlined />}
            placeholder="搜索电影名称、导演、演员..."
            value={browseSearchText}
            onChange={(e) => setBrowseSearchText(e.target.value)}
            allowClear
            onClear={() => setBrowseSearchText('')}
            style={{ flex: 1, minWidth: 160 }}
          />
          <Select
            value={browseGenre || undefined}
            onChange={(val) => setBrowseGenre(val || '')}
            placeholder="全部类型"
            allowClear
            onClear={() => setBrowseGenre('')}
            style={{ minWidth: 100 }}
            options={[
              { value: '', label: '全部' },
              { value: 'Action', label: '动作' },
              { value: 'Comedy', label: '喜剧' },
              { value: 'Drama', label: '剧情' },
              { value: 'Sci-Fi', label: '科幻' },
              { value: 'Horror', label: '恐怖' },
              { value: 'Romance', label: '爱情' },
              { value: 'Animation', label: '动画' },
              { value: 'Thriller', label: '惊悚' },
              { value: 'Adventure', label: '冒险' },
              { value: 'Crime', label: '犯罪' },
              { value: 'Fantasy', label: '奇幻' },
              { value: 'Mystery', label: '悬疑' },
              { value: 'War', label: '战争' },
              { value: 'Musical', label: '音乐' },
              { value: 'Documentary', label: '纪录片' },
              { value: 'Western', label: '西部' },
            ]}
          />
          <Select
            value={browseSortBy}
            onChange={(val) => setBrowseSortBy(val)}
            style={{ minWidth: 110 }}
            options={[
              { value: 'rating', label: '⭐ 评分最高' },
              { value: 'year', label: '🎬 最新上映' },
              { value: 'title', label: '🔤 标题排序' },
            ]}
          />
        </div>
        {/* 电影网格 */}
        <Row gutter={[12, 12]}>
          {browseMovies.map(m => {
            const isAdded = existingMovieIds.current.has(m.id)
            return (
              <Col xs={12} sm={8} md={6} key={m.id}>
                <div
                  style={{
                    position: 'relative', borderRadius: 10, overflow: 'hidden',
                    border: isAdded ? '2px solid #52c41a' : '1px solid #f0f0f0',
                    cursor: isAdded ? 'default' : 'pointer', transition: 'all 0.2s',
                    opacity: isAdded ? 0.7 : 1,
                  }}
                  onClick={() => { if (!isAdded) handleSelectMovie(m.id) }}
                  onMouseEnter={(e) => { if (!isAdded) { e.currentTarget.style.transform = 'translateY(-2px)'; e.currentTarget.style.boxShadow = '0 4px 12px rgba(0,0,0,0.15)' } }}
                  onMouseLeave={(e) => { e.currentTarget.style.transform = ''; e.currentTarget.style.boxShadow = '' }}
                >
                  <img src={m.poster || 'https://picsum.photos/seed/default/150/225'} alt={m.title} style={{ width: '100%', aspectRatio: '2/3', objectFit: 'cover', display: 'block' }} />
                  {isAdded && (
                    <div style={{ position: 'absolute', top: 4, right: 4, background: '#52c41a', borderRadius: '50%', width: 22, height: 22, display: 'flex', alignItems: 'center', justifyContent: 'center' }}>
                      <CheckOutlined style={{ color: '#fff', fontSize: 12 }} />
                    </div>
                  )}
                  <div style={{ padding: '6px 8px', background: '#fff' }}>
                    <div style={{ fontSize: 12, fontWeight: 600, overflow: 'hidden', textOverflow: 'ellipsis', whiteSpace: 'nowrap' }}>{(m.title || '').replace(/\s*\(\d{4}\)\s*$/, '')}</div>
                    <div style={{ fontSize: 11, color: 'var(--text-tertiary)', marginTop: 2 }}>{m.year} · ⭐ {m.rating}</div>
                  </div>
                  {!isAdded && (
                    <Button
                      type="primary"
                      size="small"
                      icon={<PlusOutlined />}
                      loading={addingMovieId === m.id}
                      style={{ position: 'absolute', bottom: 6, right: 6, borderRadius: 12, fontSize: 11, padding: '0 8px' }}
                      onClick={(e) => { e.stopPropagation(); handleSelectMovie(m.id) }}
                    >
                      添加
                    </Button>
                  )}
                </div>
              </Col>
            )
          })}
        </Row>
        {browseLoading && <div style={{ textAlign: 'center', padding: 20 }}><Spin /></div>}
        {!browseLoading && browseMovies.length === 0 && <Empty description="没有找到电影" style={{ padding: 40 }} />}
        {browseMovies.length < browseTotal && !browseLoading && (
          <div style={{ textAlign: 'center', marginTop: 16 }}>
            <Button onClick={() => fetchBrowseMovies(false, undefined, { genre: browseGenre, sortBy: browseSortBy, searchText: browseSearchText })} style={{ borderRadius: 16 }}>加载更多</Button>
          </div>
        )}
      </Modal>

      <Modal title="邀请成员" open={isMemberModalVisible} onCancel={() => setIsMemberModalVisible(false)} onOk={handleInviteMember}>
        <Input value={memberUsername} onChange={(e) => setMemberUsername(e.target.value)} placeholder="输入用户名" style={{ marginBottom: 8 }} />
        <div style={{ color: 'var(--text-tertiary)', fontSize: 12 }}>请输入要邀请的用户的用户名</div>
      </Modal>
    </div>
  )
}

export default ListDetail
