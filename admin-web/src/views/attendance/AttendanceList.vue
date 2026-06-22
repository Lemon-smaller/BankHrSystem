<template>
  <section class="panel page-panel">
    <DataTableHeader title="考勤管理" subtitle="查看签到签退、迟到早退和月度考勤分布" />

    <div class="search-row">
      <el-input v-model="query.keyword" placeholder="员工号" clearable style="width: 180px" />
      <el-date-picker v-model="query.month" value-format="YYYY-MM" type="month" placeholder="月份" style="width: 160px" />
      <el-select v-model="query.status" placeholder="状态" clearable style="width: 150px">
        <el-option v-for="status in statuses" :key="status" :label="status" :value="status" />
      </el-select>
      <el-button type="primary" :icon="Search" @click="load">查询</el-button>
    </div>

    <section class="panel attendance-rule-panel">
      <div class="panel-title">
        <div>
          <h2>考勤规则</h2>
          <p class="rule-panel-subtitle">统一配置签到地点、允许范围、标准上下班时间与打卡窗口</p>
        </div>
        <el-button type="primary" :icon="Check" @click="saveRule">保存规则</el-button>
      </div>
      <div class="rule-summary-grid">
        <div class="rule-summary-card">
          <span>签到地点</span>
          <strong>{{ rule.locationName || '未配置' }}</strong>
          <small>{{ rule.allowedDistanceMeters }} 米内可打卡</small>
        </div>
        <div class="rule-summary-card">
          <span>标准班次</span>
          <strong>{{ rule.workStartTime }} - {{ rule.workEndTime }}</strong>
          <small>用于判断迟到与早退</small>
        </div>
        <div class="rule-summary-card">
          <span>签到窗口</span>
          <strong>{{ rule.checkInStartTime }} - {{ rule.checkInEndTime }}</strong>
          <small>超出时段无法签到</small>
        </div>
        <div class="rule-summary-card">
          <span>签退窗口</span>
          <strong>{{ rule.checkOutStartTime }} - {{ rule.checkOutEndTime }}</strong>
          <small>超出时段无法签退</small>
        </div>
      </div>

      <el-form class="rule-form">
        <section class="rule-group">
          <div class="rule-group-title">
            <h3>地点规则</h3>
            <p>设置员工允许打卡的办公位置与范围</p>
          </div>
          <div class="rule-group-grid location-grid">
            <el-form-item label="签到点">
              <el-input v-model="rule.locationName" placeholder="例如：总行办公点" />
            </el-form-item>
            <el-form-item label="允许范围">
              <el-input-number v-model="rule.allowedDistanceMeters" :min="1" :step="50" controls-position="right" style="width: 100%" />
            </el-form-item>
            <el-form-item label="经度">
              <el-input-number v-model="rule.longitude" :precision="6" :step="0.000001" controls-position="right" style="width: 100%" />
            </el-form-item>
            <el-form-item label="纬度">
              <el-input-number v-model="rule.latitude" :precision="6" :step="0.000001" controls-position="right" style="width: 100%" />
            </el-form-item>
          </div>
        </section>

        <section class="rule-group">
          <div class="rule-group-title">
            <h3>班次时间</h3>
            <p>用于考勤状态判断的标准上下班时间</p>
          </div>
          <div class="rule-group-grid time-pair-grid">
            <el-form-item label="上班时间">
              <el-time-picker v-model="rule.workStartTime" value-format="HH:mm:ss" placeholder="上班时间" style="width: 100%" />
            </el-form-item>
            <el-form-item label="下班时间">
              <el-time-picker v-model="rule.workEndTime" value-format="HH:mm:ss" placeholder="下班时间" style="width: 100%" />
            </el-form-item>
          </div>
        </section>

        <section class="rule-group">
          <div class="rule-group-title">
            <h3>打卡窗口</h3>
            <p>控制员工可以签到与签退的实际时间范围</p>
          </div>
          <div class="rule-group-grid time-window-grid">
            <el-form-item label="签到开始">
              <el-time-picker v-model="rule.checkInStartTime" value-format="HH:mm:ss" placeholder="例如 08:00:00" style="width: 100%" />
            </el-form-item>
            <el-form-item label="签到结束">
              <el-time-picker v-model="rule.checkInEndTime" value-format="HH:mm:ss" placeholder="例如 10:00:00" style="width: 100%" />
            </el-form-item>
            <el-form-item label="签退开始">
              <el-time-picker v-model="rule.checkOutStartTime" value-format="HH:mm:ss" placeholder="例如 17:00:00" style="width: 100%" />
            </el-form-item>
            <el-form-item label="签退结束">
              <el-time-picker v-model="rule.checkOutEndTime" value-format="HH:mm:ss" placeholder="例如 21:00:00" style="width: 100%" />
            </el-form-item>
          </div>
        </section>
      </el-form>
    </section>

    <div class="grid chart-grid" style="margin-bottom: 18px">
      <ChartCard title="考勤状态统计" :option="chartOption" />
      <section class="panel" >
        <div class="panel-title">
          <h2>状态说明</h2>
        </div>
        <div class="status-guide">
          <div v-for="item in statusGuides" :key="item.name" class="status-guide-item">
            <span class="status-dot" :class="item.className"></span>
            <div>
              <strong>{{ item.name }}</strong>
              <p>{{ item.description }}</p>
            </div>
          </div>
        </div>
      </section>
    </div>

    <el-table :data="rows" stripe>
      <el-table-column prop="employeeId" label="员工号" width="110" />
      <el-table-column prop="attendanceDate" label="日期" width="130" />
      <el-table-column prop="checkInTime" label="签到时间" width="180" />
      <el-table-column prop="checkOutTime" label="签退时间" width="180" />
      <el-table-column prop="status" label="状态" width="100" />
      <el-table-column prop="leaveType" label="请假类型" width="110" />
      <el-table-column prop="leaveReason" label="请假原因" min-width="180" />
      <el-table-column label="操作" width="150" fixed="right">
        <template #default="{ row }">
          <el-button size="small" :icon="Edit" @click="openForm(row)">调整</el-button>
        </template>
      </el-table-column>
    </el-table>

    <div class="pagination">
      <el-pagination v-model:current-page="query.page" v-model:page-size="query.size" background layout="total, prev, pager, next" :total="total" @current-change="load" />
    </div>

    <el-dialog v-model="dialogVisible" title="调整考勤状态" width="420px">
      <el-form label-width="88px">
        <el-form-item label="状态">
          <el-select v-model="form.status" style="width: 100%">
            <el-option v-for="status in statuses" :key="status" :label="status" :value="status" />
          </el-select>
        </el-form-item>
        <el-form-item label="签到时间">
          <el-date-picker v-model="form.checkInTime" type="datetime" value-format="YYYY-MM-DD HH:mm:ss" placeholder="签到时间" style="width: 100%" />
        </el-form-item>
        <el-form-item label="签退时间">
          <el-date-picker v-model="form.checkOutTime" type="datetime" value-format="YYYY-MM-DD HH:mm:ss" placeholder="签退时间" style="width: 100%" />
        </el-form-item>
        <el-form-item label="请假状态">
          <el-select v-model="form.leaveStatus" style="width: 100%">
            <el-option label="无请假" :value="0" />
            <el-option label="待审批" :value="1" />
            <el-option label="已批准" :value="2" />
            <el-option label="已拒绝" :value="3" />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="save">保存</el-button>
      </template>
    </el-dialog>
  </section>
</template>

<script setup>
import { computed, onBeforeUnmount, onMounted, reactive, ref } from 'vue'
import { Check, Edit, Search } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import ChartCard from '../../components/ChartCard.vue'
import DataTableHeader from '../../components/DataTableHeader.vue'
import { attendanceApi } from '../../api'

const statuses = ['出勤', '迟到', '早退', '缺勤', '出差', '请假']
const query = reactive({ page: 1, size: 10, keyword: '', month: '', status: '' })
const rows = ref([])
const total = ref(0)
const stats = ref([])
const dialogVisible = ref(false)
const form = reactive({ id: null, status: '', checkInTime: null, checkOutTime: null, leaveStatus: 0 })
const rule = reactive({
  id: null,
  locationName: '',
  longitude: 116.397428,
  latitude: 39.90923,
  allowedDistanceMeters: 300,
  workStartTime: '09:00:00',
  workEndTime: '18:00:00',
  checkInStartTime: '08:00:00',
  checkInEndTime: '10:00:00',
  checkOutStartTime: '17:00:00',
  checkOutEndTime: '21:00:00',
  enabled: 1
})
const statusGuides = [
  { name: '出勤', description: '9:00 前签到且未早退', className: 'ok' },
  { name: '迟到', description: '9:00 后签到，需要纳入月度统计', className: 'late' },
  { name: '早退', description: '18:00 前签退，后台可调整状态', className: 'early' },
  { name: '请假', description: '员工提交申请后进入审批流程', className: 'leave' }
]

const chartOption = computed(() => ({
  tooltip: {},
  xAxis: { type: 'category', data: stats.value.map((item) => item.name) },
  yAxis: { type: 'value' },
  series: [{
    type: 'bar',
    data: stats.value.map((item) => item.value),
    itemStyle: { color: '#2c7be5' },
    barWidth: 30
  }]
}))

function openForm(row) {
  Object.assign(form, {
    id: row.id,
    status: row.status,
    checkInTime: row.checkInTime || null,
    checkOutTime: row.checkOutTime || null,
    leaveStatus: row.leaveStatus ?? 0
  })
  dialogVisible.value = true
}

async function loadRule() {
  Object.assign(rule, await attendanceApi.rule())
}

async function load() {
  const page = await attendanceApi.page(query)
  rows.value = page.records || []
  total.value = page.total || 0
  stats.value = await attendanceApi.stats({ month: query.month })
}

async function saveRule() {
  if (rule.checkInStartTime > rule.checkInEndTime) {
    ElMessage.warning('签到窗口开始时间不能晚于结束时间')
    return
  }
  if (rule.checkOutStartTime > rule.checkOutEndTime) {
    ElMessage.warning('签退窗口开始时间不能晚于结束时间')
    return
  }
  if (rule.workStartTime > rule.workEndTime) {
    ElMessage.warning('上班时间不能晚于下班时间')
    return
  }
  await attendanceApi.updateRule(rule)
  ElMessage.success('考勤规则已保存')
  loadRule()
}

async function save() {
  await attendanceApi.update(form.id, form)
  ElMessage.success('保存成功')
  dialogVisible.value = false
  load()
}

function handleRealtime(event) {
  const type = event.detail?.type
  if (type === 'LEAVE_CREATED' || type === 'LEAVE_APPROVED' || type === 'LEAVE_REJECTED') {
    load()
    return
  }
  if (type === 'ATTENDANCE_RULE_UPDATED') {
    loadRule()
  }
}

onMounted(() => {
  loadRule()
  load()
  window.addEventListener('bank-hr-realtime', handleRealtime)
})

onBeforeUnmount(() => {
  window.removeEventListener('bank-hr-realtime', handleRealtime)
})
</script>
