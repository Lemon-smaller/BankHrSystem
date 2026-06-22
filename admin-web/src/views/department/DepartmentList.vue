<template>
  <section class="panel page-panel">
    <DataTableHeader title="部门管理" subtitle="维护部门名称、说明与显示顺序">
      <el-button type="primary" :icon="Plus" @click="openForm()">新增部门</el-button>
    </DataTableHeader>

    <el-table :data="rows" stripe>
      <el-table-column prop="name" label="部门名称" min-width="180" />
      <el-table-column prop="description" label="说明" min-width="260" />
      <el-table-column prop="sortOrder" label="排序" width="90" />
      <el-table-column label="操作" width="170" fixed="right">
        <template #default="{ row }">
          <el-button size="small" :icon="Edit" @click="openForm(row)">编辑</el-button>
          <el-button size="small" type="danger" :icon="Delete" @click="remove(row)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>

    <el-dialog v-model="dialogVisible" :title="form.id ? '编辑部门' : '新增部门'" width="520px">
      <el-form label-width="88px">
        <el-form-item label="部门名称">
          <el-input v-model="form.name" />
        </el-form-item>
        <el-form-item label="说明">
          <el-input v-model="form.description" type="textarea" :rows="3" />
        </el-form-item>
        <el-form-item label="排序">
          <el-input-number v-model="form.sortOrder" :min="1" :max="999" controls-position="right" />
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
import { onMounted, reactive, ref } from 'vue'
import { Delete, Edit, Plus } from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import DataTableHeader from '../../components/DataTableHeader.vue'
import { departmentApi } from '../../api'

const rows = ref([])
const dialogVisible = ref(false)
const form = reactive({})

function resetForm(row = {}) {
  Object.assign(form, {
    id: row.id || null,
    name: row.name || '',
    description: row.description || '',
    sortOrder: row.sortOrder || 10
  })
}

function openForm(row) {
  resetForm(row)
  dialogVisible.value = true
}

async function load() {
  rows.value = await departmentApi.list()
}

async function save() {
  if (form.id) await departmentApi.update(form.id, form)
  else await departmentApi.create(form)
  ElMessage.success('保存成功')
  dialogVisible.value = false
  load()
}

async function remove(row) {
  await ElMessageBox.confirm(`确认删除部门 ${row.name}？`, '删除确认', { type: 'warning' })
  await departmentApi.remove(row.id)
  ElMessage.success('已删除')
  load()
}

onMounted(load)
</script>
