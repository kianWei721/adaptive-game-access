<template>
  <div class="page-shell">
    <div class="page-hero">
      <div>
        <el-tag type="danger">Training Report</el-tag>
        <h1>训练报告中心</h1>
        <p>查看用户综合报告、训练历史以及每次训练的关键指标变化趋势。</p>
      </div>
      <el-button @click="loadData">刷新报告</el-button>
    </div>

    <el-row :gutter="20">
      <el-col :xs="24" :lg="8">
        <el-card class="summary-card">
          <span class="summary-label">用户</span>
          <strong>{{ report?.user?.nickname || report?.user?.username || '-' }}</strong>
          <small>{{ report?.user?.disabilityType || '未填写障碍类型' }}</small>
        </el-card>
      </el-col>
      <el-col :xs="24" :lg="8">
        <el-card class="summary-card">
          <span class="summary-label">综合评分</span>
          <strong>{{ report?.profile?.overallScore ?? 0 }}</strong>
          <small>来自最新用户画像</small>
        </el-card>
      </el-col>
      <el-col :xs="24" :lg="8">
        <el-card class="summary-card">
          <span class="summary-label">累计训练时长</span>
          <strong>{{ formatDuration(report?.statistics?.totalTrainingTimeMs ?? 0) }}</strong>
          <small>累计训练投入</small>
        </el-card>
      </el-col>
    </el-row>

    <el-row :gutter="20">
      <el-col :xs="24" :lg="10">
        <el-card>
          <template #header>
            <div class="section-header">
              <span>综合总结</span>
              <span class="section-tip">用户级报告</span>
            </div>
          </template>
          <el-descriptions :column="1" border>
            <el-descriptions-item label="平均命中率">
              {{ formatPercent(report?.statistics?.avgHitRate ?? 0) }}
            </el-descriptions-item>
            <el-descriptions-item label="平均反应时间">
              {{ report?.statistics?.avgReactionTimeMs ?? 0 }} ms
            </el-descriptions-item>
            <el-descriptions-item label="当前配置">
              {{ report?.currentConfig?.configName || '暂无启用配置' }}
            </el-descriptions-item>
            <el-descriptions-item label="建议">
              {{ report?.profile?.recommendation || '继续记录更多训练数据。' }}
            </el-descriptions-item>
          </el-descriptions>
        </el-card>
      </el-col>

      <el-col :xs="24" :lg="14">
        <el-card>
          <template #header>
            <div class="section-header">
              <span>关键指标对比</span>
              <span class="section-tip">最近 {{ comparisonRows.length }} 次训练</span>
            </div>
          </template>
          <el-table :data="comparisonRows" size="small" empty-text="暂无训练历史">
            <el-table-column prop="createTime" label="时间" min-width="160" />
            <el-table-column label="模式" min-width="120">
              <template #default="scope">{{ modeLabelMap[scope.row.sessionType] || scope.row.sessionType }}</template>
            </el-table-column>
            <el-table-column label="命中率" min-width="100">
              <template #default="scope">{{ formatPercent(scope.row.hitRate) }}</template>
            </el-table-column>
            <el-table-column prop="avgReactionTimeMs" label="反应(ms)" min-width="110" />
            <el-table-column prop="tremorScore" label="手抖评分" min-width="100" />
          </el-table>
        </el-card>
      </el-col>
    </el-row>

    <el-card>
      <template #header>
        <div class="section-header">
          <span>训练历史</span>
          <span class="section-tip">点击查看单次训练详情</span>
        </div>
      </template>

      <el-table :data="sessions" @row-click="openSessionDetail" style="cursor: pointer" empty-text="暂无训练记录">
        <el-table-column prop="createTime" label="时间" min-width="170" />
        <el-table-column label="模式" min-width="130">
          <template #default="scope">{{ modeLabelMap[scope.row.sessionType] || scope.row.sessionType }}</template>
        </el-table-column>
        <el-table-column label="命中率" min-width="100">
          <template #default="scope">{{ formatPercent(scope.row.hitRate) }}</template>
        </el-table-column>
        <el-table-column prop="avgReactionTimeMs" label="平均反应(ms)" min-width="130" />
        <el-table-column prop="overshootCount" label="过冲次数" min-width="100" />
        <el-table-column prop="tremorScore" label="手抖评分" min-width="100" />
      </el-table>

      <div class="pagination-wrap">
        <el-pagination
          v-model:current-page="pageNum"
          v-model:page-size="pageSize"
          layout="total, prev, pager, next"
          :total="total"
          @current-change="loadSessions"
        />
      </div>
    </el-card>

    <el-dialog v-model="detailVisible" title="单次训练详情" width="700px">
      <el-empty v-if="!sessionDetail" description="暂无详情数据" />
      <div v-else class="detail-grid">
        <el-descriptions :column="2" border>
          <el-descriptions-item label="模式">
            {{ modeLabelMap[sessionDetail.session.sessionType] || sessionDetail.session.sessionType }}
          </el-descriptions-item>
          <el-descriptions-item label="命中率">
            {{ formatPercent(sessionDetail.session.hitRate) }}
          </el-descriptions-item>
          <el-descriptions-item label="平均偏移">
            {{ sessionDetail.session.avgClickOffset }} px
          </el-descriptions-item>
          <el-descriptions-item label="平均反应">
            {{ sessionDetail.session.avgReactionTimeMs }} ms
          </el-descriptions-item>
          <el-descriptions-item label="过冲次数">
            {{ sessionDetail.session.overshootCount }}
          </el-descriptions-item>
          <el-descriptions-item label="疲劳评分">
            {{ sessionDetail.session.fatigueScore }}
          </el-descriptions-item>
        </el-descriptions>

        <el-alert
          type="info"
          show-icon
          :closable="false"
          :description="sessionDetail.profile?.recommendation || '继续维持均衡训练节奏。'"
        />
      </div>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { getSessionPage } from '../api/training'
import { getSessionReport, getUserReport } from '../api/report'
import { useUserStore } from '../stores/user'
import type { SessionReport, TrainingSession, UserReport } from '../types'

const userStore = useUserStore()
const report = ref<UserReport | null>(null)
const sessions = ref<TrainingSession[]>([])
const total = ref(0)
const pageNum = ref(1)
const pageSize = ref(8)
const detailVisible = ref(false)
const sessionDetail = ref<SessionReport | null>(null)

const modeLabelMap: Record<string, string> = {
  static_click: 'Static Target',
  moving_click: 'Moving Target',
  tracking: 'Tracking',
  reaction: 'Reaction Test',
}

const comparisonRows = computed(() => sessions.value.slice(0, 6))

function formatPercent(value: number) {
  return `${(Number(value) * 100).toFixed(1)}%`
}

function formatDuration(value: number) {
  const totalSeconds = Math.floor(value / 1000)
  const minutes = Math.floor(totalSeconds / 60)
  const seconds = totalSeconds % 60
  return `${minutes}m ${seconds}s`
}

async function loadSummary() {
  if (!userStore.userId) {
    return
  }

  try {
    const res = await getUserReport(userStore.userId)
    report.value = res.data
  } catch {
    report.value = null
  }
}

async function loadSessions() {
  if (!userStore.userId) {
    return
  }

  try {
    const res = await getSessionPage({
      userId: userStore.userId,
      pageNum: pageNum.value,
      pageSize: pageSize.value,
    })
    sessions.value = res.data.list
    total.value = res.data.total
  } catch {
    sessions.value = []
    total.value = 0
  }
}

async function loadData() {
  await Promise.all([loadSummary(), loadSessions()])
}

async function openSessionDetail(row: TrainingSession) {
  try {
    const res = await getSessionReport(row.id)
    sessionDetail.value = res.data
    detailVisible.value = true
  } catch {
    sessionDetail.value = null
  }
}

onMounted(() => {
  void loadData()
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
.section-tip,
.summary-label {
  color: #8ba0bf;
}

.section-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.summary-card strong {
  display: block;
  margin-top: 18px;
  color: #f4f7ff;
  font-size: 32px;
}

.summary-card small {
  display: block;
  margin-top: 10px;
  color: #8ba0bf;
}

.pagination-wrap {
  margin-top: 18px;
  display: flex;
  justify-content: flex-end;
}

.detail-grid {
  display: flex;
  flex-direction: column;
  gap: 18px;
}

@media (max-width: 900px) {
  .page-hero {
    flex-direction: column;
    align-items: flex-start;
  }
}
</style>
