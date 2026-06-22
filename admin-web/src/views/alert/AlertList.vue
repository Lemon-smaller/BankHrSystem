<template>
  <section class="panel page-panel">
    <DataTableHeader title="预警中心" subtitle="跟踪连续缺勤、低绩效和投诉超标等员工风险" />

    <section class="panel producer-toggle-panel">
      <div class="panel-title">
        <div>
          <h2>实时业绩生产器</h2>
          <p class="producer-note">仅限开发 / 演示环境使用，用于持续生成 Kafka 实时业绩流。</p>
        </div>
        <div class="producer-actions">
          <el-tag :type="producer.enabled ? 'success' : 'info'">
            {{ producer.enabled ? '已开启' : '已关闭' }}
          </el-tag>
          <el-switch
            v-model="producerEnabled"
            inline-prompt
            active-text="开"
            inactive-text="关"
            @change="toggleProducer"
          />
        </div>
      </div>
      <div class="producer-meta">
        <span>状态：{{ producer.status || 'unknown' }}</span>
        <span>主题：{{ producer.topic || 'performance_live_raw' }}</span>
        <span>更新时间：{{ producer.updatedAt || '--' }}</span>
      </div>
    </section>

    <div class="search-row">
      <el-select v-model="query.status" placeholder="处理状态" style="width: 160px">
        <el-option label="未处理" value="open" />
        <el-option label="已处理" value="handled" />
        <el-option label="全部" value="all" />
      </el-select>
      <el-button type="primary" :icon="Search" @click="load">查询</el-button>
    </div>

    <el-table :data="rows" stripe>
      <el-table-column prop="employeeId" label="员工号" width="110" />
      <el-table-column prop="alertType" label="类型" width="130" />
      <el-table-column label="等级" width="90">
        <template #default="{ row }">
          <el-tag :type="levelType(row.alertLevel)">{{ row.alertLevel }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="description" label="描述" min-width="240" />
      <el-table-column prop="createTime" label="创建时间" width="180" />
      <el-table-column label="状态" width="100">
        <template #default="{ row }">
          <el-tag :type="row.handled === 1 ? 'success' : 'warning'">
            {{ row.handled === 1 ? '已处理' : '未处理' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="130" fixed="right">
        <template #default="{ row }">
          <el-button size="small" type="primary" :disabled="row.handled === 1" @click="markHandled(row)">处理</el-button>
        </template>
      </el-table-column>
    </el-table>

    <div class="pagination">
      <el-pagination
        v-model:current-page="query.page"
        v-model:page-size="query.size"
        background
        layout="total, prev, pager, next"
        :total="total"
        @current-change="load"
      />
    </div>
  </section>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { Search } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import DataTableHeader from '../../components/DataTableHeader.vue'
import { alertApi } from '../../api'

const query = reactive({ page: 1, size: 10, status: 'open' })
const rows = ref([])
const total = ref(0)
const producer = ref({})
const producerEnabled = ref(false)

function levelType(level) {
  return { 高: 'danger', 中: 'warning', 低: 'info' }[level] || 'info'
}

async function load() {
  const page = await alertApi.page(query)
  rows.value = page.records || []
  total.value = page.total || 0
}

async function loadProducerStatus() {
  const data = await alertApi.producerStatus()
  producer.value = data || {}
  producerEnabled.value = !!producer.value.enabled
}

async function toggleProducer(value) {
  const data = await alertApi.toggleProducer(value)
  producer.value = data || {}
  producerEnabled.value = !!producer.value.enabled
  ElMessage.success(producerEnabled.value ? '实时业绩生产器已开启' : '实时业绩生产器已关闭')
}

async function markHandled(row) {
  await alertApi.handled(row.id)
  ElMessage.success('已标记处理')
  load()
}

onMounted(() => {
  load()
  loadProducerStatus()
})
</script>
