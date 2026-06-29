import { useState, useEffect, useRef, useCallback } from 'react'
import { useNavigate } from 'react-router-dom'
import { Input, Button, Spin } from 'antd'
import { RobotOutlined, SendOutlined, CloseOutlined, MessageOutlined } from '@ant-design/icons'
import { aiApi, movieApi } from '../api'
import { useAuth } from '../context/AuthContext'
import './AIAssistant.css'

const QUICK_SUGGESTIONS = [
  { label: '推荐几部高分电影', msg: '最近有什么高分电影推荐？' },
  { label: '推荐科幻电影', msg: '推荐几部科幻电影' },
  { label: '适合周末看的治愈系', msg: '推荐适合周末晚上看的治愈系电影' },
  { label: '最近热门的喜剧', msg: '最近有什么好看的喜剧电影？' },
]

// 解析消息中的电影名《xxx》并返回可点击的结构
function parseMovieLinks(text, onMovieClick) {
  if (!text) return null
  const parts = text.split(/(《[^》]+》)/g)
  return parts.map((part, i) => {
    const match = part.match(/^《(.+)》$/)
    if (match) {
      return (
        <span key={i} className="ai-movie-link" onClick={() => onMovieClick(match[1])}>
          {part}
        </span>
      )
    }
    return <span key={i}>{part}</span>
  })
}

function AIAssistant() {
  const [isOpen, setIsOpen] = useState(false)
  const [messages, setMessages] = useState([])
  const [inputValue, setInputValue] = useState('')
  const [loading, setLoading] = useState(false)
  const [typingText, setTypingText] = useState('')
  const [isTyping, setIsTyping] = useState(false)
  const messagesEndRef = useRef(null)
  const inputRef = useRef(null)
  const navigate = useNavigate()
  const { isAuthenticated } = useAuth()

  // 自动滚动到底部
  useEffect(() => {
    messagesEndRef.current?.scrollIntoView({ behavior: 'smooth' })
  }, [messages, typingText])

  // 展开时聚焦输入框
  useEffect(() => {
    if (isOpen) {
      setTimeout(() => inputRef.current?.focus(), 200)
    }
  }, [isOpen])

  // 打字机效果
  const typewriterEffect = useCallback((text) => {
    setTypingText('')
    setIsTyping(true)
    let idx = 0
    const timer = setInterval(() => {
      idx++
      setTypingText(text.substring(0, idx))
      if (idx >= text.length) {
        clearInterval(timer)
        setIsTyping(false)
        setMessages(prev => [...prev, { role: 'ai', content: text }])
        setTypingText('')
      }
    }, 30)
  }, [])

  const sendMessage = async (msg) => {
    const text = msg || inputValue.trim()
    if (!text || loading) return

    if (!isAuthenticated) {
      setMessages(prev => [...prev,
        { role: 'user', content: text },
        { role: 'ai', content: '请先登录后再使用 AI 助手哦～ 点击右上角登录按钮。' }
      ])
      setInputValue('')
      return
    }

    setMessages(prev => [...prev, { role: 'user', content: text }])
    setInputValue('')
    setLoading(true)

    try {
      const result = await aiApi.chat(text)
      const replyText = result.replyText || result.reply || '抱歉，我没能理解你的问题。'
      typewriterEffect(replyText)
    } catch (err) {
      setMessages(prev => [...prev, {
        role: 'ai',
        content: '抱歉，AI 服务暂时不可用。请稍后重试，或尝试更简洁的提问方式。'
      }])
    } finally {
      setLoading(false)
    }
  }

  // 点击电影名搜索跳转
  const handleMovieClick = async (movieTitle) => {
    try {
      const results = await movieApi.suggestMovies(movieTitle, 1)
      if (results && results.length > 0) {
        setIsOpen(false)
        navigate(`/movie/${results[0].id}`)
      }
    } catch (e) {
      navigate(`/explore?keyword=${encodeURIComponent(movieTitle)}`)
    }
  }

  const handleKeyDown = (e) => {
    if (e.key === 'Enter' && !e.shiftKey) {
      e.preventDefault()
      sendMessage()
    }
  }

  return (
    <>
      {/* 浮动触发按钮 */}
      <div className={`ai-float-btn ${isOpen ? 'ai-hidden' : ''}`} onClick={() => setIsOpen(true)}>
        <RobotOutlined style={{ fontSize: 24 }} />
      </div>

      {/* 聊天面板 */}
      <div className={`ai-chat-panel ${isOpen ? 'ai-open' : ''}`}>
        {/* 标题栏 */}
        <div className="ai-header">
          <div className="ai-header-left">
            <div className="ai-avatar">
              <RobotOutlined style={{ fontSize: 18, color: '#fff' }} />
            </div>
            <div>
              <div className="ai-title">AI 电影助手</div>
              <div className="ai-subtitle">小影 · 在线</div>
            </div>
          </div>
          <Button type="text" icon={<CloseOutlined />} onClick={() => setIsOpen(false)}
            style={{ color: 'var(--text-tertiary)' }} />
        </div>

        {/* 消息列表 */}
        <div className="ai-messages">
          {/* 欢迎消息 */}
          <div className="ai-msg ai-msg-ai">
            <div className="ai-msg-avatar">🤖</div>
            <div className="ai-msg-bubble">
              你好！我是你的 AI 电影助手小影 🎬<br />
              我可以帮你推荐电影、解释推荐理由、创建影单、查询电影信息等。试试问我：
            </div>
          </div>

          {messages.map((msg, i) => (
            <div key={i} className={`ai-msg ${msg.role === 'user' ? 'ai-msg-user' : 'ai-msg-ai'}`}>
              {msg.role === 'ai' && <div className="ai-msg-avatar">🤖</div>}
              <div className={`ai-msg-bubble ${msg.role === 'user' ? 'ai-bubble-user' : ''}`}>
                {msg.role === 'ai'
                  ? parseMovieLinks(msg.content, handleMovieClick)
                  : msg.content}
              </div>
              {msg.role === 'user' && <div className="ai-msg-avatar">👤</div>}
            </div>
          ))}

          {/* 打字机效果 */}
          {isTyping && (
            <div className="ai-msg ai-msg-ai">
              <div className="ai-msg-avatar">🤖</div>
              <div className="ai-msg-bubble">
                {parseMovieLinks(typingText, handleMovieClick)}
                <span className="ai-cursor">|</span>
              </div>
            </div>
          )}

          {/* 加载中 */}
          {loading && !isTyping && (
            <div className="ai-msg ai-msg-ai">
              <div className="ai-msg-avatar">🤖</div>
              <div className="ai-msg-bubble">
                <Spin size="small" /> 思考中...
              </div>
            </div>
          )}

          <div ref={messagesEndRef} />
        </div>

        {/* 快捷建议 */}
        {messages.length === 0 && (
          <div className="ai-suggestions">
            {QUICK_SUGGESTIONS.map((s, i) => (
              <div key={i} className="ai-suggestion-chip" onClick={() => sendMessage(s.msg)}>
                {s.label}
              </div>
            ))}
          </div>
        )}

        {/* 输入区 */}
        <div className="ai-input-area">
          <Input.TextArea
            ref={inputRef}
            value={inputValue}
            onChange={e => setInputValue(e.target.value)}
            onKeyDown={handleKeyDown}
            placeholder="输入你的问题... (Enter 发送)"
            autoSize={{ minRows: 1, maxRows: 4 }}
            disabled={loading}
            className="ai-input"
          />
          <Button
            type="primary"
            icon={<SendOutlined />}
            onClick={() => sendMessage()}
            loading={loading}
            disabled={!inputValue.trim()}
            className="ai-send-btn"
          />
        </div>
      </div>
    </>
  )
}

export default AIAssistant
