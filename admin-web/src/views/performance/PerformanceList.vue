<template>
  <section class="panel page-panel">
    <DataTableHeader title="绩效管理" subtitle="维护 KPI、销售额、投诉数并查看趋势">
      <el-button type="primary" :icon="Plus" @click="openForm()">新增绩效</el-button>
    </DataTableHeader>

    <div class="search-row">
      <el-input v-model="query.keyword" placeholder="员工号" clearable style="width: 180px" />
      <el-date-picker v-model="query.month" value-format="YYYY-MM" type="month" placeholder="月份" style="width: 160px" />
      <el-button type="primary" :icon="Search" @click="load">查询</el-button>
    </div>

    <div class="grid chart-grid" style="margin-bottom: 18px">
      <ChartCard title="近六月 KPI 平均值" :option="trendOption" />
      <ChartCard title="KPI 分布" :option="distributionOption" />
    </div>

    <el-table :data="rows" stripe>
      <el-table-column label="员工信息" min-width="200">
        <template #default="{ row }">
          <div class="employee-brief">
            <strong>{{ row.employeeId }} / {{ row.employeeName || '未知姓名' }}</strong>
            <span>{{ row.employeeDepartment || '--' }} · {{ row.employeePosition || '--' }}</span>
          </div>
        </template>
      </el-table-column>
      <el-table-column prop="recordMonth" label="月份" width="110" />
      <el-table-column prop="kpiScore" label="KPI" width="100" />
      <el-table-column prop="salesAmount" label="销售额(万元)" width="140" />
      <el-table-column prop="complaintCount" label="投诉数" width="100" />
      <el-table-column label="操作" min-width="180" fixed="right">
        <template #default="{ row }">
          <el-button size="small" :icon="Edit" @click="openForm(row)">编辑</el-button>
          <el-button size="small" type="danger" :icon="Delete" @click="remove(row)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>

    <div class="pagination">
      <el-pagination v-model:current-page="query.page" v-model:page-size="query.size" background layout="total, prev, pager, next" :total="total" @current-change="load" />
    </div>

    <el-dialog v-model="dialogVisible" :title="form.id ? '编辑绩效' : '新增绩效'" width="520px">
      <el-form label-width="104px">
        <el-form-item label="员工号"><el-input v-model="form.employeeId" /></el-form-item>
        <el-form-item label="月份"><el-date-picker v-model="form.recordMonth" value-format="YYYY-MM" type="month" style="width: 100%" /></el-form-item>
        <el-form-item label="KPI 分数"><el-input-number v-model="form.kpiScore" :min="0" :max="100" style="width: 100%" /></el-form-item>
        <el-form-item label="销售额"><el-input-number v-model="form.salesAmount" :min="0" :precision="2" style="width: 100%" /></el-form-item>
        <el-form-item label="投诉数"><el-input-number v-model="form.complaintCount" :min="0" style="width: 100%" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="save">保存</el-button>
      </template>
    </el-dialog>
  </section>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { Delete, Edit, Plus, Search } from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import ChartCard from '../../components/ChartCard.vue'
import DataTableHeader from '../../components/DataTableHeader.vue'
import { performanceApi } from '../../api'

const query = reactive({ page: 1, size: 10, keyword: '', month: '' })
const rows = ref([])
const total = ref(0)
const trend = ref([])
const distribution = ref([])
const dialogVisible = ref(false)
const form = reactive({})

const trendOption = computed(() => ({
  tooltip: { trigger: 'axis' },
  xAxis: { type: 'category', data: trend.value.map((item) => item.name) },
  yAxis: { type: 'value', min: 0, max: 100 },
  series: [{
    type: 'line',
    smooth: true,
    symbolSize: 8,
    data: trend.value.map((item) => item.value),
    lineStyle: { width: 3, color: '#1f7aff' },
    itemStyle: { color: '#4aa3ff' },
    areaStyle: { color: 'rgba(31, 122, 255, 0.18)' }
  }]
}))

const distributionOption = computed(() => ({
  tooltip: {},
  xAxis: { type: 'category', data: distribution.value.map((item) => item.name) },
  yAxis: { type: 'value' },
  series: [{
    type: 'bar',
    data: distribution.value.map((item) => item.value),
    barWidth: 28,
    itemStyle: {
      color: {
        type: 'linear',
        x: 0,
        y: 0,
        x2: 0,
        y2: 1,
        colorStops: [
          { offset: 0, color: '#66d9ff' },
          { offset: 1, color: '#1f7aff' }
        ]
      },
      borderRadius: [8, 8, 0, 0]
    }
  }]
}))

function resetForm(row = {}) {
  Object.assign(form, {
    id: row.id || null,
    employeeId: row.employeeId || '',
    recordMonth: row.recordMonth || new Date().toISOString().slice(0, 7),
    kpiScore: row.kpiScore ?? 80,
    salesAmount: row.salesAmount ?? 0,
    complaintCount: row.complaintCount ?? 0
  })
}

function openForm(row) {
  resetForm(row)
  dialogVisible.value = true
}

async function load() {
  const page = await performanceApi.page(query)
  rows.value = page.records || []
  total.value = page.total || 0
  trend.value = await performanceApi.trend()
  distribution.value = await performanceApi.distribution({ month: query.month })
}

async function save() {
  if (form.id) await performanceApi.update(form.id, form)
  else await performanceApi.create(form)
  ElMessage.success('保存成功')
  dialogVisible.value = false
  load()
}

async function remove(row) {
  await ElMessageBox.confirm('确认删除该绩效记录？', '删除确认', { type: 'warning' })
  await performanceApi.remove(row.id)
  ElMessage.success('已删除')
  load()
}

onMounted(load)
</script>
