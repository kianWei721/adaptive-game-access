import request from './request'

export function generateProfile(userId: number) {
  return request.post(`/api/profile/generate/${userId}`)
}

export function getCurrentProfile(userId: number) {
  return request.get('/api/profile/current', { params: { userId } })
}

export function getProfile(userId: number) {
  return request.get(`/api/profile/${userId}`)
}
