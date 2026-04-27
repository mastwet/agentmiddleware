<script setup>
import { ref, onMounted, computed } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { useEndpointStore } from '../../store/endpoint'
import { useDatasourceStore } from '../../store/datasource'

const router = useRouter()
const endpointStore = useEndpointStore()
const datasourceStore = useDatasourceStore()

const filterDatasourceId = ref(null)
const loading = ref(false)
const previewVisible = ref(false)
const previewLoading = ref(false)
const previewData = ref({ columns: [], rows: [], totalCount: 0 })

const datasourceMap = computed(() => {
  const map = {}
  datasourceStore.datasourceList.forEach(ds => {
    map[ds.id] = ds
  })
  return map
})

const getDatasourceName = (datasourceId) => {
  const ds = datasourceMap.value[datasourceId]
  return ds ? ds.name : '未知数据源'
}

const syncIntervalLabel = (minutes) => {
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

const sqlSummary = (sql) => {
  if (!sql) return ''
  const trimmed = sql.trim().replace(/\s+/g, ' ')
  return trimmed.length > 50 ? trimmed.substring(0, 50) + '...' : trimmed
}

const loadData = async () => {
  loading.value = true
  try {
    await endpointStore.fetchEndpoints(filterDatasourceId.value)
  } catch (e) {
    ElMessage.error('加载端点列表失败')
  } finally {
    loading.value = false
  }
}

const handleFilter = () => {
  loadData()
}

const handleAdd = () => {
  router.push('/endpoint/add')
}

const handleEdit = (row) => {
  router.push(`/endpoint/edit/${row.id}`)
}

const handleToggleStatus = async (row) => {
  const newStatus = row.status === 1 ? 0 : 1
  const action = newStatus === 1 ? '启用' : '禁用'
  try {
    await ElMessageBox.confirm(
      `确定要${action}端点"${row.endpointName}"吗？`,
      '确认操作',
      { type: 'warning' }
    )
    await endpointStore.toggleStatus(row.id, newStatus)
    ElMessage.success(`${action}成功`)
  } catch (e) {
    if (e !== 'cancel') {
      ElMessage.error(`${action}失败`)
    }
  }
}

const handleDelete = async (row) => {
  try {
    await ElMessageBox.confirm(
      `确定要删除端点"${row.endpointName}"吗？此操作不可恢复。`,
      '确认删除',
      { type: 'warning' }
    )
    await endpointStore.deleteEndpoint(row.id)
    ElMessage.success('删除成功')
  } catch (e) {
    if (e !== 'cancel') {
      ElMessage.error('删除失败')
    }
  }
}

const handlePreview = async (row) => {
  previewVisible.value = true
  previewLoading.value = true
  previewData.value = { columns: [], rows: [], totalCount: 0 }
  try {
    const result = await endpointStore.previewEndpointData(row.id)
    if (result.code === 200) {
      previewData.value = result.data
    } else {
      ElMessage.error(result.message || '预览失败')
    }
  } catch (e) {
    ElMessage.error('预览数据加载失败')
  } finally {
    previewLoading.value = false
  }
}

const handleViewData = (row) => {
  router.push(`/data/view/${row.id}`)
}

onMounted(async () => {
  await datasourceStore.fetchDatasources()
  await loadData()
})
</script>

<template>
  <div class="endpoint-list">
    <div class="page-header">
      <h2 class="page-title">端点配置</h2>
      <div class="header-actions">
        <el-select
          v-model="filterDatasourceId"
          placeholder="按数据源筛选"
          clearable
          style="width: 200px; margin-right: 12px;"
          @change="handleFilter"
        >
          <el-option
            v-for="ds in datasourceStore.datasourceList"
            :key="ds.id"
            :label="ds.name"
            :value="ds.id"
          />
        </el-select>
        <el-button type="primary" @click="handleAdd">
          <el-icon><Plus /></el-icon>
          新增端点
        </el-button>
      </div>
    </div>

    <el-table
      :data="endpointStore.endpointList"
      v-loading="loading"
      stripe
      border
      style="width: 100%"
    >
      <el-table-column prop="endpointCode" label="端点编码" min-width="120" />
      <el-table-column prop="endpointName" label="端点名称" min-width="140" />
      <el-table-column label="所属数据源" min-width="120">
        <template #default="{ row }">
          {{ getDatasourceName(row.datasourceId) }}
        </template>
      </el-table-column>
      <el-table-column label="SQL摘要" min-width="180">
        <template #default="{ row }">
          <el-tooltip :content="row.sqlContent" placement="top" :show-after="300">
            <span class="sql-summary">{{ sqlSummary(row.sqlContent) }}</span>
          </el-tooltip>
        </template>
      </el-table-column>
      <el-table-column label="同步间隔" width="100" align="center">
        <template #default="{ row }">
          {{ syncIntervalLabel(row.syncIntervalMinutes) }}
        </template>
      </el-table-column>
      <el-table-column label="状态" width="100" align="center">
        <template #default="{ row }">
          <el-tag :type="row.status === 1 ? 'success' : 'info'" size="small">
            {{ row.status === 1 ? '已启用' : '已禁用' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="280" align="center" fixed="right">
        <template #default="{ row }">
          <el-button
            :type="row.status === 1 ? 'warning' : 'success'"
            size="small"
            link
            @click="handleToggleStatus(row)"
          >
            {{ row.status === 1 ? '禁用' : '启用' }}
          </el-button>
          <el-button type="primary" size="small" link @click="handleEdit(row)">
            编辑
          </el-button>
          <el-button type="danger" size="small" link @click="handleDelete(row)">
            删除
          </el-button>
          <el-button type="info" size="small" link @click="handlePreview(row)">
            预览数据
          </el-button>
        </template>
      </el-table-column>
    </el-table>

    <el-dialog
      v-model="previewVisible"
      title="数据预览"
      width="80%"
      destroy-on-close
    >
      <div v-loading="previewLoading">
        <el-table
          v-if="previewData.columns.length > 0"
          :data="previewData.rows"
          stripe
          border
          max-height="400"
          style="width: 100%"
        >
          <el-table-column
            v-for="col in previewData.columns"
            :key="col"
            :prop="col"
            :label="col"
            min-width="120"
          />
        </el-table>
        <el-empty v-else-if="!previewLoading" description="暂无数据" />
        <div v-if="previewData.errorMessage" class="preview-error">
          <el-alert :title="previewData.errorMessage" type="error" :closable="false" />
        </div>
        <div v-if="previewData.totalCount > 0" class="preview-footer">
          <span class="preview-count">显示前 {{ previewData.rows.length }} 条，共 {{ previewData.totalCount }} 条记录</span>
          <el-button type="primary" size="small" @click="handleViewData(endpointStore.endpointList.find(e => previewData.rows.length > 0))">
            查看完整数据
          </el-button>
        </div>
      </div>
    </el-dialog>
  </div>
</template>

<style scoped>
.endpoint-list {
  padding: 0;
}

.page-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 20px;
}

.page-title {
  margin: 0;
  font-size: 20px;
  color: #303133;
}

.header-actions {
  display: flex;
  align-items: center;
}

.sql-summary {
  font-family: 'Courier New', Courier, monospace;
  font-size: 13px;
  color: #606266;
}

.preview-error {
  margin-top: 12px;
}

.preview-footer {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-top: 12px;
  padding-top: 12px;
  border-top: 1px solid #ebeef5;
}

.preview-count {
  font-size: 13px;
  color: #909399;
}
</style>