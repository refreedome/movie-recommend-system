import { useState, useEffect, useCallback } from 'react'
import { Card, Table, Button, Modal, Form, Input, Select, message, Spin, Tag, Popconfirm, Space, Row, Col, Statistic } from 'antd'
import { PlusOutlined, ReloadOutlined, EditOutlined, DeleteOutlined, SearchOutlined, UserOutlined } from '@ant-design/icons'
import { userManageApi } from '../../api/admin'

function UserManagement() {
  const [users, setUsers] = useState([])
  const [loading, setLoading] = useState(true)
  const [modalOpen, setModalOpen] = useState(false)
  const [editingUser, setEditingUser] = useState(null)
  const [searchKeyword, setSearchKeyword] = useState('')
  const [form] = Form.useForm()

  const fetchData = useCallback(async () => {
    setLoading(true)
    try {
      const res = await userManageApi.getList(searchKeyword || undefined)
      setUsers(Array.isArray(res) ? res : (res?.data || []))
    } catch (e) {
      message.error('加载用户数据失败')
    } finally {
      setLoading(false)
    }
  }, [searchKeyword])

  useEffect(() => { fetchData() }, [fetchData])

  const handleSearch = (value) => {
    setSearchKeyword(value || '')
  }

  const handleSave = async () => {
    try {
      const values = await form.validateFields()
      if (editingUser) {
        await userManageApi.update(editingUser.id, {
          username: values.username,
          email: values.email,
          user_group: values.userGroup,
        })
        message.success('用户更新成功')
      } else {
        await userManageApi.add({
          username: values.username,
          password: values.password,
          email: values.email,
        })
        message.success('用户创建成功')
      }
      setModalOpen(false)
      setEditingUser(null)
      form.resetFields()
      fetchData()
    } catch (e) {
      if (e.errorFields) return
      message.error('操作失败: ' + e.message)
    }
  }

  const handleDelete = async (id) => {
    try {
      await userManageApi.delete(id)
      message.success('删除成功')
      fetchData()
    } catch (e) {
      message.error('删除失败: ' + e.message)
    }
  }

  const openEditModal = (record) => {
    setEditingUser(record)
    form.setFieldsValue({
      username: record.username,
      email: record.email,
      userGroup: record.userGroup || record.user_group || 'default',
    })
    setModalOpen(true)
  }

  const totalRatings = users.reduce((sum, u) => sum + (u.ratingCount || u.rating_count || 0), 0)
  const activeUsers = users.filter(u => u.isActive !== false && u.is_active !== false).length

  const columns = [
    { title: 'ID', dataIndex: 'id', key: 'id', width: 60 },
    { title: '用户名', dataIndex: 'username', key: 'username', ellipsis: true },
    { title: '邮箱', dataIndex: 'email', key: 'email', ellipsis: true, render: v => v || '-' },
    { title: '用户组', dataIndex: 'userGroup', key: 'userGroup', width: 100,
      render: (v, r) => {
        const group = v || r.user_group || 'default'
        return <Tag color={group === 'admin' ? 'red' : group === 'default' ? 'blue' : 'green'}>{group}</Tag>
      },
    },
    { title: '评分数', dataIndex: 'ratingCount', key: 'ratingCount', width: 80,
      render: (v, r) => v ?? r.rating_count ?? 0,
      sorter: (a, b) => (a.ratingCount || a.rating_count || 0) - (b.ratingCount || b.rating_count || 0),
    },
    { title: '状态', dataIndex: 'isActive', key: 'isActive', width: 70,
      render: (v, r) => {
        const active = v !== false && r.is_active !== false
        return <Tag color={active ? 'green' : 'red'}>{active ? '活跃' : '禁用'}</Tag>
      },
    },
    { title: '注册时间', dataIndex: 'createTime', key: 'createTime', width: 160,
      render: v => v ? new Date(v).toLocaleString('zh-CN') : '-',
    },
    {
      title: '操作', key: 'actions', width: 140, fixed: 'right',
      render: (_, r) => (
        <Space>
          <Button type="link" size="small" icon={<EditOutlined />} onClick={() => openEditModal(r)}>编辑</Button>
          <Popconfirm title="确定删除此用户?" onConfirm={() => handleDelete(r.id)}>
            <Button type="link" size="small" danger icon={<DeleteOutlined />}>删除</Button>
          </Popconfirm>
        </Space>
      ),
    },
  ]

  if (loading) return <div style={{ textAlign: 'center', padding: 60 }}><Spin size="large" /></div>

  return (
    <div>
      <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 20 }}>
        <h3 style={{ margin: 0 }}>用户管理</h3>
        <Space>
          <Input.Search placeholder="搜索用户名..." allowClear onSearch={handleSearch} style={{ width: 220 }} />
          <Button type="primary" icon={<PlusOutlined />} onClick={() => { setEditingUser(null); form.resetFields(); setModalOpen(true) }}>
            添加用户
          </Button>
          <Button icon={<ReloadOutlined />} onClick={fetchData}>刷新</Button>
        </Space>
      </div>

      <Row gutter={[16, 16]} style={{ marginBottom: 20 }}>
        <Col xs={8}><Card><Statistic title="用户总数" value={users.length} prefix={<UserOutlined />} /></Card></Col>
        <Col xs={8}><Card><Statistic title="活跃用户" value={activeUsers} valueStyle={{ color: '#10B981' }} /></Card></Col>
        <Col xs={8}><Card><Statistic title="总评分数" value={totalRatings} valueStyle={{ color: '#3B82F6' }} /></Card></Col>
      </Row>

      <Card>
        <Table columns={columns} dataSource={users} rowKey="id" size="small"
          scroll={{ x: 850 }} pagination={{ pageSize: 15, showSizeChanger: true, showTotal: t => `共 ${t} 人` }} />
      </Card>

      <Modal
        title={editingUser ? '编辑用户' : '添加用户'}
        open={modalOpen}
        onOk={handleSave}
        onCancel={() => { setModalOpen(false); setEditingUser(null); form.resetFields() }}
        destroyOnClose
      >
        <Form form={form} layout="vertical">
          <Form.Item name="username" label="用户名" rules={[{ required: true, message: '请输入用户名' }]}>
            <Input placeholder="请输入用户名" />
          </Form.Item>
          {!editingUser && (
            <Form.Item name="password" label="密码" rules={[{ required: true, message: '请输入密码' }]}>
              <Input.Password placeholder="请输入密码" />
            </Form.Item>
          )}
          <Form.Item name="email" label="邮箱">
            <Input placeholder="请输入邮箱" />
          </Form.Item>
          <Form.Item name="userGroup" label="用户组" initialValue="default">
            <Select options={[
              { label: 'default', value: 'default' },
              { label: 'premium', value: 'premium' },
              { label: 'test', value: 'test' },
            ]} />
          </Form.Item>
        </Form>
      </Modal>
    </div>
  )
}

export default UserManagement
