App({
  globalData: {
    // If only the Spring Boot backend is running locally, switch this to http://localhost:8080.
    baseUrl: 'http://127.0.0.1:8080',
    token: '',
    userInfo: null
  },

  onLaunch() {
    this.globalData.token = wx.getStorageSync('token') || ''
    this.globalData.userInfo = wx.getStorageSync('userInfo') || null
    if (this.globalData.token) {
      require('./utils/socket').connect()
    }
  }
})
