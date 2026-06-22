import { ElNotification } from 'element-plus'

let socket = null
let reconnectTimer = null
let manualClose = false

function buildSocketUrl() {
  const token = localStorage.getItem('bank_hr_token')
  if (!token) return ''
  const protocol = window.location.protocol === 'https:' ? 'wss:' : 'ws:'
  return `${protocol}//${window.location.host}/ws-notify?token=${encodeURIComponent(token)}`
}

function messageText(message) {
  switch (message.type) {
    case 'LEAVE_CREATED':
      return '有新的请假申请待审批'
    case 'LEAVE_APPROVED':
      return '请假申请已通过'
    case 'LEAVE_REJECTED':
      return '请假申请未通过'
    case 'ATTENDANCE_RULE_UPDATED':
      return '考勤规则已更新'
    default:
      return message.content || '收到新的系统消息'
  }
}

function notify(message) {
  if (message.type === 'PERFORMANCE_STREAM_UPDATED' || message.type === 'PERFORMANCE_EVENT_RECEIVED') {
    return
  }
  if (message.type === 'LEAVE_CREATED') {
    const employeeLabel = message.payload?.employeeName
      ? `${message.payload?.employeeId} / ${message.payload?.employeeName}`
      : (message.payload?.employeeId || '员工')
    ElNotification({
      title: '请假提醒',
      message: `${employeeLabel} 提交了新的请假申请`,
      type: 'warning',
      duration: 4500
    })
    return
  }
  ElNotification({
    title: message.title || '系统通知',
    message: messageText(message),
    type: 'info',
    duration: 3500
  })
}

function dispatch(message) {
  window.dispatchEvent(new CustomEvent('bank-hr-realtime', { detail: message }))
}

function scheduleReconnect() {
  if (manualClose) return
  clearTimeout(reconnectTimer)
  reconnectTimer = window.setTimeout(() => {
    connectAdminSocket()
  }, 3000)
}

export function connectAdminSocket() {
  const url = buildSocketUrl()
  if (!url) return
  if (socket && (socket.readyState === WebSocket.OPEN || socket.readyState === WebSocket.CONNECTING)) {
    return
  }

  manualClose = false
  socket = new WebSocket(url)

  socket.onmessage = (event) => {
    try {
      const message = JSON.parse(event.data)
      if (!message || !message.type) return
      notify(message)
      dispatch(message)
    } catch (error) {
      console.error('socket message parse failed', error)
    }
  }

  socket.onclose = () => {
    socket = null
    scheduleReconnect()
  }

  socket.onerror = () => {
    if (socket) {
      socket.close()
    }
  }
}

export function disconnectAdminSocket() {
  manualClose = true
  clearTimeout(reconnectTimer)
  reconnectTimer = null
  if (socket) {
    socket.close()
    socket = null
  }
}
