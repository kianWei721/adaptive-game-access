import type { CommonResult, User } from '../types'
import request, { unwrapResponse } from './request'

export function register(data: {
  username: string
  password: string
  nickname?: string
  email?: string
  disabilityType?: string
}) {
  return unwrapResponse(request.post<CommonResult<User>>('/api/user/register', data))
}

export function login(data: { username: string; password: string }) {
  return unwrapResponse(request.post<CommonResult<User>>('/api/user/login', data))
}

export function getCurrentUser(userId: number) {
  return unwrapResponse(request.get<CommonResult<User>>('/api/user/current', { params: { userId } }))
}

export function updateProfile(data: {
  nickname?: string
  email?: string
  disabilityType?: string
  userId: number
}) {
  return unwrapResponse(request.put<CommonResult<null>>('/api/user/profile-basic', data))
}
