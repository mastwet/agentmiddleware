<script setup>
import { ref, computed, onMounted, watch } from 'vue'
import { useRoute } from 'vue-router'
import { useEndpointStore } from '../../store/endpoint'
import { useDatasourceStore } from '../../store/datasource'
import { getEndpointData, getEndpointMeta } from '../../api/data'
import { ElMessage } from 'element-plus'

const route = useRoute()
const endpointStore = useEndpointStore()
const datasourceStore = useDatasourceStore()

const loading = ref(false)
const metaLoading = ref(false)
const data = ref([])
const meta = ref({})
const columns = ref([])
const currentPage = ref(1)
const pageSize = 20

const endpointId = computed(() => route.params.endpointId)

const endpoint = computed(() => {
  return endpointStore.endpointList.find(e => String(e.id) === String(endpointId.value))
    || endpointStore.currentEndpoint
})

const datasourceName = computed(() => {
  if (!endpoint.value) return '--'
  const ds = datasourceStore.datasourceList.find(d => d.id === endpoint.value.datasourceId)
  return ds ? ds.name : '未知数据源'
})

const syncIntervalLabel = (minutes) => {
  if (!minutes) return '--'
  const map = {
    1: '1分钟',
    5: '5分钟',
    10: '10分钟',
    15: '15分钟',
    30: '30分钟',
    60: '1小时'
  }
  return map[minutes] || `${minutes}分钟`
}

const formatTime = (time) => {
  if (!time) return '--'
  const d = new Date(time)
  const pad = (n) => String(n).padStart(2, '0')
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())} ${pad(d.getHours())}:${pad(d.getMinutes())}:${pad(d.getSeconds())}`
}

const syncStatusType = computed(() => {
  const status = meta.value.status
  if (status === 'OK' || status === 'SUCCESS') return 'success'
  if (status === 'FAILED' || status === 'ERROR') return 'danger'
  return 'info'
})

const syncStatusText = computed(() => {
  const status = meta.value.status
  if (status === 'OK' || status === 'SUCCESS') return '同步成功'
  if (status === 'FAILED' || status === 'ERROR') return '同步失败'
  return '未知'
})

const totalRows = computed(() => data.value.length)

const pagedData = computed(() => {
  const start = (currentPage.value - 1) * pageSize
  return data.value.slice(start, start + pageSize)
})

const hasError = computed(() => {
  const status = meta.value.status
  return status === 'FAILED' || status === 'ERROR'
})

const isEmpty = computed(() => {
  return !loading.value && data.value.length === 0
})

const fetchData = async () => {
  if (!endpoint.value) return
  const code = endpoint.value.endpointCode
  if (!code) return

  loading.value = true
  try {
    const result = await getEndpointData(code)
    if (result.code === 200) {
      const rawData = result.data
      if (Array.isArray(rawData) && rawData.length > 0) {
        data.value = rawData
        columns.value = Object.keys(rawData[0])
      } else {
        data.value = []
        columns.value = []
      }
    } else if (result.code === 5001) {
      data.value = []
      columns.value = []
    } else {
      ElMessage.error(result.message || '获取数据失败')
      data.value = []
      columns.value = []
    }
  } catch (e) {
    if (e.response?.status !== 401) {
      ElMessage.error('获取数据失败')
    }
    data.value = []
    columns.value = []
  } finally {
    loading.value = false
  }
}

const fetchMeta = async () => {
  if (!endpoint.value) return
  const code = endpoint.value.endpointCode
  if (!code) return

  metaLoading.value = true
  try {
    const result = await getEndpointMeta(code)
    if (result.code === 200) {
      meta.value = result.data || {}
    }
  } catch (e) {
    // meta fetch failure is non-critical
  } finally {
    metaLoading.value = false
  }
}

const handleRefresh = () => {
  fetchData()
  fetchMeta()
}

const handlePageChange = (page) => {
  currentPage.value = page
}

const loadAll = async () => {
  // First ensure we have the endpoint data
  if (!endpoint.value) {
    await endpointStore.fetchEndpoints()
  }
  // Then fetch data and meta
  await Promise.all([fetchData(), fetchMeta()])
}

watch(endpointId, () => {
  currentPage.value = 1
  data.value = []
  columns.value = []
  meta.value = {}
  loadAll()
})

onMounted(async () => {
  await datasourceStore.fetchDatasources()
  await loadAll()
})
</script>

<template>
  <div class="data-view-container">
    <!-- Header -->
    <div class="data-view-header">
      <div class="header-info">
        <h2 class="page-title">{{ endpoint?.endpointName || '加载数据端点...' }}</h2>
        <div class="header-meta">
          <span class="meta-item">
            <el-icon><Coin /></el-icon>
            数据源：{{ datasourceName }}
          </span>
          <span class="meta-item">
            <el-icon><Timer /></el-icon>
            同步间隔：{{ syncIntervalLabel(endpoint?.syncIntervalMinutes) }}
          </span>
          <span class="meta-item">
            <el-icon><Clock /></el-icon>
            最近同步：{{ formatTime(meta.lastSyncTime) }}
          </span>
        </div>
      </div>
      <div class="header-actions">
        <el-button type="primary" :loading="loading" @click="handleRefresh">
          <el-icon><Refresh /></el-icon>
          刷新数据
        </el-button>
      </div>
    </div>

    <!-- Status Bar -->
    <el-card shadow="never" class="status-card">
      <div class="status-bar">
        <div class="status-item">
          <span class="status-label">同步状态</span>
          <el-tag :type="syncStatusType" size="small" effect="dark">
            {{ syncStatusText }}
          </el-tag>
        </div>
        <div class="status-item">
          <span class="status-label">数据行数</span>
          <span class="status-value">{{ totalRows }}</span>
        </div>
        <div class="status-item">
          <span class="status-label">端点编码</span>
          <span class="status-value status-value--code">{{ endpoint?.endpointCode || '--' }}</span>
        </div>
        <div v-if="hasError && meta.errorMessage" class="status-item status-item--error">
          <span class="status-label">错误信息</span>
          <span class="status-value status-value--error">{{ meta.errorMessage }}</span>
        </div>
      </div>
    </el-card>

    <!-- Error State -->
    <el-alert
      v-if="hasError && meta.errorMessage"
      :title="`同步失败：${meta.errorMessage}`"
      type="error"
      show-icon
      :closable="false"
      class="error-alert"
    />

    <!-- Data Table -->
    <el-card shadow="never" class="table-card">
      <template #header>
        <div class="table-header">
          <span class="section-title">数据内容</span>
          <span v-if="totalRows > 0" class="row-count">共 {{ totalRows }} 条记录</span>
        </div>
      </template>

      <!-- Empty State -->
      <div v-if="isEmpty && !hasError" class="empty-state">
        <el-empty description="数据尚未就绪，请等待同步...">
          <template #image>
            <el-icon :size="64" color="#c0c4cc"><Clock /></el-icon>
          </template>
        </el-empty>
      </div>

      <!-- Error Empty State -->
      <div v-else-if="isEmpty && hasError" class="empty-state">
        <el-empty description="数据同步失败，请检查端点配置">
          <template #image>
            <el-icon :size="64" color="#f56c6c"><WarningFilled /></el-icon>
          </template>
        </el-empty>
      </div>

      <!-- Data Table -->
      <el-table
        v-else
        :data="pagedData"
        v-loading="loading"
        stripe
        border
        style="width: 100%"
        max-height="600"
      >
        <el-table-column type="index" label="#" width="60" align="center" />
        <el-table-column
          v-for="col in columns"
          :key="col"
          :prop="col"
          :label="col"
          min-width="140"
          show-overflow-tooltip
        />
      </el-table>

      <!-- Pagination -->
      <div v-if="totalRows > pageSize" class="pagination-wrapper">
        <el-pagination
          v-model:current-page="currentPage"
          :page-size="pageSize"
          :total="totalRows"
          layout="total, prev, pager, next, jumper"
          @current-change="handlePageChange"
        />
      </div>
    </el-card>
  </div>
</template>

<style scoped>
.data-view-container {
  padding: 0;
}

.data-view-header {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  margin-bottom: 16px;
}

.header-info {
  flex: 1;
}

.page-title {
  font-size: 22px;
  font-weight: 600;
  color: #303133;
  margin: 0 0 8px 0;
}

.header-meta {
  display: flex;
  gap: 20px;
  flex-wrap: wrap;
}

.meta-item {
  display: flex;
  align-items: center;
  gap: 4px;
  font-size: 13px;
  color: #606266;
}

.meta-item .el-icon {
  color: #909399;
}

.header-actions {
  flex-shrink: 0;
}

.status-card {
  margin-bottom: 16px;
}

.status-card :deep(.el-card__body) {
  padding: 12px 16px;
}

.status-bar {
  display: flex;
  align-items: center;
  gap: 32px;
  flex-wrap: wrap;
}

.status-item {
  display: flex;
  align-items: center;
  gap: 8px;
}

.status-label {
  font-size: 13px;
  color: #909399;
}

.status-value {
  font-size: 14px;
  font-weight: 500;
  color: #303133;
}

.status-value--code {
  font-family: 'Courier New', Courier, monospace;
  font-size: 13px;
  background-color: #f5f7fa;
  padding: 2px 8px;
  border-radius: 4px;
}

.status-value--error {
  color: #f56c6c;
  font-size: 13px;
}

.status-item--error {
  flex-basis: 100%;
  margin-top: 4px;
}

.error-alert {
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

.table-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.section-title {
  font-size: 15px;
  font-weight: 600;
  color: #303133;
}

.row-count {
  font-size: 13px;
  color: #909399;
}

.empty-state {
  padding: 60px 0;
}

.pagination-wrapper {
  display: flex;
  justify-content: flex-end;
  padding: 16px;
}
</style>