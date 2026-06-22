const listeners = []
let socketTask = null
let reconnectTimer = null
let manualClose = false

function buildSocketUrl() {
  const app = getApp()
  const token = wx.getStorageSync('token') || app.globalData.token
  if (!token) return ''
  return `${app.globalData.baseUrl.replace(/^http/, 'ws')}/ws-notify?token=${encodeURIComponent(token)}`
}

function notify(message) {
  if (message.type === 'LEAVE_APPROVED') {
    wx.showToast({ title: '请假已通过', icon: 'none' })
  } else if (message.type === 'LEAVE_REJECTED') {
    wx.showToast({ title: '请假未通过', icon: 'none' })
  } else if (message.type === 'ATTENDANCE_RULE_UPDATED') {
    wx.showToast({ title: '考勤规则已更新', icon: 'none' })
  }
}

function emit(message) {
  listeners.slice().forEach((listener) => {
    try {
      listener(message)
    } catch (error) {
      console.error('socket listener error', error)
    }
  })
}

function scheduleReconnect() {
  if (manualClose) return
  clearTimeout(reconnectTimer)
  reconnectTimer = setTimeout(() => {
    connect()
  }, 3000)
}

function bindSocketEvents(task) {
  task.onOpen(() => {
    clearTimeout(reconnectTimer)
    reconnectTimer = null
  })
  task.onMessage((event) => {
    try {
      const message = JSON.parse(event.data || '{}')
      if (!message.type) return
      notify(message)
      emit(message)
    } catch (error) {
      console.error('socket message parse failed', error)
    }
  })
  task.onClose(() => {
    socketTask = null
    scheduleReconnect()
  })
  task.onError(() => {
    if (socketTask) {
      socketTask.close()
    }
  })
}

function connect() {
  const url = buildSocketUrl()
  if (!url || socketTask) return
  manualClose = false
  socketTask = wx.connectSocket({ url })
  bindSocketEvents(socketTask)
}

function disconnect() {
  manualClose = true
  clearTimeout(reconnectTimer)
  reconnectTimer = null
  if (socketTask) {
    socketTask.close()
    socketTask = null
  }
}

function subscribe(listener) {
  if (typeof listener !== 'function') return () => {}
  listeners.push(listener)
  return () => {
    const index = listeners.indexOf(listener)
    if (index >= 0) {
      listeners.splice(index, 1)
    }
  }
}

module.exports = {
  connect,
  disconnect,
  subscribe
}
