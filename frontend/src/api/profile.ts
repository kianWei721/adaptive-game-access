import type { CommonResult, UserProfile } from '../types'
import request, { unwrapResponse } from './request'

export function generateProfile(userId: number) {
  return unwrapResponse(request.post<CommonResult<UserProfile>>(`/api/profile/generate/${userId}`))
}

export function getCurrentProfile(userId: number) {
  return unwrapResponse(request.get<CommonResult<UserProfile | null>>('/api/profile/current', { params: { userId } }))
}

export function getProfile(userId: number) {
  return unwrapResponse(request.get<CommonResult<UserProfile | null>>(`/api/profile/${userId}`))
}
