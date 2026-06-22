const api = require('../../utils/api')
const auth = require('../../utils/auth')

Page({
  data: {
    records: []
  },

  onShow() {
    this.load()
  },

  async load() {
    try {
      await auth.ensureLogin()
    } catch (error) {
      return
    }
    const records = await api.myTraining()
    this.setData({ records: records || [] })
  }
})
