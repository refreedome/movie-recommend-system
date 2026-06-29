import { useState, useEffect, useRef } from 'react'
import { Avatar, Badge, Input, Button, message, Tag, Spin } from 'antd'
import { TeamOutlined, CloseOutlined, LeftOutlined, SendOutlined, UserOutlined, UserAddOutlined, SearchOutlined, CheckOutlined, CloseCircleOutlined, MailOutlined, MessageOutlined } from '@ant-design/icons'
import { useNavigate } from 'react-router-dom'
import { friendApi, messageApi, userSearchApi } from '../api'
import { useAuth } from '../context/AuthContext'

function FriendPanel() {
  const { isAuthenticated, user } = useAuth()
  const navigate = useNavigate()
  const [open, setOpen] = useState(false)
  const [friends, setFriends] = useState([])
  const [pendingRequests, setPendingRequests] = useState([])
  const [conversations, setConversations] = useState([])
  const [activeTab, setActiveTab] = useState('friends')
  const [activeChat, setActiveChat] = useState(null)
  const [messages, setMessages] = useState([])
  const [inputText, setInputText] = useState('')
  const [loading, setLoading] = useState(false)
  const [searchResults, setSearchResults] = useState([])
  const [searchText, setSearchText] = useState('')
  const msgEndRef = useRef(null)
  const panelRef = useRef(null)

  const loadData = async () => {
    try {
      setFriends(await friendApi.list())
      setPendingRequests(await friendApi.pendingRequests())
      setConversations(await messageApi.getConversations())
    } catch(e) {}
  }

  const handleAccept = async (requestId) => {
    try { await friendApi.accept(requestId); loadData() } catch(e) { message.error('操作失败') }
  }
  const handleReject = async (requestId) => {
    try { await friendApi.reject(requestId); loadData() } catch(e) { message.error('操作失败') }
  }

  useEffect(() => {
    if (open && isAuthenticated) { loadData(); const t = setInterval(loadData, 20000); return () => clearInterval(t) }
  }, [open, isAuthenticated])

  // Open chat with user
  const openChat = async (chatUser) => {
    setActiveChat(chatUser)
    setLoading(true)
    try { setMessages((await messageApi.getConversation(chatUser.userId))?.messages || []) } catch(e) { message.error('加载对话失败') }
    setLoading(false)
    loadData()
    // 通知 Layout 刷新未读计数
    window.dispatchEvent(new Event('messages-read'))
  }

  useEffect(() => {
    if (!activeChat) return
    const t = setInterval(async () => {
      try { setMessages((await messageApi.getConversation(activeChat.userId))?.messages || []) } catch(e) {}
    }, 5000)
    return () => clearInterval(t)
  }, [activeChat])

  useEffect(() => { msgEndRef.current?.scrollIntoView({ behavior: 'smooth' }) }, [messages])

  useEffect(() => {
    const h = (e) => { if (open && panelRef.current && !panelRef.current.contains(e.target)) setOpen(false) }
    document.addEventListener('mousedown', h)
    return () => document.removeEventListener('mousedown', h)
  }, [open])

  const handleSend = async () => {
    if (!inputText.trim() || !activeChat) return
    try {
      await messageApi.send({ receiverId: activeChat.userId, content: inputText.trim() })
      setInputText('')
      setMessages((await messageApi.getConversation(activeChat.userId))?.messages || [])
    } catch(e) { message.error('发送失败') }
  }

  if (!isAuthenticated) return null

  const bg = 'var(--bg-secondary)'
  const text = 'var(--text-primary)'
  const text3 = 'var(--text-tertiary)'
  const border = 'var(--border-color)'

  return (
    <>
      {!open && (
        <div className="friend-panel-toggle" onClick={() => setOpen(true)} style={{
          position: 'fixed', right: 0, top: '50%', transform: 'translateY(-50%)', zIndex: 999,
          cursor: 'pointer', background: 'var(--primary)', color: '#fff', padding: '14px 8px',
          borderRadius: '12px 0 0 12px', boxShadow: '-4px 0 20px rgba(0,0,0,0.3)',
          fontSize: 12, fontWeight: 600, writingMode: 'vertical-rl', letterSpacing: 4,
          display: 'flex', alignItems: 'center', gap: 6
        }}>
          <Badge count={pendingRequests.length} size="small" offset={[0, -4]}>
            <TeamOutlined style={{ fontSize: 16, color: '#fff' }} />
          </Badge>
          <span style={{ color: '#fff' }}>聊天</span>
        </div>
      )}

      <div ref={panelRef} style={{
        position: 'fixed', right: open ? 0 : -340, top: 0, bottom: 0, width: 340, zIndex: 10000,
        background: bg, borderLeft: `1px solid ${border}`,
        boxShadow: '-8px 0 32px rgba(0,0,0,0.3)',
        transition: 'right 0.3s cubic-bezier(0.25,0.46,0.45,0.94)',
        display: 'flex', flexDirection: 'column',
      }}>
        {/* Header */}
        <div style={{ padding: '14px 16px', borderBottom: `1px solid ${border}`, display: 'flex', alignItems: 'center', justifyContent: 'space-between' }}>
          <div style={{ display: 'flex', alignItems: 'center', gap: 10 }}>
            <Avatar style={{ backgroundColor: '#e52207' }} icon={<UserOutlined />}>{user?.username?.charAt(0)}</Avatar>
            <div><div style={{ color: text, fontWeight: 600, fontSize: 14 }}>{user?.nickname || user?.username}</div><div style={{ color: text3, fontSize: 11 }}>在线</div></div>
          </div>
          <Button type="text" icon={<CloseOutlined />} onClick={() => { setOpen(false); setActiveChat(null) }} style={{ color: text3 }} />
        </div>

        {/* Pending requests */}
        {pendingRequests.length > 0 && (
          <div style={{ padding: '8px 12px', borderBottom: `1px solid ${border}`, background: 'rgba(229,34,7,0.05)' }}>
            <div style={{ color: text3, fontSize: 11, fontWeight: 600, marginBottom: 6 }}>🔔 好友申请</div>
            {pendingRequests.map(r => (
              <div key={r.requestId} style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', padding: '4px 0' }}>
                <div style={{ display: 'flex', alignItems: 'center', gap: 8 }}>
                  <Avatar size={26} style={{ backgroundColor: '#8B5CF6', fontSize: 11 }}>{r.username?.charAt(0)}</Avatar>
                  <span style={{ color: text, fontSize: 12 }}>{r.username}</span>
                </div>
                <div style={{ display: 'flex', gap: 4 }}>
                  <Button size="small" type="primary" icon={<CheckOutlined />} onClick={() => handleAccept(r.requestId)} style={{ borderRadius: 10, height: 24, fontSize: 10 }}>接受</Button>
                  <Button size="small" icon={<CloseCircleOutlined />} onClick={() => handleReject(r.requestId)} style={{ borderRadius: 10, height: 24, fontSize: 10 }}>拒绝</Button>
                </div>
              </div>
            ))}
          </div>
        )}

        {/* Search */}
        <div style={{ padding: '8px 12px' }}>
          <Input size="small" prefix={<SearchOutlined style={{ color: text3 }} />} placeholder="搜索用户添加好友..."
            value={searchText} onChange={async e => {
              setSearchText(e.target.value)
              if (e.target.value.length >= 2) { try { setSearchResults(await userSearchApi.search(e.target.value)) } catch(e) {} }
              else setSearchResults([])
            }} style={{ borderRadius: 16 }} />
          {searchResults.length > 0 && (
            <div style={{ marginTop: 4, background: bg, border: `1px solid ${border}`, borderRadius: 8, overflow: 'hidden' }}>
              {searchResults.filter(r => r.id !== user?.id).slice(0, 4).map(r => (
                <div key={r.id} style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', padding: '6px 10px', borderBottom: `1px solid ${border}` }}>
                  <div style={{ display: 'flex', alignItems: 'center', gap: 8 }}>
                    <Avatar size={22} style={{ backgroundColor: '#8B5CF6', fontSize: 10 }}>{r.username?.charAt(0)}</Avatar>
                    <span style={{ color: text, fontSize: 11 }}>{r.username}</span>
                  </div>
                  <Button size="small" type="primary" icon={<UserAddOutlined />} onClick={async () => {
                    try { await friendApi.sendRequest(r.id); message.success('申请已发送'); setSearchText(''); setSearchResults([]) } catch(e) { message.error(e.message || '发送失败') }
                  }} style={{ borderRadius: 10, fontSize: 10, height: 22 }}>添加</Button>
                </div>
              ))}
            </div>
          )}
        </div>

        {/* Tabs */}
        <div style={{ display: 'flex', borderBottom: `1px solid ${border}` }}>
          <div onClick={() => setActiveTab('friends')} style={{
            flex: 1, textAlign: 'center', padding: '8px 0', cursor: 'pointer', fontSize: 12, fontWeight: 600,
            color: activeTab === 'friends' ? '#e52207' : text3,
            borderBottom: activeTab === 'friends' ? '2px solid #e52207' : '2px solid transparent'
          }}><TeamOutlined /> 好友</div>
          <div onClick={() => setActiveTab('messages')} style={{
            flex: 1, textAlign: 'center', padding: '8px 0', cursor: 'pointer', fontSize: 12, fontWeight: 600,
            color: activeTab === 'messages' ? '#e52207' : text3,
            borderBottom: activeTab === 'messages' ? '2px solid #e52207' : '2px solid transparent'
          }}><MailOutlined /> 消息</div>
        </div>

        {/* List area */}
        <div style={{ flex: activeChat ? '0 0 40%' : 1, overflowY: 'auto', borderBottom: activeChat ? `1px solid ${border}` : 'none' }}>
          {activeTab === 'friends' ? (
            friends.length === 0 ? <div style={{ padding: 20, textAlign: 'center', color: text3, fontSize: 12 }}>暂无好友</div> :
            friends.map(f => (
              <div key={f.userId} onClick={() => openChat(f)} style={{
                display: 'flex', alignItems: 'center', gap: 10, padding: '10px 16px', cursor: 'pointer',
                background: activeChat?.userId === f.userId ? 'rgba(229,34,7,0.08)' : 'transparent',
                borderLeft: activeChat?.userId === f.userId ? '3px solid #e52207' : '3px solid transparent',
              }}>
                <Badge status="success" dot offset={[-4, 4]}>
                  <Avatar size={30} style={{ backgroundColor: '#8B5CF6' }} icon={<UserOutlined />}>{f.username?.charAt(0)}</Avatar>
                </Badge>
                <div style={{ flex: 1, minWidth: 0 }}>
                  <div style={{ color: text, fontWeight: 500, fontSize: 13 }}>{f.nickname || f.username}</div>
                  <div style={{ color: text3, fontSize: 11 }}>在线</div>
                </div>
                <MessageOutlined style={{ color: text3, fontSize: 12 }} />
              </div>
            ))
          ) : (
            conversations.length === 0 ? <div style={{ padding: 20, textAlign: 'center', color: text3, fontSize: 12 }}>暂无消息</div> :
            conversations.map(c => (
              <div key={c.userId} onClick={() => openChat({ userId: c.userId, username: c.username, nickname: c.username })} style={{
                display: 'flex', alignItems: 'center', gap: 10, padding: '10px 16px', cursor: 'pointer',
                background: activeChat?.userId === c.userId ? 'rgba(229,34,7,0.08)' : 'transparent',
              }}>
                <Badge dot={c.unread}>
                  <Avatar size={30} style={{ backgroundColor: '#8B5CF6' }} icon={<UserOutlined />}>{c.username?.charAt(0)}</Avatar>
                </Badge>
                <div style={{ flex: 1, minWidth: 0 }}>
                  <div style={{ display: 'flex', justifyContent: 'space-between' }}>
                    <span style={{ color: text, fontWeight: 500, fontSize: 13 }}>{c.username}</span>
                    <span style={{ color: text3, fontSize: 10 }}>{c.lastTime ? new Date(c.lastTime).toLocaleTimeString('zh-CN', { hour: '2-digit', minute: '2-digit' }) : ''}</span>
                  </div>
                  <div style={{ color: text3, fontSize: 11, overflow: 'hidden', textOverflow: 'ellipsis', whiteSpace: 'nowrap' }}>{c.lastMessage}</div>
                </div>
              </div>
            ))
          )}
        </div>

        {/* Inline chat */}
        {activeChat && (
          <div style={{ flex: 1, display: 'flex', flexDirection: 'column', overflow: 'hidden', minHeight: 0 }}>
            <div style={{ padding: '8px 14px', borderBottom: `1px solid ${border}`, color: text, fontSize: 12, fontWeight: 600, display: 'flex', justifyContent: 'space-between', flexShrink: 0 }}>
              <span><MessageOutlined style={{ marginRight: 6 }} />{activeChat.nickname || activeChat.username}</span>
              <LeftOutlined style={{ cursor: 'pointer', color: text3 }} onClick={() => setActiveChat(null)} />
            </div>
            <div style={{ flex: 1, overflowY: 'auto', padding: '8px 10px', minHeight: 0 }}>
              {loading ? <Spin size="small" style={{ display: 'block', padding: 20, textAlign: 'center' }} /> :
                messages.map(msg => {
                  const isMine = Number(msg.senderId) === Number(user?.id)
                  return (
                    <div key={msg.id} style={{ display: 'flex', justifyContent: isMine ? 'flex-end' : 'flex-start', marginBottom: 8 }}>
                      <div style={{
                        maxWidth: '85%', padding: '7px 10px', borderRadius: isMine ? '12px 12px 2px 12px' : '12px 12px 12px 2px',
                        background: isMine ? '#e52207' : 'var(--bg-tertiary)',
                        color: isMine ? '#fff' : text, fontSize: 13, lineHeight: 1.4, wordBreak: 'break-word'
                      }}>
                        {msg.content}
                        {/* 分享链接可点击 */}
                        {msg.content && msg.content.match(/\/share\/[a-z0-9]+/) && (
                          <Tag color="blue" style={{ cursor: 'pointer', fontSize: 10, marginTop: 4 }} onClick={() => {
                            setOpen(false)
                            const code = msg.content.match(/\/share\/([a-z0-9]+)/)[1]
                            navigate('/share/' + code)
                          }}>📋 打开影单链接</Tag>
                        )}
                        <div style={{ fontSize: 9, opacity: 0.5, marginTop: 2, textAlign: 'right' }}>
                          {msg.createdAt ? new Date(msg.createdAt).toLocaleTimeString('zh-CN', { hour: '2-digit', minute: '2-digit' }) : ''}
                        </div>
                      </div>
                    </div>
                  )
                })
              }
              <div ref={msgEndRef} />
            </div>
            <div style={{ padding: '6px 8px', borderTop: `1px solid ${border}`, display: 'flex', gap: 6 }}>
              <Input size="small" placeholder="输入消息..." value={inputText}
                onChange={e => setInputText(e.target.value)} onPressEnter={handleSend} style={{ borderRadius: 14 }} />
              <Button type="primary" size="small" shape="circle" icon={<SendOutlined />} onClick={handleSend} style={{ background: '#e52207', border: 'none', flexShrink: 0 }} />
            </div>
          </div>
        )}
      </div>
    </>
  )
}

export default FriendPanel
