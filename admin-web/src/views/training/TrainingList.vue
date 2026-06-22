<template>
  <section class="panel page-panel">
    <DataTableHeader title="培训管理" subtitle="维护培训记录，并查看课程类型分布">
      <el-button type="primary" :icon="Plus" @click="openForm()">新增培训</el-button>
    </DataTableHeader>

    <div class="search-row">
      <el-input v-model="query.keyword" placeholder="员工号" clearable style="width: 180px" />
      <el-select v-model="query.status" placeholder="培训类型" clearable style="width: 150px">
        <el-option v-for="type in types" :key="type" :label="type" :value="type" />
      </el-select>
      <el-button type="primary" :icon="Search" @click="load">查询</el-button>
    </div>

    <div class="grid chart-grid" style="margin-bottom: 18px">
      <ChartCard title="培训类型统计" :option="chartOption" />
      <section class="panel">
        <div class="panel-title">
          <h2>培训效果指标</h2>
        </div>
        <el-table :data="rows.slice(0, 5)" stripe>
          <el-table-column prop="trainingName" label="课程" min-width="150" />
          <el-table-column prop="trainingScore" label="成绩" width="90" />
          <el-table-column prop="trainingType" label="类型" width="100" />
        </el-table>
      </section>
    </div>

    <el-table :data="rows" stripe>
      <el-table-column prop="employeeId" label="员工号" width="110" />
      <el-table-column prop="trainingName" label="培训名称" min-width="180" />
      <el-table-column prop="trainingDate" label="培训日期" width="130" />
      <el-table-column prop="trainingScore" label="成绩" width="90" />
      <el-table-column prop="trainingType" label="类型" width="100" />
      <el-table-column label="操作" width="180" fixed="right">
        <template #default="{ row }">
          <el-button size="small" :icon="Edit" @click="openForm(row)">编辑</el-button>
          <el-button size="small" type="danger" :icon="Delete" @click="remove(row)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>

    <div class="pagination">
      <el-pagination v-model:current-page="query.page" v-model:page-size="query.size" background layout="total, prev, pager, next" :total="total" @current-change="load" />
    </div>

    <el-dialog v-model="dialogVisible" :title="form.id ? '编辑培训' : '新增培训'" width="540px">
      <el-form label-width="96px">
        <el-form-item label="员工号"><el-input v-model="form.employeeId" /></el-form-item>
        <el-form-item label="培训名称"><el-input v-model="form.trainingName" /></el-form-item>
        <el-form-item label="培训日期"><el-date-picker v-model="form.trainingDate" value-format="YYYY-MM-DD" type="date" style="width: 100%" /></el-form-item>
        <el-form-item label="培训成绩"><el-input-number v-model="form.trainingScore" :min="0" :max="100" style="width: 100%" /></el-form-item>
        <el-form-item label="培训类型">
          <el-select v-model="form.trainingType" style="width: 100%">
            <el-option v-for="type in types" :key="type" :label="type" :value="type" />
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
import { computed, onMounted, reactive, ref } from 'vue'
import { Delete, Edit, Plus, Search } from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import ChartCard from '../../components/ChartCard.vue'
import DataTableHeader from '../../components/DataTableHeader.vue'
import { trainingApi } from '../../api'

const types = ['必修', '选修', '外部']
const query = reactive({ page: 1, size: 10, keyword: '', status: '' })
const rows = ref([])
const total = ref(0)
const chart = ref([])
const dialogVisible = ref(false)
const form = reactive({})

const chartOption = computed(() => ({
  tooltip: { trigger: 'item' },
  series: [{
    type: 'pie',
    radius: ['42%', '70%'],
    data: chart.value,
    label: { formatter: '{b}: {c}', color: '#27486f' },
    itemStyle: {
      borderColor: 'rgba(232, 245, 255, 0.72)',
      borderWidth: 2
    }
  }]
}))

function resetForm(row = {}) {
  Object.assign(form, {
    id: row.id,
    employeeId: row.employeeId || '',
    trainingName: row.trainingName || '',
    trainingDate: row.trainingDate || new Date().toISOString().slice(0, 10),
    trainingScore: row.trainingScore ?? 80,
    trainingType: row.trainingType || '必修'
  })
}

function openForm(row) {
  resetForm(row)
  dialogVisible.value = true
}

async function load() {
  const page = await trainingApi.page(query)
  rows.value = page.records || []
  total.value = page.total || 0
  chart.value = await trainingApi.chart()
}

async function save() {
  if (form.id) await trainingApi.update(form.id, form)
  else await trainingApi.create(form)
  ElMessage.success('保存成功')
  dialogVisible.value = false
  load()
}

async function remove(row) {
  await ElMessageBox.confirm('确认删除该培训记录？', '删除确认', { type: 'warning' })
  await trainingApi.remove(row.id)
  ElMessage.success('已删除')
  load()
}

onMounted(load)
</script>
