import request from './request'

export function createSession(data: Record<string, unknown>) {
  return request.post('/api/training/session', data)
}

export function getSessionPage(params: {
  userId: number
  pageNum: number
  pageSize: number
}) {
  return request.get('/api/training/session/page', { params })
}

export function getSession(id: number) {
  return request.get(`/api/training/session/${id}`)
}

export function getStatistics(userId: number) {
  return request.get('/api/training/statistics', { params: { userId } })
}
