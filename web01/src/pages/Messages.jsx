import { useState, useEffect, useRef } from 'react'
import { useNavigate, useParams } from 'react-router-dom'
import { Card, List, Input, Button, Avatar, Typography, Badge, message, Empty, Spin, Tag } from 'antd'
import { SendOutlined, ArrowLeftOutlined, UserOutlined, ShareAltOutlined } from '@ant-design/icons'
import { messageApi, shareApi } from '../api'
import { useAuth } from '../context/AuthContext'

const { Text } = Typography

function Messages() {
  const { userId: paramUserId } = useParams()
  const { isAuthenticated, user } = useAuth()
  const navigate = useNavigate()
  const [conversations, setConversations] = useState([])
  const [activeConv, setActiveConv] = useState(null)
  const [messages, setMessages] = useState([])
  const [inputText, setInputText] = useState('')
  const [loading, setLoading] = useState(false)
  const listRef = useRef(null)

  useEffect(() => {
    if (!isAuthenticated) { navigate('/login'); return }
    loadConversations()
    const t = setInterval(loadConversations, 10000)
    return () => clearInterval(t)
  }, [isAuthenticated])

  useEffect(() => {
    if (paramUserId) loadConversation(Number(paramUserId))
  }, [paramUserId])

  const loadConversations = async () => {
    try { setConversations(await messageApi.getConversations()) } catch(e) {}
  }

  const loadConversation = async (otherId) => {
    setLoading(true)
    try {
      const data = await messageApi.getConversation(otherId)
      setActiveConv(data.otherUser)
      setMessages(data.messages || [])
    } catch(e) { message.error('加载对话失败') }
    finally { setLoading(false) }
  }

  const handleSend = async () => {
    if (!inputText.trim() || !activeConv) return
    try {
      await messageApi.send({ receiverId: activeConv.id, content: inputText.trim() })
      setInputText('')
      loadConversation(activeConv.id)
    } catch(e) { message.error('发送失败') }
  }

  const handleShareList = (conv) => {
    navigate(`/lists`)
  }

  if (!isAuthenticated) return null

  return (
    <div style={{ maxWidth: 1000, margin: '0 auto' }}>
      <div style={{ display: 'flex', gap: 24 }}>
        {/* 对话列表 */}
        <Card title="私信" style={{ width: 320, borderRadius: 16, flexShrink: 0 }}>
          {conversations.length === 0 ? (
            <Empty description="暂无对话" />
          ) : (
            conversations.map(c => (
              <div
                key={c.userId}
                onClick={() => { navigate(`/messages/${c.userId}`) }}
                style={{
                  display: 'flex', alignItems: 'center', gap: 12, padding: '10px 8px',
                  borderRadius: 12, cursor: 'pointer', marginBottom: 4,
                  background: paramUserId == c.userId ? 'var(--bg-tertiary)' : 'transparent',
                }}
              >
                <Badge dot={c.unread}>
                  <Avatar style={{ backgroundColor: '#8B5CF6' }} icon={<UserOutlined />} src={c.avatar} />
                </Badge>
                <div style={{ flex: 1, minWidth: 0 }}>
                  <div style={{ fontWeight: 600, fontSize: 14 }}>{c.username}</div>
                  <div style={{ fontSize: 12, color: 'var(--text-tertiary)', overflow: 'hidden', textOverflow: 'ellipsis', whiteSpace: 'nowrap' }}>{c.lastMessage}</div>
                </div>
              </div>
            ))
          )}
        </Card>

        {/* 消息区 */}
        <Card
          style={{ flex: 1, borderRadius: 16 }}
          title={activeConv ? (
            <span>
              <UserOutlined style={{ marginRight: 8 }} />
              {activeConv.username}
            </span>
          ) : '选择一个对话'}
        >
          {!paramUserId ? (
            <Empty description="选择左侧对话或搜索用户开始聊天" />
          ) : loading ? (
            <Spin style={{ display: 'block', padding: 40 }} />
          ) : (
            <div style={{ display: 'flex', flexDirection: 'column', height: 420 }}>
              <div ref={listRef} style={{ flex: 1, overflowY: 'auto', padding: '0 4px' }}>
                {messages.map(msg => {
                  const isMine = msg.senderId === (user?.id || 0)
                  return (
                    <div key={msg.id} style={{ display: 'flex', justifyContent: isMine ? 'flex-end' : 'flex-start', marginBottom: 12 }}>
                      <div style={{
                        maxWidth: '75%',
                        padding: '10px 14px',
                        borderRadius: isMine ? '16px 16px 4px 16px' : '16px 16px 16px 4px',
                        background: isMine ? 'var(--primary)' : 'var(--bg-tertiary)',
                        color: isMine ? '#fff' : 'var(--text-primary)',
                        fontSize: 14, lineHeight: 1.5,
                        wordBreak: 'break-word',
                      }}>
                        {msg.content}
                        {msg.shareListId && (
                          <Tag
                            color="blue" icon={<ShareAltOutlined />}
                            style={{ marginTop: 6, cursor: 'pointer' }}
                            onClick={() => navigate(`/list/${msg.shareListId}`)}
                          >
                            查看影单
                          </Tag>
                        )}
                        <div style={{ fontSize: 10, opacity: 0.7, marginTop: 4, textAlign: isMine ? 'right' : 'left' }}>
                          {msg.createdAt ? new Date(msg.createdAt).toLocaleTimeString('zh-CN', { hour: '2-digit', minute: '2-digit' }) : ''}
                        </div>
                      </div>
                    </div>
                  )
                })}
              </div>
              <div style={{ display: 'flex', gap: 8, marginTop: 12, paddingTop: 12, borderTop: '1px solid var(--border-color)' }}>
                <Input.TextArea
                  value={inputText}
                  onChange={e => setInputText(e.target.value)}
                  placeholder="输入消息..."
                  rows={2}
                  onPressEnter={e => { if (!e.shiftKey) { e.preventDefault(); handleSend() } }}
                  style={{ flex: 1 }}
                />
                <Button type="primary" icon={<SendOutlined />} onClick={handleSend} style={{ height: 'auto', borderRadius: 12 }}>
                  发送
                </Button>
              </div>
            </div>
          )}
        </Card>
      </div>
    </div>
  )
}

export default Messages
