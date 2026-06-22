const api = require('../../utils/api')
const auth = require('../../utils/auth')

Page({
  data: {
    records: [],
    latest: {}
  },

  onShow() {
    if (this.getTabBar && this.getTabBar()) {
      this.getTabBar().setData({ selected: 3 })
    }
    this.load()
  },

  async load() {
    try {
      await auth.ensureLogin()
    } catch (error) {
      return
    }
    const records = await api.myPerformance()
    this.setData({
      records: records || [],
      latest: records && records.length ? records[0] : {}
    })
  }
})
