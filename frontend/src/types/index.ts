// TypeScript 类型定义

export interface CommonResult<T> {
  code: number
  message: string
  data: T
}

export interface PageResult<T> {
  list: T[]
  total: number
}

export interface User {
  id: number
  username: string
  nickname: string
  email: string
  disabilityType: string
  status: number
  createTime: string
}

export interface TrainingSession {
  id: number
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
  createTime: string
}

export interface UserProfile {
  id: number
  userId: number
  tremorScore: number
  overshootCount: number
  clickStability: number
  avgReactionTimeMs: number
  fatigueScore: number
  overallScore: number
  recommendation: string
  createTime: string
  updateTime: string
}

export interface AssistConfig {
  id: number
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
  enabled: boolean
  source: string
  createTime: string
  updateTime: string
}

export interface TrainingStatistics {
  totalSessions: number
  avgHitRate: number
  avgReactionTimeMs: number
  totalTrainingTimeMs: number
}

export interface UserReport {
  user: User
  profile: UserProfile
  recentSessions: TrainingSession[]
  currentConfig: AssistConfig
  statistics: TrainingStatistics
}

export interface SessionReport {
  session: TrainingSession
  profile: UserProfile
}
