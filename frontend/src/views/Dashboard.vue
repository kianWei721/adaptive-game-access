<template>
  <div class="page-shell">
    <div class="page-hero">
      <div>
        <el-tag type="info">Dashboard</el-tag>
        <h1>欢迎来到你的无障碍训练指挥台</h1>
        <p>在这里查看训练成果、当前画像和下一步推荐动作。</p>
      </div>
      <el-button type="primary" size="large" @click="goTraining">Start Training</el-button>
    </div>

    <el-row :gutter="20">
      <el-col :xs="24" :sm="12" :lg="6">
        <el-card class="metric-card">
          <span class="metric-label">Total Sessions</span>
          <strong>{{ statistics.totalSessions }}</strong>
          <small>累计训练场次</small>
        </el-card>
      </el-col>
      <el-col :xs="24" :sm="12" :lg="6">
        <el-card class="metric-card">
          <span class="metric-label">Average Hit Rate</span>
          <strong>{{ formatPercent(statistics.avgHitRate) }}</strong>
          <small>命中率越高说明点击精度越稳定</small>
        </el-card>
      </el-col>
      <el-col :xs="24" :sm="12" :lg="6">
        <el-card class="metric-card">
          <span class="metric-label">Average Reaction</span>
          <strong>{{ statistics.avgReactionTimeMs }} ms</strong>
          <small>反应速度趋势</small>
        </el-card>
      </el-col>
      <el-col :xs="24" :sm="12" :lg="6">
        <el-card class="metric-card accent-card">
          <span class="metric-label">Overall Score</span>
          <strong>{{ profile?.overallScore ?? 0 }}</strong>
          <small>来自最新能力画像</small>
        </el-card>
      </el-col>
    </el-row>

    <el-row :gutter="20" class="dashboard-section">
      <el-col :xs="24" :lg="15">
        <el-card>
          <template #header>
            <div class="section-header">
              <span>能力概览</span>
              <el-button link type="primary" @click="goProfile">查看完整画像</el-button>
            </div>
          </template>

          <el-empty v-if="!profile" description="暂无画像数据，建议先完成几轮训练或生成画像" />

          <div v-else class="overview-grid">
            <div class="overview-item">
              <span>手抖评分</span>
              <strong>{{ profile.tremorScore }}</strong>
            </div>
            <div class="overview-item">
              <span>点击稳定性</span>
              <strong>{{ profile.clickStability }}</strong>
            </div>
            <div class="overview-item">
              <span>过冲次数</span>
              <strong>{{ profile.overshootCount }}</strong>
            </div>
            <div class="overview-item">
              <span>疲劳评分</span>
              <strong>{{ profile.fatigueScore }}</strong>
            </div>
          </div>
        </el-card>
      </el-col>

      <el-col :xs="24" :lg="9">
        <el-card class="recommend-card">
          <template #header>
            <div class="section-header">
              <span>今日推荐</span>
              <el-icon><Aim /></el-icon>
            </div>
          </template>
          <p class="recommend-title">下一步训练建议</p>
          <p class="recommend-text">
            {{
              profile?.recommendation ||
              '建议先完成 Static Target 与 Reaction Test，用数据生成最新能力画像。'
            }}
          </p>
          <el-space wrap>
            <el-button type="primary" @click="goTraining">进入训练场</el-button>
            <el-button @click="goAssist">查看辅助配置</el-button>
          </el-space>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script setup lang="ts">
import { Aim } from '@element-plus/icons-vue'
import { reactive, ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { getCurrentProfile } from '../api/profile'
import { getStatistics } from '../api/training'
import { useUserStore } from '../stores/user'
import type { TrainingStatistics, UserProfile } from '../types'

const router = useRouter()
const userStore = useUserStore()
const profile = ref<UserProfile | null>(null)
const statistics = reactive<TrainingStatistics>({
  totalSessions: 0,
  avgHitRate: 0,
  avgReactionTimeMs: 0,
  totalTrainingTimeMs: 0,
})

function formatPercent(value: number) {
  return `${(Number(value) * 100).toFixed(1)}%`
}

function goTraining() {
  void router.push('/training')
}

function goProfile() {
  void router.push('/profile')
}

function goAssist() {
  void router.push('/assist-config')
}

async function loadDashboard() {
  if (!userStore.userId) {
    return
  }

  const [statisticsResult, profileResult] = await Promise.allSettled([
    getStatistics(userStore.userId),
    getCurrentProfile(userStore.userId),
  ])

  if (statisticsResult.status === 'fulfilled') {
    Object.assign(statistics, statisticsResult.value.data)
  }

  if (profileResult.status === 'fulfilled') {
    profile.value = profileResult.value.data
  }
}

onMounted(() => {
  void loadDashboard()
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

.page-hero p {
  color: #8ba0bf;
}

.metric-card {
  min-height: 160px;
}

.metric-card strong {
  display: block;
  margin-top: 18px;
  font-size: 34px;
  color: #f4f7ff;
}

.metric-card small,
.metric-label {
  display: block;
  color: #8ba0bf;
}

.metric-label {
  font-size: 14px;
}

.accent-card {
  border: 1px solid rgba(138, 247, 255, 0.25);
}

.dashboard-section {
  margin-top: 0;
}

.section-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.overview-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 16px;
}

.overview-item {
  padding: 18px;
  border-radius: 16px;
  background: rgba(122, 255, 218, 0.06);
}

.overview-item span {
  color: #8ba0bf;
  font-size: 13px;
}

.overview-item strong {
  display: block;
  margin-top: 10px;
  color: #f4f7ff;
  font-size: 28px;
}

.recommend-card {
  min-height: 100%;
}

.recommend-title {
  color: #f4f7ff;
  font-size: 18px;
  font-weight: 700;
}

.recommend-text {
  margin: 16px 0 22px;
  line-height: 1.8;
  color: #9bb2d1;
}

@media (max-width: 900px) {
  .page-hero {
    flex-direction: column;
    align-items: flex-start;
  }

  .overview-grid {
    grid-template-columns: 1fr;
  }
}
</style>
