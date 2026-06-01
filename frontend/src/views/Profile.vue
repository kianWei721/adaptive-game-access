<template>
  <div class="page-shell">
    <div class="page-hero">
      <div>
        <el-tag type="warning">Ability Profile</el-tag>
        <h1>个人能力画像</h1>
        <p>使用训练行为生成手抖、过冲、反应与疲劳相关的综合能力画像。</p>
      </div>
      <el-space>
        <el-button @click="loadProfile">刷新画像</el-button>
        <el-button type="primary" :loading="generating" @click="handleGenerate">重新生成画像</el-button>
      </el-space>
    </div>

    <el-row :gutter="20">
      <el-col :xs="24" :lg="11">
        <el-card>
          <template #header>
            <div class="section-header">
              <span>画像雷达图</span>
              <span class="section-tip">越高越好</span>
            </div>
          </template>
          <div class="radar-wrapper">
            <canvas ref="radarCanvasRef" width="420" height="420"></canvas>
          </div>
        </el-card>
      </el-col>

      <el-col :xs="24" :lg="13">
        <el-card>
          <template #header>
            <div class="section-header">
              <span>核心指标</span>
              <span class="section-tip">最新画像数据</span>
            </div>
          </template>

          <el-empty v-if="!profile" description="暂无画像数据" />

          <div v-else class="metric-list">
            <div v-for="item in metricItems" :key="item.label" class="metric-progress-item">
              <div class="metric-progress-header">
                <span>{{ item.label }}</span>
                <strong>{{ item.text }}</strong>
              </div>
              <el-progress :percentage="item.value" :color="item.color" :stroke-width="12" />
            </div>

            <div class="profile-score-box">
              <span>Overall Score</span>
              <strong>{{ profile.overallScore }}</strong>
            </div>

            <el-alert
              title="Recommendation"
              type="success"
              :closable="false"
              show-icon
              :description="profile.recommendation || '继续保持稳定训练节奏。'"
            />
          </div>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script setup lang="ts">
import { ElMessage } from 'element-plus'
import { computed, nextTick, onMounted, ref, watch } from 'vue'
import { generateProfile, getCurrentProfile } from '../api/profile'
import { useUserStore } from '../stores/user'
import type { UserProfile } from '../types'

interface MetricItem {
  label: string
  value: number
  text: string
  color: string
}

const userStore = useUserStore()
const profile = ref<UserProfile | null>(null)
const generating = ref(false)
const radarCanvasRef = ref<HTMLCanvasElement | null>(null)

function clamp(value: number, min: number, max: number) {
  return Math.min(max, Math.max(min, value))
}

const radarMetrics = computed(() => {
  if (!profile.value) {
    return [68, 60, 64, 58, 70]
  }

  return [
    clamp(100 - Number(profile.value.tremorScore), 0, 100),
    clamp(100 - profile.value.overshootCount * 6, 0, 100),
    clamp(Number(profile.value.clickStability), 0, 100),
    clamp(100 - profile.value.avgReactionTimeMs / 8, 0, 100),
    clamp(100 - Number(profile.value.fatigueScore), 0, 100),
  ]
})

const metricItems = computed<MetricItem[]>(() => {
  if (!profile.value) {
    return []
  }

  return [
    {
      label: 'Tremor Control',
      value: clamp(100 - Number(profile.value.tremorScore), 0, 100),
      text: `${profile.value.tremorScore}`,
      color: '#67f5b8',
    },
    {
      label: 'Overshoot Control',
      value: clamp(100 - profile.value.overshootCount * 6, 0, 100),
      text: `${profile.value.overshootCount} 次`,
      color: '#8af7ff',
    },
    {
      label: 'Click Stability',
      value: clamp(Number(profile.value.clickStability), 0, 100),
      text: `${profile.value.clickStability}`,
      color: '#7a95ff',
    },
    {
      label: 'Reaction Speed',
      value: clamp(100 - profile.value.avgReactionTimeMs / 8, 0, 100),
      text: `${profile.value.avgReactionTimeMs} ms`,
      color: '#ffd166',
    },
    {
      label: 'Fatigue Resistance',
      value: clamp(100 - Number(profile.value.fatigueScore), 0, 100),
      text: `${profile.value.fatigueScore}`,
      color: '#ff8a80',
    },
  ]
})

function drawRadar() {
  const canvas = radarCanvasRef.value
  if (!canvas) {
    return
  }

  const ctx = canvas.getContext('2d')
  if (!ctx) {
    return
  }

  const labels = ['Tremor', 'Overshoot', 'Stability', 'Reaction', 'Fatigue']
  const centerX = canvas.width / 2
  const centerY = canvas.height / 2
  const maxRadius = 145

  ctx.clearRect(0, 0, canvas.width, canvas.height)

  // 中文注释：先绘制雷达图背景网格，帮助用户理解不同能力维度的分布。
  for (let layer = 5; layer >= 1; layer -= 1) {
    const radius = (maxRadius * layer) / 5
    ctx.beginPath()
    labels.forEach((_, index) => {
      const angle = -Math.PI / 2 + (Math.PI * 2 * index) / labels.length
      const x = centerX + Math.cos(angle) * radius
      const y = centerY + Math.sin(angle) * radius
      if (index === 0) {
        ctx.moveTo(x, y)
      } else {
        ctx.lineTo(x, y)
      }
    })
    ctx.closePath()
    ctx.strokeStyle = `rgba(138, 247, 255, ${0.08 + layer * 0.03})`
    ctx.stroke()
  }

  labels.forEach((label, index) => {
    const angle = -Math.PI / 2 + (Math.PI * 2 * index) / labels.length
    const x = centerX + Math.cos(angle) * (maxRadius + 28)
    const y = centerY + Math.sin(angle) * (maxRadius + 28)
    ctx.beginPath()
    ctx.moveTo(centerX, centerY)
    ctx.lineTo(centerX + Math.cos(angle) * maxRadius, centerY + Math.sin(angle) * maxRadius)
    ctx.strokeStyle = 'rgba(138, 247, 255, 0.15)'
    ctx.stroke()
    ctx.fillStyle = '#dce7f7'
    ctx.font = '13px sans-serif'
    ctx.textAlign = 'center'
    ctx.fillText(label, x, y)
  })

  // 中文注释：能力值会被归一化到 0-100，再映射到雷达图半径上，形成直观的个人画像多边形。
  ctx.beginPath()
  radarMetrics.value.forEach((value, index) => {
    const angle = -Math.PI / 2 + (Math.PI * 2 * index) / labels.length
    const radius = (maxRadius * value) / 100
    const x = centerX + Math.cos(angle) * radius
    const y = centerY + Math.sin(angle) * radius
    if (index === 0) {
      ctx.moveTo(x, y)
    } else {
      ctx.lineTo(x, y)
    }
  })
  ctx.closePath()
  ctx.fillStyle = 'rgba(122, 149, 255, 0.28)'
  ctx.strokeStyle = '#8af7ff'
  ctx.lineWidth = 2
  ctx.fill()
  ctx.stroke()

  radarMetrics.value.forEach((value, index) => {
    const angle = -Math.PI / 2 + (Math.PI * 2 * index) / labels.length
    const radius = (maxRadius * value) / 100
    const x = centerX + Math.cos(angle) * radius
    const y = centerY + Math.sin(angle) * radius
    ctx.beginPath()
    ctx.arc(x, y, 6, 0, Math.PI * 2)
    ctx.fillStyle = '#7effb6'
    ctx.fill()
  })
}

async function loadProfile() {
  if (!userStore.userId) {
    return
  }

  try {
    const res = await getCurrentProfile(userStore.userId)
    profile.value = res.data
    await nextTick()
    drawRadar()
  } catch {
    profile.value = null
  }
}

async function handleGenerate() {
  if (!userStore.userId) {
    return
  }

  generating.value = true
  try {
    const res = await generateProfile(userStore.userId)
    profile.value = res.data
    ElMessage.success('画像已生成')
    await nextTick()
    drawRadar()
  } catch {
    // 请求失败时由拦截器提示
  } finally {
    generating.value = false
  }
}

watch(radarMetrics, () => {
  drawRadar()
})

onMounted(() => {
  void loadProfile()
})
</script>

<style scoped>
.page-shell {
  display: flex;
  flex-direction: column;
  gap: 20px;
}

.page-hero {
  display: flex;
  justify-content: space-between;
  align-items: flex-end;
  gap: 20px;
}

.page-hero h1 {
  margin: 12px 0 10px;
  color: #f4f7ff;
  font-size: 34px;
}

.page-hero p,
.section-tip {
  color: #8ba0bf;
}

.section-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.radar-wrapper {
  display: flex;
  justify-content: center;
  align-items: center;
  min-height: 420px;
}

.radar-wrapper canvas {
  width: min(100%, 420px);
  height: auto;
}

.metric-list {
  display: flex;
  flex-direction: column;
  gap: 18px;
}

.metric-progress-item {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.metric-progress-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  color: #d8e3f6;
}

.metric-progress-header strong {
  color: #f4f7ff;
}

.profile-score-box {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 18px 22px;
  border-radius: 16px;
  background: linear-gradient(90deg, rgba(138, 247, 255, 0.12), rgba(122, 149, 255, 0.12));
}

.profile-score-box span {
  color: #8ba0bf;
}

.profile-score-box strong {
  font-size: 34px;
  color: #f4f7ff;
}

@media (max-width: 900px) {
  .page-hero {
    flex-direction: column;
    align-items: flex-start;
  }
}
</style>
