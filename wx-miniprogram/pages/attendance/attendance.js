const api = require('../../utils/api')
const auth = require('../../utils/auth')

function currentMonth() {
  return new Date().toISOString().slice(0, 7)
}

Page({
  data: {
    month: currentMonth(),
    records: [],
    workHours: []
  },

  onShow() {
    if (this.getTabBar && this.getTabBar()) {
      this.getTabBar().setData({ selected: 1 })
    }
    this.load()
  },

  async load() {
    try {
      await auth.ensureLogin()
    } catch (error) {
      return
    }
    const [records, workHours] = await Promise.all([
      api.attendanceRecords(this.data.month),
      api.workHours(this.data.month)
    ])
    this.setData({ records: records || [], workHours: workHours || [] })
  },

  onMonthChange(event) {
    this.setData({ month: event.detail.value })
    this.load()
  }
})
