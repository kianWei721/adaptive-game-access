<template>
  <div class="page-shell">
    <div class="page-hero">
      <div>
        <el-tag type="success">Assist Config</el-tag>
        <h1>辅助配置中心</h1>
        <p>生成推荐配置、创建手动配置，并快速启用最适合当前能力画像的控制参数。</p>
      </div>
      <el-space wrap>
        <el-button type="primary" :loading="recommending" @click="handleRecommend">生成推荐配置</el-button>
        <el-button @click="openCreateDialog">新建手动配置</el-button>
      </el-space>
    </div>

    <el-card>
      <template #header>
        <div class="section-header">
          <span>配置列表</span>
          <span class="section-tip">已启用配置将高亮显示</span>
        </div>
      </template>

      <el-table :data="configs" stripe :row-class-name="getRowClassName">
        <el-table-column prop="configName" label="配置名称" min-width="180" />
        <el-table-column label="来源" width="120">
          <template #default="scope">
            <el-tag :type="scope.row.source === 'recommended' ? 'success' : 'info'">
              {{ scope.row.source === 'recommended' ? '推荐' : '手动' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="精度参数" min-width="280">
          <template #default="scope">
            <div class="config-summary">
              <span>Smoothing {{ scope.row.mouseSmoothing }}</span>
              <span>Fine Aim {{ scope.row.fineAimSlowdown }}</span>
              <span>Tremor {{ scope.row.tremorFilter }}</span>
            </div>
          </template>
        </el-table-column>
        <el-table-column prop="clickDebounceMs" label="防抖(ms)" width="120" />
        <el-table-column label="状态" width="120">
          <template #default="scope">
            <el-tag :type="scope.row.enabled ? 'primary' : 'info'">{{ scope.row.enabled ? '已启用' : '未启用' }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" min-width="240" fixed="right">
          <template #default="scope">
            <el-space wrap>
              <el-button size="small" type="primary" plain @click="handleEnable(scope.row)" :disabled="scope.row.enabled">
                启用
              </el-button>
              <el-button size="small" @click="openEditDialog(scope.row)">编辑</el-button>
              <el-button size="small" type="danger" plain @click="handleDelete(scope.row)">删除</el-button>
            </el-space>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <el-dialog v-model="dialogVisible" :title="editingId ? '编辑配置' : '新建配置'" width="680px">
      <el-form ref="formRef" :model="form" :rules="rules" label-position="top">
        <el-form-item label="配置名称" prop="configName">
          <el-input v-model="form.configName" placeholder="例如：稳定压枪方案" />
        </el-form-item>

        <el-row :gutter="16">
          <el-col :span="12">
            <el-form-item label="Mouse Smoothing" prop="mouseSmoothing">
              <el-slider v-model="form.mouseSmoothing" :min="0" :max="1" :step="0.01" show-input />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="Fine Aim Slowdown" prop="fineAimSlowdown">
              <el-slider v-model="form.fineAimSlowdown" :min="0" :max="1" :step="0.01" show-input />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="Tremor Filter" prop="tremorFilter">
              <el-slider v-model="form.tremorFilter" :min="0" :max="1" :step="0.01" show-input />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="Overshoot Damping" prop="overshootDamping">
              <el-slider v-model="form.overshootDamping" :min="0" :max="1" :step="0.01" show-input />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="Click Debounce (ms)" prop="clickDebounceMs">
              <el-slider v-model="form.clickDebounceMs" :min="0" :max="200" :step="5" show-input />
            </el-form-item>
          </el-col>
        </el-row>

        <el-row :gutter="16">
          <el-col :span="8">
            <el-form-item label="ADS Toggle">
              <el-switch v-model="form.adsToggle" />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="Sprint Toggle">
              <el-switch v-model="form.sprintToggle" />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="Crouch Toggle">
              <el-switch v-model="form.crouchToggle" />
            </el-form-item>
          </el-col>
        </el-row>
      </el-form>

      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="handleSave">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ElMessage, ElMessageBox, type FormInstance, type FormRules } from 'element-plus'
import { onMounted, reactive, ref } from 'vue'
import {
  createConfig,
  deleteConfig,
  enableConfig,
  listConfigs,
  recommendConfig,
  updateConfig,
  type AssistConfigPayload,
} from '../api/assistConfig'
import { useUserStore } from '../stores/user'
import type { AssistConfig } from '../types'

const userStore = useUserStore()
const configs = ref<AssistConfig[]>([])
const dialogVisible = ref(false)
const saving = ref(false)
const recommending = ref(false)
const editingId = ref<number | null>(null)
const formRef = ref<FormInstance>()

const defaultForm = (): AssistConfigPayload => ({
  userId: userStore.userId ?? 0,
  configName: '',
  mouseSmoothing: 0.35,
  fineAimSlowdown: 0.3,
  tremorFilter: 0.4,
  overshootDamping: 0.35,
  clickDebounceMs: 30,
  adsToggle: true,
  sprintToggle: false,
  crouchToggle: false,
})

const form = reactive<AssistConfigPayload>(defaultForm())

const rules: FormRules<AssistConfigPayload> = {
  configName: [{ required: true, message: '请输入配置名称', trigger: 'blur' }],
}

function resetForm() {
  Object.assign(form, defaultForm())
}

function getRowClassName({ row }: { row: AssistConfig }) {
  return row.enabled ? 'enabled-row' : ''
}

function openCreateDialog() {
  editingId.value = null
  resetForm()
  dialogVisible.value = true
}

function openEditDialog(config: AssistConfig) {
  editingId.value = config.id
  Object.assign(form, {
    userId: config.userId,
    configName: config.configName,
    mouseSmoothing: Number(config.mouseSmoothing),
    fineAimSlowdown: Number(config.fineAimSlowdown),
    tremorFilter: Number(config.tremorFilter),
    overshootDamping: Number(config.overshootDamping),
    clickDebounceMs: config.clickDebounceMs,
    adsToggle: config.adsToggle,
    sprintToggle: config.sprintToggle,
    crouchToggle: config.crouchToggle,
  })
  dialogVisible.value = true
}

async function loadConfigs() {
  if (!userStore.userId) {
    return
  }

  try {
    const res = await listConfigs(userStore.userId)
    configs.value = res.data
  } catch {
    configs.value = []
  }
}

async function handleSave() {
  if (!formRef.value || !userStore.userId) {
    return
  }

  try {
    await formRef.value.validate()
    saving.value = true
    form.userId = userStore.userId

    if (editingId.value) {
      await updateConfig(editingId.value, { ...form })
      ElMessage.success('配置已更新')
    } else {
      await createConfig({ ...form })
      ElMessage.success('配置已创建')
    }

    dialogVisible.value = false
    await loadConfigs()
  } catch {
    // 由拦截器统一提示错误
  } finally {
    saving.value = false
  }
}

async function handleRecommend() {
  if (!userStore.userId) {
    return
  }

  recommending.value = true
  try {
    await recommendConfig(userStore.userId)
    ElMessage.success('已生成推荐配置')
    await loadConfigs()
  } catch {
    // 由拦截器统一提示错误
  } finally {
    recommending.value = false
  }
}

async function handleEnable(config: AssistConfig) {
  try {
    await enableConfig(config.id)
    ElMessage.success(`已启用配置：${config.configName}`)
    await loadConfigs()
  } catch {
    // 由拦截器统一提示错误
  }
}

async function handleDelete(config: AssistConfig) {
  try {
    await ElMessageBox.confirm(`确认删除配置「${config.configName}」吗？`, '删除配置', { type: 'warning' })
    await deleteConfig(config.id)
    ElMessage.success('配置已删除')
    await loadConfigs()
  } catch {
    // 用户取消或请求失败时直接结束
  }
}

onMounted(() => {
  void loadConfigs()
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
.config-summary {
  color: #8ba0bf;
}

.section-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.config-summary {
  display: flex;
  flex-wrap: wrap;
  gap: 8px 14px;
}

@media (max-width: 900px) {
  .page-hero {
    flex-direction: column;
    align-items: flex-start;
  }
}
</style>
