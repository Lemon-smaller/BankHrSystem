import { defineStore } from 'pinia'
import { login } from '../api'

export const useAuthStore = defineStore('auth', {
  state: () => ({
    token: localStorage.getItem('bank_hr_token') || '',
    role: localStorage.getItem('bank_hr_role') || '',
    name: localStorage.getItem('bank_hr_name') || ''
  }),
  actions: {
    async login(form) {
      const data = await login(form)
      this.token = data.token
      this.role = data.role
      this.name = data.name
      localStorage.setItem('bank_hr_token', data.token)
      localStorage.setItem('bank_hr_role', data.role)
      localStorage.setItem('bank_hr_name', data.name || '管理员')
      return data
    },
    logout() {
      this.token = ''
      this.role = ''
      this.name = ''
      localStorage.removeItem('bank_hr_token')
      localStorage.removeItem('bank_hr_role')
      localStorage.removeItem('bank_hr_name')
    }
  }
})
