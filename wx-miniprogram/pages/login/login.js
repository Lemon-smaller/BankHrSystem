const auth = require('../../utils/auth')

Page({
  data: {
    form: {
      employeeId: '',
      password: '123456'
    },
    submitting: false
  },

  onShow() {
    const token = wx.getStorageSync('token')
    if (token) {
      wx.switchTab({ url: '/pages/index/index' })
    }
  },

  onEmployeeInput(event) {
    this.setData({ 'form.employeeId': event.detail.value.trim().toUpperCase() })
  },

  onPasswordInput(event) {
    this.setData({ 'form.password': event.detail.value })
  },

  async submit() {
    if (this.data.submitting) return
    if (!this.data.form.employeeId) {
      wx.showToast({ title: '请输入员工号', icon: 'none' })
      return
    }
    if (!this.data.form.password) {
      wx.showToast({ title: '请输入密码', icon: 'none' })
      return
    }
    this.setData({ submitting: true })
    wx.showLoading({ title: '登录中' })
    try {
      await auth.login(this.data.form.employeeId, this.data.form.password)
      wx.hideLoading()
      wx.showToast({ title: '登录成功', icon: 'success' })
      setTimeout(() => {
        wx.switchTab({ url: '/pages/index/index' })
      }, 400)
    } finally {
      wx.hideLoading()
      this.setData({ submitting: false })
    }
  }
})
