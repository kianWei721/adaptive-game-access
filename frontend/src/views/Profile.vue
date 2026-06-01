<template>
  <div class="profile-page">
    <el-card>
      <template #header>
        <div class="card-header">
          <span>用户能力画像</span>
          <el-button type="primary" @click="handleGenerate" :loading="generating">
            {{ profile ? '重新生成' : '生成画像' }}
          </el-button>
        </div>
      </template>

      <template v-if="profile">
        <!-- 综合评分 -->
        <div class="overall-score">
          <div class="score-circle" :class="scoreLevel">
            <span class="score-value">{{ profile.overallScore }}</span>
            <span class="score-label">综合评分</span>
          </div>
        </div>

        <!-- 各项指标 -->
        <el-row :gutter="20" style="margin-top: 24px">
          <el-col :span="12">
            <div class="metric-item">
              <div class="metric-header">
                <span>抖动评分</span>
                <span class="metric-value">{{ profile.tremorScore }}</span>
              </div>
              <el-progress :percentage="profile.tremorScore" :color="getColor(100 - profile.tremorScore)" :stroke-width="12" />
              <div class="metric-desc">值越低越好，高值表示手部抖动明显</div>
            </div>
          </el-col>
          <el-col :span="12">
            <div class="metric-item">
              <div class="metric-header">
                <span>点击稳定性</span>
                <span class="metric-value">{{ profile.clickStability }}</span>
              </div>
              <el-progress :percentage="profile.clickStability" :color="getColor(profile.clickStability)" :stroke-width="12" />
              <div class="metric-desc">值越高越好，表示点击精准度</div>
            </div>
          </el-col>
        </el-row>

        <el-row :gutter="20" style="margin-top: 16px">
          <el-col :span="12">
            <div class="metric-item">
              <div class="metric-header">
                <span>过冲次数</span>
                <span class="metric-value">{{ profile.overshootCount }}</span>
              </div>
              <el-progress :percentage="Math.min(100, profile.overshootCount * 10)" :color="getColor(100 - Math.min(100, profile.overshootCount * 10))" :stroke-width="12" />
              <div class="metric-desc">过冲：鼠标越过目标后反向修正的次数</div>
            </div>
          </el-col>
          <el-col :span="12">
            <div class="metric-item">
              <div class="metric-header">
                <span>平均反应时间</span>
                <span class="metric-value">{{ profile.avgReactionTimeMs }}ms</span>
              </div>
              <el-progress :percentage="Math.max(0, Math.min(100, (1000 - profile.avgReactionTimeMs) / 7))" :color="getColor(Math.max(0, (1000 - profile.avgReactionTimeMs) / 7))" :stroke-width="12" />
              <div class="metric-desc">从目标出现到点击的平均时间</div>
            </div>
          </el-col>
        </el-row>

        <el-row :gutter="20" style="margin-top: 16px">
          <el-col :span="12">
            <div class="metric-item">
              <div class="metric-header">
                <span>疲劳评分</span>
                <span class="metric-value">{{ profile.fatigueScore }}</span>
              </div>
              <el-progress :percentage="profile.fatigueScore" :color="getColor(100 - profile.fatigueScore)" :stroke-width="12" />
              <div class="metric-desc">值越低越好，高值表示训练后期表现下降</div>
            </div>
          </el-col>
        </el-row>

        <!-- 建议 -->
        <el-card style="margin-top: 24px" shadow="never">
          <template #header><span>💡 建议</span></template>
          <p>{{ profile.recommendation }}</p>
        </el-card>
      </template>

      <template v-else>
        <el-empty description="暂无能力画像数据，请先完成训练后生成" />
      </template>
    </el-card>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted, computed } from 'vue'
import { ElMessage } from 'element-plus'
import { getCurrentProfile, generateProfile } from '../api/profile'
import { useUserStore } from '../stores/user'
import type { UserProfile } from '../types'

const userStore = useUserStore()
const profile = ref<UserProfile | null>(null)
const generating = ref(false)

const scoreLevel = computed(() => {
  if (!profile.value) return ''
  const s = profile.value.overallScore
  if (s >= 80) return 'level-high'
  if (s >= 60) return 'level-mid'
  if (s >= 40) return 'level-low'
  return 'level-critical'
})

function getColor(val: number) {
  if (val >= 70) return '#67c23a'
  if (val >= 40) return '#e6a23c'
  return '#f56c6c'
}

async function loadProfile() {
  if (!userStore.userId) return
  try {
    const res: any = await getCurrentProfile(userStore.userId)
    profile.value = res.data
  } catch { /* ignore */ }
}

async function handleGenerate() {
  if (!userStore.userId) return
  generating.value = true
  try {
    const res: any = await generateProfile(userStore.userId)
    profile.value = res.data
    ElMessage.success('画像已更新')
  } catch { /* handled by interceptor */ }
  finally {
    generating.value = false
  }
}

onMounted(loadProfile)
</script>

<style scoped>
.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.overall-score {
  display: flex;
  justify-content: center;
  padding: 20px;
}

.score-circle {
  width: 140px;
  height: 140px;
  border-radius: 50%;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  border: 4px solid;
}

.level-high { border-color: #67c23a; }
.level-mid { border-color: #e6a23c; }
.level-low { border-color: #f56c6c; }
.level-critical { border-color: #f56c6c; }

.score-value {
  font-size: 36px;
  font-weight: bold;
}

.score-label {
  font-size: 14px;
  color: #909399;
}

.metric-item {
  padding: 12px;
  background: #fafafa;
  border-radius: 8px;
}

.metric-header {
  display: flex;
  justify-content: space-between;
  margin-bottom: 8px;
  font-weight: bold;
}

.metric-value {
  color: #409eff;
}

.metric-desc {
  margin-top: 6px;
  font-size: 12px;
  color: #909399;
}
</style>
