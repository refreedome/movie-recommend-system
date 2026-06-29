import { useState, useEffect } from 'react'
import { useNavigate } from 'react-router-dom'
import { Card, Button, Row, Col, Typography, Input, Modal, Form, Select, Tag, Avatar, message, Empty, Popconfirm } from 'antd'
import { PlusOutlined, ShareAltOutlined, LockOutlined, TeamOutlined, GlobalOutlined, LoginOutlined, DeleteOutlined } from '@ant-design/icons'
import { listApi, shareApi } from '../api'
import { useAuth } from '../context/AuthContext'
import { useLocation } from 'react-router-dom'

const { Title, Paragraph, Text } = Typography

function List() {
  const [lists, setLists] = useState([])
  const [loading, setLoading] = useState(false)
  const [joinLink, setJoinLink] = useState('')
  const [joinPreview, setJoinPreview] = useState(null)
  const [joinLoading, setJoinLoading] = useState(false)

  const handlePasteLink = async () => {
    const match = joinLink.match(/\/share\/([a-zA-Z0-9]+)/)
    if (!match) return message.warning('请输入有效的影单分享链接，格式：.../share/xxxxxxxx')
    setJoinLoading(true)
    try {
      const data = await shareApi.getByShareCode(match[1])
      if (!data) return message.error('影单不存在或已失效')
      setJoinPreview({ ...data, shareCode: match[1] })
    } catch(e) { message.error('影单不存在或已失效') }
    setJoinLoading(false)
  }

  const handleJoinViaLink = async () => {
    if (!joinPreview) return
    try {
      await shareApi.joinByShareCode(joinPreview.shareCode)
      message.success('加入成功！')
      setJoinPreview(null)
      setJoinLink('')
      load()
    } catch(e) { message.error(e.message || '加入失败') }
  }

  const handleCopyViaLink = () => {
    if (!joinPreview) return
    // 打开创建影单弹窗，预填数据
    setNewList({
      name: joinPreview.name || '',
      description: joinPreview.description || '',
      type: joinPreview.type || 'private',
      _isCopy: true,
      _sourceMovies: [...(joinPreview.movies || [])],
    })
    setIsModalVisible(true)
    setJoinPreview(null)
    setJoinLink('')
  }
  const [isModalVisible, setIsModalVisible] = useState(false)
  const [newList, setNewList] = useState({ name: '', description: '', type: 'private' })
  const navigate = useNavigate()
  const location = useLocation()
  const { isAuthenticated } = useAuth()

  // 处理 ?copyFrom=xxx 参数：从分享页跳转来创建同款
  useEffect(() => {
    const params = new URLSearchParams(location.search)
    const copyFrom = params.get('copyFrom')
    if (copyFrom && isAuthenticated) {
      shareApi.getByShareCode(copyFrom).then(data => {
        setNewList({
          name: data.name || '',
          description: data.description || '',
          type: data.type || 'private',
          _isCopy: true,
          _sourceMovies: [...(data.movies || [])],
        })
        setIsModalVisible(true)
        // 清除 URL 参数
        navigate('/lists', { replace: true })
      }).catch(() => message.error('影单不存在'))
    }
  }, [location.search, isAuthenticated])

  useEffect(() => {
    if (!isAuthenticated) return
    ;(async () => {
      setLoading(true)
      try {
        const data = await listApi.getMyLists()
        setLists(data || [])
      } finally {
        setLoading(false)
      }
    })()
  }, [isAuthenticated])

  const handleCreateList = () => {
    if (!isAuthenticated) {
      message.warning('请先登录后再创建影单')
      return
    }
    setIsModalVisible(true)
  }

  const handleCreate = async () => {
    if (!newList.name.trim()) {
      message.warning('请输入影单名称')
      return
    }
    try {
      const payload = { name: newList.name.trim(), description: newList.description || '', type: newList.type }
      const created = await listApi.createList(payload)
      // 如果是创建同款，复制电影
      if (newList._isCopy && newList._sourceMovies) {
        for (const m of newList._sourceMovies) {
          await listApi.addListItem(created.id, m.id)
        }
        created.movieCount = newList._sourceMovies.length
      }
      setLists([created, ...lists])
      setIsModalVisible(false)
      setNewList({ name: '', description: '', type: 'private' })
      message.success(newList._isCopy ? '同款影单创建成功！' : '影单创建成功')
    } catch (err) {
      message.error(err.message || '创建失败')
    }
  }

  const handleShare = (list, e) => {
    e?.stopPropagation()
    const code = list.shareCode
    const url = code ? `${window.location.origin}/share/${code}` : `${window.location.origin}/list/${list.id}`
    navigator.clipboard?.writeText(url).then(() => {
      message.success('分享链接已复制，发送给好友即可邀请加入')
    }).catch(() => {
      message.info(`分享链接: ${url}`)
    })
  }

  const typeConfig = {
    private: { label: '私有', color: 'blue', icon: <LockOutlined /> },
    shared: { label: '共享', color: 'green', icon: <TeamOutlined /> },
    public: { label: '公开', color: 'orange', icon: <GlobalOutlined /> },
  }

  // 未登录状态
  if (!isAuthenticated) {
    return (
      <div style={{ maxWidth: 1200, margin: '0 auto' }}>
        <div style={{
          background: 'linear-gradient(135deg, #1a1a2e 0%, #16213e 50%, #0f3460 100%)',
          borderRadius: 20,
          padding: '60px 32px',
          textAlign: 'center',
          marginBottom: 32,
          boxShadow: '0 12px 40px rgba(0,0,0,0.3)',
        }}>
          <Title level={2} style={{ color: '#fff', marginBottom: 12 }}>
            <LockOutlined style={{ marginRight: 12 }} />
            我的影单
          </Title>
          <Text style={{ color: 'rgba(255,255,255,0.6)', fontSize: 16, display: 'block', marginBottom: 24 }}>
            登录后即可创建和管理你的专属影单
          </Text>
          <Button
            type="primary"
            size="large"
            icon={<LoginOutlined />}
            onClick={() => navigate('/login')}
            style={{ borderRadius: 24, padding: '8px 32px', height: 48 }}
          >
            去登录
          </Button>
        </div>
        <Card style={{ borderRadius: 16, textAlign: 'center', padding: 40 }}>
          <Empty
            image={Empty.PRESENTED_IMAGE_SIMPLE}
            description={
              <span>
                <Text style={{ fontSize: 16, display: 'block', marginBottom: 8 }}>影单是你的私人电影收藏夹</Text>
                <Text style={{ color: 'var(--text-tertiary)' }}>创建影单来整理喜欢的电影，邀请好友一起编辑，还能获取群体推荐</Text>
              </span>
            }
          />
        </Card>
      </div>
    )
  }

  return (
    <div style={{ maxWidth: 1200, margin: '0 auto' }}>
      <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 24 }}>
        <Title level={2} style={{ margin: 0 }}>
          <LockOutlined style={{ marginRight: 8 }} />我的影单
        </Title>
        <Button type="primary" icon={<PlusOutlined />} onClick={handleCreateList} style={{ borderRadius: 20, padding: '4px 20px' }}>
          创建影单
        </Button>
      </div>

      {/* 通过链接加入影单 */}
      <Card style={{ marginBottom: 24, borderRadius: 16, background: 'var(--bg-secondary)' }}>
        <div style={{ fontWeight: 600, marginBottom: 8, color: 'var(--text-primary)' }}>🔗 通过分享链接加入影单</div>
        <div style={{ display: 'flex', gap: 8 }}>
          <Input
            placeholder="粘贴好友分享的影单链接，例如 https://.../share/xxxxxxxx"
            value={joinLink}
            onChange={e => { setJoinLink(e.target.value); setJoinPreview(null) }}
            onPressEnter={handlePasteLink}
            style={{ borderRadius: 12, flex: 1 }}
          />
          <Button type="primary" onClick={handlePasteLink} loading={joinLoading} style={{ borderRadius: 12 }}>解析链接</Button>
        </div>
        {joinPreview && (
          <Card style={{ marginTop: 12, borderRadius: 12, background: 'var(--bg-tertiary)' }}>
            <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', flexWrap: 'wrap', gap: 12 }}>
              <div>
                <div style={{ fontWeight: 700, fontSize: 16 }}>📋 {joinPreview.name}</div>
                <div style={{ color: 'var(--text-secondary)', fontSize: 13 }}>
                  {joinPreview.description} · {joinPreview.movieCount || 0} 部电影 · 创建者: @{joinPreview.ownerUsername || joinPreview.ownerUserId}
                </div>
              </div>
              <div style={{ display: 'flex', gap: 8 }}>
                <Button type="primary" onClick={handleJoinViaLink} style={{ borderRadius: 16 }}>加入影单</Button>
                <Button onClick={handleCopyViaLink} style={{ borderRadius: 16 }}>创建同款</Button>
              </div>
            </div>
          </Card>
        )}
      </Card>

      {lists.length === 0 && !loading ? (
        <Card style={{ borderRadius: 16, textAlign: 'center', padding: 40 }}>
          <Empty
            description={
              <span>
                <Text style={{ fontSize: 16, display: 'block', marginBottom: 8 }}>你还没有影单</Text>
                <Text style={{ color: 'var(--text-tertiary)' }}>点击"创建影单"开始整理你的电影收藏</Text>
              </span>
            }
          >
            <Button type="primary" icon={<PlusOutlined />} onClick={handleCreateList}>
              创建第一个影单
            </Button>
          </Empty>
        </Card>
      ) : (
        <Row gutter={[20, 20]}>
          {lists.map((list) => {
            const tc = typeConfig[list.type] || typeConfig.private
            return (
              <Col key={list.id} xs={24} sm={12} md={8}>
                <Card
                  hoverable
                  onClick={() => navigate(`/list/${list.id}`)}
                  style={{ borderRadius: 16, cursor: 'pointer' }}
                  actions={[
                    <Button key="share" icon={<ShareAltOutlined />} onClick={(e) => handleShare(list, e)} type="text">
                      分享
                    </Button>,
                    ...(list.isOwner !== false ? [
                      <Popconfirm key="del" title="确定删除这个影单？" description="删除后无法恢复" onConfirm={async (e) => {
                        e?.stopPropagation()
                        try { await listApi.deleteList(list.id); load() } catch(err) { message.error('删除失败') }
                      }} onCancel={(e) => e?.stopPropagation()} okText="删除" cancelText="取消" okButtonProps={{ danger: true }}>
                        <Button icon={<DeleteOutlined />} type="text" danger onClick={(e) => e.stopPropagation()}>
                          删除
                        </Button>
                      </Popconfirm>
                    ] : []),
                  ]}
                >
                  <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 12 }}>
                    <Title level={4} style={{ margin: 0 }}>{list.name}</Title>
                    <div style={{ display: 'flex', gap: 4 }}>
                      <Tag color={tc.color} icon={tc.icon}>{tc.label}</Tag>
                      {list.isOwner === false && <Tag color="purple">已加入</Tag>}
                      {list.isOwner === true && <Tag color="red">我创建的</Tag>}
                    </div>
                  </div>
                  <Paragraph type="secondary" ellipsis={{ rows: 2 }} style={{ minHeight: 44 }}>
                    {list.description || '暂无描述'}
                  </Paragraph>
                  <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginTop: 12, color: 'var(--text-tertiary)', fontSize: 13 }}>
                    <span>创建于 {list.createdAt ? new Date(list.createdAt).toLocaleDateString() : '-'}</span>
                  </div>
                </Card>
              </Col>
            )
          })}
        </Row>
      )}

      <Modal
        title="创建新影单"
        open={isModalVisible}
        onCancel={() => setIsModalVisible(false)}
        onOk={handleCreate}
        okText="创建"
      >
        <Form layout="vertical">
          <Form.Item label="影单名称" required>
            <Input
              value={newList.name}
              onChange={(e) => setNewList({ ...newList, name: e.target.value })}
              placeholder="给影单起个名字"
              maxLength={50}
            />
          </Form.Item>
          <Form.Item label="影单描述">
            <Input.TextArea
              value={newList.description}
              onChange={(e) => setNewList({ ...newList, description: e.target.value })}
              rows={3}
              placeholder="简单描述这个影单的主题..."
              maxLength={200}
            />
          </Form.Item>
          <Form.Item label="影单类型">
            <Select value={newList.type} onChange={(value) => setNewList({ ...newList, type: value })}>
              <Select.Option value="private"><LockOutlined /> 私有 — 仅自己可见</Select.Option>
              <Select.Option value="shared"><TeamOutlined /> 共享 — 可邀请成员协作</Select.Option>
              <Select.Option value="public"><GlobalOutlined /> 公开 — 所有人可见</Select.Option>
            </Select>
          </Form.Item>
        </Form>
      </Modal>
    </div>
  )
}

export default List
