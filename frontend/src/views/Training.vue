<template>
  <div class="training-container">
    <el-card class="training-card">
      <template #header>
        <div class="card-header">
          <div>
            <span class="header-title">FPS Training Ground</span>
            <p class="header-tip">{{ modeDescription[mode] }}</p>
          </div>
          <el-radio-group v-model="mode" :disabled="isRunning" @change="resetTraining">
            <el-radio-button value="static_click">Static Target</el-radio-button>
            <el-radio-button value="moving_click">Moving Target</el-radio-button>
            <el-radio-button value="tracking">Tracking</el-radio-button>
            <el-radio-button value="reaction">Reaction Test</el-radio-button>
          </el-radio-group>
        </div>
      </template>

      <div class="canvas-wrapper">
        <canvas ref="canvasRef" width="800" height="600" @click="handleClick" @mousemove="handleMouseMove"></canvas>
      </div>

      <div class="controls">
        <div class="training-status">
          <el-tag :type="isRunning ? 'success' : 'info'">{{ isRunning ? '训练进行中' : '等待开始' }}</el-tag>
          <span>{{ statusText }}</span>
        </div>
        <el-space wrap>
          <el-button type="primary" size="large" @click="startTraining" :disabled="isRunning">Start</el-button>
          <el-button type="danger" size="large" @click="stopTraining" :disabled="!isRunning">Stop</el-button>
          <el-button size="large" @click="resetTraining" :disabled="isRunning">Reset</el-button>
        </el-space>
      </div>

      <div class="stats" v-if="sessionStats">
        <el-descriptions :column="3" border>
          <el-descriptions-item label="Shots">{{ sessionStats.totalShots }}</el-descriptions-item>
          <el-descriptions-item label="Hits">{{ sessionStats.totalHits }}</el-descriptions-item>
          <el-descriptions-item label="Hit Rate">{{ (sessionStats.hitRate * 100).toFixed(1) }}%</el-descriptions-item>
          <el-descriptions-item label="Avg Reaction">{{ sessionStats.avgReactionTimeMs }}ms</el-descriptions-item>
          <el-descriptions-item label="Overshoot">{{ sessionStats.overshootCount }}</el-descriptions-item>
          <el-descriptions-item label="Tremor Score">{{ sessionStats.tremorScore.toFixed(2) }}</el-descriptions-item>
        </el-descriptions>
      </div>
    </el-card>

    <el-card class="side-panel">
      <template #header>
        <div class="section-header">
          <span>训练提示</span>
          <el-icon><Aim /></el-icon>
        </div>
      </template>

      <ul class="training-tips">
        <li>保持手腕和鼠标移动放松，优先追求稳定而不是盲目追求速度。</li>
        <li>Tracking 模式重点观察准星是否能持续贴合目标边缘与中心。</li>
        <li>Reaction Test 中请等待目标出现，过早点击会被记为 EARLY。</li>
        <li>训练结束后可一键保存会话，供画像与推荐配置系统使用。</li>
      </ul>
    </el-card>

    <el-dialog v-model="showResults" title="Training Results" width="560px">
      <div v-if="sessionStats" class="result-dialog-content">
        <el-alert
          type="success"
          show-icon
          :closable="false"
          :description="`模式：${modeLabelMap[mode]}，时长 ${(sessionStats.durationMs / 1000).toFixed(1)} 秒`"
        />

        <el-descriptions :column="2" border>
          <el-descriptions-item label="Shots">{{ sessionStats.totalShots }}</el-descriptions-item>
          <el-descriptions-item label="Hits">{{ sessionStats.totalHits }}</el-descriptions-item>
          <el-descriptions-item label="Hit Rate">{{ (sessionStats.hitRate * 100).toFixed(1) }}%</el-descriptions-item>
          <el-descriptions-item label="Avg Click Offset">{{ sessionStats.avgClickOffset.toFixed(1) }} px</el-descriptions-item>
          <el-descriptions-item label="Avg Reaction">{{ sessionStats.avgReactionTimeMs }} ms</el-descriptions-item>
          <el-descriptions-item label="Overshoot">{{ sessionStats.overshootCount }}</el-descriptions-item>
          <el-descriptions-item label="Tremor Score">{{ sessionStats.tremorScore.toFixed(2) }}</el-descriptions-item>
          <el-descriptions-item label="Fatigue Score">{{ sessionStats.fatigueScore.toFixed(2) }}</el-descriptions-item>
        </el-descriptions>
      </div>

      <template #footer>
        <el-button @click="showResults = false">稍后保存</el-button>
        <el-button type="primary" :loading="saving" :disabled="sessionSaved || !sessionStats" @click="saveSession">
          {{ sessionSaved ? '已保存' : '保存到后端' }}
        </el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { Aim } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import { onBeforeUnmount, onMounted, reactive, ref } from 'vue'
import { createSession } from '../api/training'
import { useUserStore } from '../stores/user'

interface Target {
  id: number
  x: number
  y: number
  radius: number
  vx: number
  vy: number
  spawnedAt: number
  hue: number
  pulse: number
}

interface Feedback {
  x: number
  y: number
  text: string
  color: string
  life: number
  velocityY: number
}

interface MouseTracePoint {
  x: number
  y: number
  ts: number
}

interface ClickRecord {
  x: number
  y: number
  targetX: number
  targetY: number
  offset: number
  ts: number
  reactionTime: number
  hit: boolean
}

interface AccuracyPoint {
  ts: number
  score: number
}

interface SessionStats {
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
}

type TrainingMode = 'static_click' | 'moving_click' | 'tracking' | 'reaction'

const canvasWidth = 800
const canvasHeight = 600
const sessionLimitMs = 45000
const userStore = useUserStore()

const canvasRef = ref<HTMLCanvasElement | null>(null)
const mode = ref<TrainingMode>('static_click')
const isRunning = ref(false)
const showResults = ref(false)
const saving = ref(false)
const sessionSaved = ref(false)
const statusText = ref('点击 Start 进入训练场')
const sessionStats = ref<SessionStats | null>(null)
const mouse = reactive({ x: canvasWidth / 2, y: canvasHeight / 2 })
const feedbacks = reactive<Feedback[]>([])

const modeLabelMap: Record<TrainingMode, string> = {
  static_click: 'Static Target',
  moving_click: 'Moving Target',
  tracking: 'Tracking',
  reaction: 'Reaction Test',
}

const modeDescription: Record<TrainingMode, string> = {
  static_click: '随机生成静态目标，适合热身与基础点击精度训练。',
  moving_click: '目标会在场地内高速移动，适合动态甩枪与微调训练。',
  tracking: '持续用准星跟踪目标，通过贴合时间评估跟踪稳定性。',
  reaction: '在随机延迟后出现目标，评估警觉性与起手反应速度。',
}

let ctx: CanvasRenderingContext2D | null = null
let currentTarget: Target | null = null
let animationFrameId = 0
let autoStopTimer: number | null = null
let reactionTimer: number | null = null
let trackingRetargetAt = 0
let lastFrameTime = 0
let sessionStartAt = 0
let totalShots = 0
let totalHits = 0
let overshootCount = 0
let trackingSamples = 0
let trackingSuccessSamples = 0
let trackingScoreSum = 0
let lastTrackingSampleAt = 0
let trackingLockPendingSince = 0
let trackingLockedThisTarget = false
let lastDistance = Number.POSITIVE_INFINITY
let lastTrend = 0
let approachMinDistance = Number.POSITIVE_INFINITY
let lastOvershootAt = 0
let currentReactionTimedOut = false

const mouseTrace: MouseTracePoint[] = []
const clickRecords: ClickRecord[] = []
const reactionTimes: number[] = []
const clickOffsets: number[] = []
const accuracyTimeline: AccuracyPoint[] = []

function randomBetween(min: number, max: number) {
  return min + Math.random() * (max - min)
}

function clamp(value: number, min: number, max: number) {
  return Math.min(max, Math.max(min, value))
}

function average(values: number[]) {
  if (!values.length) {
    return 0
  }
  return values.reduce((sum, item) => sum + item, 0) / values.length
}

function getDistance(x1: number, y1: number, x2: number, y2: number) {
  return Math.hypot(x1 - x2, y1 - y2)
}

function getCanvasPoint(event: MouseEvent) {
  const canvas = canvasRef.value
  if (!canvas) {
    return { x: mouse.x, y: mouse.y }
  }
  const rect = canvas.getBoundingClientRect()
  const scaleX = canvas.width / rect.width
  const scaleY = canvas.height / rect.height
  return {
    x: (event.clientX - rect.left) * scaleX,
    y: (event.clientY - rect.top) * scaleY,
  }
}

function clearTimers() {
  if (autoStopTimer !== null) {
    window.clearTimeout(autoStopTimer)
    autoStopTimer = null
  }
  if (reactionTimer !== null) {
    window.clearTimeout(reactionTimer)
    reactionTimer = null
  }
}

function resetAnalyticsForTarget() {
  lastDistance = Number.POSITIVE_INFINITY
  lastTrend = 0
  approachMinDistance = Number.POSITIVE_INFINITY
  currentReactionTimedOut = false
  trackingLockedThisTarget = false
  trackingLockPendingSince = performance.now()
}

function spawnTarget(moving: boolean) {
  const radius = randomBetween(20, 28)
  const speedX = moving ? randomBetween(-180, 180) : 0
  const speedY = moving ? randomBetween(-160, 160) : 0
  currentTarget = {
    id: Date.now() + Math.floor(Math.random() * 1000),
    x: randomBetween(radius + 30, canvasWidth - radius - 30),
    y: randomBetween(radius + 30, canvasHeight - radius - 30),
    radius,
    vx: speedX,
    vy: speedY,
    spawnedAt: performance.now(),
    hue: mode.value === 'reaction' ? 45 : mode.value === 'tracking' ? 180 : 350,
    pulse: Math.random() * Math.PI * 2,
  }
  resetAnalyticsForTarget()
}

function scheduleReactionTarget() {
  if (reactionTimer !== null) {
    window.clearTimeout(reactionTimer)
  }

  currentTarget = null
  statusText.value = 'Wait... 目标将随机出现'
  reactionTimer = window.setTimeout(() => {
    spawnTarget(false)
    if (currentTarget) {
      currentTarget.hue = 160
      currentTarget.spawnedAt = performance.now()
    }
    statusText.value = 'NOW! 立即点击目标'
  }, randomBetween(1000, 3000))
}

function pushFeedback(text: string, x: number, y: number, color: string) {
  feedbacks.push({
    x,
    y,
    text,
    color,
    life: 1,
    velocityY: -28,
  })
}

function beginMode() {
  if (mode.value === 'reaction') {
    scheduleReactionTarget()
    return
  }

  spawnTarget(mode.value !== 'static_click')
  if (mode.value === 'tracking') {
    statusText.value = '跟随移动目标，尽量让准星贴住目标中心'
    trackingRetargetAt = performance.now() + randomBetween(2500, 4200)
  } else if (mode.value === 'moving_click') {
    statusText.value = '命中高速移动目标，练习甩枪与修正'
  } else {
    statusText.value = '精准点击随机静态目标'
  }
}

function resetSessionData() {
  totalShots = 0
  totalHits = 0
  overshootCount = 0
  trackingSamples = 0
  trackingSuccessSamples = 0
  trackingScoreSum = 0
  lastTrackingSampleAt = 0
  mouseTrace.splice(0, mouseTrace.length)
  clickRecords.splice(0, clickRecords.length)
  reactionTimes.splice(0, reactionTimes.length)
  clickOffsets.splice(0, clickOffsets.length)
  accuracyTimeline.splice(0, accuracyTimeline.length)
  feedbacks.splice(0, feedbacks.length)
  currentTarget = null
  sessionSaved.value = false
  showResults.value = false
  sessionStats.value = null
}

function sampleMouseTrace(points: MouseTracePoint[]) {
  return points.filter((_, index) => index % 4 === 0)
}

function calculateTremor(points: MouseTracePoint[]) {
  if (points.length < 3) {
    return 0
  }

  let jitterCount = 0
  let validSamples = 0

  // 中文注释：通过高频、短距离、方向快速反转的鼠标片段估算手抖强度。
  for (let index = 1; index < points.length - 1; index += 1) {
    const prev = points[index - 1]
    const current = points[index]
    const next = points[index + 1]

    const v1x = current.x - prev.x
    const v1y = current.y - prev.y
    const v2x = next.x - current.x
    const v2y = next.y - current.y
    const mag1 = Math.hypot(v1x, v1y)
    const mag2 = Math.hypot(v2x, v2y)
    const dt1 = current.ts - prev.ts
    const dt2 = next.ts - current.ts

    if (mag1 < 0.6 || mag1 > 10 || mag2 < 0.6 || mag2 > 10 || dt1 > 35 || dt2 > 35) {
      continue
    }

    const dot = v1x * v2x + v1y * v2y
    const cosine = dot / (mag1 * mag2)
    validSamples += 1

    if (cosine < -0.35) {
      jitterCount += 1
    }
  }

  if (!validSamples) {
    return 0
  }

  return clamp((jitterCount / validSamples) * 100, 0, 100)
}

function calculateFatigue(durationMs: number) {
  if (!accuracyTimeline.length) {
    return 0
  }

  const half = durationMs / 2
  const firstHalf = accuracyTimeline.filter((item) => item.ts <= half)
  const secondHalf = accuracyTimeline.filter((item) => item.ts > half)

  if (!firstHalf.length || !secondHalf.length) {
    return 0
  }

  const firstAccuracy = average(firstHalf.map((item) => item.score))
  const secondAccuracy = average(secondHalf.map((item) => item.score))
  const firstReaction = average(
    clickRecords.filter((item) => item.ts <= half && item.hit).map((item) => Math.max(0, 100 - item.reactionTime / 8)),
  )
  const secondReaction = average(
    clickRecords.filter((item) => item.ts > half && item.hit).map((item) => Math.max(0, 100 - item.reactionTime / 8)),
  )

  const firstScore = firstAccuracy * 0.75 + firstReaction * 0.25
  const secondScore = secondAccuracy * 0.75 + secondReaction * 0.25
  return clamp(firstScore - secondScore, 0, 100)
}

function buildSessionStats(): SessionStats {
  const durationMs = Math.max(1, Math.round(performance.now() - sessionStartAt))
  let computedShots = totalShots
  let computedHits = totalHits
  let hitRate = computedShots > 0 ? computedHits / computedShots : 0

  if (mode.value === 'tracking') {
    computedShots = trackingSamples
    computedHits = trackingSuccessSamples
    hitRate = trackingSamples > 0 ? trackingScoreSum / trackingSamples : 0
  }

  const stats: SessionStats = {
    durationMs,
    hitRate,
    avgClickOffset: average(clickOffsets),
    avgReactionTimeMs: Math.round(average(reactionTimes)),
    overshootCount,
    tremorScore: calculateTremor(mouseTrace),
    fatigueScore: calculateFatigue(durationMs),
    totalShots: computedShots,
    totalHits: computedHits,
    rawData: JSON.stringify({
      mode: mode.value,
      durationMs,
      mouseTrace: sampleMouseTrace(mouseTrace),
      clicks: clickRecords,
      accuracyTimeline,
      targetCount: computedShots,
    }),
  }

  return stats
}

function drawBackground(timestamp: number) {
  if (!ctx) {
    return
  }

  const gradient = ctx.createLinearGradient(0, 0, 0, canvasHeight)
  gradient.addColorStop(0, '#0a1222')
  gradient.addColorStop(1, '#050811')
  ctx.fillStyle = gradient
  ctx.fillRect(0, 0, canvasWidth, canvasHeight)

  ctx.strokeStyle = 'rgba(138, 247, 255, 0.08)'
  ctx.lineWidth = 1
  for (let x = 0; x <= canvasWidth; x += 40) {
    ctx.beginPath()
    ctx.moveTo(x, 0)
    ctx.lineTo(x, canvasHeight)
    ctx.stroke()
  }
  for (let y = 0; y <= canvasHeight; y += 40) {
    ctx.beginPath()
    ctx.moveTo(0, y)
    ctx.lineTo(canvasWidth, y)
    ctx.stroke()
  }

  const scanLineY = ((timestamp / 9) % canvasHeight)
  ctx.fillStyle = 'rgba(138, 247, 255, 0.05)'
  ctx.fillRect(0, scanLineY, canvasWidth, 14)
}

function drawTarget(target: Target) {
  if (!ctx) {
    return
  }

  const pulseRadius = target.radius + Math.sin(target.pulse) * 2.5
  const glowColor = `hsla(${target.hue}, 100%, 70%, 0.95)`

  ctx.save()
  ctx.shadowBlur = 22
  ctx.shadowColor = glowColor
  ctx.fillStyle = `hsla(${target.hue}, 90%, 58%, 0.92)`
  ctx.strokeStyle = '#f6fbff'
  ctx.lineWidth = 3
  ctx.beginPath()
  ctx.arc(target.x, target.y, pulseRadius, 0, Math.PI * 2)
  ctx.fill()
  ctx.stroke()

  ctx.beginPath()
  ctx.arc(target.x, target.y, pulseRadius * 0.46, 0, Math.PI * 2)
  ctx.strokeStyle = 'rgba(255, 255, 255, 0.65)'
  ctx.lineWidth = 1.5
  ctx.stroke()
  ctx.restore()
}

function drawCrosshair() {
  if (!ctx) {
    return
  }

  const { x, y } = mouse
  ctx.save()
  ctx.strokeStyle = '#8af7ff'
  ctx.lineWidth = 2
  ctx.shadowBlur = 12
  ctx.shadowColor = '#8af7ff'

  ctx.beginPath()
  ctx.moveTo(x - 18, y)
  ctx.lineTo(x - 5, y)
  ctx.moveTo(x + 5, y)
  ctx.lineTo(x + 18, y)
  ctx.moveTo(x, y - 18)
  ctx.lineTo(x, y - 5)
  ctx.moveTo(x, y + 5)
  ctx.lineTo(x, y + 18)
  ctx.stroke()

  ctx.beginPath()
  ctx.arc(x, y, 4, 0, Math.PI * 2)
  ctx.stroke()
  ctx.restore()
}

function drawFeedbacks() {
  const context = ctx
  if (!context) {
    return
  }

  feedbacks.forEach((feedback) => {
    context.save()
    context.globalAlpha = feedback.life
    context.fillStyle = feedback.color
    context.font = 'bold 18px sans-serif'
    context.textAlign = 'center'
    context.fillText(feedback.text, feedback.x, feedback.y)
    context.restore()
  })
}

function drawHud() {
  if (!ctx) {
    return
  }

  const elapsed = isRunning.value ? Math.max(0, performance.now() - sessionStartAt) : sessionStats.value?.durationMs || 0
  const remain = Math.max(0, (sessionLimitMs - elapsed) / 1000)

  ctx.save()
  ctx.fillStyle = 'rgba(8, 14, 28, 0.78)'
  ctx.fillRect(16, 16, 250, 74)
  ctx.strokeStyle = 'rgba(138, 247, 255, 0.18)'
  ctx.strokeRect(16, 16, 250, 74)
  ctx.fillStyle = '#f4f7ff'
  ctx.font = 'bold 16px sans-serif'
  ctx.fillText(modeLabelMap[mode.value], 28, 42)
  ctx.font = '13px sans-serif'
  ctx.fillStyle = '#9bb2d1'
  ctx.fillText(`Time Left: ${remain.toFixed(1)}s`, 28, 64)
  ctx.fillText(`Shots: ${mode.value === 'tracking' ? trackingSamples : totalShots}  Hits: ${mode.value === 'tracking' ? trackingSuccessSamples : totalHits}`, 28, 84)
  ctx.restore()

  if (!isRunning.value && !sessionStats.value) {
    ctx.save()
    ctx.fillStyle = 'rgba(6, 11, 22, 0.64)'
    ctx.fillRect(180, 248, 440, 104)
    ctx.strokeStyle = 'rgba(138, 247, 255, 0.2)'
    ctx.strokeRect(180, 248, 440, 104)
    ctx.fillStyle = '#f4f7ff'
    ctx.font = 'bold 26px sans-serif'
    ctx.textAlign = 'center'
    ctx.fillText('Adaptive Aim Trainer Ready', canvasWidth / 2, 290)
    ctx.font = '15px sans-serif'
    ctx.fillStyle = '#9bb2d1'
    ctx.fillText(modeDescription[mode.value], canvasWidth / 2, 320)
    ctx.restore()
  }
}

function drawScene(timestamp: number) {
  drawBackground(timestamp)
  if (currentTarget) {
    drawTarget(currentTarget)
  }
  drawFeedbacks()
  drawCrosshair()
  drawHud()
}

function updateFeedbacks(deltaSeconds: number) {
  for (let index = feedbacks.length - 1; index >= 0; index -= 1) {
    const feedback = feedbacks[index]
    feedback.y += feedback.velocityY * deltaSeconds
    feedback.life -= deltaSeconds * 1.5
    if (feedback.life <= 0) {
      feedbacks.splice(index, 1)
    }
  }
}

function updateTarget(deltaSeconds: number, now: number) {
  if (!currentTarget) {
    return
  }

  currentTarget.pulse += deltaSeconds * 4

  if (mode.value === 'moving_click' || mode.value === 'tracking') {
    currentTarget.x += currentTarget.vx * deltaSeconds
    currentTarget.y += currentTarget.vy * deltaSeconds

    if (currentTarget.x < currentTarget.radius || currentTarget.x > canvasWidth - currentTarget.radius) {
      currentTarget.vx *= -1
      currentTarget.x = clamp(currentTarget.x, currentTarget.radius, canvasWidth - currentTarget.radius)
    }
    if (currentTarget.y < currentTarget.radius || currentTarget.y > canvasHeight - currentTarget.radius) {
      currentTarget.vy *= -1
      currentTarget.y = clamp(currentTarget.y, currentTarget.radius, canvasHeight - currentTarget.radius)
    }
  }

  // 中文注释：Tracking 模式会周期性更换目标位置，模拟实战中不断移动的敌人路径。
  if (mode.value === 'tracking') {
    if (now >= trackingRetargetAt) {
      spawnTarget(true)
      trackingRetargetAt = now + randomBetween(2500, 4200)
    }

    if (now - lastTrackingSampleAt >= 80) {
      const distance = getDistance(mouse.x, mouse.y, currentTarget.x, currentTarget.y)
      const closeness = clamp(1 - distance / (currentTarget.radius * 2.8), 0, 1)
      trackingScoreSum += closeness
      trackingSamples += 1
      if (distance <= currentTarget.radius * 1.1) {
        trackingSuccessSamples += 1
        if (!trackingLockedThisTarget) {
          reactionTimes.push(Math.round(now - trackingLockPendingSince))
          trackingLockedThisTarget = true
        }
      }
      accuracyTimeline.push({ ts: now - sessionStartAt, score: closeness * 100 })
      lastTrackingSampleAt = now
    }
  }

  if (mode.value === 'reaction' && !currentReactionTimedOut && now - currentTarget.spawnedAt > 1800) {
    currentReactionTimedOut = true
    totalShots += 1
    accuracyTimeline.push({ ts: now - sessionStartAt, score: 0 })
    pushFeedback('TIME OUT', currentTarget.x, currentTarget.y - 22, '#ff9f68')
    scheduleReactionTarget()
  }
}

function animationLoop(timestamp: number) {
  const deltaSeconds = lastFrameTime ? (timestamp - lastFrameTime) / 1000 : 0
  lastFrameTime = timestamp

  updateFeedbacks(deltaSeconds)
  if (isRunning.value) {
    updateTarget(deltaSeconds, timestamp)
  }
  drawScene(timestamp)

  animationFrameId = window.requestAnimationFrame(animationLoop)
}

function trackOvershoot(now: number, x: number, y: number) {
  if (!currentTarget || !isRunning.value) {
    return
  }

  const distance = getDistance(x, y, currentTarget.x, currentTarget.y)
  const trend = distance < lastDistance - 0.5 ? -1 : distance > lastDistance + 0.5 ? 1 : lastTrend

  if (trend === -1) {
    approachMinDistance = Math.min(approachMinDistance, distance)
  }

  // 中文注释：当鼠标先逼近中心、再迅速远离时，近似判定为一次过冲行为。
  if (lastTrend === -1 && trend === 1 && approachMinDistance < currentTarget.radius * 0.45 && now - lastOvershootAt > 120) {
    overshootCount += 1
    lastOvershootAt = now
    approachMinDistance = Number.POSITIVE_INFINITY
  }

  lastTrend = trend
  lastDistance = distance
}

function handleMouseMove(event: MouseEvent) {
  const point = getCanvasPoint(event)
  mouse.x = point.x
  mouse.y = point.y

  if (!isRunning.value) {
    return
  }

  const now = performance.now()
  mouseTrace.push({ x: point.x, y: point.y, ts: now - sessionStartAt })
  trackOvershoot(now, point.x, point.y)
}

function recordClick(point: { x: number; y: number }, now: number, hit: boolean, targetSnapshot: Target | null, reactionTime: number, offset: number) {
  clickRecords.push({
    x: point.x,
    y: point.y,
    targetX: targetSnapshot?.x ?? point.x,
    targetY: targetSnapshot?.y ?? point.y,
    offset,
    ts: now - sessionStartAt,
    reactionTime,
    hit,
  })
}

function handleClick(event: MouseEvent) {
  const point = getCanvasPoint(event)
  mouse.x = point.x
  mouse.y = point.y

  if (!isRunning.value) {
    return
  }

  const now = performance.now()
  const targetSnapshot = currentTarget

  if (mode.value === 'tracking') {
    totalShots += 1
    const hit = !!targetSnapshot && getDistance(point.x, point.y, targetSnapshot.x, targetSnapshot.y) <= targetSnapshot.radius
    const offset = targetSnapshot ? getDistance(point.x, point.y, targetSnapshot.x, targetSnapshot.y) : 0
    recordClick(point, now, hit, targetSnapshot, hit ? Math.round(now - targetSnapshot.spawnedAt) : 0, offset)
    accuracyTimeline.push({ ts: now - sessionStartAt, score: hit ? 100 : 0 })
    if (hit) {
      totalHits += 1
      clickOffsets.push(offset)
      pushFeedback('LOCK', point.x, point.y - 18, '#67f5b8')
    } else {
      pushFeedback('MISS', point.x, point.y - 18, '#ff6b81')
    }
    return
  }

  if (mode.value === 'reaction' && !targetSnapshot) {
    totalShots += 1
    accuracyTimeline.push({ ts: now - sessionStartAt, score: 0 })
    recordClick(point, now, false, null, 0, 0)
    pushFeedback('EARLY', point.x, point.y - 18, '#ffd166')
    scheduleReactionTarget()
    return
  }

  totalShots += 1

  if (!targetSnapshot) {
    accuracyTimeline.push({ ts: now - sessionStartAt, score: 0 })
    recordClick(point, now, false, null, 0, 0)
    pushFeedback('MISS', point.x, point.y - 18, '#ff6b81')
    return
  }

  const offset = getDistance(point.x, point.y, targetSnapshot.x, targetSnapshot.y)
  const reactionTime = Math.max(0, Math.round(now - targetSnapshot.spawnedAt))
  const hit = offset <= targetSnapshot.radius
  recordClick(point, now, hit, targetSnapshot, reactionTime, offset)

  if (hit) {
    totalHits += 1
    clickOffsets.push(offset)
    reactionTimes.push(reactionTime)
    accuracyTimeline.push({ ts: now - sessionStartAt, score: 100 })
    pushFeedback(mode.value === 'reaction' ? `${reactionTime}ms` : 'HIT', point.x, point.y - 18, '#67f5b8')

    if (mode.value === 'static_click') {
      spawnTarget(false)
    } else if (mode.value === 'moving_click') {
      spawnTarget(true)
    } else if (mode.value === 'reaction') {
      scheduleReactionTarget()
    }
  } else {
    accuracyTimeline.push({ ts: now - sessionStartAt, score: 0 })
    pushFeedback('MISS', point.x, point.y - 18, '#ff6b81')
    if (mode.value === 'reaction') {
      scheduleReactionTarget()
    }
  }
}

function startTraining() {
  if (!userStore.userId) {
    ElMessage.warning('请先登录后再开始训练')
    return
  }

  resetSessionData()
  isRunning.value = true
  sessionStartAt = performance.now()
  lastFrameTime = 0
  mouseTrace.push({ x: mouse.x, y: mouse.y, ts: 0 })
  beginMode()
  autoStopTimer = window.setTimeout(() => {
    stopTraining()
  }, sessionLimitMs)
}

function stopTraining() {
  if (!isRunning.value) {
    return
  }

  isRunning.value = false
  clearTimers()
  sessionStats.value = buildSessionStats()
  showResults.value = true
  statusText.value = '训练结束，可查看结果并保存到后端'
}

function resetTraining() {
  if (isRunning.value) {
    return
  }

  clearTimers()
  currentTarget = null
  feedbacks.splice(0, feedbacks.length)
  sessionSaved.value = false
  showResults.value = false
  sessionStats.value = null
  statusText.value = '点击 Start 进入训练场'
  drawScene(performance.now())
}

async function saveSession() {
  if (!userStore.userId || !sessionStats.value) {
    return
  }

  saving.value = true
  try {
    await createSession({
      userId: userStore.userId,
      sessionType: mode.value,
      durationMs: sessionStats.value.durationMs,
      hitRate: Number(sessionStats.value.hitRate.toFixed(4)),
      avgClickOffset: Number(sessionStats.value.avgClickOffset.toFixed(4)),
      avgReactionTimeMs: sessionStats.value.avgReactionTimeMs,
      overshootCount: sessionStats.value.overshootCount,
      tremorScore: Number(sessionStats.value.tremorScore.toFixed(4)),
      fatigueScore: Number(sessionStats.value.fatigueScore.toFixed(4)),
      totalShots: sessionStats.value.totalShots,
      totalHits: sessionStats.value.totalHits,
      rawData: sessionStats.value.rawData,
    })
    sessionSaved.value = true
    ElMessage.success('训练结果已保存')
  } catch {
    // 由拦截器统一处理错误提示
  } finally {
    saving.value = false
  }
}

onMounted(() => {
  ctx = canvasRef.value?.getContext('2d') ?? null
  animationFrameId = window.requestAnimationFrame(animationLoop)
})

onBeforeUnmount(() => {
  clearTimers()
  window.cancelAnimationFrame(animationFrameId)
})
</script>

<style scoped>
.training-container {
  display: grid;
  grid-template-columns: minmax(0, 1fr) 320px;
  gap: 20px;
}

.training-card {
  min-width: 0;
}

.card-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
}

.header-title {
  display: block;
  font-size: 20px;
  font-weight: 700;
  color: #f4f7ff;
}

.header-tip {
  margin-top: 8px;
  color: #8ba0bf;
  font-size: 13px;
}

.canvas-wrapper {
  padding: 10px;
  border-radius: 24px;
  background: linear-gradient(180deg, rgba(10, 18, 34, 0.92), rgba(6, 11, 22, 0.96));
  border: 1px solid rgba(138, 247, 255, 0.12);
}

.canvas-wrapper canvas {
  width: 100%;
  max-width: 800px;
  display: block;
  margin: 0 auto;
  border-radius: 18px;
  background: #08101d;
  box-shadow: inset 0 0 0 1px rgba(138, 247, 255, 0.12), 0 20px 48px rgba(0, 0, 0, 0.28);
}

.controls {
  margin-top: 18px;
  display: flex;
  justify-content: space-between;
  gap: 16px;
  align-items: center;
  flex-wrap: wrap;
}

.training-status {
  display: flex;
  align-items: center;
  gap: 12px;
  color: #9bb2d1;
}

.stats {
  margin-top: 20px;
}

.side-panel {
  height: fit-content;
}

.section-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.training-tips {
  margin: 0;
  padding-left: 18px;
  display: flex;
  flex-direction: column;
  gap: 14px;
  color: #b5c4db;
  line-height: 1.7;
}

.result-dialog-content {
  display: flex;
  flex-direction: column;
  gap: 18px;
}

@media (max-width: 1180px) {
  .training-container {
    grid-template-columns: 1fr;
  }

  .card-header {
    flex-direction: column;
    align-items: flex-start;
  }
}
</style>
