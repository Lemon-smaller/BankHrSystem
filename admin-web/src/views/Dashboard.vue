<template>
  <div class="dashboard-shell">
    <section class="stream-hero stream-hero-compact">
      <div class="stream-hero-main">
        <div class="stream-kicker">Executive Monitoring Center</div>
        <h2>经营监测中心</h2>
        <p>面向管理视角汇总经营动态、组织状态与风险信号，重点呈现当前窗口的经营活动变化。</p>

        <div class="stream-status-row">
          <span class="stream-badge">
            <span class="stream-dot"></span>
            {{ effectiveStatus }}
          </span>
          <span class="stream-meta">{{ effectiveWindowLabel }}</span>
          <span class="stream-meta">当前时间 {{ currentTime }}</span>
          <span class="stream-meta">最近事件 {{ formatTime(effectiveLastEventTime) }}</span>
        </div>

        <div class="stream-metric-grid stream-metric-grid-compact">
          <div class="stream-metric">
            <span>事件量</span>
            <strong>{{ effectiveTotalEvents }}</strong>
          </div>
          <div class="stream-metric">
            <span>销售额</span>
            <strong>{{ money(effectiveTotalSales) }}</strong>
          </div>
          <div class="stream-metric">
            <span>平均 KPI</span>
            <strong>{{ number(effectiveAverageKpi) }}</strong>
          </div>
          <div class="stream-metric">
            <span>风险事件</span>
            <strong>{{ effectiveRiskEvents }}</strong>
          </div>
        </div>
      </div>
    </section>

    <div class="stream-grid stream-grid-wide">
      <ChartCard title="经营脉冲" :option="livePulseOption" />

      <section class="panel live-feed-panel">
        <div class="panel-title">
          <h2>最新经营事件</h2>
          <span class="feed-caption">websocket stream</span>
        </div>
        <transition-group name="feed-slide" tag="div" class="live-feed-list">
          <div
            v-for="item in effectiveLatestEvents"
            :key="`${item.employeeName}-${item.eventTime}`"
            class="live-feed-item"
          >
            <div>
              <strong>{{ item.employeeName }}</strong>
              <p>{{ item.department }}</p>
            </div>
            <div class="live-feed-values">
              <span>{{ money(item.salesAmount) }}</span>
              <small>KPI {{ item.kpiScore }}</small>
            </div>
          </div>
        </transition-group>
        <div v-if="!effectiveLatestEvents.length" class="live-feed-empty">等待实时事件进入页面</div>
      </section>
    </div>

    <div class="grid metric-grid">
      <div class="metric-card">
        <p>员工总数</p>
        <strong>{{ overview.employeeTotal || 0 }}</strong>
      </div>
      <div class="metric-card">
        <p>在职员工</p>
        <strong>{{ overview.activeEmployeeTotal || 0 }}</strong>
      </div>
      <div class="metric-card">
        <p>今日签到</p>
        <strong>{{ overview.todayAttendanceTotal || 0 }}</strong>
      </div>
      <div class="metric-card">
        <p>待审批请假</p>
        <strong>{{ overview.pendingLeaveTotal || 0 }}</strong>
      </div>
      <div class="metric-card">
        <p>未处理预警</p>
        <strong>{{ overview.alertTotal || 0 }}</strong>
      </div>
    </div>

    <div class="grid chart-grid">
      <ChartCard title="部门人数分布" :option="departmentOption" />
      <ChartCard title="本月考勤状态" :option="attendanceOption" />
      <ChartCard title="近六月平均绩效" :option="performanceOption" />
      <ChartCard title="员工协作图谱" :option="graphOption">
        <template #actions>
          <el-tooltip content="刷新协作图谱" placement="top">
            <el-button class="icon-glass-button" :icon="Refresh" circle @click="loadGraph" />
          </el-tooltip>
        </template>
      </ChartCard>
    </div>

    <section class="panel">
      <div class="panel-title">
        <h2>实时预警</h2>
        <el-button type="primary" :icon="Cpu" @click="runAnalysis">运行分析</el-button>
      </div>
      <el-table :data="overview.recentAlerts || []" stripe>
        <el-table-column prop="employeeId" label="员工号" width="110" />
        <el-table-column prop="type" label="类型" width="120" />
        <el-table-column prop="level" label="等级" width="90" />
        <el-table-column prop="description" label="描述" min-width="220" />
        <el-table-column prop="createTime" label="时间" width="180" />
      </el-table>
    </section>
  </div>
</template>

<script setup>
import { computed, onBeforeUnmount, onMounted, ref } from 'vue'
import { Cpu, Refresh } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import ChartCard from '../components/ChartCard.vue'
import { dashboardApi } from '../api'

const LIVE_SNAPSHOT_STORAGE_KEY = 'bank_hr_live_snapshot'
const LIVE_EVENTS_STORAGE_KEY = 'bank_hr_live_events'
const LIVE_EVENT_COUNTER_STORAGE_KEY = 'bank_hr_live_event_counter'
const MAX_RAW_EVENTS = 100
const MAX_TREND_POINTS = 12
const MAX_LATEST_EVENTS = 5

const overview = ref({})
const live = ref({})
const graph = ref({ nodes: [], links: [] })
const rawEvents = ref([])
const eventCounter = ref(0)
const currentTime = ref('')
const chartColors = ['#1f7aff', '#00c2ff', '#12d18e', '#ffb21a', '#ff6b6b', '#6f8dff']
let timeTimer = null

function updateCurrentTime() {
  const now = new Date()
  currentTime.value = now.toLocaleString('zh-CN', {
    hour12: false,
    year: 'numeric',
    month: '2-digit',
    day: '2-digit',
    hour: '2-digit',
    minute: '2-digit',
    second: '2-digit'
  })
}

function number(value) {
  return Number(value || 0).toFixed(1)
}

function money(value) {
  return `CNY ${Number(value || 0).toLocaleString('zh-CN', { maximumFractionDigits: 0 })}`
}

function saveLiveState() {
  localStorage.setItem(LIVE_SNAPSHOT_STORAGE_KEY, JSON.stringify(live.value || {}))
  localStorage.setItem(LIVE_EVENTS_STORAGE_KEY, JSON.stringify(rawEvents.value || []))
  localStorage.setItem(LIVE_EVENT_COUNTER_STORAGE_KEY, String(eventCounter.value || 0))
}

function restoreLiveState() {
  try {
    const cachedLive = JSON.parse(localStorage.getItem(LIVE_SNAPSHOT_STORAGE_KEY) || '{}')
    const cachedEvents = JSON.parse(localStorage.getItem(LIVE_EVENTS_STORAGE_KEY) || '[]')
    if (cachedLive && typeof cachedLive === 'object') {
      live.value = cachedLive
    }
    if (Array.isArray(cachedEvents)) {
      rawEvents.value = cachedEvents
    }
    const cachedCounter = Number(localStorage.getItem(LIVE_EVENT_COUNTER_STORAGE_KEY) || 0)
    eventCounter.value = Number.isFinite(cachedCounter) ? cachedCounter : 0
  } catch (error) {
    localStorage.removeItem(LIVE_SNAPSHOT_STORAGE_KEY)
    localStorage.removeItem(LIVE_EVENTS_STORAGE_KEY)
    localStorage.removeItem(LIVE_EVENT_COUNTER_STORAGE_KEY)
  }
}

function formatTime(value) {
  if (!value) return '--'
  const text = String(value)
  if (text.includes('T')) return text.split('T')[1].slice(0, 8)
  if (text.includes(' ')) return text.split(' ')[1].slice(0, 8)
  return text.slice(-8)
}

const fallbackStats = computed(() => {
  const events = rawEvents.value
  const totalEvents = events.length
  const totalSales = events.reduce((sum, item) => sum + Number(item.salesAmount || 0), 0)
  const totalKpi = events.reduce((sum, item) => sum + Number(item.kpiScore || 0), 0)
  const riskEvents = events.filter((item) => Number(item.complaintCount || 0) > 0).length
  const trend = events
    .slice(0, MAX_TREND_POINTS)
    .reverse()
    .map((item) => ({
      label: formatTime(item.eventTime),
      sales: Number(item.salesAmount || 0),
      avgKpi: Number(item.kpiScore || 0)
    }))
  return {
    totalEvents,
    totalSales,
    averageKpi: totalEvents ? totalKpi / totalEvents : 0,
    riskEvents,
    trend,
    latestEvents: events.slice(0, MAX_LATEST_EVENTS),
    lastEventTime: events[0]?.eventTime || null
  }
})

const effectiveTotalEvents = computed(() => Math.max(
  Number(live.value.totalEvents || 0),
  Number(eventCounter.value || 0),
  Number(fallbackStats.value.totalEvents || 0)
))
const effectiveTotalSales = computed(() => Number(live.value.totalSales || fallbackStats.value.totalSales || 0))
const effectiveAverageKpi = computed(() => Number(live.value.averageKpi || fallbackStats.value.averageKpi || 0))
const effectiveRiskEvents = computed(() => Number(live.value.riskEvents || fallbackStats.value.riskEvents || 0))
const effectiveLatestEvents = computed(() => {
  if (fallbackStats.value.latestEvents.length) return fallbackStats.value.latestEvents
  const list = live.value.latestEvents
  if (Array.isArray(list) && list.length) return list.slice(0, MAX_LATEST_EVENTS)
  return []
})
const effectiveLastEventTime = computed(() => live.value.lastEventTime || fallbackStats.value.lastEventTime)
const effectiveStatus = computed(() => {
  if (rawEvents.value.length) return 'streaming'
  return live.value.status || 'waiting'
})
const effectiveWindowLabel = computed(() => live.value.windowLabel || `最近${MAX_RAW_EVENTS}条事件`)

const departmentOption = computed(() => {
  const rows = overview.value.departmentDistribution || []
  const total = rows.reduce((sum, item) => sum + Number(item.value || 0), 0)
  return {
    color: chartColors,
    tooltip: {
      trigger: 'item',
      formatter: '{b}<br/>{c} 人，占比 {d}%'
    },
    legend: {
      type: 'scroll',
      orient: 'vertical',
      right: 4,
      top: 24,
      bottom: 20,
      itemWidth: 10,
      itemHeight: 10,
      icon: 'circle',
      textStyle: {
        color: '#42648a',
        width: 76,
        overflow: 'truncate'
      }
    },
    graphic: [
      {
        type: 'text',
        left: '30%',
        top: '43%',
        style: {
          text: `${total}\n总人数`,
          textAlign: 'center',
          fill: '#071b3a',
          fontSize: 20,
          fontWeight: 700,
          lineHeight: 28
        }
      }
    ],
    series: [{
      name: '部门人数',
      type: 'pie',
      center: ['34%', '52%'],
      radius: ['48%', '72%'],
      minAngle: 8,
      avoidLabelOverlap: true,
      data: rows,
      label: { show: false },
      labelLine: { show: false },
      emphasis: {
        scaleSize: 6,
        label: {
          show: true,
          formatter: '{b}\n{c}人',
          fontSize: 12,
          color: '#071b3a',
          fontWeight: 600
        }
      },
      itemStyle: {
        borderColor: 'rgba(255,255,255,0.9)',
        borderWidth: 2
      }
    }]
  }
})

const attendanceOption = computed(() => ({
  color: ['#1f7aff'],
  tooltip: {},
  xAxis: { type: 'category', data: (overview.value.attendanceChart || []).map((item) => item.name) },
  yAxis: { type: 'value' },
  series: [{
    type: 'bar',
    data: (overview.value.attendanceChart || []).map((item) => item.value),
    barWidth: 28,
    itemStyle: { borderRadius: [6, 6, 0, 0] }
  }]
}))

const performanceOption = computed(() => ({
  color: ['#00a676'],
  tooltip: { trigger: 'axis' },
  xAxis: { type: 'category', data: (overview.value.performanceChart || []).map((item) => item.name) },
  yAxis: { type: 'value', min: 0, max: 100 },
  series: [{
    type: 'line',
    smooth: true,
    symbolSize: 8,
    data: (overview.value.performanceChart || []).map((item) => item.value),
    lineStyle: { width: 3 },
    areaStyle: { color: 'rgba(0,166,118,0.14)' }
  }]
}))

const livePulseOption = computed(() => {
  const trend = Array.isArray(live.value.trend) && live.value.trend.length
    ? live.value.trend.slice(-MAX_TREND_POINTS)
    : fallbackStats.value.trend
  return {
    color: ['#67d7ff', '#12d18e'],
    tooltip: { trigger: 'axis' },
    legend: { data: ['Sales', 'KPI'] },
    xAxis: { type: 'category', data: trend.map((item) => item.label) },
    yAxis: [
      { type: 'value', name: 'Sales' },
      { type: 'value', name: 'KPI', min: 0, max: 100 }
    ],
    series: [
      {
        name: 'Sales',
        type: 'line',
        smooth: true,
        symbolSize: 7,
        data: trend.map((item) => item.sales),
        lineStyle: { width: 3 },
        areaStyle: { color: 'rgba(103,215,255,0.18)' }
      },
      {
        name: 'KPI',
        type: 'bar',
        yAxisIndex: 1,
        barWidth: 18,
        data: trend.map((item) => item.avgKpi),
        itemStyle: { borderRadius: [6, 6, 0, 0], color: 'rgba(18,209,142,0.72)' }
      }
    ]
  }
})

const graphOption = computed(() => ({
  color: chartColors,
  tooltip: {
    formatter: (params) => {
      if (params.dataType === 'node') {
        return `员工：${params.data.name}<br/>工号：${params.data.id}<br/>部门：${params.data.category || '未分配'}`
      }
      return `${params.data.source} -> ${params.data.target}<br/>协作强度：${params.data.value || 1}`
    }
  },
  series: [{
    type: 'graph',
    layout: 'force',
    roam: true,
    data: graph.value.nodes,
    links: graph.value.links,
    force: {
      repulsion: 350,
      edgeLength: [80, 150],
      gravity: 0.1
    },
    label: {
      show: true,
      position: 'right',
      fontSize: 12,
      color: '#22314d',
      fontWeight: 500
    },
    edgeSymbol: ['none', 'circle'],
    edgeSymbolSize: 6,
    lineStyle: {
      color: 'source',
      width: 1.5,
      curveness: 0.1,
      opacity: 0.6
    },
    itemStyle: {
      borderColor: '#fff',
      borderWidth: 2,
      shadowBlur: 10,
      shadowColor: 'rgba(31, 122, 255, 0.18)'
    }
  }]
}))

async function loadOverview() {
  overview.value = await dashboardApi.overview()
}

async function loadLive() {
  live.value = await dashboardApi.livePerformance()
  eventCounter.value = Math.max(eventCounter.value, Number(live.value.totalEvents || 0))
  saveLiveState()
}

async function loadGraph() {
  const rows = await dashboardApi.collaborationGraph()
  graph.value = {
    nodes: rows.find((item) => item.name === 'nodes')?.data || [],
    links: rows.find((item) => item.name === 'links')?.data || []
  }
}

async function runAnalysis() {
  const result = await dashboardApi.runAnalysis()
  ElMessage.success('分析任务已提交')
  await loadLive()
}

function addRawEvent(event) {
  rawEvents.value = [event, ...rawEvents.value].slice(0, MAX_RAW_EVENTS)
  eventCounter.value += 1
  saveLiveState()
}

function handleRealtime(event) {
  const type = event.detail?.type
  if (type === 'PERFORMANCE_EVENT_RECEIVED') {
    const row = event.detail?.payload?.event
    if (row) addRawEvent(row)
    return
  }
  if (type === 'PERFORMANCE_STREAM_UPDATED') {
    live.value = event.detail?.payload?.snapshot || live.value
    eventCounter.value = Math.max(eventCounter.value, Number(live.value.totalEvents || 0))
    saveLiveState()
    return
  }
  if (['LEAVE_CREATED', 'LEAVE_APPROVED', 'LEAVE_REJECTED', 'ATTENDANCE_RULE_UPDATED'].includes(type)) {
    loadOverview()
    if (type === 'LEAVE_CREATED') {
      loadGraph()
    }
  }
}

onMounted(() => {
  restoreLiveState()
  updateCurrentTime()
  timeTimer = window.setInterval(updateCurrentTime, 1000)
  loadOverview()
  loadLive()
  loadGraph()
  window.addEventListener('bank-hr-realtime', handleRealtime)
})

onBeforeUnmount(() => {
  if (timeTimer) {
    window.clearInterval(timeTimer)
    timeTimer = null
  }
  window.removeEventListener('bank-hr-realtime', handleRealtime)
})
</script>
