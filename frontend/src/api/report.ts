import type { CommonResult, SessionReport, UserReport } from '../types'
import request, { unwrapResponse } from './request'

export function getUserReport(userId: number) {
  return unwrapResponse(request.get<CommonResult<UserReport>>(`/api/report/user/${userId}`))
}

export function getSessionReport(sessionId: number) {
  return unwrapResponse(request.get<CommonResult<SessionReport>>(`/api/report/session/${sessionId}`))
}
