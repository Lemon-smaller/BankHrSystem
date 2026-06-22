const api = require('./api')
const socket = require('./socket')

function saveSession(session) {
  wx.setStorageSync('token', session.token)
  wx.setStorageSync('userInfo', session)
  getApp().globalData.token = session.token
  getApp().globalData.userInfo = session
  socket.connect()
}

function ensureLogin() {
  const token = wx.getStorageSync('token')
  if (token) {
    return Promise.resolve(wx.getStorageSync('userInfo'))
  }
  wx.reLaunch({ url: '/pages/login/login' })
  return Promise.reject(new Error('NOT_LOGGED_IN'))
}

function login(employeeId, password) {
  return api.login({ username: employeeId, password }).then((session) => {
    saveSession(session)
    return session
  })
}

function logout() {
  socket.disconnect()
  wx.removeStorageSync('token')
  wx.removeStorageSync('userInfo')
  getApp().globalData.token = ''
  getApp().globalData.userInfo = null
}

module.exports = {
  ensureLogin,
  login,
  logout,
  saveSession
}
