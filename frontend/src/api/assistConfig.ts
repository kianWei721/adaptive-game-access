import type { AssistConfig, CommonResult } from '../types'
import request, { unwrapResponse } from './request'

export interface AssistConfigPayload {
  userId: number
  configName: string
  mouseSmoothing: number
  fineAimSlowdown: number
  tremorFilter: number
  overshootDamping: number
  clickDebounceMs: number
  adsToggle: boolean
  sprintToggle: boolean
  crouchToggle: boolean
}

export function recommendConfig(userId: number) {
  return unwrapResponse(request.post<CommonResult<AssistConfig>>(`/api/assist-config/recommend/${userId}`))
}

export function createConfig(data: AssistConfigPayload) {
  return unwrapResponse(request.post<CommonResult<number>>('/api/assist-config', data))
}

export function updateConfig(id: number, data: AssistConfigPayload) {
  return unwrapResponse(request.put<CommonResult<null>>(`/api/assist-config/${id}`, data))
}

export function listConfigs(userId: number) {
  return unwrapResponse(request.get<CommonResult<AssistConfig[]>>('/api/assist-config/list', { params: { userId } }))
}

export function getCurrentConfig(userId: number) {
  return unwrapResponse(request.get<CommonResult<AssistConfig | null>>('/api/assist-config/current', { params: { userId } }))
}

export function enableConfig(id: number) {
  return unwrapResponse(request.put<CommonResult<null>>(`/api/assist-config/${id}/enable`))
}

export function deleteConfig(id: number) {
  return unwrapResponse(request.delete<CommonResult<null>>(`/api/assist-config/${id}`))
}
