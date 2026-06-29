import { useState, useEffect, useCallback } from 'react'
import { Card, Row, Col, Table, Button, Modal, Form, InputNumber, Select, Input, message, Spin, Tag, Tabs, Statistic, Descriptions, Popconfirm } from 'antd'
import { PlusOutlined, ReloadOutlined, ExperimentOutlined, EditOutlined, DeleteOutlined, SettingOutlined } from '@ant-design/icons'
import ReactEChartsCore from 'echarts-for-react/lib/core'
import * as echarts from 'echarts/core'
import { BarChart, LineChart } from 'echarts/charts'
import { GridComponent, TooltipComponent, LegendComponent } from 'echarts/components'
import { CanvasRenderer } from 'echarts/renderers'
import { algorithmApi } from '../../api/admin'

echarts.use([BarChart, LineChart, GridComponent, TooltipComponent, LegendComponent, CanvasRenderer])

function AlgorithmEval() {
  const [configs, setConfigs] = useState([])
  const [evaluations, setEvaluations] = useState([])
  const [comparison, setComparison] = useState([])
  const [alpha, setAlpha] = useState(null)
  const [loading, setLoading] = useState(true)
  const [evalLoading, setEvalLoading] = useState(false)
  const [configModalOpen, setConfigModalOpen] = useState(false)
  const [editingConfig, setEditingConfig] = useState(null)
  const [configForm] = Form.useForm()

  const fetchData = useCallback(async () => {
    setLoading(true)
    try {
      const [cfgs, evals, comp, a] = await Promise.all([
        algorithmApi.getAllConfigs().catch(() => []),
        algorithmApi.getRecentEvaluations(20).catch(() => []),
        algorithmApi.getComparison().catch(() => []),
        algorithmApi.getAlpha('default').catch(() => ({ alpha: 0.5 })),
      ])
      setConfigs(Array.isArray(cfgs) ? cfgs : (cfgs?.data || []))
      setEvaluations(Array.isArray(evals) ? evals : (evals?.data || []))
      setComparison(Array.isArray(comp) ? comp : (comp?.data || []))
      setAlpha(a?.alpha ?? 0.5)
    } catch (e) {
      message.error('加载数据失败')
    } finally {
      setLoading(false)
    }
  }, [])

  useEffect(() => { fetchData() }, [fetchData])

  const handleEvaluate = async (type) => {
    setEvalLoading(true)
    try {
      await algorithmApi.evaluateAlgorithm(type)
      message.success(`${type} 评估完成`)
      fetchData()
    } catch (e) {
      message.error('评估失败: ' + e.message)
    } finally {
      setEvalLoading(false)
    }
  }

  const handleEvaluateAll = async () => {
    setEvalLoading(true)
    try {
      await algorithmApi.evaluateAll()
      message.success('全量评估完成')
      fetchData()
    } catch (e) {
      message.error('评估失败: ' + e.message)
    } finally {
      setEvalLoading(false)
    }
  }

  const handleSaveConfig = async () => {
    try {
      const values = await configForm.validateFields()
      if (editingConfig) {
        await algorithmApi.updateConfig(editingConfig.id, values)
        message.success('配置更新成功')
      } else {
        await algorithmApi.createConfig(values)
        message.success('配置创建成功')
      }
      setConfigModalOpen(false)
      setEditingConfig(null)
      configForm.resetFields()
      fetchData()
    } catch (e) {
      if (e.errorFields) return
      message.error('操作失败: ' + e.message)
    }
  }

  const handleDeleteConfig = async (id) => {
    try {
      await algorithmApi.deleteConfig(id)
      message.success('配置删除成功')
      fetchData()
    } catch (e) {
      message.error('删除失败: ' + e.message)
    }
  }

  const openEditModal = (record) => {
    setEditingConfig(record)
    configForm.setFieldsValue({
      configName: record.configName,
      configType: record.configType,
      configValue: record.configValue,
      userGroup: record.userGroup,
      description: record.description,
    })
    setConfigModalOpen(true)
  }

  const comparisonOption = {
    tooltip: { trigger: 'axis' },
    legend: { bottom: 0 },
    grid: { left: 50, right: 30, top: 30, bottom: 50 },
    xAxis: { type: 'category', data: comparison.map(c => c.algorithmType || c.name || ''), axisLabel: { rotate: 20 } },
    yAxis: { type: 'value', max: 1 },
    series: [
      { name: '精确率', type: 'bar', data: comparison.map(c => c.precision || 0), itemStyle: { color: '#3B82F6' } },
      { name: '召回率', type: 'bar', data: comparison.map(c => c.recall || 0), itemStyle: { color: '#10B981' } },
      { name: '覆盖率', type: 'bar', data: comparison.map(c => c.coverage || 0), itemStyle: { color: '#F59E0B' } },
      { name: '新颖度', type: 'bar', data: comparison.map(c => c.novelty || 0), itemStyle: { color: '#8B5CF6' } },
    ],
  }

  const configColumns = [
    { title: 'ID', dataIndex: 'id', key: 'id', width: 60 },
    { title: '配置名', dataIndex: 'configName', key: 'configName' },
    { title: '类型', dataIndex: 'configType', key: 'configType', render: v => <Tag color="blue">{v}</Tag> },
    { title: '值', dataIndex: 'configValue', key: 'configValue' },
    { title: '用户组', dataIndex: 'userGroup', key: 'userGroup', render: v => v || 'default' },
    { title: '描述', dataIndex: 'description', key: 'description', ellipsis: true },
    {
      title: '操作', key: 'actions', width: 140,
      render: (_, r) => (
        <>
          <Button type="link" size="small" icon={<EditOutlined />} onClick={() => openEditModal(r)}>编辑</Button>
          <Popconfirm title="确定删除?" onConfirm={() => handleDeleteConfig(r.id)}>
            <Button type="link" size="small" danger icon={<DeleteOutlined />}>删除</Button>
          </Popconfirm>
        </>
      ),
    },
  ]

  const evalColumns = [
    { title: '算法', dataIndex: 'algorithmType', key: 'algorithmType', render: v => <Tag color="purple">{v}</Tag> },
    { title: '时间周期', dataIndex: 'timePeriod', key: 'timePeriod' },
    { title: '测试用户', dataIndex: 'testUserCount', key: 'testUserCount' },
    { title: '精确率', dataIndex: 'precision', key: 'precision', render: v => v != null ? (v * 100).toFixed(1) + '%' : '-' },
    { title: '召回率', dataIndex: 'recall', key: 'recall', render: v => v != null ? (v * 100).toFixed(1) + '%' : '-' },
    { title: '覆盖率', dataIndex: 'coverage', key: 'coverage', render: v => v != null ? (v * 100).toFixed(1) + '%' : '-' },
    { title: '新颖度', dataIndex: 'novelty', key: 'novelty', render: v => v != null ? (v * 100).toFixed(1) + '%' : '-' },
    { title: '推荐总数', dataIndex: 'totalRecommendations', key: 'totalRecommendations' },
    { title: '评估时间', dataIndex: 'createTime', key: 'createTime' },
  ]

  if (loading) return <div style={{ textAlign: 'center', padding: 60 }}><Spin size="large" /></div>

  return (
    <div>
      <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 20 }}>
        <h3 style={{ margin: 0 }}>算法评估管理</h3>
        <div style={{ display: 'flex', gap: 8 }}>
          <Button icon={<SettingOutlined />} onClick={() => { setEditingConfig(null); configForm.resetFields(); setConfigModalOpen(true) }}>
            新增配置
          </Button>
          <Button icon={<ExperimentOutlined />} loading={evalLoading} onClick={handleEvaluateAll}>
            全量评估
          </Button>
          <Button icon={<ReloadOutlined />} onClick={fetchData}>刷新</Button>
        </div>
      </div>

      <Row gutter={[16, 16]} style={{ marginBottom: 20 }}>
        <Col xs={12} sm={6}><Card><Statistic title="α 混合权重" value={alpha} precision={3} /></Card></Col>
        <Col xs={12} sm={6}><Card><Statistic title="配置数" value={configs.length} /></Card></Col>
        <Col xs={12} sm={6}><Card><Statistic title="评估记录" value={evaluations.length} /></Card></Col>
        <Col xs={12} sm={6}>
          <Card>
            <div style={{ display: 'flex', flexDirection: 'column', gap: 4 }}>
              <Button size="small" onClick={() => handleEvaluate('hybrid')} loading={evalLoading}>评估混合推荐</Button>
              <Button size="small" onClick={() => handleEvaluate('collaborative')} loading={evalLoading}>评估协同过滤</Button>
              <Button size="small" onClick={() => handleEvaluate('content')} loading={evalLoading}>评估内容推荐</Button>
            </div>
          </Card>
        </Col>
      </Row>

      <Tabs defaultActiveKey="comparison" items={[
        {
          key: 'comparison', label: '算法对比',
          children: (
            <Card>
              {comparison.length > 0 ? (
                <ReactEChartsCore echarts={echarts} option={comparisonOption} style={{ height: 400 }} />
              ) : (
                <div style={{ textAlign: 'center', padding: 60, color: '#999' }}>暂无对比数据，请先执行评估</div>
              )}
            </Card>
          ),
        },
        {
          key: 'evaluations', label: '评估记录',
          children: (
            <Table columns={evalColumns} dataSource={evaluations} rowKey="id" size="small"
              pagination={{ pageSize: 10 }} locale={{ emptyText: '暂无评估记录' }} />
          ),
        },
        {
          key: 'configs', label: '算法配置',
          children: (
            <Table columns={configColumns} dataSource={configs} rowKey="id" size="small"
              pagination={{ pageSize: 10 }} locale={{ emptyText: '暂无配置' }} />
          ),
        },
      ]} />

      <Modal
        title={editingConfig ? '编辑配置' : '新增配置'}
        open={configModalOpen}
        onOk={handleSaveConfig}
        onCancel={() => { setConfigModalOpen(false); setEditingConfig(null); configForm.resetFields() }}
        destroyOnClose
      >
        <Form form={configForm} layout="vertical">
          <Form.Item name="configName" label="配置名称" rules={[{ required: true, message: '请输入' }]}>
            <Input placeholder="如: alpha" />
          </Form.Item>
          <Form.Item name="configType" label="配置类型" rules={[{ required: true, message: '请选择' }]}>
            <Select options={[
              { label: 'alpha', value: 'alpha' },
              { label: 'recommendation', value: 'recommendation' },
              { label: 'evaluation', value: 'evaluation' },
              { label: 'system', value: 'system' },
            ]} />
          </Form.Item>
          <Form.Item name="configValue" label="配置值" rules={[{ required: true, message: '请输入' }]}>
            <InputNumber style={{ width: '100%' }} step={0.01} min={0} max={100} />
          </Form.Item>
          <Form.Item name="userGroup" label="用户组" initialValue="default">
            <Input placeholder="default" />
          </Form.Item>
          <Form.Item name="description" label="描述">
            <Input.TextArea rows={2} />
          </Form.Item>
        </Form>
      </Modal>
    </div>
  )
}

export default AlgorithmEval
