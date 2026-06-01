import request from './request'

export function recommendConfig(userId: number) {
  return request.post(`/api/assist-config/recommend/${userId}`)
}

export function createConfig(data: Record<string, unknown>) {
  return request.post('/api/assist-config', data)
}

export function updateConfig(id: number, data: Record<string, unknown>) {
  return request.put(`/api/assist-config/${id}`, data)
}

export function listConfigs(userId: number) {
  return request.get('/api/assist-config/list', { params: { userId } })
}

export function getCurrentConfig(userId: number) {
  return request.get('/api/assist-config/current', { params: { userId } })
}

export function enableConfig(id: number) {
  return request.put(`/api/assist-config/${id}/enable`)
}

export function deleteConfig(id: number) {
  return request.delete(`/api/assist-config/${id}`)
}
