const api = require('../../utils/api')
const auth = require('../../utils/auth')
const socket = require('../../utils/socket')

function today() {
  return new Date().toISOString().slice(0, 10)
}

Page({
  data: {
    types: ['事假', '病假', '年假', '调休'],
    typeIndex: 0,
    statusText: ['无请假', '待审批', '已批准', '已拒绝'],
    form: {
      startDate: today(),
      endDate: today(),
      leaveType: '事假',
      leaveReason: ''
    },
    leaves: []
  },

  onShow() {
    if (this.getTabBar && this.getTabBar()) {
      this.getTabBar().setData({ selected: 2 })
    }
    if (!this.unsubscribeRealtime) {
      this.unsubscribeRealtime = socket.subscribe((message) => {
        if (message.type === 'LEAVE_APPROVED' || message.type === 'LEAVE_REJECTED') {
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
    const leaves = await api.myLeaves()
    this.setData({ leaves: leaves || [] })
  },

  onStartDate(event) {
    const startDate = event.detail.value
    const updates = { 'form.startDate': startDate }
    if (startDate > this.data.form.endDate) {
      updates['form.endDate'] = startDate
    }
    this.setData(updates)
  },

  onEndDate(event) {
    this.setData({ 'form.endDate': event.detail.value })
  },

  onTypeChange(event) {
    const index = Number(event.detail.value)
    this.setData({ typeIndex: index, 'form.leaveType': this.data.types[index] })
  },

  onReasonInput(event) {
    this.setData({ 'form.leaveReason': event.detail.value })
  },

  async submit() {
    if (!this.data.form.leaveReason) {
      wx.showToast({ title: '请填写请假原因', icon: 'none' })
      return
    }
    if (this.data.form.startDate > this.data.form.endDate) {
      wx.showToast({ title: '开始日期不能晚于结束日期', icon: 'none' })
      return
    }
    await api.applyLeave(this.data.form)
    wx.showToast({ title: '已提交', icon: 'success' })
    this.setData({ 'form.leaveReason': '' })
    this.load()
  }
})
