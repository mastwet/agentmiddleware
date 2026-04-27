<script setup>
import { ref, onMounted, onUnmounted, computed } from 'vue'
import { useRouter } from 'vue-router'
import { useDashboardStore } from '../store/dashboard'
import { ElMessage } from 'element-plus'

const router = useRouter()
const dashboardStore = useDashboardStore()

const overview = computed(() => dashboardStore.overview)
const loading = computed(() => dashboardStore.loading)

let refreshTimer = null

const fetchDashboard = async () => {
  try {
    await dashboardStore.fetchOverview()
  } catch (e) {
    ElMessage.error('获取仪表盘数据失败')
  }
}

const formatTime = (time) => {
  if (!time) return '--'
  const d = new Date(time)
  const pad = (n) => String(n).padStart(2, '0')
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())} ${pad(d.getHours())}:${pad(d.getMinutes())}:${pad(d.getSeconds())}`
}

const statusTagType = (status) => {
  if (status === 1) return 'success'
  if (status === 0) return 'danger'
  return 'info'
}

const statusText = (status) => {
  if (status === 1) return '活跃'
  if (status === 0) return '停用'
  return '未知'
}

const syncStatusTagType = (status) => {
  if (status === 1) return 'success'
  if (status === 2) return 'danger'
  return 'warning'
}

const syncStatusText = (status) => {
  if (status === 1) return '成功'
  if (status === 2) return '失败'
  return '运行中'
}

const goToAddDatasource = () => {
  router.push('/datasource/add')
}

const goToAddEndpoint = () => {
  router.push('/endpoint/add')
}

const goToDatasourceList = () => {
  router.push('/datasource')
}

const goToEndpointList = () => {
  router.push('/endpoint')
}

onMounted(() => {
  fetchDashboard()
  refreshTimer = setInterval(fetchDashboard, 30000)
})

onUnmounted(() => {
  if (refreshTimer) {
    clearInterval(refreshTimer)
    refreshTimer = null
  }
})
</script>

<template>
  <div class="dashboard-container">
    <div class="dashboard-header">
      <h2 class="dashboard-title">系统概览</h2>
      <span class="dashboard-subtitle">数据源与端点运行状态总览</span>
    </div>

    <!-- 统计卡片 -->
    <el-row :gutter="16" class="stats-row">
      <el-col :span="4">
        <el-card shadow="hover" class="stat-card">
          <div class="stat-content">
            <div class="stat-value">{{ overview?.datasourceCount ?? 0 }}</div>
            <div class="stat-label">数据源总数</div>
          </div>
          <el-icon class="stat-icon" :size="36"><Coin /></el-icon>
        </el-card>
      </el-col>
      <el-col :span="4">
        <el-card shadow="hover" class="stat-card stat-card--success">
          <div class="stat-content">
            <div class="stat-value">{{ overview?.enabledDatasourceCount ?? 0 }}</div>
            <div class="stat-label">活跃数据源</div>
          </div>
          <el-icon class="stat-icon" :size="36"><CircleCheck /></el-icon>
        </el-card>
      </el-col>
      <el-col :span="4">
        <el-card shadow="hover" class="stat-card">
          <div class="stat-content">
            <div class="stat-value">{{ overview?.endpointCount ?? 0 }}</div>
            <div class="stat-label">端点总数</div>
          </div>
          <el-icon class="stat-icon" :size="36"><Connection /></el-icon>
        </el-card>
      </el-col>
      <el-col :span="4">
        <el-card shadow="hover" class="stat-card stat-card--primary">
          <div class="stat-content">
            <div class="stat-value">{{ overview?.enabledEndpointCount ?? 0 }}</div>
            <div class="stat-label">已启用端点</div>
          </div>
          <el-icon class="stat-icon" :size="36"><Open /></el-icon>
        </el-card>
      </el-col>
      <el-col :span="4">
        <el-card shadow="hover" class="stat-card">
          <div class="stat-content">
            <div class="stat-value stat-value--time">{{ formatTime(overview?.lastSyncTime) }}</div>
            <div class="stat-label">最近同步时间</div>
          </div>
          <el-icon class="stat-icon" :size="36"><Clock /></el-icon>
        </el-card>
      </el-col>
      <el-col :span="4">
        <el-card shadow="hover" class="stat-card" :class="{ 'stat-card--danger': (overview?.failedSyncCount ?? 0) > 0 }">
          <div class="stat-content">
            <div class="stat-value">{{ overview?.failedSyncCount ?? 0 }}</div>
            <div class="stat-label">同步失败数</div>
          </div>
          <el-icon class="stat-icon" :size="36"><WarningFilled /></el-icon>
        </el-card>
      </el-col>
    </el-row>

    <!-- 快捷操作 -->
    <el-row :gutter="16" class="action-row">
      <el-col :span="24">
        <el-card shadow="never" class="action-card">
          <template #header>
            <span class="section-title">快捷操作</span>
          </template>
          <div class="action-buttons">
            <el-button type="primary" @click="goToAddDatasource">
              <el-icon><Plus /></el-icon>新增数据源
            </el-button>
            <el-button type="success" @click="goToAddEndpoint">
              <el-icon><Plus /></el-icon>新增端点
            </el-button>
            <el-button @click="goToDatasourceList">
              <el-icon><Document /></el-icon>数据源管理
            </el-button>
            <el-button @click="goToEndpointList">
              <el-icon><Connection /></el-icon>端点管理
            </el-button>
            <el-button @click="fetchDashboard" :loading="loading">
              <el-icon><Refresh /></el-icon>刷新数据
            </el-button>
          </div>
        </el-card>
      </el-col>
    </el-row>

    <el-row :gutter="16" class="content-row">
      <!-- 数据源状态表 -->
      <el-col :span="14">
        <el-card shadow="never" class="table-card">
          <template #header>
            <span class="section-title">数据源状态</span>
          </template>
          <el-table
            :data="overview?.datasources ?? []"
            stripe
            v-loading="loading"
            style="width: 100%"
            empty-text="暂无数据源"
          >
            <el-table-column prop="name" label="名称" min-width="120" />
            <el-table-column prop="type" label="类型" width="100">
              <template #default="{ row }">
                <el-tag size="small" type="info">{{ row.type }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="status" label="状态" width="90" align="center">
              <template #default="{ row }">
                <el-tag :type="statusTagType(row.status)" size="small">
                  {{ statusText(row.status) }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="endpointCount" label="端点数" width="90" align="center" />
            <el-table-column prop="lastSyncTime" label="最近同步" min-width="160">
              <template #default="{ row }">
                {{ formatTime(row.lastSyncTime) }}
              </template>
            </el-table-column>
          </el-table>
        </el-card>
      </el-col>

      <!-- 最近同步日志 -->
      <el-col :span="10">
        <el-card shadow="never" class="table-card">
          <template #header>
            <span class="section-title">最近同步日志</span>
          </template>
          <el-table
            :data="overview?.recentSyncLogs ?? []"
            stripe
            v-loading="loading"
            style="width: 100%"
            empty-text="暂无同步日志"
          >
            <el-table-column prop="endpointId" label="端点ID" width="80" align="center" />
            <el-table-column prop="syncStatus" label="状态" width="80" align="center">
              <template #default="{ row }">
                <el-tag :type="syncStatusTagType(row.syncStatus)" size="small">
                  {{ syncStatusText(row.syncStatus) }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="rowCount" label="行数" width="70" align="center" />
            <el-table-column prop="syncTime" label="时间" min-width="140">
              <template #default="{ row }">
                {{ formatTime(row.syncTime) }}
              </template>
            </el-table-column>
          </el-table>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<style scoped>
.dashboard-container {
  padding: 0;
}

.dashboard-header {
  margin-bottom: 20px;
}

.dashboard-title {
  font-size: 22px;
  font-weight: 600;
  color: #303133;
  margin: 0 0 4px 0;
}

.dashboard-subtitle {
  font-size: 13px;
  color: #909399;
}

.stats-row {
  margin-bottom: 16px;
}

.stat-card {
  position: relative;
  overflow: hidden;
  transition: transform 0.2s;
}

.stat-card:hover {
  transform: translateY(-2px);
}

.stat-card :deep(.el-card__body) {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 16px;
}

.stat-card--success {
  border-left: 3px solid #67c23a;
}

.stat-card--primary {
  border-left: 3px solid #409eff;
}

.stat-card--danger {
  border-left: 3px solid #f56c6c;
}

.stat-content {
  flex: 1;
}

.stat-value {
  font-size: 28px;
  font-weight: 700;
  color: #303133;
  line-height: 1.2;
}

.stat-value--time {
  font-size: 14px;
  font-weight: 500;
  color: #606266;
  word-break: break-all;
}

.stat-label {
  font-size: 13px;
  color: #909399;
  margin-top: 4px;
}

.stat-icon {
  color: #c0c4cc;
  flex-shrink: 0;
}

.action-row {
  margin-bottom: 16px;
}

.action-card :deep(.el-card__body) {
  padding: 12px 16px;
}

.action-buttons {
  display: flex;
  gap: 10px;
  flex-wrap: wrap;
}

.section-title {
  font-size: 15px;
  font-weight: 600;
  color: #303133;
}

.content-row {
  margin-bottom: 16px;
}

.table-card {
  height: 100%;
}

.table-card :deep(.el-card__header) {
  padding: 12px 16px;
  border-bottom: 1px solid #ebeef5;
}

.table-card :deep(.el-card__body) {
  padding: 0;
}

.table-card :deep(.el-table) {
  font-size: 13px;
}
</style>