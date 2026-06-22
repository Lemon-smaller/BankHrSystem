<template>
  <el-container class="layout-shell">
    <el-aside width="232px" class="layout-aside">
      <div class="brand">
        <div class="brand-mark">HR</div>
        <div>
          <strong>银行人力分析</strong>
          <span>绩效与考勤后台</span>
        </div>
      </div>
      <el-menu router :default-active="$route.path" class="side-menu">
        <el-menu-item index="/dashboard">
          <el-icon><DataAnalysis /></el-icon>
          <span>经营总览</span>
        </el-menu-item>
        <el-menu-item index="/employees">
          <el-icon><User /></el-icon>
          <span>员工管理</span>
        </el-menu-item>
        <el-menu-item index="/departments">
          <el-icon><OfficeBuilding /></el-icon>
          <span>部门管理</span>
        </el-menu-item>
        <el-menu-item index="/attendance">
          <el-icon><Calendar /></el-icon>
          <span>考勤管理</span>
        </el-menu-item>
        <el-menu-item index="/leave">
          <el-icon><Checked /></el-icon>
          <span>请假审批</span>
        </el-menu-item>
        <el-menu-item index="/performance">
          <el-icon><TrendCharts /></el-icon>
          <span>绩效管理</span>
        </el-menu-item>
        <el-menu-item index="/training">
          <el-icon><Reading /></el-icon>
          <span>培训管理</span>
        </el-menu-item>
        <el-menu-item index="/alerts">
          <el-icon><Warning /></el-icon>
          <span>预警中心</span>
        </el-menu-item>
      </el-menu>
    </el-aside>
    <el-container>
      <el-header class="layout-header">
        <div>
          <h1>{{ $route.meta.title || '工作台' }}</h1>
          <p>{{ today }}</p>
        </div>
        <div class="header-actions">
          <el-tag type="success">管理员</el-tag>
          <span>{{ auth.name || '管理员' }}</span>
          <el-button :icon="SwitchButton" @click="logout">退出</el-button>
        </div>
      </el-header>
      <el-main class="layout-main">
        <router-view />
      </el-main>
    </el-container>
  </el-container>
</template>

<script setup>
import { computed, onBeforeUnmount, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { SwitchButton } from '@element-plus/icons-vue'
import { useAuthStore } from '../store/auth'
import { connectAdminSocket, disconnectAdminSocket } from '../utils/socket'

const router = useRouter()
const auth = useAuthStore()
const today = computed(() => new Date().toLocaleDateString('zh-CN', {
  year: 'numeric',
  month: 'long',
  day: 'numeric',
  weekday: 'long'
}))

function logout() {
  disconnectAdminSocket()
  auth.logout()
  router.push('/login')
}

onMounted(() => {
  connectAdminSocket()
})

onBeforeUnmount(() => {
  disconnectAdminSocket()
})
</script>

<style>
.layout-shell {
  height: 100vh;
  overflow: hidden;
}
</style>
