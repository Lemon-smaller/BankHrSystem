<template>
  <section class="panel page-panel">
    <DataTableHeader title="员工管理" subtitle="维护员工档案、部门、岗位和登录角色">
      <el-button type="primary" :icon="Plus" @click="openForm()">新增员工</el-button>
    </DataTableHeader>

    <div class="search-row">
      <el-input v-model="query.keyword" placeholder="姓名或员工号" clearable style="width: 220px" />
      <el-select v-model="query.department" placeholder="部门" clearable style="width: 180px">
        <el-option v-for="dept in departments" :key="dept.name" :label="dept.name" :value="dept.name" />
      </el-select>
      <el-button type="primary" :icon="Search" @click="load">查询</el-button>
    </div>

    <el-table :data="rows" stripe>
      <el-table-column prop="employeeId" label="员工号" width="110" />
      <el-table-column prop="name" label="姓名" width="110" />
      <el-table-column prop="department" label="部门" width="140" />
      <el-table-column prop="position" label="岗位" width="130" />
      <el-table-column prop="hireDate" label="入职日期" width="130" />
      <el-table-column label="状态" width="90">
        <template #default="{ row }">
          <el-tag :type="row.status === 1 ? 'success' : 'info'">{{ row.status === 1 ? '在职' : '离职' }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="角色" width="90">
        <template #default="{ row }">{{ row.role === 2 ? '管理员' : '员工' }}</template>
      </el-table-column>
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

    <el-dialog v-model="dialogVisible" :title="form.id ? '编辑员工' : '新增员工'" width="620px">
      <el-form label-width="88px" :model="form">
        <div class="form-grid">
          <el-form-item label="员工号"><el-input v-model="form.employeeId" /></el-form-item>
          <el-form-item label="姓名"><el-input v-model="form.name" /></el-form-item>
          <el-form-item label="部门">
            <el-select v-model="form.department" style="width: 100%">
              <el-option v-for="dept in departments" :key="dept.name" :label="dept.name" :value="dept.name" />
            </el-select>
          </el-form-item>
          <el-form-item label="岗位">
            <el-select v-model="form.position" style="width: 100%">
              <el-option v-for="position in positions" :key="position" :label="position" :value="position" />
            </el-select>
          </el-form-item>
          <el-form-item label="入职日期"><el-date-picker v-model="form.hireDate" value-format="YYYY-MM-DD" type="date" style="width: 100%" /></el-form-item>
          <el-form-item label="初始密码"><el-input v-model="form.password" /></el-form-item>
          <el-form-item label="状态">
            <el-select v-model="form.status" style="width: 100%">
              <el-option label="在职" :value="1" />
              <el-option label="离职" :value="0" />
            </el-select>
          </el-form-item>
          <el-form-item label="角色">
            <el-select v-model="form.role" style="width: 100%">
              <el-option label="员工" :value="1" />
              <el-option label="管理员" :value="2" />
            </el-select>
          </el-form-item>
          <el-form-item label="OpenID"><el-input v-model="form.openid" /></el-form-item>
        </div>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="save">保存</el-button>
      </template>
    </el-dialog>
  </section>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { Delete, Edit, Plus, Search } from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import DataTableHeader from '../../components/DataTableHeader.vue'
import { departmentApi, employeeApi } from '../../api'

const positions = ['柜员', '客户经理', '主管', '部门经理']
const departments = ref([])
const query = reactive({ page: 1, size: 10, keyword: '', department: '' })
const rows = ref([])
const total = ref(0)
const dialogVisible = ref(false)
const form = reactive({})

function defaultDepartment() {
  return departments.value[0]?.name || ''
}

function resetForm(row = {}) {
  Object.assign(form, {
    id: row.id || null,
    employeeId: row.employeeId || '',
    name: row.name || '',
    department: row.department || defaultDepartment(),
    position: row.position || positions[0],
    hireDate: row.hireDate || new Date().toISOString().slice(0, 10),
    status: row.status ?? 1,
    openid: row.openid || '',
    password: row.password || '123456',
    role: row.role ?? 1
  })
}

function openForm(row) {
  resetForm(row)
  dialogVisible.value = true
}

async function loadDepartments() {
  departments.value = await departmentApi.list()
}

async function load() {
  const page = await employeeApi.page(query)
  rows.value = page.records || []
  total.value = page.total || 0
}

async function save() {
  if (form.id) await employeeApi.update(form.id, form)
  else await employeeApi.create(form)
  ElMessage.success('保存成功')
  dialogVisible.value = false
  load()
}

async function remove(row) {
  await ElMessageBox.confirm(`确认删除员工 ${row.name}？`, '删除确认', { type: 'warning' })
  await employeeApi.remove(row.id)
  ElMessage.success('已删除')
  load()
}

onMounted(async () => {
  await loadDepartments()
  await load()
})
</script>
