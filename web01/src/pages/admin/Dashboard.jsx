import { useState, useEffect } from 'react'
import { Row, Col, Card, Statistic, Table, Spin, message, Typography } from 'antd'
import {
  UserOutlined, VideoCameraOutlined, StarOutlined,
  ThunderboltOutlined, RiseOutlined, ClockCircleOutlined
} from '@ant-design/icons'
import ReactEChartsCore from 'echarts-for-react/lib/core'
import * as echarts from 'echarts/core'
import { LineChart, BarChart } from 'echarts/charts'
import { GridComponent, TooltipComponent, LegendComponent } from 'echarts/components'
import { CanvasRenderer } from 'echarts/renderers'
import { dashboardApi } from '../../api/admin'

echarts.use([LineChart, BarChart, GridComponent, TooltipComponent, LegendComponent, CanvasRenderer])

const { Title } = Typography

function Dashboard() {
  const [stats, setStats] = useState(null)
  const [trend, setTrend] = useState([])
  const [activity, setActivity] = useState([])
  const [logs, setLogs] = useState([])
  const [loading, setLoading] = useState(true)

  useEffect(() => {
    const fetchData = async () => {
      try {
        const [s, t, a, l] = await Promise.all([
          dashboardApi.getStats().catch(() => null),
          dashboardApi.getRecommendTrend().catch(() => null),
          dashboardApi.getUserActivity().catch(() => null),
          dashboardApi.getSystemLogs().catch(() => null),
        ])
        setStats(s)
        setTrend(Array.isArray(t?.data) ? t.data : (Array.isArray(t) ? t : []))
        setActivity(Array.isArray(a?.data) ? a.data : (Array.isArray(a) ? a : []))
        setLogs(Array.isArray(l?.data) ? l.data : (Array.isArray(l) ? l : []))
      } catch (e) {
        message.error('加载仪表盘数据失败')
      } finally {
        setLoading(false)
      }
    }
    fetchData()
  }, [])

  if (loading) return <div style={{ textAlign: 'center', padding: 60 }}><Spin size="large" /></div>

  const trendOption = {
    tooltip: { trigger: 'axis' },
    legend: { data: ['推荐数', '点击数'], bottom: 0 },
    grid: { left: 40, right: 20, top: 20, bottom: 40 },
    xAxis: { type: 'category', data: trend.map(t => t.date) },
    yAxis: { type: 'value' },
    series: [
      { name: '推荐数', type: 'line', data: trend.map(t => t.count || 0), smooth: true, itemStyle: { color: '#3B82F6' } },
      { name: '点击数', type: 'line', data: trend.map(t => t.clickCount || 0), smooth: true, itemStyle: { color: '#10B981' } },
    ],
  }

  const activityOption = {
    tooltip: { trigger: 'axis' },
    grid: { left: 40, right: 20, top: 20, bottom: 30 },
    xAxis: { type: 'category', data: activity.map(a => a.period) },
    yAxis: { type: 'value' },
    series: [{ type: 'bar', data: activity.map(a => a.count || 0), itemStyle: { color: '#8B5CF6', borderRadius: [6, 6, 0, 0] } }],
  }

  const logColumns = [
    { title: '时间', dataIndex: 'time', key: 'time', width: 160 },
    { title: '级别', dataIndex: 'level', key: 'level', width: 70, render: v => <span style={{ color: v === 'ERROR' ? '#f5222d' : '#52c41a' }}>{v}</span> },
    { title: '模块', dataIndex: 'module', key: 'module', width: 100 },
    { title: '内容', dataIndex: 'message', key: 'message', ellipsis: true },
  ]

  return (
    <div>
      <Title level={4} style={{ marginBottom: 24 }}>系统仪表盘</Title>

      <Row gutter={[16, 16]} style={{ marginBottom: 24 }}>
        <Col xs={12} sm={8} md={4}>
          <Card><Statistic title="用户数" value={stats?.userCount || 0} prefix={<UserOutlined />} /></Card>
        </Col>
        <Col xs={12} sm={8} md={4}>
          <Card><Statistic title="电影数" value={stats?.movieCount || 0} prefix={<VideoCameraOutlined />} /></Card>
        </Col>
        <Col xs={12} sm={8} md={4}>
          <Card><Statistic title="评分数" value={stats?.ratingCount || 0} prefix={<StarOutlined />} /></Card>
        </Col>
        <Col xs={12} sm={8} md={4}>
          <Card><Statistic title="推荐总数" value={stats?.recommendCount || 0} prefix={<ThunderboltOutlined />} /></Card>
        </Col>
        <Col xs={12} sm={8} md={4}>
          <Card><Statistic title="今日推荐" value={stats?.todayRecommendCount || 0} prefix={<RiseOutlined />} valueStyle={{ color: '#3B82F6' }} /></Card>
        </Col>
        <Col xs={12} sm={8} md={4}>
          <Card><Statistic title="周推荐" value={stats?.weekRecommendCount || 0} prefix={<ClockCircleOutlined />} valueStyle={{ color: '#10B981' }} /></Card>
        </Col>
      </Row>

      <Row gutter={[16, 16]} style={{ marginBottom: 24 }}>
        <Col xs={24} md={12}>
          <Card title="近7天推荐趋势">
            {trend.length > 0 ? (
              <ReactEChartsCore echarts={echarts} option={trendOption} style={{ height: 300 }} />
            ) : (
              <div style={{ textAlign: 'center', padding: 40, color: '#999' }}>暂无趋势数据</div>
            )}
          </Card>
        </Col>
        <Col xs={24} md={12}>
          <Card title="今日用户活跃度">
            {activity.length > 0 ? (
              <ReactEChartsCore echarts={echarts} option={activityOption} style={{ height: 300 }} />
            ) : (
              <div style={{ textAlign: 'center', padding: 40, color: '#999' }}>暂无活跃数据</div>
            )}
          </Card>
        </Col>
      </Row>

      <Card title="系统推荐日志" style={{ marginBottom: 24 }}>
        <Table
          columns={logColumns}
          dataSource={logs.slice(0, 20)}
          rowKey={(r, i) => i}
          size="small"
          pagination={false}
          locale={{ emptyText: '暂无日志' }}
        />
      </Card>

      <Row gutter={[16, 16]}>
        <Col xs={24} sm={8}>
          <Card><Statistic title="系统CPU使用率" value={stats?.systemCpuUsage || 0} suffix="%" precision={1} /></Card>
        </Col>
        <Col xs={24} sm={8}>
          <Card><Statistic title="内存已用" value={stats?.systemMemoryUsed ? (stats.systemMemoryUsed / 1024 / 1024).toFixed(0) : 0} suffix="MB" /></Card>
        </Col>
        <Col xs={24} sm={8}>
          <Card><Statistic title="平均评分" value={stats?.averageRating || 0} precision={2} prefix={<StarOutlined />} /></Card>
        </Col>
      </Row>
    </div>
  )
}

export default Dashboard
