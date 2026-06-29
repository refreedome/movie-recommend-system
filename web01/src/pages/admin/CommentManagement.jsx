import { useState, useEffect, useCallback } from 'react'
import { Card, Table, Button, Input, Select, message, Spin, Tag, Popconfirm, Space, Row, Col, Statistic, Typography } from 'antd'
import { ReloadOutlined, DeleteOutlined, SearchOutlined, CommentOutlined, UserOutlined, VideoCameraOutlined } from '@ant-design/icons'
import { commentManageApi } from '../../api/admin'

const { Text, Paragraph } = Typography

function CommentManagement() {
  const [comments, setComments] = useState([])
  const [stats, setStats] = useState(null)
  const [loading, setLoading] = useState(true)
  const [searchKeyword, setSearchKeyword] = useState('')
  const [filterType, setFilterType] = useState('all')
  const [filterValue, setFilterValue] = useState('')

  const fetchData = useCallback(async () => {
    setLoading(true)
    try {
      const [statsRes] = await Promise.all([
        commentManageApi.getStats().catch(() => null),
      ])
      setStats(statsRes)

      let res
      if (searchKeyword) {
        res = await commentManageApi.search(searchKeyword)
      } else if (filterType === 'movie' && filterValue) {
        res = await commentManageApi.getByMovie(filterValue)
      } else if (filterType === 'user' && filterValue) {
        res = await commentManageApi.getByUser(filterValue)
      } else {
        // 默认获取所有评论 - 使用search接口
        try {
          res = await commentManageApi.search('')
        } catch (e) {
          console.error('获取评论失败:', e)
          res = []
        }
      }
      console.log('评论数据:', res)
      setComments(Array.isArray(res) ? res : (res?.data || []))
    } catch (e) {
      console.error('加载评论数据失败:', e)
      message.error('加载评论数据失败')
      setComments([])
    } finally {
      setLoading(false)
    }
  }, [searchKeyword, filterType, filterValue])

  useEffect(() => { fetchData() }, [fetchData])

  const handleSearch = (value) => {
    setSearchKeyword(value || '')
    setFilterType('all')
    setFilterValue('')
  }

  const handleFilter = () => {
    if (filterType === 'all') {
      setFilterValue('')
      fetchData()
    }
  }

  const handleDelete = async (id) => {
    try {
      await commentManageApi.delete(id)
      message.success('评论删除成功')
      fetchData()
    } catch (e) {
      message.error('删除失败: ' + e.message)
    }
  }

  const highlightKeyword = (text, keyword) => {
    if (!keyword || !text) return text
    const regex = new RegExp(`(${keyword.replace(/[.*+?^${}()|[\]\\]/g, '\\$&')})`, 'gi')
    const parts = text.split(regex)
    return parts.map((part, i) =>
      regex.test(part) ? <Text key={i} mark>{part}</Text> : part
    )
  }

  const columns = [
    { title: 'ID', dataIndex: 'id', key: 'id', width: 60 },
    { title: '用户ID', dataIndex: 'userId', key: 'userId', width: 70 },
    { title: '电影ID', dataIndex: 'movieId', key: 'movieId', width: 70 },
    {
      title: '评论内容', dataIndex: 'content', key: 'content', ellipsis: true,
      render: v => <Paragraph ellipsis={{ rows: 2 }} style={{ margin: 0 }}>{v}</Paragraph>,
    },
    {
      title: '创建时间', dataIndex: 'createTime', key: 'createTime', width: 160,
      render: v => v ? new Date(v).toLocaleString('zh-CN') : '-',
      sorter: (a, b) => new Date(a.createTime || 0) - new Date(b.createTime || 0),
    },
    {
      title: '更新时间', dataIndex: 'updateTime', key: 'updateTime', width: 160,
      render: v => v ? new Date(v).toLocaleString('zh-CN') : '-',
    },
    {
      title: '操作', key: 'actions', width: 80, fixed: 'right',
      render: (_, r) => (
        <Popconfirm title="确定删除此评论?" onConfirm={() => handleDelete(r.id)}>
          <Button type="link" size="small" danger icon={<DeleteOutlined />}>删除</Button>
        </Popconfirm>
      ),
    },
  ]

  if (loading) return <div style={{ textAlign: 'center', padding: 60 }}><Spin size="large" /></div>

  return (
    <div>
      <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 20 }}>
        <h3 style={{ margin: 0 }}>评论管理</h3>
        <Space>
          <Select
            value={filterType}
            onChange={(v) => { setFilterType(v); setFilterValue(''); setSearchKeyword('') }}
            style={{ width: 120 }}
            options={[
              { label: '全部', value: 'all' },
              { label: '按电影ID', value: 'movie' },
              { label: '按用户ID', value: 'user' },
              { label: '关键词', value: 'keyword' },
            ]}
          />
          {filterType === 'keyword' ? (
            <Input.Search placeholder="搜索评论内容..." allowClear onSearch={handleSearch} style={{ width: 240 }} />
          ) : filterType !== 'all' ? (
            <Space.Compact>
              <Input placeholder={filterType === 'movie' ? '输入电影ID' : '输入用户ID'} value={filterValue}
                onChange={e => setFilterValue(e.target.value)} style={{ width: 160 }} />
              <Button type="primary" onClick={fetchData}>查询</Button>
            </Space.Compact>
          ) : (
            <Input.Search placeholder="搜索评论内容..." allowClear onSearch={handleSearch} style={{ width: 240 }} />
          )}
          <Button icon={<ReloadOutlined />} onClick={fetchData}>刷新</Button>
        </Space>
      </div>

      <Row gutter={[16, 16]} style={{ marginBottom: 20 }}>
        <Col xs={8}>
          <Card><Statistic title="总评论数" value={stats?.totalComments || comments.length} prefix={<CommentOutlined />} /></Card>
        </Col>
        <Col xs={8}>
          <Card><Statistic title="活跃用户" value={stats?.activeUsers || 0} prefix={<UserOutlined />} /></Card>
        </Col>
        <Col xs={8}>
          <Card><Statistic title="被评论电影" value={stats?.commentedMovies || 0} prefix={<VideoCameraOutlined />} /></Card>
        </Col>
      </Row>

      <Card>
        <Table columns={columns} dataSource={comments} rowKey="id" size="small"
          scroll={{ x: 750 }} pagination={{ pageSize: 15, showSizeChanger: true, showTotal: t => `共 ${t} 条` }} />
      </Card>
    </div>
  )
}

export default CommentManagement
