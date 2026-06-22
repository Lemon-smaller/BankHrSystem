import request from './request'

export const login = (data) => request.post('/admin-api/login', data)

export const dashboardApi = {
  overview: () => request.get('/admin-api/dashboard/overview'),
  livePerformance: () => request.get('/admin-api/dashboard/live-performance'),
  attendanceChart: (params) => request.get('/admin-api/dashboard/attendance-chart', { params }),
  performanceChart: () => request.get('/admin-api/dashboard/performance-chart'),
  trainingChart: () => request.get('/admin-api/dashboard/training-chart'),
  collaborationGraph: () => request.get('/admin-api/dashboard/collaboration-graph'),
  runAnalysis: () => request.post('/admin-api/dashboard/analysis/run')
}

export const employeeApi = {
  page: (params) => request.get('/admin-api/employees', { params }),
  create: (data) => request.post('/admin-api/employees', data),
  update: (id, data) => request.put(`/admin-api/employees/${id}`, data),
  remove: (id) => request.delete(`/admin-api/employees/${id}`)
}

export const departmentApi = {
  list: () => request.get('/admin-api/departments'),
  create: (data) => request.post('/admin-api/departments', data),
  update: (id, data) => request.put(`/admin-api/departments/${id}`, data),
  remove: (id) => request.delete(`/admin-api/departments/${id}`)
}

export const attendanceApi = {
  page: (params) => request.get('/admin-api/attendance/list', { params }),
  stats: (params) => request.get('/admin-api/attendance/stats', { params }),
  rule: () => request.get('/admin-api/attendance/rule'),
  updateRule: (data) => request.put('/admin-api/attendance/rule', data),
  update: (id, data) => request.put(`/admin-api/attendance/${id}`, data),
  approve: (id, approved) => request.put(`/admin-api/leave/${id}/approve`, null, { params: { approved } })
}

export const performanceApi = {
  page: (params) => request.get('/admin-api/performance/list', { params }),
  create: (data) => request.post('/admin-api/performance', data),
  update: (id, data) => request.put(`/admin-api/performance/${id}`, data),
  remove: (id) => request.delete(`/admin-api/performance/${id}`),
  trend: () => request.get('/admin-api/performance/trend'),
  distribution: (params) => request.get('/admin-api/performance/distribution', { params })
}

export const trainingApi = {
  page: (params) => request.get('/admin-api/training/list', { params }),
  create: (data) => request.post('/admin-api/training', data),
  update: (id, data) => request.put(`/admin-api/training/${id}`, data),
  remove: (id) => request.delete(`/admin-api/training/${id}`),
  chart: () => request.get('/admin-api/training/chart')
}

export const alertApi = {
  page: (params) => request.get('/admin-api/alerts', { params }),
  handled: (id) => request.put(`/admin-api/alerts/${id}/handled`),
  producerStatus: () => request.get('/admin-api/alerts/producer/status'),
  toggleProducer: (enabled) => request.put('/admin-api/alerts/producer/toggle', null, { params: { enabled } })
}
