<template>
  <div class="login-page">
    <div class="login-hero">
      <el-tag type="success" size="large">Accessible FPS Aim Training</el-tag>
      <h1>为残障 FPS 玩家打造的自适应训练前端</h1>
      <p>
        通过 Canvas 训练场、能力画像与辅助配置推荐，帮助玩家提升点击稳定性、反应速度与准星控制能力。
      </p>
      <ul>
        <li>Neon 风格自研训练场</li>
        <li>基于数据的画像与训练报告</li>
        <li>面向不同障碍类型的辅助配置</li>
      </ul>
    </div>

    <el-card class="login-card" shadow="hover">
      <template #header>
        <div class="login-card-header">
          <div>
            <h2>{{ isRegisterMode ? '创建账户' : '欢迎回来' }}</h2>
            <p>{{ isRegisterMode ? '注册后将直接进入训练平台' : '登录后继续你的训练计划' }}</p>
          </div>
          <el-button link type="primary" @click="toggleMode">
            {{ isRegisterMode ? '返回登录' : '立即注册' }}
          </el-button>
        </div>
      </template>

      <el-form ref="formRef" :model="form" :rules="rules" label-position="top" @submit.prevent="handleSubmit">
        <el-form-item label="用户名" prop="username">
          <el-input v-model="form.username" placeholder="请输入用户名" size="large" />
        </el-form-item>

        <el-form-item label="密码" prop="password">
          <el-input v-model="form.password" placeholder="请输入密码" show-password size="large" />
        </el-form-item>

        <template v-if="isRegisterMode">
          <el-form-item label="昵称" prop="nickname">
            <el-input v-model="form.nickname" placeholder="方便在训练报告中展示" size="large" />
          </el-form-item>

          <el-form-item label="邮箱" prop="email">
            <el-input v-model="form.email" placeholder="请输入邮箱" size="large" />
          </el-form-item>

          <el-form-item label="障碍类型" prop="disabilityType">
            <el-select v-model="form.disabilityType" placeholder="请选择障碍类型" size="large" style="width: 100%">
              <el-option label="手抖 / Tremor" value="tremor" />
              <el-option label="肢体活动受限 / Limited Mobility" value="limited_mobility" />
              <el-option label="单手操作 / One-handed" value="one_handed" />
              <el-option label="其他情况 / Other" value="other" />
            </el-select>
          </el-form-item>
        </template>

        <el-button class="submit-button" type="primary" size="large" :loading="submitting" @click="handleSubmit">
          {{ isRegisterMode ? '注册并进入平台' : '登录平台' }}
        </el-button>
      </el-form>
    </el-card>
  </div>
</template>

<script setup lang="ts">
import { ElMessage, type FormInstance, type FormRules } from 'element-plus'
import { reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { login as loginApi, register as registerApi } from '../api/user'
import { useUserStore } from '../stores/user'

interface LoginFormModel {
  username: string
  password: string
  nickname: string
  email: string
  disabilityType: string
}

const router = useRouter()
const userStore = useUserStore()
const formRef = ref<FormInstance>()
const isRegisterMode = ref(false)
const submitting = ref(false)

const form = reactive<LoginFormModel>({
  username: '',
  password: '',
  nickname: '',
  email: '',
  disabilityType: '',
})

const rules: FormRules<LoginFormModel> = {
  username: [{ required: true, message: '请输入用户名', trigger: 'blur' }],
  password: [
    { required: true, message: '请输入密码', trigger: 'blur' },
    { min: 6, message: '密码长度至少 6 位', trigger: 'blur' },
  ],
  email: [{ type: 'email', message: '请输入有效邮箱地址', trigger: 'blur' }],
}

function toggleMode() {
  isRegisterMode.value = !isRegisterMode.value
  form.password = ''
  form.nickname = ''
  form.email = ''
  form.disabilityType = ''
  formRef.value?.clearValidate()
}

async function handleSubmit() {
  if (!formRef.value) {
    return
  }

  try {
    await formRef.value.validate()
    submitting.value = true

    const res = isRegisterMode.value
      ? await registerApi({
          username: form.username,
          password: form.password,
          nickname: form.nickname || form.username,
          email: form.email || undefined,
          disabilityType: form.disabilityType || undefined,
        })
      : await loginApi({
          username: form.username,
          password: form.password,
        })

    userStore.login(res.data)
    ElMessage.success(isRegisterMode.value ? '注册成功，已自动登录' : '登录成功')
    void router.push('/dashboard')
  } catch {
    // 拦截器已统一提示错误，这里只负责阻止流程继续
  } finally {
    submitting.value = false
  }
}
</script>

<style scoped>
.login-page {
  min-height: 100vh;
  display: grid;
  grid-template-columns: 1.1fr 0.9fr;
  gap: 28px;
  align-items: center;
  padding: 40px;
  background:
    radial-gradient(circle at top left, rgba(122, 255, 218, 0.22), transparent 25%),
    radial-gradient(circle at bottom right, rgba(83, 115, 255, 0.18), transparent 28%),
    #060b16;
}

.login-hero {
  padding: 24px;
}

.login-hero h1 {
  margin: 24px 0 16px;
  font-size: 48px;
  line-height: 1.08;
  color: #f4f7ff;
}

.login-hero p {
  max-width: 640px;
  color: #9bb2d1;
  font-size: 16px;
  line-height: 1.8;
}

.login-hero ul {
  margin: 28px 0 0;
  padding-left: 18px;
  color: #d8e3f6;
  line-height: 2;
}

.login-card {
  max-width: 520px;
  justify-self: end;
}

.login-card-header {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 12px;
}

.login-card-header h2 {
  margin: 0;
  color: #f4f7ff;
}

.login-card-header p {
  margin-top: 6px;
  color: #8ba0bf;
}

.submit-button {
  width: 100%;
  margin-top: 10px;
}

@media (max-width: 1080px) {
  .login-page {
    grid-template-columns: 1fr;
    padding: 20px;
  }

  .login-card {
    justify-self: stretch;
    max-width: none;
  }

  .login-hero h1 {
    font-size: 34px;
  }
}
</style>
