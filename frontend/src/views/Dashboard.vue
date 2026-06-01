<template>
  <div class="dashboard">
    <el-row :gutter="20">
      <el-col :span="6">
        <el-card shadow="hover" class="stat-card">
          <div class="stat-value">{{ stats.totalSessions }}</div>
          <div class="stat-label">训练次数</div>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card shadow="hover" class="stat-card">
          <div class="stat-value">{{ (stats.avgHitRate * 100).toFixed(1) }}%</div>
          <div class="stat-label">平均命中率</div>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card shadow="hover" class="stat-card">
          <div class="stat-value">{{ stats.avgReactionTimeMs }}ms</div>
          <div class="stat-label">平均反应时间</div>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card shadow="hover" class="stat-card">
          <div class="stat-value">{{ profile?.overallScore?.toFixed(1) || '--' }}</div>
          <div class="stat-label">综合评分</div>
        </el-card>
      </el-col>
    </el-row>

    <el-row :gutter="20" style="margin-top: 20px">
      <el-col :span="12">
        <el-card>
          <template #header><span>快速开始</span></template>
          <p>进入训练场进行 FPS 输入能力测试，系统将分析你的操作特征并推荐辅助配置。</p>
          <el-button type="primary" size="large" @click="$router.push('/training')">
            开始训练
          </el-button>
        </el-card>
      </el-col>
      <el-col :span="12">
        <el-card>
          <template #header><span>能力画像</span></template>
          <template v-if="profile">
            <el-descriptions :column="2" size="small" border>
              <el-descriptions-item label="抖动评分">{{ profile.tremorScore }}</el-descriptions-item>
              <el-descriptions-item label="过冲次数">{{ profile.overshootCount }}</el-descriptions-item>
              <el-descriptions-item label="点击稳定性">{{ profile.clickStability }}</el-descriptions-item>
              <el-descriptions-item label="反应时间">{{ profile.avgReactionTimeMs }}ms</el-descriptions-item>
              <el-descriptions-item label="疲劳评分">{{ profile.fatigueScore }}</el-descriptions-item>
              <el-descriptions-item label="综合评分">{{ profile.overallScore }}</el-descriptions-item>
            </el-descriptions>
          </template>
          <template v-else>
            <p>暂无画像数据，请先完成训练。</p>
          </template>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { getStatistics } from '../api/training'
import { getCurrentProfile } from '../api/profile'
import { useUserStore } from '../stores/user'
import type { UserProfile, TrainingStatistics } from '../types'

const userStore = useUserStore()

const stats = ref<TrainingStatistics>({
  totalSessions: 0,
  avgHitRate: 0,
  avgReactionTimeMs: 0,
  totalTrainingTimeMs: 0,
})
const profile = ref<UserProfile | null>(null)

onMounted(async () => {
  if (!userStore.userId) return
  try {
    const statsRes: any = await getStatistics(userStore.userId)
    stats.value = statsRes.data
  } catch { /* ignore */ }
  try {
    const profileRes: any = await getCurrentProfile(userStore.userId)
    profile.value = profileRes.data
  } catch { /* ignore */ }
})
</script>

<style scoped>
.stat-card {
  text-align: center;
  cursor: pointer;
}

.stat-value {
  font-size: 32px;
  font-weight: bold;
  color: #409eff;
}

.stat-label {
  margin-top: 8px;
  color: #909399;
  font-size: 14px;
}
</style>
