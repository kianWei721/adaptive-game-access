import type { CommonResult, PageResult, TrainingSession, TrainingStatistics } from '../types'
import request, { unwrapResponse } from './request'

export function createSession(data: {
  userId: number
  sessionType: string
  durationMs: number
  hitRate: number
  avgClickOffset: number
  avgReactionTimeMs: number
  overshootCount: number
  tremorScore: number
  fatigueScore: number
  totalShots: number
  totalHits: number
  rawData: string
}) {
  return unwrapResponse(request.post<CommonResult<number>>('/api/training/session', data))
}

export function getSessionPage(params: { userId: number; pageNum: number; pageSize: number }) {
  return unwrapResponse(request.get<CommonResult<PageResult<TrainingSession>>>('/api/training/session/page', { params }))
}

export function getSession(id: number) {
  return unwrapResponse(request.get<CommonResult<TrainingSession>>(`/api/training/session/${id}`))
}

export function getStatistics(userId: number) {
  return unwrapResponse(request.get<CommonResult<TrainingStatistics>>('/api/training/statistics', { params: { userId } }))
}
