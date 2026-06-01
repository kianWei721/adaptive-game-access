<template>
  <div class="assist-config-page">
    <el-card>
      <template #header>
        <div class="card-header">
          <span>辅助配置管理</span>
          <div>
            <el-button type="success" @click="handleRecommend" :loading="recommending">生成推荐配置</el-button>
            <el-button type="primary" @click="openCreateDialog">手动创建</el-button>
          </div>
        </div>
      </template>

      <el-table :data="configs" stripe>
        <el-table-column prop="configName" label="配置名称" width="200" />
        <el-table-column prop="mouseSmoothing" label="鼠标平滑" width="100" />
        <el-table-column prop="fineAimSlowdown" label="精准减速" width="100" />
        <el-table-column prop="tremorFilter" label="抖动过滤" width="100" />
        <el-table-column prop="overshootDamping" label="过冲阻尼" width="100" />
        <el-table-column prop="clickDebounceMs" label="防抖(ms)" width="90" />
        <el-table-column label="切换模式" width="200">
          <template #default="{ row }">
            <el-tag v-if="row.adsToggle" size="small" type="info" style="margin: 2px">ADS</el-tag>
            <el-tag v-if="row.sprintToggle" size="small" type="info" style="margin: 2px">冲刺</el-tag>
            <el-tag v-if="row.crouchToggle" size="small" type="info" style="margin: 2px">蹲伏</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="来源" width="80">
          <template #default="{ row }">
            <el-tag :type="row.source === 'recommended' ? 'success' : ''">
              {{ row.source === 'recommended' ? '推荐' : '手动' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="80">
          <template #default="{ row }">
            <el-tag :type="row.enabled ? 'success' : 'info'">
              {{ row.enabled ? '启用' : '禁用' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="200" fixed="right">
          <template #default="{ row }">
            <el-button size="small" type="primary" @click="handleEnable(row.id)" :disabled="row.enabled">启用</el-button>
            <el-button size="small" @click="openEditDialog(row)">编辑</el-button>
            <el-button size="small" type="danger" @click="handleDelete(row.id)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>

      <el-empty v-if="configs.length === 0" description="暂无配置，点击上方按钮创建" />
    </el-card>

    <!-- 创建/编辑对话框 -->
    <el-dialog v-model="dialogVisible" :title="editingId ? '编辑配置' : '创建配置'" width="500px">
      <el-form :model="configForm" label-width="120px">
        <el-form-item label="配置名称">
          <el-input v-model="configForm.configName" />
        </el-form-item>
        <el-form-item label="鼠标平滑">
          <el-slider v-model="configForm.mouseSmoothing" :min="0" :max="1" :step="0.05" show-input />
        </el-form-item>
        <el-form-item label="精准瞄准减速">
          <el-slider v-model="configForm.fineAimSlowdown" :min="0" :max="1" :step="0.05" show-input />
        </el-form-item>
        <el-form-item label="抖动过滤">
          <el-slider v-model="configForm.tremorFilter" :min="0" :max="1" :step="0.05" show-input />
        </el-form-item>
        <el-form-item label="过冲阻尼">
          <el-slider v-model="configForm.overshootDamping" :min="0" :max="1" :step="0.05" show-input />
        </el-form-item>
        <el-form-item label="点击防抖(ms)">
          <el-input-number v-model="configForm.clickDebounceMs" :min="0" :max="500" :step="10" />
        </el-form-item>
        <el-form-item label="ADS切换">
          <el-switch v-model="configForm.adsToggle" />
        </el-form-item>
        <el-form-item label="冲刺切换">
          <el-switch v-model="configForm.sprintToggle" />
        </el-form-item>
        <el-form-item label="蹲伏切换">
          <el-switch v-model="configForm.crouchToggle" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="handleSave" :loading="saving">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { listConfigs, createConfig, updateConfig, enableConfig, deleteConfig, recommendConfig } from '../api/assistConfig'
import { useUserStore } from '../stores/user'
import type { AssistConfig } from '../types'

const userStore = useUserStore()
const configs = ref<AssistConfig[]>([])
const dialogVisible = ref(false)
const editingId = ref<number | null>(null)
const saving = ref(false)
const recommending = ref(false)

const configForm = reactive({
  configName: '',
  mouseSmoothing: 0,
  fineAimSlowdown: 0,
  tremorFilter: 0,
  overshootDamping: 0,
  clickDebounceMs: 0,
  adsToggle: false,
  sprintToggle: false,
  crouchToggle: false,
})

async function loadConfigs() {
  if (!userStore.userId) return
  try {
    const res: any = await listConfigs(userStore.userId)
    configs.value = res.data || []
  } catch { /* ignore */ }
}

function openCreateDialog() {
  editingId.value = null
  Object.assign(configForm, {
    configName: '', mouseSmoothing: 0, fineAimSlowdown: 0,
    tremorFilter: 0, overshootDamping: 0, clickDebounceMs: 0,
    adsToggle: false, sprintToggle: false, crouchToggle: false,
  })
  dialogVisible.value = true
}

function openEditDialog(row: AssistConfig) {
  editingId.value = row.id
  Object.assign(configForm, {
    configName: row.configName,
    mouseSmoothing: row.mouseSmoothing,
    fineAimSlowdown: row.fineAimSlowdown,
    tremorFilter: row.tremorFilter,
    overshootDamping: row.overshootDamping,
    clickDebounceMs: row.clickDebounceMs,
    adsToggle: row.adsToggle,
    sprintToggle: row.sprintToggle,
    crouchToggle: row.crouchToggle,
  })
  dialogVisible.value = true
}

async function handleSave() {
  if (!configForm.configName) {
    ElMessage.warning('请输入配置名称')
    return
  }
  saving.value = true
  try {
    if (editingId.value) {
      await updateConfig(editingId.value, { ...configForm, userId: userStore.userId })
    } else {
      await createConfig({ ...configForm, userId: userStore.userId })
    }
    ElMessage.success('保存成功')
    dialogVisible.value = false
    loadConfigs()
  } catch { /* handled */ }
  finally { saving.value = false }
}

async function handleEnable(id: number) {
  try {
    await enableConfig(id)
    ElMessage.success('已启用')
    loadConfigs()
  } catch { /* handled */ }
}

async function handleDelete(id: number) {
  await ElMessageBox.confirm('确定删除此配置？', '提示', { type: 'warning' })
  try {
    await deleteConfig(id)
    ElMessage.success('已删除')
    loadConfigs()
  } catch { /* handled */ }
}

async function handleRecommend() {
  if (!userStore.userId) return
  recommending.value = true
  try {
    await recommendConfig(userStore.userId)
    ElMessage.success('推荐配置已生成')
    loadConfigs()
  } catch { /* handled */ }
  finally { recommending.value = false }
}

onMounted(loadConfigs)
</script>

<style scoped>
.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}
</style>
