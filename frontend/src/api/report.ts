import request from './request'

export function getUserReport(userId: number) {
  return request.get(`/api/report/user/${userId}`)
}

export function getSessionReport(sessionId: number) {
  return request.get(`/api/report/session/${sessionId}`)
}
