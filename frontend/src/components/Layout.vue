<template>
  <el-container class="app-layout">
    <el-aside class="app-sidebar" width="240px">
      <div class="brand-block">
        <div class="brand-mark">AGA</div>
        <div>
          <h2>Adaptive Game Access</h2>
          <p>Disabled FPS Gamer Aim Lab</p>
        </div>
      </div>

      <el-menu
        :default-active="route.path"
        class="sidebar-menu"
        router
        background-color="transparent"
        text-color="#9bb2d1"
        active-text-color="#8af7ff"
      >
        <el-menu-item index="/dashboard">
          <el-icon><Monitor /></el-icon>
          <span>Dashboard</span>
        </el-menu-item>
        <el-menu-item index="/training">
          <el-icon><Aim /></el-icon>
          <span>Training Ground</span>
        </el-menu-item>
        <el-menu-item index="/profile">
          <el-icon><User /></el-icon>
          <span>Profile</span>
        </el-menu-item>
        <el-menu-item index="/assist-config">
          <el-icon><Setting /></el-icon>
          <span>Assist Config</span>
        </el-menu-item>
        <el-menu-item index="/report">
          <el-icon><Document /></el-icon>
          <span>Report</span>
        </el-menu-item>
      </el-menu>
    </el-aside>

    <el-container>
      <el-header class="app-header">
        <div>
          <div class="header-title">Accessibility FPS Training Platform</div>
          <div class="header-subtitle">Personalized, data-driven aim training for disabled gamers</div>
        </div>

        <div class="header-user">
          <div class="user-meta">
            <strong>{{ displayName }}</strong>
            <span>{{ userStore.userInfo?.disabilityType || '未填写障碍类型' }}</span>
          </div>
          <el-button type="danger" plain @click="handleLogout">退出登录</el-button>
        </div>
      </el-header>

      <el-main class="app-main">
        <router-view />
      </el-main>
    </el-container>
  </el-container>
</template>

<script setup lang="ts">
import { Aim, Document, Monitor, Setting, User } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import { computed, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { getCurrentUser } from '../api/user'
import { useUserStore } from '../stores/user'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()

const displayName = computed(() => {
  const user = userStore.userInfo
  if (!user) {
    return '未登录用户'
  }
  return user.nickname || user.username
})

async function hydrateUser() {
  if (!userStore.userId) {
    return
  }

  if (userStore.userInfo) {
    return
  }

  try {
    const res = await getCurrentUser(userStore.userId)
    userStore.updateUser(res.data)
  } catch {
    userStore.logout()
    ElMessage.error('登录状态已失效，请重新登录')
    void router.push('/login')
  }
}

function handleLogout() {
  userStore.logout()
  ElMessage.success('已退出登录')
  void router.push('/login')
}

onMounted(() => {
  userStore.loadFromLocalStorage()
  void hydrateUser()
})
</script>

<style scoped>
.app-layout {
  min-height: 100vh;
  background: radial-gradient(circle at top left, rgba(51, 92, 255, 0.12), transparent 30%), #060b16;
}

.app-sidebar {
  border-right: 1px solid rgba(138, 247, 255, 0.12);
  background: linear-gradient(180deg, rgba(9, 16, 32, 0.96), rgba(6, 11, 22, 0.92));
  backdrop-filter: blur(16px);
}

.brand-block {
  display: flex;
  gap: 14px;
  align-items: center;
  padding: 28px 24px 20px;
}

.brand-mark {
  width: 52px;
  height: 52px;
  border-radius: 16px;
  display: grid;
  place-items: center;
  font-weight: 800;
  color: #091020;
  background: linear-gradient(135deg, #8af7ff, #7effb6);
  box-shadow: 0 12px 32px rgba(122, 255, 218, 0.2);
}

.brand-block h2 {
  margin: 0;
  font-size: 18px;
  color: #f3f7ff;
}

.brand-block p {
  margin: 4px 0 0;
  font-size: 12px;
  color: #7f8ea9;
}

.sidebar-menu {
  border-right: none;
  padding: 12px 14px;
}

.sidebar-menu :deep(.el-menu-item) {
  margin-bottom: 8px;
  border-radius: 14px;
  height: 48px;
}

.sidebar-menu :deep(.el-menu-item.is-active) {
  background: linear-gradient(90deg, rgba(138, 247, 255, 0.16), rgba(126, 255, 182, 0.08));
}

.app-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  min-height: 78px;
  padding: 18px 28px;
  border-bottom: 1px solid rgba(138, 247, 255, 0.1);
  background: rgba(8, 14, 28, 0.72);
  backdrop-filter: blur(16px);
}

.header-title {
  font-size: 20px;
  font-weight: 700;
  color: #f4f7ff;
}

.header-subtitle {
  margin-top: 6px;
  font-size: 12px;
  color: #8ba0bf;
}

.header-user {
  display: flex;
  align-items: center;
  gap: 14px;
}

.user-meta {
  display: flex;
  flex-direction: column;
  align-items: flex-end;
  gap: 4px;
}

.user-meta strong {
  color: #f4f7ff;
}

.user-meta span {
  color: #8ba0bf;
  font-size: 12px;
}

.app-main {
  padding: 24px;
}

@media (max-width: 1080px) {
  .app-layout {
    flex-direction: column;
  }

  .app-sidebar {
    width: 100% !important;
  }

  .app-header {
    padding: 16px;
    flex-direction: column;
    align-items: flex-start;
    gap: 12px;
  }

  .header-user {
    width: 100%;
    justify-content: space-between;
  }
}
</style>
