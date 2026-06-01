<template>
  <div class="report-page">
    <!-- 用户报告概览 -->
    <el-card style="margin-bottom: 20px">
      <template #header>
        <span>📊 用户训练报告</span>
      </template>

      <template v-if="report">
        <el-row :gutter="20">
          <el-col :span="6">
            <div class="report-stat">
              <div class="stat-num">{{ report.statistics?.totalSessions || 0 }}</div>
              <div class="stat-text">总训练次数</div>
            </div>
          </el-col>
          <el-col :span="6">
            <div class="report-stat">
              <div class="stat-num">{{ ((report.statistics?.avgHitRate || 0) * 100).toFixed(1) }}%</div>
              <div class="stat-text">平均命中率</div>
            </div>
          </el-col>
          <el-col :span="6">
            <div class="report-stat">
              <div class="stat-num">{{ report.statistics?.avgReactionTimeMs || 0 }}ms</div>
              <div class="stat-text">平均反应时间</div>
            </div>
          </el-col>
          <el-col :span="6">
            <div class="report-stat">
              <div class="stat-num">{{ report.profile?.overallScore || '--' }}</div>
              <div class="stat-text">综合评分</div>
            </div>
          </el-col>
        </el-row>

        <el-divider />

        <!-- 当前配置 -->
        <h4>当前辅助配置</h4>
        <template v-if="report.currentConfig">
          <el-descriptions :column="4" border size="small">
            <el-descriptions-item label="配置名">{{ report.currentConfig.configName }}</el-descriptions-item>
            <el-descriptions-item label="鼠标平滑">{{ report.currentConfig.mouseSmoothing }}</el-descriptions-item>
            <el-descriptions-item label="抖动过滤">{{ report.currentConfig.tremorFilter }}</el-descriptions-item>
            <el-descriptions-item label="过冲阻尼">{{ report.currentConfig.overshootDamping }}</el-descriptions-item>
          </el-descriptions>
        </template>
        <p v-else style="color: #909399">暂未启用辅助配置</p>
      </template>

      <el-empty v-else description="暂无报告数据" />
    </el-card>

    <!-- 训练历史 -->
    <el-card>
      <template #header><span>训练历史记录</span></template>
      <el-table :data="sessions" stripe @row-click="showSessionDetail">
        <el-table-column prop="id" label="ID" width="80" />
        <el-table-column label="类型" width="120">
          <template #default="{ row }">
            {{ typeMap[row.sessionType] || row.sessionType }}
          </template>
        </el-table-column>
        <el-table-column label="命中率" width="100">
          <template #default="{ row }">
            {{ (row.hitRate * 100).toFixed(1) }}%
          </template>
        </el-table-column>
        <el-table-column prop="avgReactionTimeMs" label="反应时间(ms)" width="120" />
        <el-table-column prop="overshootCount" label="过冲" width="80" />
        <el-table-column prop="tremorScore" label="抖动" width="80" />
        <el-table-column prop="totalShots" label="射击数" width="80" />
        <el-table-column prop="totalHits" label="命中数" width="80" />
        <el-table-column prop="createTime" label="时间" width="180" />
      </el-table>

      <div class="pagination">
        <el-pagination
          v-model:current-page="pageNum"
          v-model:page-size="pageSize"
          :total="total"
          layout="total, prev, pager, next"
          @current-change="loadSessions"
        />
      </div>
    </el-card>

    <!-- 单次训练详情 -->
    <el-dialog v-model="detailVisible" title="训练详情" width="600px">
      <template v-if="selectedSession">
        <el-descriptions :column="2" border>
          <el-descriptions-item label="训练类型">{{ typeMap[selectedSession.sessionType] || selectedSession.sessionType }}</el-descriptions-item>
          <el-descriptions-item label="持续时间">{{ (selectedSession.durationMs / 1000).toFixed(0) }}秒</el-descriptions-item>
          <el-descriptions-item label="命中率">{{ (selectedSession.hitRate * 100).toFixed(1) }}%</el-descriptions-item>
          <el-descriptions-item label="总射击/命中">{{ selectedSession.totalShots }} / {{ selectedSession.totalHits }}</el-descriptions-item>
          <el-descriptions-item label="平均反应时间">{{ selectedSession.avgReactionTimeMs }}ms</el-descriptions-item>
          <el-descriptions-item label="平均点击偏移">{{ selectedSession.avgClickOffset }}px</el-descriptions-item>
          <el-descriptions-item label="过冲次数">{{ selectedSession.overshootCount }}</el-descriptions-item>
          <el-descriptions-item label="抖动评分">{{ selectedSession.tremorScore }}</el-descriptions-item>
          <el-descriptions-item label="疲劳评分">{{ selectedSession.fatigueScore }}</el-descriptions-item>
          <el-descriptions-item label="训练时间">{{ selectedSession.createTime }}</el-descriptions-item>
        </el-descriptions>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { getUserReport } from '../api/report'
import { getSessionPage } from '../api/training'
import { useUserStore } from '../stores/user'
import type { UserReport, TrainingSession } from '../types'

const userStore = useUserStore()

const report = ref<UserReport | null>(null)
const sessions = ref<TrainingSession[]>([])
const pageNum = ref(1)
const pageSize = ref(10)
const total = ref(0)
const detailVisible = ref(false)
const selectedSession = ref<TrainingSession | null>(null)

const typeMap: Record<string, string> = {
  static_click: '静态目标',
  moving_click: '移动目标',
  tracking: '准星跟随',
  reaction: '反应测试',
}

async function loadReport() {
  if (!userStore.userId) return
  try {
    const res: any = await getUserReport(userStore.userId)
    report.value = res.data
  } catch { /* ignore */ }
}

async function loadSessions() {
  if (!userStore.userId) return
  try {
    const res: any = await getSessionPage({
      userId: userStore.userId,
      pageNum: pageNum.value,
      pageSize: pageSize.value,
    })
    sessions.value = res.data?.list || []
    total.value = res.data?.total || 0
  } catch { /* ignore */ }
}

function showSessionDetail(row: TrainingSession) {
  selectedSession.value = row
  detailVisible.value = true
}

onMounted(() => {
  loadReport()
  loadSessions()
})
</script>

<style scoped>
.report-stat {
  text-align: center;
  padding: 16px;
}

.stat-num {
  font-size: 28px;
  font-weight: bold;
  color: #409eff;
}

.stat-text {
  margin-top: 8px;
  color: #909399;
  font-size: 14px;
}

.pagination {
  display: flex;
  justify-content: center;
  margin-top: 16px;
}
</style>
