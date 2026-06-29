import { useState, useEffect, useCallback } from 'react'
import { Card, Table, Button, Modal, Form, Input, InputNumber, Select, message, Spin, Tag, Popconfirm, Space, Statistic, Row, Col } from 'antd'
import { PlusOutlined, ReloadOutlined, EditOutlined, DeleteOutlined, SearchOutlined } from '@ant-design/icons'
import ReactEChartsCore from 'echarts-for-react/lib/core'
import * as echarts from 'echarts/core'
import { BarChart } from 'echarts/charts'
import { GridComponent, TooltipComponent, LegendComponent } from 'echarts/components'
import { CanvasRenderer } from 'echarts/renderers'
import { movieManageApi } from '../../api/admin'

echarts.use([BarChart, GridComponent, TooltipComponent, LegendComponent, CanvasRenderer])

const GENRE_OPTIONS = [
  'Action', 'Adventure', 'Animation', 'Children', 'Comedy', 'Crime',
  'Documentary', 'Drama', 'Fantasy', 'Film-Noir', 'Horror', 'IMAX',
  'Musical', 'Mystery', 'Romance', 'Sci-Fi', 'Thriller', 'War', 'Western',
]

function MovieManagement() {
  const [movies, setMovies] = useState([])
  const [genreStats, setGenreStats] = useState([])
  const [loading, setLoading] = useState(true)
  const [modalOpen, setModalOpen] = useState(false)
  const [editingMovie, setEditingMovie] = useState(null)
  const [searchText, setSearchText] = useState('')
  const [form] = Form.useForm()

  const fetchData = useCallback(async () => {
    setLoading(true)
    try {
      const [list, stats] = await Promise.all([
        movieManageApi.getList().catch(() => []),
        movieManageApi.getGenreStats().catch(() => []),
      ])
      setMovies(Array.isArray(list) ? list : (list?.data || []))
      setGenreStats(Array.isArray(stats) ? stats : (stats?.data || []))
    } catch (e) {
      message.error('加载数据失败')
    } finally {
      setLoading(false)
    }
  }, [])

  useEffect(() => { fetchData() }, [fetchData])

  const handleSave = async () => {
    try {
      const values = await form.validateFields()
      if (editingMovie) {
        await movieManageApi.update({ ...values, movieId: editingMovie.movieId })
        message.success('电影更新成功')
      } else {
        await movieManageApi.add(values)
        message.success('电影添加成功')
      }
      setModalOpen(false)
      setEditingMovie(null)
      form.resetFields()
      fetchData()
    } catch (e) {
      if (e.errorFields) return
      message.error('操作失败: ' + e.message)
    }
  }

  const handleDelete = async (id) => {
    try {
      await movieManageApi.delete(id)
      message.success('删除成功')
      fetchData()
    } catch (e) {
      message.error('删除失败: ' + e.message)
    }
  }

  const openEditModal = (record) => {
    setEditingMovie(record)
    form.setFieldsValue({
      title: record.title,
      genres: record.genres,
      releaseYear: record.releaseYear,
      averageRating: record.averageRating,
      ratingCount: record.ratingCount,
    })
    setModalOpen(true)
  }

  const filteredMovies = movies.filter(m =>
    !searchText || m.title?.toLowerCase().includes(searchText.toLowerCase())
  )

  const genreChartOption = {
    tooltip: { trigger: 'axis' },
    grid: { left: 60, right: 30, top: 20, bottom: 80 },
    xAxis: {
      type: 'category',
      data: genreStats.map(g => g.genre || g.genres || g.name || ''),
      axisLabel: { rotate: 45, fontSize: 11 },
    },
    yAxis: { type: 'value' },
    series: [{
      type: 'bar',
      data: genreStats.map(g => g.count || g.movieCount || 0),
      itemStyle: { color: '#3B82F6', borderRadius: [6, 6, 0, 0] },
    }],
  }

  const columns = [
    { title: 'ID', dataIndex: 'movieId', key: 'movieId', width: 70 },
    { title: '电影名称', dataIndex: 'title', key: 'title', ellipsis: true,
      filterDropdown: () => (
        <div style={{ padding: 8 }}>
          <Input.Search placeholder="搜索电影..." onSearch={(v) => setSearchText(v)} onChange={(e) => setSearchText(e.target.value)}
            style={{ width: 200 }} />
        </div>
      ),
      filterIcon: <SearchOutlined />,
    },
    { title: '类型', dataIndex: 'genres', key: 'genres', width: 180, ellipsis: true,
      render: v => v ? v.split('|').slice(0, 3).map(g => <Tag key={g} color="blue" style={{ marginBottom: 2 }}>{g}</Tag>) : '-',
    },
    { title: '年份', dataIndex: 'releaseYear', key: 'releaseYear', width: 70, sorter: (a, b) => (a.releaseYear || 0) - (b.releaseYear || 0) },
    { title: '平均评分', dataIndex: 'averageRating', key: 'averageRating', width: 90,
      render: v => v != null ? v.toFixed(1) : '-',
      sorter: (a, b) => (a.averageRating || 0) - (b.averageRating || 0),
    },
    { title: '评分数', dataIndex: 'ratingCount', key: 'ratingCount', width: 80, sorter: (a, b) => (a.ratingCount || 0) - (b.ratingCount || 0) },
    { title: '推荐分', dataIndex: 'recommendScore', key: 'recommendScore', width: 80,
      render: v => v != null ? v.toFixed(2) : '-',
    },
    {
      title: '操作', key: 'actions', width: 140, fixed: 'right',
      render: (_, r) => (
        <Space>
          <Button type="link" size="small" icon={<EditOutlined />} onClick={() => openEditModal(r)}>编辑</Button>
          <Popconfirm title="确定删除此电影?" onConfirm={() => handleDelete(r.movieId)}>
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
        <h3 style={{ margin: 0 }}>电影管理</h3>
        <Space>
          <Button type="primary" icon={<PlusOutlined />} onClick={() => { setEditingMovie(null); form.resetFields(); setModalOpen(true) }}>
            添加电影
          </Button>
          <Button icon={<ReloadOutlined />} onClick={fetchData}>刷新</Button>
        </Space>
      </div>

      <Row gutter={[16, 16]} style={{ marginBottom: 20 }}>
        <Col xs={24} md={16}>
          <Card title="电影列表">
            <Table columns={columns} dataSource={filteredMovies} rowKey="movieId" size="small"
              scroll={{ x: 900 }} pagination={{ pageSize: 15, showSizeChanger: true, showTotal: t => `共 ${t} 部` }} />
          </Card>
        </Col>
        <Col xs={24} md={8}>
          <Card title="类型分布">
            {genreStats.length > 0 ? (
              <ReactEChartsCore echarts={echarts} option={genreChartOption} style={{ height: 350 }} />
            ) : (
              <div style={{ textAlign: 'center', padding: 40, color: '#999' }}>暂无类型数据</div>
            )}
          </Card>
        </Col>
      </Row>

      <Modal
        title={editingMovie ? '编辑电影' : '添加电影'}
        open={modalOpen}
        onOk={handleSave}
        onCancel={() => { setModalOpen(false); setEditingMovie(null); form.resetFields() }}
        destroyOnClose
        width={500}
      >
        <Form form={form} layout="vertical">
          <Form.Item name="title" label="电影名称" rules={[{ required: true, message: '请输入电影名称' }]}>
            <Input placeholder="请输入电影名称" />
          </Form.Item>
          <Form.Item name="genres" label="类型" rules={[{ required: true, message: '请选择类型' }]}>
            <Select mode="multiple" placeholder="选择电影类型" options={GENRE_OPTIONS.map(g => ({ label: g, value: g }))} />
          </Form.Item>
          <Row gutter={16}>
            <Col span={12}>
              <Form.Item name="releaseYear" label="上映年份">
                <InputNumber style={{ width: '100%' }} min={1900} max={2030} placeholder="年份" />
              </Form.Item>
            </Col>
            <Col span={12}>
              <Form.Item name="averageRating" label="平均评分">
                <InputNumber style={{ width: '100%' }} min={0} max={5} step={0.1} placeholder="0-5" />
              </Form.Item>
            </Col>
          </Row>
          <Form.Item name="ratingCount" label="评分数量">
            <InputNumber style={{ width: '100%' }} min={0} placeholder="评分数" />
          </Form.Item>
        </Form>
      </Modal>
    </div>
  )
}

export default MovieManagement
