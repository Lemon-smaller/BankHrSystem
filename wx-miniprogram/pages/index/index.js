const api = require('../../utils/api')
const auth = require('../../utils/auth')
const socket = require('../../utils/socket')

Page({
  data: {
    profile: {},
    today: {},
    alerts: [],
    currentDate: '',
    rule: {},
    displayCheckInTime: '--',
    displayCheckOutTime: '--'
  },

  formatTime(value) {
    if (!value) return '--'
    const text = String(value)
    if (text.includes('T')) {
      return text.split('T')[1].slice(0, 8)
    }
    if (text.includes(' ')) {
      return text.split(' ')[1].slice(0, 8)
    }
    return text.length >= 8 ? text.slice(-8) : text
  },

  onLoad() {
    this.setData({
      currentDate: new Date().toLocaleDateString('zh-CN', {
        year: 'numeric',
        month: 'long',
        day: 'numeric',
        weekday: 'long'
      })
    })
  },

  onShow() {
    if (this.getTabBar && this.getTabBar()) {
      this.getTabBar().setData({ selected: 0 })
    }
    if (!this.unsubscribeRealtime) {
      this.unsubscribeRealtime = socket.subscribe((message) => {
        if (message.type === 'ATTENDANCE_RULE_UPDATED' || message.type === 'LEAVE_APPROVED' || message.type === 'LEAVE_REJECTED') {
          this.load()
        }
      })
    }
    this.load()
  },

  onHide() {
    if (this.unsubscribeRealtime) {
      this.unsubscribeRealtime()
      this.unsubscribeRealtime = null
    }
  },

  async load() {
    try {
      await auth.ensureLogin()
    } catch (error) {
      return
    }
    const [profile, today, alerts, rule] = await Promise.all([
      api.profile(),
      api.todayAttendance(),
      api.myAlerts(),
      api.attendanceRule()
    ])
    const todayData = today || {}
    this.setData({
      profile: profile || {},
      today: todayData,
      alerts: alerts || [],
      rule: rule || {},
      displayCheckInTime: this.formatTime(todayData.checkInTime),
      displayCheckOutTime: this.formatTime(todayData.checkOutTime)
    })
  },

  getCurrentLocation() {
    return new Promise((resolve, reject) => {
      wx.getLocation({
        type: 'gcj02',
        success: ({ longitude, latitude }) => resolve({ longitude, latitude }),
        fail: () => {
          wx.showToast({ title: '请授权定位后再打卡', icon: 'none' })
          reject(new Error('location denied'))
        }
      })
    })
  },

  async checkIn() {
    wx.showLoading({ title: '定位中' })
    let location
    try {
      location = await this.getCurrentLocation()
    } finally {
      wx.hideLoading()
    }
    await api.checkIn(location)
    wx.showToast({ title: '签到成功', icon: 'success' })
    this.load()
  },

  async checkOut() {
    wx.showLoading({ title: '定位中' })
    let location
    try {
      location = await this.getCurrentLocation()
    } finally {
      wx.hideLoading()
    }
    await api.checkOut(location)
    wx.showToast({ title: '签退成功', icon: 'success' })
    this.load()
  }
})
