<script setup>
import { ref, computed, onMounted, onUnmounted } from 'vue'
import { useRouter } from 'vue-router'
import { useAuthStore } from '../store/auth'
import { ElMessage } from 'element-plus'
import SideNav from './SideNav.vue'

const router = useRouter()
const authStore = useAuthStore()

const username = computed(() => authStore.username)

const currentTime = ref('')
let timeTimer = null

const updateTime = () => {
  const now = new Date()
  const pad = (n) => String(n).padStart(2, '0')
  currentTime.value = `${now.getFullYear()}-${pad(now.getMonth() + 1)}-${pad(now.getDate())} ${pad(now.getHours())}:${pad(now.getMinutes())}:${pad(now.getSeconds())}`
}

const handleLogout = () => {
  authStore.logout()
  ElMessage.success('已退出登录')
  router.push('/login')
}

onMounted(() => {
  updateTime()
  timeTimer = setInterval(updateTime, 1000)
})

onUnmounted(() => {
  if (timeTimer) {
    clearInterval(timeTimer)
    timeTimer = null
  }
})
</script>

<template>
  <el-container class="main-layout">
    <!-- Sidebar -->
    <el-aside width="auto" class="layout-aside">
      <SideNav />
    </el-aside>

    <!-- Main content area -->
    <el-container class="layout-main">
      <!-- Header -->
      <el-header class="layout-header">
        <div class="header-left">
          <span class="header-greeting">欢迎回来，{{ username }}</span>
        </div>
        <div class="header-right">
          <span class="header-time">{{ currentTime }}</span>
          <el-button type="danger" size="small" @click="handleLogout">
            <el-icon><SwitchButton /></el-icon>
            退出登录
          </el-button>
        </div>
      </el-header>

      <!-- Content -->
      <el-main class="layout-content">
        <router-view />
      </el-main>

      <!-- Footer -->
      <el-footer class="layout-footer" height="36px">
        <span>Agent Middleware v0.1.0</span>
      </el-footer>
    </el-container>
  </el-container>
</template>

<style scoped>
.main-layout {
  min-height: 100vh;
}

.layout-aside {
  background-color: #001529;
  overflow: hidden;
  transition: width 0.3s ease;
}

.layout-main {
  display: flex;
  flex-direction: column;
  min-height: 100vh;
}

.layout-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  background-color: #ffffff;
  border-bottom: 1px solid #e4e7ed;
  padding: 0 20px;
  height: 56px;
  box-shadow: 0 1px 4px rgba(0, 0, 0, 0.04);
}

.header-left {
  display: flex;
  align-items: center;
}

.header-greeting {
  font-size: 15px;
  font-weight: 500;
  color: #303133;
}

.header-right {
  display: flex;
  align-items: center;
  gap: 16px;
}

.header-time {
  font-size: 13px;
  color: #909399;
  font-variant-numeric: tabular-nums;
}

.layout-content {
  flex: 1;
  background-color: #f0f2f5;
  padding: 20px;
  overflow-y: auto;
}

.layout-footer {
  display: flex;
  align-items: center;
  justify-content: center;
  background-color: #ffffff;
  border-top: 1px solid #e4e7ed;
  color: #909399;
  font-size: 12px;
}
</style>