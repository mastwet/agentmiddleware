<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { useDatasourceStore } from '../../store/datasource'
import { ElMessage } from 'element-plus'

const router = useRouter()
const datasourceStore = useDatasourceStore()

const searchName = ref('')
const testingId = ref(null)

const filteredList = computed(() => {
  if (!searchName.value) return datasourceStore.datasourceList
  const keyword = searchName.value.toLowerCase()
  return datasourceStore.datasourceList.filter(ds =>
    ds.name.toLowerCase().includes(keyword)
  )
})

const typeTagType = (type) => {
  const map = {
    MYSQL: 'success',
    ORACLE: 'warning',
    MSSQL: 'danger'
  }
  return map[type] || 'info'
}

const statusText = (status) => {
  return status === 1 ? '启用' : '禁用'
}

const statusTagType = (status) => {
  return status === 1 ? 'success' : 'info'
}

const handleAdd = () => {
  router.push('/datasource/add')
}

const handleEdit = (row) => {
  router.push(`/datasource/edit/${row.id}`)
}

const handleDelete = async (row) => {
  const result = await datasourceStore.deleteDatasource(row.id)
  if (result.code === 200) {
    ElMessage.success('删除成功')
  } else {
    ElMessage.error(result.message || '删除失败')
  }
}

const handleTest = async (row) => {
  testingId.value = row.id
  try {
    const result = await datasourceStore.testConnection(row.id)
    if (result.code === 200) {
      const data = result.data
      if (data.connected) {
        ElMessage.success(`连接成功 - ${data.databaseProductName} ${data.databaseProductVersion}`)
      } else {
        ElMessage.error(`连接失败 - ${data.errorMessage || '未知错误'}`)
      }
    } else {
      ElMessage.error(result.message || '测试连接失败')
    }
  } catch (e) {
    ElMessage.error('网络错误，请稍后重试')
  } finally {
    testingId.value = null
  }
}

onMounted(() => {
  datasourceStore.fetchDatasources()
})
</script>

<template>
  <div class="datasource-list">
    <div class="list-header">
      <h2 class="page-title">数据源管理</h2>
      <div class="header-actions">
        <el-input
          v-model="searchName"
          placeholder="搜索数据源名称"
          clearable
          style="width: 240px;"
          prefix-icon="Search"
        />
        <el-button type="primary" icon="Plus" @click="handleAdd">新增数据源</el-button>
      </div>
    </div>

    <el-table
      :data="filteredList"
      v-loading="datasourceStore.loading"
      stripe
      border
      style="width: 100%;"
    >
      <el-table-column prop="name" label="名称" min-width="140" />
      <el-table-column prop="type" label="类型" width="120" align="center">
        <template #default="{ row }">
          <el-tag :type="typeTagType(row.type)" size="small">{{ row.type }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="url" label="URL" min-width="240" show-overflow-tooltip />
      <el-table-column prop="status" label="状态" width="100" align="center">
        <template #default="{ row }">
          <el-tag :type="statusTagType(row.status)" size="small">{{ statusText(row.status) }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="端点数量" width="100" align="center">
        <template #default="{ row }">
          {{ row.endpointCount ?? 0 }}
        </template>
      </el-table-column>
      <el-table-column label="操作" width="240" align="center" fixed="right">
        <template #default="{ row }">
          <el-button type="primary" link size="small" @click="handleEdit(row)">编辑</el-button>
          <el-button
            type="success"
            link
            size="small"
            :loading="testingId === row.id"
            @click="handleTest(row)"
          >
            测试连接
          </el-button>
          <el-popconfirm
            title="确定删除该数据源吗？"
            confirm-button-text="确定"
            cancel-button-text="取消"
            @confirm="handleDelete(row)"
          >
            <template #reference>
              <el-button type="danger" link size="small">删除</el-button>
            </template>
          </el-popconfirm>
        </template>
      </el-table-column>
    </el-table>
  </div>
</template>

<style scoped>
.datasource-list {
  padding: 0;
}

.list-header {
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
  gap: 12px;
  align-items: center;
}
</style>