const app = getApp()

let tokenExpiredPrompting = false

function clearSession() {
  wx.removeStorageSync('token')
  wx.removeStorageSync('userInfo')
  app.globalData.token = ''
  app.globalData.userInfo = null
  try {
    require('./socket').disconnect()
  } catch (error) {
    // Ignore socket cleanup failures while redirecting to login.
  }
}

function redirectToLogin() {
  clearSession()
  wx.reLaunch({ url: '/pages/login/login' })
}

function handleTokenExpired(message) {
  if (tokenExpiredPrompting) {
    return
  }
  tokenExpiredPrompting = true
  wx.showModal({
    title: '提示',
    content: message || '登录状态已过期，请重新登录',
    showCancel: false,
    confirmText: '确定',
    complete() {
      tokenExpiredPrompting = false
      redirectToLogin()
    }
  })
}

function isUnauthorized(res, payload) {
  return res.statusCode === 401 || (payload && payload.code === 401)
}

function request(options) {
  const token = wx.getStorageSync('token') || app.globalData.token
  return new Promise((resolve, reject) => {
    wx.request({
      url: `${app.globalData.baseUrl}${options.url}`,
      method: options.method || 'GET',
      data: options.data || {},
      header: {
        'content-type': 'application/json',
        Authorization: token ? `Bearer ${token}` : ''
      },
      success(res) {
        const payload = res.data || {}
        if (isUnauthorized(res, payload)) {
          handleTokenExpired(payload.message)
          reject(payload)
          return
        }
        if (payload.code && payload.code !== 200) {
          wx.showToast({ title: payload.message || '请求失败', icon: 'none' })
          reject(payload)
          return
        }
        resolve(payload.data || payload)
      },
      fail(error) {
        wx.showToast({ title: '网络异常', icon: 'none' })
        reject(error)
      }
    })
  })
}

module.exports = {
  login(data) {
    return request({ url: '/wx-api/login', method: 'POST', data })
  },
  profile() {
    return request({ url: '/wx-api/employee/profile' })
  },
  todayAttendance() {
    return request({ url: '/wx-api/attendance/today' })
  },
  attendanceRule() {
    return request({ url: '/wx-api/attendance/rule' })
  },
  checkIn(data) {
    return request({ url: '/wx-api/attendance/check-in', method: 'POST', data })
  },
  checkOut(data) {
    return request({ url: '/wx-api/attendance/check-out', method: 'POST', data })
  },
  attendanceRecords(month) {
    return request({ url: '/wx-api/attendance/my-records', data: { month } })
  },
  workHours(month) {
    return request({ url: '/wx-api/attendance/work-hours', data: { month } })
  },
  applyLeave(data) {
    return request({ url: '/wx-api/leave/apply', method: 'POST', data })
  },
  myLeaves() {
    return request({ url: '/wx-api/leave/my-leaves' })
  },
  myPerformance() {
    return request({ url: '/wx-api/performance/my' })
  },
  myTraining() {
    return request({ url: '/wx-api/training/my' })
  },
  myAlerts() {
    return request({ url: '/wx-api/alert/my' })
  }
}
