const api = require('../../utils/api')
const auth = require('../../utils/auth')

Page({
  data: {
    profile: {},
    avatarText: '员'
  },

  onShow() {
    if (this.getTabBar && this.getTabBar()) {
      this.getTabBar().setData({ selected: 4 })
    }
    this.load()
  },

  async load() {
    try {
      await auth.ensureLogin()
    } catch (error) {
      return
    }
    const profile = await api.profile()
    this.setData({
      profile: profile || {},
      avatarText: profile && profile.name ? profile.name.slice(0, 1) : '员'
    })
  },

  goTraining() {
    wx.navigateTo({ url: '/pages/training/training' })
  },

  logout() {
    auth.logout()
    this.setData({ profile: {}, avatarText: '员' })
    wx.showToast({ title: '已退出', icon: 'success' })
    setTimeout(() => {
      wx.reLaunch({ url: '/pages/login/login' })
    }, 500)
  }
})
