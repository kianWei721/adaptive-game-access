<template>
  <div class="training-container">
    <el-card>
      <template #header>
        <div class="card-header">
          <span class="title">FPS 训练场</span>
          <el-radio-group v-model="mode" :disabled="isRunning" @change="resetTraining" size="small">
            <el-radio-button value="static_click">静态目标</el-radio-button>
            <el-radio-button value="moving_click">移动目标</el-radio-button>
            <el-radio-button value="tracking">准星跟随</el-radio-button>
            <el-radio-button value="reaction">反应测试</el-radio-button>
          </el-radio-group>
        </div>
      </template>

      <!-- Canvas 训练区域 -->
      <div class="canvas-wrapper" ref="canvasWrapper">
        <canvas
          ref="canvasRef"
          :width="canvasWidth"
          :height="canvasHeight"
          @click="handleClick"
          @mousemove="handleMouseMove"
          class="training-canvas"
        ></canvas>
      </div>

      <!-- 控制按钮 -->
      <div class="controls">
        <el-button type="primary" @click="startTraining" :disabled="isRunning">开始训练</el-button>
        <el-button type="danger" @click="stopTraining" :disabled="!isRunning">结束训练</el-button>
        <span class="timer" v-if="isRunning">⏱ {{ elapsed }}s</span>
      </div>

      <!-- 实时统计 -->
      <div class="stats" v-if="sessionComplete">
        <el-descriptions title="训练结果" :column="3" border>
          <el-descriptions-item label="总射击">{{ result.totalShots }}</el-descriptions-item>
          <el-descriptions-item label="命中">{{ result.totalHits }}</el-descriptions-item>
          <el-descriptions-item label="命中率">{{ (result.hitRate * 100).toFixed(1) }}%</el-descriptions-item>
          <el-descriptions-item label="平均反应">{{ result.avgReactionTimeMs }}ms</el-descriptions-item>
          <el-descriptions-item label="过冲次数">{{ result.overshootCount }}</el-descriptions-item>
          <el-descriptions-item label="抖动评分">{{ result.tremorScore.toFixed(1) }}</el-descriptions-item>
          <el-descriptions-item label="平均偏移">{{ result.avgClickOffset.toFixed(1) }}px</el-descriptions-item>
          <el-descriptions-item label="疲劳评分">{{ result.fatigueScore.toFixed(1) }}</el-descriptions-item>
        </el-descriptions>
        <el-button type="success" style="margin-top: 16px" @click="saveSession" :loading="saving">保存训练数据</el-button>
      </div>
    </el-card>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted, onUnmounted } from 'vue'
import { ElMessage } from 'element-plus'
import { createSession } from '../api/training'
import { useUserStore } from '../stores/user'

const userStore = useUserStore()

// Canvas 相关
const canvasRef = ref<HTMLCanvasElement | null>(null)
const canvasWrapper = ref<HTMLDivElement | null>(null)
const canvasWidth = 800
const canvasHeight = 500

// 训练状态
const mode = ref('static_click')
const isRunning = ref(false)
const sessionComplete = ref(false)
const saving = ref(false)
const elapsed = ref(0)

// 鼠标位置
const mouseX = ref(0)
const mouseY = ref(0)

// 目标
interface Target {
  x: number
  y: number
  radius: number
  vx: number
  vy: number
  spawnTime: number
  active: boolean
}

const target = ref<Target>({
  x: 400, y: 250, radius: 20, vx: 0, vy: 0, spawnTime: 0, active: false,
})

// 数据采集
interface ClickRecord {
  x: number
  y: number
  targetX: number
  targetY: number
  distance: number
  time: number
  hit: boolean
  reactionMs: number
}

interface MouseRecord {
  x: number
  y: number
  time: number
}

const clicks = ref<ClickRecord[]>([])
const mousePath = ref<MouseRecord[]>([])
const hitFeedbacks = ref<{ x: number; y: number; hit: boolean; time: number }[]>([])

// 反应测试专用
const reactionPhase = ref<'wait' | 'ready' | 'go' | 'done'>('wait')
const reactionStartTime = ref(0)

// 准星跟随专用
const trackingScores = ref<number[]>([])

// 训练结果
const result = ref({
  totalShots: 0,
  totalHits: 0,
  hitRate: 0,
  avgReactionTimeMs: 0,
  overshootCount: 0,
  tremorScore: 0,
  avgClickOffset: 0,
  fatigueScore: 0,
})

// 计时器和动画
let animationId = 0
let timerInterval: ReturnType<typeof setInterval> | null = null
let startTime = 0

function startTraining() {
  resetTraining()
  isRunning.value = true
  sessionComplete.value = false
  startTime = Date.now()
  elapsed.value = 0

  timerInterval = setInterval(() => {
    elapsed.value = Math.floor((Date.now() - startTime) / 1000)
  }, 1000)

  spawnTarget()
  animate()
}

function stopTraining() {
  isRunning.value = false
  if (timerInterval) {
    clearInterval(timerInterval)
    timerInterval = null
  }
  if (animationId) {
    cancelAnimationFrame(animationId)
    animationId = 0
  }
  calculateResults()
  sessionComplete.value = true
}

function resetTraining() {
  clicks.value = []
  mousePath.value = []
  hitFeedbacks.value = []
  trackingScores.value = []
  sessionComplete.value = false
  elapsed.value = 0
  reactionPhase.value = 'wait'
  target.value.active = false
}

function spawnTarget() {
  const margin = 40
  const t = target.value
  t.x = margin + Math.random() * (canvasWidth - margin * 2)
  t.y = margin + Math.random() * (canvasHeight - margin * 2)
  t.radius = mode.value === 'reaction' ? 25 : 18 + Math.random() * 12
  t.spawnTime = Date.now()
  t.active = true

  if (mode.value === 'moving_click') {
    const speed = 1.5 + Math.random() * 2
    const angle = Math.random() * Math.PI * 2
    t.vx = Math.cos(angle) * speed
    t.vy = Math.sin(angle) * speed
  } else {
    t.vx = 0
    t.vy = 0
  }

  if (mode.value === 'tracking') {
    const speed = 1 + Math.random() * 1.5
    const angle = Math.random() * Math.PI * 2
    t.vx = Math.cos(angle) * speed
    t.vy = Math.sin(angle) * speed
  }

  if (mode.value === 'reaction') {
    t.active = false
    reactionPhase.value = 'ready'
    const delay = 1000 + Math.random() * 2000
    setTimeout(() => {
      if (isRunning.value) {
        t.active = true
        t.spawnTime = Date.now()
        reactionPhase.value = 'go'
        reactionStartTime.value = Date.now()
      }
    }, delay)
  }
}

function handleClick(e: MouseEvent) {
  if (!isRunning.value) return
  const rect = canvasRef.value!.getBoundingClientRect()
  const x = e.clientX - rect.left
  const y = e.clientY - rect.top
  const t = target.value

  if (mode.value === 'tracking') return // 跟随模式不需要点击

  if (mode.value === 'reaction' && reactionPhase.value !== 'go') {
    if (reactionPhase.value === 'ready') {
      // 过早点击
      ElMessage.warning('太早了！等目标出现再点击')
    }
    return
  }

  const dist = Math.sqrt((x - t.x) ** 2 + (y - t.y) ** 2)
  const hit = dist <= t.radius && t.active
  const reactionMs = t.spawnTime > 0 ? Date.now() - t.spawnTime : 0

  clicks.value.push({
    x, y,
    targetX: t.x, targetY: t.y,
    distance: dist,
    time: Date.now(),
    hit,
    reactionMs,
  })

  // 命中反馈
  hitFeedbacks.value.push({ x, y, hit, time: Date.now() })

  if (hit || mode.value === 'reaction') {
    // 生成新目标
    setTimeout(() => spawnTarget(), 300)
    target.value.active = false
  }
}

function handleMouseMove(e: MouseEvent) {
  const rect = canvasRef.value!.getBoundingClientRect()
  mouseX.value = e.clientX - rect.left
  mouseY.value = e.clientY - rect.top

  if (isRunning.value) {
    mousePath.value.push({
      x: mouseX.value,
      y: mouseY.value,
      time: Date.now(),
    })

    // 跟随模式：记录距离评分
    if (mode.value === 'tracking' && target.value.active) {
      const dist = Math.sqrt(
        (mouseX.value - target.value.x) ** 2 +
        (mouseY.value - target.value.y) ** 2
      )
      trackingScores.value.push(dist)
    }
  }
}

function animate() {
  if (!isRunning.value) return

  const ctx = canvasRef.value?.getContext('2d')
  if (!ctx) return

  // 清空画布
  ctx.fillStyle = '#1a1a2e'
  ctx.fillRect(0, 0, canvasWidth, canvasHeight)

  // 绘制网格
  ctx.strokeStyle = '#2a2a3e'
  ctx.lineWidth = 0.5
  for (let x = 0; x < canvasWidth; x += 40) {
    ctx.beginPath()
    ctx.moveTo(x, 0)
    ctx.lineTo(x, canvasHeight)
    ctx.stroke()
  }
  for (let y = 0; y < canvasHeight; y += 40) {
    ctx.beginPath()
    ctx.moveTo(0, y)
    ctx.lineTo(canvasWidth, y)
    ctx.stroke()
  }

  const t = target.value

  // 更新移动目标位置
  if (t.active && (mode.value === 'moving_click' || mode.value === 'tracking')) {
    t.x += t.vx
    t.y += t.vy
    // 边界反弹
    if (t.x <= t.radius || t.x >= canvasWidth - t.radius) t.vx = -t.vx
    if (t.y <= t.radius || t.y >= canvasHeight - t.radius) t.vy = -t.vy
    t.x = Math.max(t.radius, Math.min(canvasWidth - t.radius, t.x))
    t.y = Math.max(t.radius, Math.min(canvasHeight - t.radius, t.y))
  }

  // 绘制目标
  if (t.active) {
    // 外圈光晕
    const glow = ctx.createRadialGradient(t.x, t.y, t.radius * 0.5, t.x, t.y, t.radius * 1.5)
    glow.addColorStop(0, 'rgba(255, 60, 60, 0.3)')
    glow.addColorStop(1, 'rgba(255, 60, 60, 0)')
    ctx.fillStyle = glow
    ctx.beginPath()
    ctx.arc(t.x, t.y, t.radius * 1.5, 0, Math.PI * 2)
    ctx.fill()

    // 目标圆
    ctx.fillStyle = '#ff3c3c'
    ctx.beginPath()
    ctx.arc(t.x, t.y, t.radius, 0, Math.PI * 2)
    ctx.fill()

    // 白色边框
    ctx.strokeStyle = '#fff'
    ctx.lineWidth = 2
    ctx.stroke()

    // 中心点
    ctx.fillStyle = '#fff'
    ctx.beginPath()
    ctx.arc(t.x, t.y, 3, 0, Math.PI * 2)
    ctx.fill()
  }

  // 反应模式提示文字
  if (mode.value === 'reaction') {
    ctx.font = '24px Arial'
    ctx.textAlign = 'center'
    if (reactionPhase.value === 'ready') {
      ctx.fillStyle = '#ffaa00'
      ctx.fillText('等待...', canvasWidth / 2, canvasHeight / 2)
    }
  }

  // 绘制命中/未命中反馈
  const now = Date.now()
  hitFeedbacks.value = hitFeedbacks.value.filter((f) => now - f.time < 500)
  hitFeedbacks.value.forEach((f) => {
    const alpha = 1 - (now - f.time) / 500
    if (f.hit) {
      ctx.strokeStyle = `rgba(0, 255, 100, ${alpha})`
      ctx.lineWidth = 3
      ctx.beginPath()
      ctx.arc(f.x, f.y, 15 + (now - f.time) * 0.05, 0, Math.PI * 2)
      ctx.stroke()
    } else {
      ctx.strokeStyle = `rgba(255, 100, 100, ${alpha})`
      ctx.lineWidth = 2
      // 绘制 X 标记
      const s = 10
      ctx.beginPath()
      ctx.moveTo(f.x - s, f.y - s)
      ctx.lineTo(f.x + s, f.y + s)
      ctx.moveTo(f.x + s, f.y - s)
      ctx.lineTo(f.x - s, f.y + s)
      ctx.stroke()
    }
  })

  // 绘制准星
  const cx = mouseX.value
  const cy = mouseY.value
  ctx.strokeStyle = '#00ff88'
  ctx.lineWidth = 1.5
  const crossSize = 12
  const gap = 4
  // 上
  ctx.beginPath()
  ctx.moveTo(cx, cy - gap)
  ctx.lineTo(cx, cy - crossSize)
  ctx.stroke()
  // 下
  ctx.beginPath()
  ctx.moveTo(cx, cy + gap)
  ctx.lineTo(cx, cy + crossSize)
  ctx.stroke()
  // 左
  ctx.beginPath()
  ctx.moveTo(cx - gap, cy)
  ctx.lineTo(cx - crossSize, cy)
  ctx.stroke()
  // 右
  ctx.beginPath()
  ctx.moveTo(cx + gap, cy)
  ctx.lineTo(cx + crossSize, cy)
  ctx.stroke()
  // 中心点
  ctx.fillStyle = '#00ff88'
  ctx.beginPath()
  ctx.arc(cx, cy, 1.5, 0, Math.PI * 2)
  ctx.fill()

  // 跟随模式：显示距离线
  if (mode.value === 'tracking' && t.active) {
    const dist = Math.sqrt((cx - t.x) ** 2 + (cy - t.y) ** 2)
    const lineColor = dist < t.radius ? '#00ff88' : '#ff6666'
    ctx.strokeStyle = lineColor
    ctx.lineWidth = 1
    ctx.setLineDash([5, 5])
    ctx.beginPath()
    ctx.moveTo(cx, cy)
    ctx.lineTo(t.x, t.y)
    ctx.stroke()
    ctx.setLineDash([])

    // 显示距离
    ctx.fillStyle = lineColor
    ctx.font = '12px Arial'
    ctx.textAlign = 'center'
    ctx.fillText(`${dist.toFixed(0)}px`, (cx + t.x) / 2, (cy + t.y) / 2 - 8)
  }

  // HUD 信息
  ctx.fillStyle = '#aaa'
  ctx.font = '14px Arial'
  ctx.textAlign = 'left'
  const currentHits = clicks.value.filter((c) => c.hit).length
  const currentShots = clicks.value.length
  if (mode.value !== 'tracking') {
    ctx.fillText(`射击: ${currentShots}  命中: ${currentHits}`, 10, 25)
  } else {
    ctx.fillText(`跟随中... 保持准星在目标上`, 10, 25)
  }

  animationId = requestAnimationFrame(animate)
}

/** 计算训练结果 */
function calculateResults() {
  const r = result.value
  const c = clicks.value

  if (mode.value === 'tracking') {
    // 跟随模式特殊计算
    r.totalShots = trackingScores.value.length
    r.totalHits = trackingScores.value.filter((d) => d < 30).length
    r.hitRate = r.totalShots > 0 ? r.totalHits / r.totalShots : 0
    r.avgClickOffset = trackingScores.value.length > 0
      ? trackingScores.value.reduce((a, b) => a + b, 0) / trackingScores.value.length
      : 0
    r.avgReactionTimeMs = 0
  } else {
    r.totalShots = c.length
    r.totalHits = c.filter((cl) => cl.hit).length
    r.hitRate = r.totalShots > 0 ? r.totalHits / r.totalShots : 0
    r.avgClickOffset = c.length > 0
      ? c.reduce((sum, cl) => sum + cl.distance, 0) / c.length
      : 0
    const reactionClicks = c.filter((cl) => cl.reactionMs > 0)
    r.avgReactionTimeMs = reactionClicks.length > 0
      ? Math.round(reactionClicks.reduce((sum, cl) => sum + cl.reactionMs, 0) / reactionClicks.length)
      : 0
  }

  // 过冲检测：鼠标经过目标中心后反向修正
  r.overshootCount = detectOvershoots()

  // 抖动评分：分析鼠标轨迹的高频方向变化
  r.tremorScore = calculateTremor()

  // 疲劳评分：比较前后半段表现
  r.fatigueScore = calculateFatigue()
}

/** 检测过冲次数 */
function detectOvershoots(): number {
  const path = mousePath.value
  if (path.length < 10) return 0

  let overshoots = 0
  const t = target.value

  for (let i = 2; i < path.length; i++) {
    const prev = path[i - 2]
    const mid = path[i - 1]
    const curr = path[i]

    // 计算到目标的距离
    const distPrev = Math.sqrt((prev.x - t.x) ** 2 + (prev.y - t.y) ** 2)
    const distMid = Math.sqrt((mid.x - t.x) ** 2 + (mid.y - t.y) ** 2)
    const distCurr = Math.sqrt((curr.x - t.x) ** 2 + (curr.y - t.y) ** 2)

    // 距离先减小后增大 = 过冲
    if (distMid < distPrev && distMid < distCurr && distMid < t.radius * 2) {
      overshoots++
      // 跳过一些采样避免重复计数
    }
  }

  // 归一化：每100个采样点计算
  return Math.round(overshoots / Math.max(1, path.length / 100))
}

/** 计算抖动评分 (0-100) */
function calculateTremor(): number {
  const path = mousePath.value
  if (path.length < 20) return 0

  let directionChanges = 0
  let totalSegments = 0

  // 采样间隔为5，分析方向变化
  for (let i = 10; i < path.length - 5; i += 5) {
    const dx1 = path[i].x - path[i - 5].x
    const dy1 = path[i].y - path[i - 5].y
    const dx2 = path[i + 5].x - path[i].x
    const dy2 = path[i + 5].y - path[i].y

    const mag1 = Math.sqrt(dx1 * dx1 + dy1 * dy1)
    const mag2 = Math.sqrt(dx2 * dx2 + dy2 * dy2)

    if (mag1 > 1 && mag2 > 1) {
      // 计算方向变化角度
      const dot = dx1 * dx2 + dy1 * dy2
      const cos = dot / (mag1 * mag2)
      // 小范围高频方向变化（cos < 0.5 = 角度 > 60度）
      if (cos < 0.5 && mag1 < 15 && mag2 < 15) {
        directionChanges++
      }
      totalSegments++
    }
  }

  if (totalSegments === 0) return 0
  const ratio = directionChanges / totalSegments
  return Math.min(100, ratio * 200) // 归一化到 0-100
}

/** 计算疲劳评分 (0-100) */
function calculateFatigue(): number {
  const c = clicks.value
  if (c.length < 4) return 0

  const mid = Math.floor(c.length / 2)
  const firstHalf = c.slice(0, mid)
  const secondHalf = c.slice(mid)

  // 前半段命中率
  const firstHitRate = firstHalf.filter((cl) => cl.hit).length / firstHalf.length
  // 后半段命中率
  const secondHitRate = secondHalf.filter((cl) => cl.hit).length / secondHalf.length

  // 命中率下降
  const hitRateDecline = Math.max(0, firstHitRate - secondHitRate) * 100

  // 反应时间变化
  const firstReaction = firstHalf.filter((cl) => cl.reactionMs > 0)
  const secondReaction = secondHalf.filter((cl) => cl.reactionMs > 0)
  const firstAvg = firstReaction.length > 0
    ? firstReaction.reduce((s, cl) => s + cl.reactionMs, 0) / firstReaction.length
    : 0
  const secondAvg = secondReaction.length > 0
    ? secondReaction.reduce((s, cl) => s + cl.reactionMs, 0) / secondReaction.length
    : 0
  const reactionIncrease = secondAvg > 0 ? Math.max(0, (secondAvg - firstAvg) / secondAvg * 100) : 0

  return Math.min(100, hitRateDecline * 0.6 + reactionIncrease * 0.4)
}

/** 保存训练数据到后端 */
async function saveSession() {
  if (!userStore.userId) return
  saving.value = true
  try {
    await createSession({
      userId: userStore.userId,
      sessionType: mode.value,
      durationMs: elapsed.value * 1000,
      hitRate: result.value.hitRate,
      avgClickOffset: result.value.avgClickOffset,
      avgReactionTimeMs: result.value.avgReactionTimeMs,
      overshootCount: result.value.overshootCount,
      tremorScore: result.value.tremorScore,
      fatigueScore: result.value.fatigueScore,
      totalShots: result.value.totalShots,
      totalHits: result.value.totalHits,
      rawData: JSON.stringify({
        clicks: clicks.value.slice(0, 200), // 限制数据量
        mousePathSample: mousePath.value.filter((_: MouseRecord, i: number) => i % 10 === 0).slice(0, 500),
      }),
    })
    ElMessage.success('训练数据已保存')
  } catch {
    // 错误已在拦截器处理
  } finally {
    saving.value = false
  }
}

// 自动停止训练（60秒上限）
let autoStopTimer: ReturnType<typeof setTimeout> | null = null
function watchAutoStop() {
  if (autoStopTimer) clearTimeout(autoStopTimer)
  autoStopTimer = setTimeout(() => {
    if (isRunning.value) {
      stopTraining()
      ElMessage.info('训练时间到，已自动结束')
    }
  }, 60000)
}

// 启动时设置自动停止
const originalStart = startTraining
startTraining = () => {
  originalStart()
  watchAutoStop()
}

onUnmounted(() => {
  if (animationId) cancelAnimationFrame(animationId)
  if (timerInterval) clearInterval(timerInterval)
  if (autoStopTimer) clearTimeout(autoStopTimer)
})

// 初始化：绘制待机画面
onMounted(() => {
  const ctx = canvasRef.value?.getContext('2d')
  if (!ctx) return
  ctx.fillStyle = '#1a1a2e'
  ctx.fillRect(0, 0, canvasWidth, canvasHeight)
  ctx.fillStyle = '#555'
  ctx.font = '20px Arial'
  ctx.textAlign = 'center'
  ctx.fillText('选择训练模式并点击"开始训练"', canvasWidth / 2, canvasHeight / 2)
})
</script>

<style scoped>
.training-container {
  max-width: 900px;
  margin: 0 auto;
}

.card-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  flex-wrap: wrap;
  gap: 10px;
}

.card-header .title {
  font-size: 18px;
  font-weight: bold;
}

.canvas-wrapper {
  display: flex;
  justify-content: center;
  background: #111;
  border-radius: 8px;
  overflow: hidden;
}

.training-canvas {
  cursor: crosshair;
  display: block;
}

.controls {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-top: 16px;
}

.timer {
  font-size: 18px;
  font-weight: bold;
  color: #409eff;
}

.stats {
  margin-top: 20px;
}
</style>
