<template>
  <div class="login-page">
    <section class="login-visual">
      <h1>银行员工绩效与考勤管理分析系统</h1>
      <p>统一管理员工档案、考勤签到、请假审批、绩效跟踪、培训效果和风险预警。</p>
    </section>
    <section class="login-form-wrap">
      <el-form class="login-form" :model="form" @keyup.enter="submit">
        <h2>管理员登录</h2>
        <p>默认账号：admin / admin123</p>
        <el-form-item>
          <el-input v-model="form.username" :prefix-icon="User" placeholder="账号" size="large" />
        </el-form-item>
        <el-form-item>
          <el-input v-model="form.password" :prefix-icon="Lock" type="password" placeholder="密码" size="large" show-password />
        </el-form-item>
        <el-button type="primary" size="large" :loading="loading" style="width: 100%" @click="submit">登录后台</el-button>
      </el-form>
    </section>
  </div>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { Lock, User } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import { useAuthStore } from '../store/auth'

const router = useRouter()
const auth = useAuthStore()
const loading = ref(false)
const form = reactive({
  username: 'admin',
  password: 'admin123'
})

async function submit() {
  if (!form.username || !form.password) {
    ElMessage.warning('请输入账号和密码')
    return
  }
  loading.value = true
  try {
    await auth.login(form)
    router.push('/dashboard')
  } finally {
    loading.value = false
  }
}
</script>
