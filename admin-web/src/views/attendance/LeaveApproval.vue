<template>
  <section class="panel page-panel">
    <DataTableHeader title="请假审批" subtitle="分开展示待审批与已审批记录，按提交顺序处理待审批申请" />

    <div class="search-row">
      <el-input v-model="query.keyword" placeholder="员工号或姓名" clearable style="width: 220px" />
      <el-button type="primary" :icon="Search" @click="load">查询</el-button>
    </div>

    <el-tabs v-model="activeTab" class="leave-tabs">
      <el-tab-pane :label="`待审批 ${pendingRows.length}`" name="pending">
        <el-table :data="pendingRows" stripe>
          <el-table-column label="员工信息" min-width="190">
            <template #default="{ row }">
              <div class="employee-brief">
                <strong>{{ row.employeeId }} / {{ row.employeeName || '未知姓名' }}</strong>
                <span>{{ row.employeeDepartment || '--' }} · {{ row.employeePosition || '--' }}</span>
              </div>
            </template>
          </el-table-column>
          <el-table-column prop="attendanceDate" label="日期" width="130" />
          <el-table-column prop="leaveType" label="请假类型" width="110" />
          <el-table-column prop="leaveReason" label="请假原因" min-width="240" />
          <el-table-column label="提交顺序" width="100">
            <template #default="{ $index }">
              <el-tag type="warning">#{{ $index + 1 }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column label="操作" width="210" fixed="right">
            <template #default="{ row }">
              <el-button size="small" type="success" @click="approve(row, true)">批准</el-button>
              <el-button size="small" type="danger" @click="approve(row, false)">拒绝</el-button>
            </template>
          </el-table-column>
        </el-table>
      </el-tab-pane>

      <el-tab-pane :label="`已审批 ${reviewedRows.length}`" name="reviewed">
        <el-table :data="reviewedRows" stripe>
          <el-table-column label="员工信息" min-width="190">
            <template #default="{ row }">
              <div class="employee-brief">
                <strong>{{ row.employeeId }} / {{ row.employeeName || '未知姓名' }}</strong>
                <span>{{ row.employeeDepartment || '--' }} · {{ row.employeePosition || '--' }}</span>
              </div>
            </template>
          </el-table-column>
          <el-table-column prop="attendanceDate" label="日期" width="130" />
          <el-table-column prop="leaveType" label="请假类型" width="110" />
          <el-table-column prop="leaveReason" label="请假原因" min-width="240" />
          <el-table-column label="审批结果" width="110">
            <template #default="{ row }">
              <el-tag :type="leaveTag(row.leaveStatus)">{{ leaveText(row.leaveStatus) }}</el-tag>
            </template>
          </el-table-column>
        </el-table>
      </el-tab-pane>
    </el-tabs>
  </section>
</template>

<script setup>
import { computed, onBeforeUnmount, onMounted, reactive, ref } from 'vue'
import { Search } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import DataTableHeader from '../../components/DataTableHeader.vue'
import { attendanceApi } from '../../api'

const query = reactive({ page: 1, size: 200, keyword: '', month: '', status: '' })
const rows = ref([])
const activeTab = ref('pending')

const pendingRows = computed(() => rows.value.filter((item) => item.leaveStatus === 1).sort((a, b) => Number(a.id) - Number(b.id)))
const reviewedRows = computed(() => rows.value.filter((item) => item.leaveStatus === 2 || item.leaveStatus === 3).sort((a, b) => Number(b.id) - Number(a.id)))

function leaveText(status) {
  return { 2: '已批准', 3: '已拒绝' }[status] || '待审批'
}

function leaveTag(status) {
  return { 2: 'success', 3: 'danger' }[status] || 'warning'
}

async function load() {
  const page = await attendanceApi.page(query)
  rows.value = (page.records || []).filter((item) => item.leaveStatus > 0)
}

async function approve(row, approved) {
  const firstPendingId = pendingRows.value[0] && pendingRows.value[0].id
  if (firstPendingId && row.id !== firstPendingId) {
    ElMessage.warning('请按提交顺序依次审批待处理假条')
    return
  }
  await attendanceApi.approve(row.id, approved)
  ElMessage.success(approved ? '已批准' : '已拒绝')
  load()
}

function handleRealtime(event) {
  const type = event.detail?.type
  if (type === 'LEAVE_CREATED' || type === 'LEAVE_APPROVED' || type === 'LEAVE_REJECTED') {
    load()
  }
}

onMounted(() => {
  load()
  window.addEventListener('bank-hr-realtime', handleRealtime)
})

onBeforeUnmount(() => {
  window.removeEventListener('bank-hr-realtime', handleRealtime)
})
</script>
