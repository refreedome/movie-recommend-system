import { useEffect, useRef, useState, useCallback } from 'react'
import { useNavigate } from 'react-router-dom'
import { Card, Button, Input, Modal, Slider, Tag, Avatar, Row, Col, Popconfirm, message, Statistic, Form, Divider, Tooltip, Upload } from 'antd'
import { UserOutlined, EditOutlined, LogoutOutlined, DeleteOutlined, HeartOutlined, StarOutlined, PlaySquareOutlined, TagOutlined, UploadOutlined } from '@ant-design/icons'
import * as echarts from 'echarts'
import { userApi, statsApi, notificationApi, achievementApi, activityApi, watchlistApi } from '../api'
import { useAuth } from '../context/AuthContext'

// 英文标签 → 中文名称映射
const genreZhMap = {
  'Action': '动作', 'Adventure': '冒险', 'Animation': '动画', 'Children': '儿童',
  'Comedy': '喜剧', 'Crime': '犯罪', 'Documentary': '纪录片', 'Drama': '剧情',
  'Fantasy': '奇幻', 'Film-Noir': '黑色电影', 'Horror': '恐怖', 'IMAX': 'IMAX',
  'Musical': '音乐剧', 'Mystery': '悬疑', 'Romance': '爱情', 'Sci-Fi': '科幻',
  'Thriller': '惊悚', 'War': '战争', 'Western': '西部', 'Noir': '黑色电影',
}
const toZh = (en) => genreZhMap[en] || en

// 预设兴趣标签（电影类型）
const presetTags = [
  { name: '剧情', key: 'Drama', color: '#8B5CF6' },
  { name: '喜剧', key: 'Comedy', color: '#F59E0B' },
  { name: '动作', key: 'Action', color: '#EF4444' },
  { name: '爱情', key: 'Romance', color: '#EC4899' },
  { name: '科幻', key: 'Sci-Fi', color: '#3B82F6' },
  { name: '惊悚', key: 'Thriller', color: '#6366F1' },
  { name: '冒险', key: 'Adventure', color: '#10B981' },
  { name: '动画', key: 'Animation', color: '#F97316' },
  { name: '悬疑', key: 'Mystery', color: '#8B5CF6' },
  { name: '恐怖', key: 'Horror', color: '#1F2937' },
  { name: '犯罪', key: 'Crime', color: '#6B7280' },
  { name: '奇幻', key: 'Fantasy', color: '#A855F7' },
  { name: '纪录片', key: 'Documentary', color: '#14B8A6' },
  { name: '战争', key: 'War', color: '#78716C' },
  { name: '音乐剧', key: 'Musical', color: '#E879F9' },
  { name: '西部', key: 'Western', color: '#92400E' },
  { name: '黑色电影', key: 'Film-Noir', color: '#374151' },
  { name: '儿童', key: 'Children', color: '#34D399' },
  { name: 'IMAX', key: 'IMAX', color: '#2563EB' },
]

function Profile() {
  const { isAuthenticated, user: authUser, logout } = useAuth()
  const navigate = useNavigate()
  const [user, setUser] = useState(null)
  const [tags, setTags] = useState([])
  const [cfWeight, setCfWeight] = useState(0.5)
  const [editModalOpen, setEditModalOpen] = useState(false)
  const [editForm, setEditForm] = useState({ email: '', phone: '', avatar: '', nickname: '', bio: '' })
  const [userStats, setUserStats] = useState({ ratedCount: 0, commentCount: 0, listCount: 0 })
  const [notifications, setNotifications] = useState([])
  const [achievements, setAchievements] = useState([])
  const [timeline, setTimeline] = useState([])
  const [watchlist, setWatchlist] = useState([])
  const [loadingWatchlist, setLoadingWatchlist] = useState(false)
  const radarRef = useRef(null)
  const chartRef = useRef(null)   // 持有 echarts 实例，避免重复 init
  const barRef = useRef(null)
  const trendRef = useRef(null)

  // ===== 雷达图渲染（依赖 tags 状态） =====
  const renderRadarChart = useCallback((data) => {
    if (!radarRef.current) return
    if (!chartRef.current) {
      chartRef.current = echarts.init(radarRef.current)
      const resize = () => { try { chartRef.current?.resize() } catch(e) {} }
      window.addEventListener('resize', resize)
    }
    const chart = chartRef.current
    const indicator = data.slice(0, 8).map(t => ({ name: t.name, max: 1 }))
    const values = data.slice(0, 8).map(t => Number(t.weight || 0))
    chart.setOption({
      tooltip: { trigger: 'item' },
      radar: {
        indicator: indicator.length ? indicator : [{ name: '暂无数据', max: 1 }],
        shape: 'circle',
        splitNumber: 4,
        axisName: { color: 'var(--text-secondary)', fontSize: 12 },
        splitArea: { areaStyle: { color: ['rgba(139,92,246,0.02)', 'rgba(139,92,246,0.04)', 'rgba(139,92,246,0.06)', 'rgba(139,92,246,0.08)'] } },
      },
      series: [{
        type: 'radar',
        data: [{
          value: values.length ? values : [0],
          name: '兴趣画像',
          areaStyle: { color: 'rgba(139,92,246,0.25)' },
          lineStyle: { color: '#8B5CF6', width: 2 },
          itemStyle: { color: '#8B5CF6' },
          symbol: 'circle',
          symbolSize: 6,
        }]
      }]
    })
  }, [])

  // 每当 tags 变化，自动重绘雷达图
  useEffect(() => {
    if (tags.length > 0) {
      setTimeout(() => renderRadarChart(tags), 50)
    }
  }, [tags, renderRadarChart])

  // ===== 页面数据加载 =====
  const load = async () => {
    if (!isAuthenticated) return
    try {
      const [info, t, pref, stats, dist, tr] = await Promise.allSettled([
        userApi.getInfo(),
        userApi.getTags(),
        userApi.getPreference(),
        userApi.getStats(),
        statsApi.ratingDistribution(),
        statsApi.viewingTrend()
      ])

      if (info.status === 'fulfilled' && info.value) setUser(info.value)
      // 加载标签时，保留中文名和英文 key，以便与 presetTags 匹配
      if (t.status === 'fulfilled' && t.value) setTags((t.value || []).map(x => ({
        key: x.tagName,
        name: toZh(x.tagName),
        weight: x.weight
      })))
      if (pref.status === 'fulfilled' && pref.value) setCfWeight(pref.value?.cfWeight ?? 0.5)

      // 统计数据（从 /api/user/stats 获取）
      if (stats.status === 'fulfilled' && stats.value) {
        setUserStats(stats.value)
      }

      // 评分分布图
      const distData = dist.status === 'fulfilled' ? (dist.value || []) : []
      const ratedCount = distData.reduce((s, x) => s + (x.count || 0), 0)
      setUserStats(prev => ({ ...prev, ratedCount }))

      // 加载成就、时间线、想看
      try {
        const [achRes, tlRes, wlRes] = await Promise.allSettled([
          achievementApi.getUserAchievements(),
          activityApi.getTimeline(0, 20),
          watchlistApi.list()
        ])
        if (achRes.status === 'fulfilled' && achRes.value) setAchievements(achRes.value)
        if (tlRes.status === 'fulfilled' && tlRes.value) setTimeline(tlRes.value?.items || [])
        if (wlRes.status === 'fulfilled' && wlRes.value) setWatchlist(wlRes.value)
      } catch(e) {}

      // 评分分布
      setTimeout(() => {
        if (barRef.current) {
          const chart = echarts.init(barRef.current)
          chart.setOption({
            tooltip: { trigger: 'axis', formatter: '{b}: {c} 部' },
            grid: { left: 40, right: 20, top: 20, bottom: 30 },
            xAxis: { type: 'category', data: distData.map(x => `${x.star}星`), axisLabel: { fontSize: 12 } },
            yAxis: { type: 'value', minInterval: 1 },
            series: [{
              type: 'bar',
              data: distData.map(x => x.count),
              barWidth: '50%',
              itemStyle: {
                borderRadius: [6, 6, 0, 0],
                color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
                  { offset: 0, color: '#8B5CF6' },
                  { offset: 1, color: '#C4B5FD' }
                ])
              },
              emphasis: { itemStyle: { color: '#7C3AED' } },
            }]
          })
          const resize = () => chart.resize()
          window.addEventListener('resize', resize)
        }
      }, 100)

      // 观影趋势
      const trendData = tr.status === 'fulfilled' ? (tr.value || []) : []
      setTimeout(() => {
        if (trendRef.current) {
          const chart = echarts.init(trendRef.current)
          chart.setOption({
            tooltip: { trigger: 'axis' },
            grid: { left: 40, right: 20, top: 20, bottom: 30 },
            xAxis: { type: 'category', data: trendData.map(x => `${x.month}月`), boundaryGap: false },
            yAxis: { type: 'value', minInterval: 1 },
            series: [{
              type: 'line',
              data: trendData.map(x => x.count),
              smooth: true,
              symbol: 'circle',
              symbolSize: 8,
              lineStyle: { color: '#10B981', width: 3 },
              itemStyle: { color: '#10B981' },
              areaStyle: {
                color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
                  { offset: 0, color: 'rgba(16,185,129,0.35)' },
                  { offset: 1, color: 'rgba(16,185,129,0.02)' }
                ])
              },
            }]
          })
          const resize = () => chart.resize()
          window.addEventListener('resize', resize)
        }
      }, 100)
    } catch (err) {
      console.error('Failed to load profile:', err)
    }
  }

  useEffect(() => { load() }, [isAuthenticated])
  useEffect(() => {
    if (!isAuthenticated) return
    notificationApi.getNotifications().then(data => setNotifications(data || [])).catch(() => {})
  }, [isAuthenticated])

  const handleUpdateInfo = async () => {
    try {
      await userApi.updateInfo(
        editForm.email || undefined,
        editForm.phone || undefined,
        editForm.avatar || undefined,
        editForm.nickname || undefined,
        editForm.bio || undefined
      )
      message.success('更新成功')
      setEditModalOpen(false)
      await load()
    } catch (err) {
      message.error(err.message || '更新失败')
    }
  }

  const handleLogout = () => {
    logout()
    navigate('/login')
  }

  const handleTagToggle = async (tagKey) => {
    const exists = tags.find(t => t.key === tagKey)
    let next
    if (exists) {
      next = tags.filter(t => t.key !== tagKey)
    } else {
      next = [...tags, { key: tagKey, name: toZh(tagKey), weight: 0.5 }]
    }
    setTags(next)  // ← 触发 useEffect → 自动重绘雷达图
    try {
      await userApi.updateTags(next.map(x => ({ tagName: x.key, weight: x.weight })))
      message.success(exists ? '已移除标签' : '已添加标签')
    } catch (err) {
      message.error('标签更新失败')
    }
  }

  const handleRemoveTag = async (tagKey) => {
    const next = tags.filter(x => x.key !== tagKey)
    setTags(next)  // ← 触发 useEffect → 自动重绘雷达图
    try {
      await userApi.updateTags(next.map(x => ({ tagName: x.key, weight: x.weight })))
      message.success('已移除标签')
    } catch {
      message.error('移除失败')
    }
  }

  if (!isAuthenticated) return (
    <div style={{ textAlign: 'center', padding: 80 }}>
      <Card style={{ borderRadius: 20, maxWidth: 400, margin: '0 auto' }}>
        <UserOutlined style={{ fontSize: 48, color: '#d9d9d9', marginBottom: 16 }} />
        <div style={{ fontSize: 16, color: 'var(--text-tertiary)', marginBottom: 16 }}>请先登录查看个人中心</div>
        <Button type="primary" onClick={() => navigate('/login')} style={{ borderRadius: 20 }}>去登录</Button>
      </Card>
    </div>
  )

  const avatarSrc = user?.avatar
  const isEmojiAvatar = avatarSrc && avatarSrc.length <= 4 && !String(avatarSrc).startsWith('http') && !String(avatarSrc).startsWith('data:')
  const displayName = user?.nickname || user?.username || '用户'

  return (
    <div style={{ maxWidth: 1200, margin: '0 auto' }}>
      {/* 用户信息头部 */}
      <Card style={{
        borderRadius: 20,
        marginBottom: 24,
        background: 'var(--bg-secondary)',
        border: '1px solid var(--border-color)',
        overflow: 'hidden',
      }}>
        <div style={{ display: 'flex', alignItems: 'center', gap: 24, padding: '8px 0' }}>
          <Avatar
            size={100}
            src={avatarSrc || undefined}
            style={{
              backgroundColor: '#8B5CF6',
              fontSize: isEmojiAvatar ? 50 : 40,
              fontWeight: 700,
              border: '4px solid var(--border-color)',
              boxShadow: '0 4px 20px rgba(0,0,0,0.1)',
              flexShrink: 0,
            }}
          >
            {displayName.charAt(0)}
          </Avatar>
          <div style={{ flex: 1 }}>
            <h2 style={{ color: '#111827', margin: 0, fontSize: 28, fontWeight: 700 }}>{displayName}</h2>
            <div style={{ color: '#6b7280', marginTop: 4, fontSize: 14 }}>
              @{user?.username} · {user?.userGroup === 'admin' ? '管理员' : '普通用户'}
            </div>
            {user?.bio && <div style={{ color: '#4b5563', marginTop: 8, fontSize: 14 }}>{user.bio}</div>}
            <div style={{ display: 'flex', gap: 16, marginTop: 12, flexWrap: 'wrap' }}>
              {user?.email && <span style={{ display: 'inline-flex', alignItems: 'center', gap: 6, background: '#f3f4f6', padding: '4px 12px', borderRadius: 20, fontSize: 13, color: '#1f2937', border: '1px solid #e5e7eb' }}>📧 {user.email}</span>}
              {user?.phone && <span style={{ display: 'inline-flex', alignItems: 'center', gap: 6, background: '#f3f4f6', padding: '4px 12px', borderRadius: 20, fontSize: 13, color: '#1f2937', border: '1px solid #e5e7eb' }}>📱 {user.phone}</span>}
              {user?.createdAt && <span style={{ display: 'inline-flex', alignItems: 'center', gap: 6, background: '#f3f4f6', padding: '4px 12px', borderRadius: 20, fontSize: 13, color: '#1f2937', border: '1px solid #e5e7eb' }}>📅 {new Date(user.createdAt).toLocaleDateString()} 加入</span>}
            </div>
          </div>
          <div style={{ display: 'flex', flexDirection: 'column', gap: 8 }}>
            <Button
              icon={<EditOutlined />}
              onClick={() => {
                setEditForm({
                  email: user?.email || '',
                  phone: user?.phone || '',
                  avatar: user?.avatar || '',
                  nickname: user?.nickname || '',
                  bio: user?.bio || '',
                })
                setEditModalOpen(true)
              }}
              style={{ borderRadius: 20, background: '#f3f4f6', border: '1px solid #d1d5db', color: '#1f2937', fontWeight: 500 }}
            >
              编辑资料
            </Button>
            <Button
              danger
              icon={<LogoutOutlined />}
              onClick={handleLogout}
              style={{ borderRadius: 20 }}
            >
              退出登录
            </Button>
          </div>
        </div>
      </Card>

      {/* 统计卡片 */}
      <Row gutter={[16, 16]} style={{ marginBottom: 24 }}>
        <Col xs={8}>
          <Card style={{ borderRadius: 16, textAlign: 'center' }}>
            <Statistic title="已评分" value={userStats.ratedCount} suffix="部" valueStyle={{ color: '#8B5CF6' }} prefix={<StarOutlined />} />
          </Card>
        </Col>
        <Col xs={8}>
          <Card style={{ borderRadius: 16, textAlign: 'center' }}>
            <Statistic title="评论数" value={userStats.commentCount} suffix="条" valueStyle={{ color: '#10B981' }} prefix={<HeartOutlined />} />
          </Card>
        </Col>
        <Col xs={8}>
          <Card style={{ borderRadius: 16, textAlign: 'center' }}>
            <Statistic title="影单数" value={userStats.listCount} suffix="个" valueStyle={{ color: '#F59E0B' }} prefix={<PlaySquareOutlined />} />
          </Card>
        </Col>
      </Row>

      <Row gutter={[24, 24]}>
        {/* 左列 */}
        <Col xs={24} lg={12}>
          {/* 兴趣标签管理 */}
          <Card
            title={<span><TagOutlined style={{ marginRight: 8 }} />兴趣标签</span>}
            style={{ borderRadius: 16, marginBottom: 24 }}
          >
            {/* 已选标签 — 动态权重来自行为分析 */}
            <div style={{ marginBottom: 16 }}>
              <div style={{ fontSize: 13, color: 'var(--text-tertiary)', marginBottom: 8 }}>我的兴趣（行为分析自动更新）：</div>
              <div style={{ display: 'flex', flexWrap: 'wrap', gap: 8 }}>
                {tags.length > 0 ? tags.map(t => (
                  <Tag
                    key={t.key}
                    closable
                    onClose={() => handleRemoveTag(t.key)}
                    color="purple"
                    style={{ padding: '4px 12px', borderRadius: 16, fontSize: 13 }}
                  >
                    {t.name} ({Number(t.weight).toFixed(2)})
                  </Tag>
                )) : <span style={{ color: 'var(--text-tertiary)' }}>尚无行为数据，多评几部电影吧～</span>}
              </div>
            </div>
            <Divider style={{ margin: '12px 0' }} />
            {/* 预设标签选择 — 手动补充 */}
            <div style={{ fontSize: 13, color: 'var(--text-tertiary)', marginBottom: 8 }}>手动补充兴趣类型：</div>
            <div style={{ display: 'flex', flexWrap: 'wrap', gap: 8 }}>
              {presetTags.map(pt => {
                const selected = tags.some(t => t.key === pt.key)
                return (
                  <Tag
                    key={pt.key}
                    onClick={() => handleTagToggle(pt.key)}
                    style={{
                      cursor: 'pointer',
                      padding: '4px 14px',
                      borderRadius: 16,
                      fontSize: 13,
                      transition: 'all 0.2s',
                      background: selected ? `${pt.color}20` : '#f5f5f5',
                      borderColor: selected ? pt.color : '#d9d9d9',
                      color: selected ? pt.color : '#666',
                      fontWeight: selected ? 600 : 400,
                    }}
                  >
                    {pt.name}
                  </Tag>
                )
              })}
            </div>
          </Card>

          {/* 推荐偏好 */}
          <Card title="推荐偏好权重" style={{ borderRadius: 16, marginBottom: 24 }}>
            <div style={{ marginBottom: 16, padding: 12, background: 'linear-gradient(135deg, #667eea 0%, #764ba2 100%)', borderRadius: 8, color: '#fff' }}>
              <div style={{ fontSize: 13, marginBottom: 8 }}>💡 权重说明</div>
              <div style={{ fontSize: 12, opacity: 0.9 }}>
                • <strong>协同过滤</strong>：根据相似用户的喜好推荐<br/>
                • <strong>内容推荐</strong>：根据你喜欢的电影类型推荐
              </div>
            </div>
            <div style={{ display: 'flex', alignItems: 'center', gap: 16 }}>
              <span style={{ fontSize: 13, color: 'var(--text-secondary)', whiteSpace: 'nowrap' }}>内容推荐</span>
              <Slider min={0} max={1} step={0.01} value={cfWeight} onChange={setCfWeight} onChangeComplete={async (v) => {
                await userApi.updatePreference(v, 1 - v)
                message.success(`推荐偏好已更新：协同过滤 ${(v * 100).toFixed(0)}%，内容推荐 ${((1 - v) * 100).toFixed(0)}%`)
              }} style={{ flex: 1 }} />
              <span style={{ fontSize: 13, color: 'var(--text-secondary)', whiteSpace: 'nowrap' }}>协同过滤</span>
            </div>
            <div style={{ display: 'flex', justifyContent: 'space-between', fontSize: 12, color: 'var(--text-tertiary)', marginTop: -8 }}>
              <span>内容相似度: {((1 - cfWeight) * 100).toFixed(0)}%</span>
              <span>协同过滤: {(cfWeight * 100).toFixed(0)}%</span>
            </div>
            <div style={{ marginTop: 16, display: 'flex', gap: 8 }}>
              <div style={{ flex: 1, padding: 8, background: '#f0f5ff', borderRadius: 6, textAlign: 'center' }}>
                <div style={{ fontSize: 20, fontWeight: 700, color: '#1890ff' }}>{(cfWeight * 100).toFixed(0)}%</div>
                <div style={{ fontSize: 11, color: 'var(--text-secondary)' }}>协同过滤权重</div>
              </div>
              <div style={{ flex: 1, padding: 8, background: '#f6ffed', borderRadius: 6, textAlign: 'center' }}>
                <div style={{ fontSize: 20, fontWeight: 700, color: '#52c41a' }}>{((1 - cfWeight) * 100).toFixed(0)}%</div>
                <div style={{ fontSize: 11, color: 'var(--text-secondary)' }}>内容推荐权重</div>
              </div>
            </div>
          </Card>

          {/* 想看列表 */}
          <Card title="📌 我的想看" style={{ borderRadius: 16, marginBottom: 24 }}>
            {watchlist.length > 0 ? (
              <div style={{ display: 'flex', gap: 12, overflowX: 'auto', paddingBottom: 8 }}>
                {watchlist.slice(0, 6).map(m => (
                  <div key={m.id} onClick={() => navigate(`/movie/${m.id}`)} style={{ flexShrink: 0, width: 100, cursor: 'pointer', textAlign: 'center' }}>
                    <img src={m.poster} alt={m.title} style={{ width: 100, height: 150, objectFit: 'cover', borderRadius: 8, boxShadow: '0 2px 8px rgba(0,0,0,0.1)' }} />
                    <div style={{ fontSize: 12, marginTop: 4, fontWeight: 500, overflow: 'hidden', textOverflow: 'ellipsis', whiteSpace: 'nowrap' }}>{m.title}</div>
                  </div>
                ))}
              </div>
            ) : <div style={{ color: 'var(--text-tertiary)', textAlign: 'center', padding: 20 }}>还没有想看列表，去发现好电影吧</div>}
          </Card>

          {/* 成就徽章墙 */}
          <Card title="🏆 成就徽章" style={{ borderRadius: 16, marginBottom: 24 }}>
            {achievements.length === 0 ? (
              <div style={{ color: 'var(--text-tertiary)', textAlign: 'center', padding: 20 }}>加载中...</div>
            ) : (
              <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fill, minmax(70px, 1fr))', gap: 12 }}>
                {achievements.map((a) => (
                  <Tooltip key={a.id} title={`${a.description} (${a.currentValue}/${a.conditionValue})`}>
                    <div style={{
                      textAlign: 'center', cursor: 'pointer',
                      opacity: a.unlocked === true ? 1 : 0.3,
                      filter: a.unlocked === true ? 'none' : 'grayscale(100%)',
                      transition: 'all 0.3s',
                    }}>
                      <div style={{
                        fontSize: 28, marginBottom: 2,
                        transform: a.unlocked === true ? 'scale(1.15)' : 'scale(1)',
                        transition: 'transform 0.3s',
                      }}>{a.icon || '🏅'}</div>
                      <div style={{
                        fontSize: 11, fontWeight: 600,
                        color: a.unlocked === true ? '#e52207' : 'var(--text-tertiary)',
                      }}>{a.name}</div>
                      {a.unlocked === true && (
                        <div style={{ fontSize: 9, color: '#52c41a', marginTop: 1 }}>✅</div>
                      )}
                    </div>
                  </Tooltip>
                ))}
              </div>
            )}
          </Card>

          {/* 删除账号 */}
          <Card style={{ borderRadius: 16 }}>
            <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
              <div>
                <div style={{ fontWeight: 600 }}>危险操作</div>
                <div style={{ fontSize: 13, color: 'var(--text-tertiary)' }}>删除账号后数据无法恢复</div>
              </div>
              <Popconfirm title="确定要删除账号吗？此操作不可撤销！" description="所有评分、评论、影单数据将永久丢失" onConfirm={async () => {
                try { await userApi.deleteAccount(); logout(); navigate('/login'); message.success('账号已删除'); }
                catch (err) { message.error(err.message || '删除失败'); }
              }} okText="确定删除" cancelText="取消" okButtonProps={{ danger: true }}>
                <Button danger icon={<DeleteOutlined />}>删除账号</Button>
              </Popconfirm>
            </div>
          </Card>
        </Col>

        {/* 右列 */}
        <Col xs={24} lg={12}>
          {/* 兴趣雷达图 */}
          <Card title="兴趣画像" style={{ borderRadius: 16, marginBottom: 24 }}>
            {tags.length > 0 ? (
              <div>
                <div ref={radarRef} style={{ height: 320 }} />
                <div style={{ marginTop: 16, padding: 12, background: '#fafafa', borderRadius: 8 }}>
                  <div style={{ fontSize: 12, color: 'var(--text-secondary)', marginBottom: 8 }}>🎯 推荐偏好配置</div>
                  <div style={{ display: 'flex', justifyContent: 'space-around' }}>
                    <div style={{ textAlign: 'center' }}>
                      <div style={{ fontSize: 18, fontWeight: 700, color: '#1890ff' }}>{(cfWeight * 100).toFixed(0)}%</div>
                      <div style={{ fontSize: 11, color: 'var(--text-tertiary)' }}>协同过滤</div>
                    </div>
                    <div style={{ textAlign: 'center' }}>
                      <div style={{ fontSize: 18, fontWeight: 700, color: '#52c41a' }}>{((1 - cfWeight) * 100).toFixed(0)}%</div>
                      <div style={{ fontSize: 11, color: 'var(--text-tertiary)' }}>内容推荐</div>
                    </div>
                  </div>
                </div>
              </div>
            ) : (
              <div style={{ textAlign: 'center', padding: '40px 0' }}>
                <div ref={radarRef} style={{ height: 0, overflow: 'hidden' }} />
                <TagOutlined style={{ fontSize: 32, color: '#d9d9d9', marginBottom: 8 }} />
                <div style={{ color: 'var(--text-tertiary)', fontSize: 14 }}>尚未积累足够的观影行为</div>
                <div style={{ color: '#bbb', fontSize: 12, marginTop: 4 }}>评分、收藏喜欢的电影后，这里将自动展示你的兴趣画像</div>
              </div>
            )}
          </Card>

          {/* 评分分布 */}
          <Card title="评分分布" style={{ borderRadius: 16, marginBottom: 24 }}>
            <div ref={barRef} style={{ height: 260 }} />
          </Card>

          {/* 观影趋势 */}
          <Card title="观影趋势" style={{ borderRadius: 16, marginBottom: 24 }}>
            <div ref={trendRef} style={{ height: 260 }} />
          </Card>

          {/* 活动时间线 */}
          <Card title="📜 历史浏览" style={{ borderRadius: 16 }}>
            {timeline.length > 0 ? (
              <div style={{ maxHeight: 400, overflowY: 'auto' }}>
                {timeline.slice(0, 10).map((item, idx) => (
                  <div key={idx} style={{ display: 'flex', gap: 12, padding: '8px 0', borderBottom: '1px solid #f0f0f0', alignItems: 'center' }}>
                    <div style={{ fontSize: 18 }}>
                      {item.type === 'rating' ? '⭐' : item.type === 'comment' ? '💬' : item.type === 'like' ? '❤️' : item.type === 'dislike' ? '👎' : item.type === 'list_create' ? '📋' : '📌'}
                    </div>
                    <div style={{ flex: 1 }}>
                      <div style={{ fontSize: 13, color: '#333' }}>{item.detail}</div>
                      <div style={{ fontSize: 11, color: 'var(--text-tertiary)' }}>{item.timestamp ? new Date(item.timestamp).toLocaleDateString('zh-CN') : ''}</div>
                    </div>
                    {item.movieTitle && <Tag style={{ cursor: 'pointer', fontSize: 11 }} onClick={() => navigate(`/movie/${item.movieId}`)}>{item.movieTitle}</Tag>}
                  </div>
                ))}
              </div>
            ) : <div style={{ color: 'var(--text-tertiary)', textAlign: 'center', padding: 20 }}>暂无活动记录</div>}
          </Card>
        </Col>
      </Row>

      {/* 编辑资料弹窗 */}
      <Modal
        open={editModalOpen}
        title="编辑资料"
        onCancel={() => setEditModalOpen(false)}
        onOk={handleUpdateInfo}
        okText="保存"
        width={520}
      >
        <Form layout="vertical" style={{ marginTop: 16 }}>
          <Form.Item label="头像">
            <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap', marginBottom: 8 }}>
              {['🐱','🐶','🐼','🦊','🐰','🐨','🐯','🐸','🦁','🐮','🐷','🐵','🐔','🦄','🐙','🐲'].map(emoji => (
                <div key={emoji}
                  onClick={() => setEditForm({ ...editForm, avatar: emoji })}
                  style={{
                    width: 40, height: 40, borderRadius: '50%', display: 'flex', alignItems: 'center', justifyContent: 'center',
                    cursor: 'pointer', fontSize: 22, background: editForm.avatar === emoji ? '#e52207' : '#f0f0f0',
                    border: editForm.avatar === emoji ? '2px solid #e52207' : '2px solid transparent',
                    transition: 'all 0.2s',
                  }}
                />
              ))}
            </div>
            <Upload
              accept="image/*"
              showUploadList={false}
              beforeUpload={file => {
                const reader = new FileReader()
                reader.onload = e => setEditForm({ ...editForm, avatar: e.target.result })
                reader.readAsDataURL(file)
                return false
              }}
            >
              <Button icon={<UploadOutlined />}>本地上传图片</Button>
            </Upload>
          </Form.Item>
          <Row gutter={16}>
            <Col span={12}>
              <Form.Item label="昵称">
                <Input
                  value={editForm.nickname}
                  onChange={(e) => setEditForm({ ...editForm, nickname: e.target.value })}
                  placeholder="输入昵称"
                />
              </Form.Item>
            </Col>
            <Col span={12}>
              <Form.Item label="用户名">
                <Input value={user?.username || ''} disabled />
              </Form.Item>
            </Col>
          </Row>
          <Form.Item label="邮箱">
            <Input
              value={editForm.email}
              onChange={(e) => setEditForm({ ...editForm, email: e.target.value })}
              placeholder="请输入邮箱"
            />
          </Form.Item>
          <Form.Item label="手机号">
            <Input
              value={editForm.phone}
              onChange={(e) => setEditForm({ ...editForm, phone: e.target.value })}
              placeholder="请输入手机号"
            />
          </Form.Item>
          <Form.Item label="个人简介">
            <Input.TextArea
              value={editForm.bio}
              onChange={(e) => setEditForm({ ...editForm, bio: e.target.value })}
              rows={3}
              placeholder="介绍一下自己..."
              maxLength={200}
              showCount
            />
          </Form.Item>
        </Form>
      </Modal>
    </div>
  )
}

export default Profile
