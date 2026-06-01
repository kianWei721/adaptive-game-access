import request from './request'

export function register(data: {
  username: string
  password: string
  nickname?: string
  email?: string
  disabilityType?: string
}) {
  return request.post('/api/user/register', data)
}

export function login(data: { username: string; password: string }) {
  return request.post('/api/user/login', data)
}

export function getCurrentUser(userId: number) {
  return request.get('/api/user/current', { params: { userId } })
}

export function updateProfile(data: {
  userId: number
  nickname?: string
  email?: string
  disabilityType?: string
}) {
  return request.put('/api/user/profile-basic', data)
}
