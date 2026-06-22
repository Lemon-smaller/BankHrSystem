import axios from 'axios'
import { ElMessageBox } from 'element-plus'

let tokenExpiredPrompting = false

function redirectToLogin() {
  localStorage.removeItem('bank_hr_token')
  localStorage.removeItem('bank_hr_role')
  localStorage.removeItem('bank_hr_name')
  if (window.location.pathname !== '/login') {
    window.location.href = '/login'
  }
}

function handleTokenExpired() {
  if (tokenExpiredPrompting) {
    return
  }
  tokenExpiredPrompting = true
  ElMessageBox.alert('登录状态已过期，请重新登录', '提示', {
    confirmButtonText: '确定',
    type: 'warning',
    callback: redirectToLogin
  })
}

const service = axios.create({
  baseURL: '',
  timeout: 12000
})

service.interceptors.request.use((config) => {
  const token = localStorage.getItem('bank_hr_token')
  if (token) {
    config.headers.Authorization = `Bearer ${token}`
  }
  return config
})

service.interceptors.response.use(
  (response) => {
    const payload = response.data
    if (response.status === 401 || (payload && payload.code === 401)) {
      handleTokenExpired()
      return Promise.reject(new Error((payload && payload.message) || '登录已过期，请重新登录'))
    }
    if (payload && payload.code && payload.code !== 200) {
      return Promise.reject(new Error(payload.message || '请求失败'))
    }
    return payload ? payload.data : response.data
  },
  (error) => {
    if (
      (error.response && error.response.status === 401) ||
      (error.response && error.response.data && error.response.data.code === 401)
    ) {
      handleTokenExpired()
    }
    return Promise.reject(error)
  }
)

export default service
