<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useEndpointStore } from '../../store/endpoint'
import { useDatasourceStore } from '../../store/datasource'

const router = useRouter()
const route = useRoute()
const endpointStore = useEndpointStore()
const datasourceStore = useDatasourceStore()

const formRef = ref(null)
const loading = ref(false)
const validating = ref(false)
const previewing = ref(false)
const previewVisible = ref(false)
const previewData = ref({ columns: [], rows: [], totalCount: 0, errorMessage: null })
const sqlValidated = ref(false)
const sqlValidationInfo = ref(null)

const isEdit = computed(() => !!route.params.id)
const pageTitle = computed(() => isEdit.value ? '编辑端点' : '新增端点')

const form = reactive({
  datasourceId: null,
  endpointCode: '',
  endpointName: '',
  sqlContent: '',
  syncIntervalMinutes: 5,
  rowLimit: 1000,
  timeoutSeconds: 10
})

const rules = reactive({
  datasourceId: [
    { required: true, message: '请选择数据源', trigger: 'change' }
  ],
  endpointCode: [
    { required: true, message: '请输入端点编码', trigger: 'blur' },
    { pattern: /^[a-zA-Z0-9_]+$/, message: '端点编码只能包含字母、数字和下划线', trigger: 'blur' }
  ],
  endpointName: [
    { required: true, message: '请输入端点名称', trigger: 'blur' }
  ],
  sqlContent: [
    { required: true, message: '请输入SQL语句', trigger: 'blur' }
  ],
  syncIntervalMinutes: [
    { required: true, message: '请选择同步间隔', trigger: 'change' }
  ],
  rowLimit: [
    { required: true, message: '请输入行数限制', trigger: 'blur' }
  ],
  timeoutSeconds: [
    { required: true, message: '请输入查询超时时间', trigger: 'blur' }
  ]
})

const syncIntervalOptions = [
  { label: '1分钟', value: 1 },
  { label: '5分钟', value: 5 },
  { label: '10分钟', value: 10 },
  { label: '15分钟', value: 15 },
  { label: '30分钟', value: 30 },
  { label: '1小时', value: 60 }
]

const handleValidateSql = async () => {
  if (!form.sqlContent.trim()) {
    ElMessage.warning('请先输入SQL语句')
    return
  }
  validating.value = true
  try {
    const result = await endpointStore.validateSql(form.sqlContent)
    if (result.code === 200) {
      sqlValidated.value = true
      sqlValidationInfo.value = result.data
      ElMessage.success('SQL验证通过')
    } else {
      sqlValidated.value = false
      sqlValidationInfo.value = null
      ElMessage.error(result.message || 'SQL验证失败')
    }
  } catch (e) {
    sqlValidated.value = false
    sqlValidationInfo.value = null
    ElMessage.error('SQL验证请求失败')
  } finally {
    validating.value = false
  }
}

const handlePreview = async () => {
  if (!isEdit.value) {
    ElMessage.warning('请先保存端点后再预览数据')
    return
  }
  previewing.value = true
  previewVisible.value = true
  previewData.value = { columns: [], rows: [], totalCount: 0, errorMessage: null }
  try {
    const result = await endpointStore.previewEndpointData(route.params.id)
    if (result.code === 200) {
      previewData.value = result.data
    } else {
      ElMessage.error(result.message || '预览失败')
    }
  } catch (e) {
    ElMessage.error('预览数据加载失败')
  } finally {
    previewing.value = false
  }
}

const handleSave = async () => {
  const formEl = formRef.value
  if (!formEl) return

  await formEl.validate(async (valid) => {
    if (!valid) return

    if (!sqlValidated.value) {
      ElMessage.warning('请先验证SQL语句')
      return
    }

    loading.value = true
    try {
      const data = { ...form }
      if (isEdit.value) {
        const result = await endpointStore.updateEndpoint(route.params.id, data)
        if (result.code === 200) {
          ElMessage.success('更新成功')
          router.push('/endpoint')
        } else {
          ElMessage.error(result.message || '更新失败')
        }
      } else {
        const result = await endpointStore.addEndpoint(data)
        if (result.code === 200) {
          ElMessage.success('创建成功')
          router.push('/endpoint')
        } else {
          ElMessage.error(result.message || '创建失败')
        }
      }
    } catch (e) {
      ElMessage.error(isEdit.value ? '更新失败' : '创建失败')
    } finally {
      loading.value = false
    }
  })
}

const handleCancel = () => {
  router.push('/endpoint')
}

const onSqlChange = () => {
  sqlValidated.value = false
  sqlValidationInfo.value = null
}

onMounted(async () => {
  await datasourceStore.fetchDatasources()
  if (isEdit.value) {
    const result = await endpointStore.fetchEndpoint(route.params.id)
    if (result.code === 200 && result.data) {
      const data = result.data
      form.datasourceId = data.datasourceId
      form.endpointCode = data.endpointCode
      form.endpointName = data.endpointName
      form.sqlContent = data.sqlContent
      form.syncIntervalMinutes = data.syncIntervalMinutes
      form.rowLimit = data.rowLimit
      form.timeoutSeconds = data.timeoutSeconds
      // In edit mode, SQL is already validated by the backend
      sqlValidated.value = true
    } else {
      ElMessage.error('加载端点信息失败')
      router.push('/endpoint')
    }
  }
})
</script>

<template>
  <div class="endpoint-form">
    <div class="page-header">
      <h2 class="page-title">{{ pageTitle }}</h2>
    </div>

    <el-card shadow="never">
      <el-form
        ref="formRef"
        :model="form"
        :rules="rules"
        label-width="120px"
        style="max-width: 700px;"
      >
        <el-form-item label="数据源" prop="datasourceId">
          <el-select
            v-model="form.datasourceId"
            placeholder="请选择数据源"
            style="width: 100%;"
          >
            <el-option
              v-for="ds in datasourceStore.datasourceList"
              :key="ds.id"
              :label="ds.name"
              :value="ds.id"
            />
          </el-select>
        </el-form-item>

        <el-form-item label="端点编码" prop="endpointCode">
          <el-input
            v-model="form.endpointCode"
            placeholder="请输入端点编码（字母、数字、下划线）"
            :disabled="isEdit"
          />
        </el-form-item>

        <el-form-item label="端点名称" prop="endpointName">
          <el-input
            v-model="form.endpointName"
            placeholder="请输入端点名称"
          />
        </el-form-item>

        <el-form-item label="SQL语句" prop="sqlContent">
          <el-input
            v-model="form.sqlContent"
            type="textarea"
            :rows="8"
            placeholder="请输入SQL查询语句"
            class="sql-textarea"
            @input="onSqlChange"
          />
          <div class="sql-actions">
            <el-button
              type="primary"
              size="small"
              :loading="validating"
              @click="handleValidateSql"
            >
              验证SQL
            </el-button>
            <el-button
              v-if="isEdit"
              type="success"
              size="small"
              :loading="previewing"
              @click="handlePreview"
            >
              预览结果
            </el-button>
          </div>
          <div v-if="sqlValidated && sqlValidationInfo" class="sql-validation-info">
            <el-tag type="success" size="small">验证通过</el-tag>
            <span v-if="sqlValidationInfo.tableName" class="validation-detail">
              表名: {{ sqlValidationInfo.tableName }}
            </span>
            <span v-if="sqlValidationInfo.selectColumns" class="validation-detail">
              列: {{ sqlValidationInfo.selectColumns }}
            </span>
          </div>
          <div v-if="!sqlValidated && form.sqlContent" class="sql-validation-info">
            <el-tag type="warning" size="small">未验证</el-tag>
            <span class="validation-detail">请点击"验证SQL"按钮进行验证</span>
          </div>
        </el-form-item>

        <el-form-item label="同步间隔" prop="syncIntervalMinutes">
          <el-select
            v-model="form.syncIntervalMinutes"
            placeholder="请选择同步间隔"
            style="width: 100%;"
          >
            <el-option
              v-for="opt in syncIntervalOptions"
              :key="opt.value"
              :label="opt.label"
              :value="opt.value"
            />
          </el-select>
        </el-form-item>

        <el-form-item label="行数限制" prop="rowLimit">
          <el-input-number
            v-model="form.rowLimit"
            :min="1"
            :max="100000"
            :step="100"
          />
        </el-form-item>

        <el-form-item label="查询超时(秒)" prop="timeoutSeconds">
          <el-input-number
            v-model="form.timeoutSeconds"
            :min="1"
            :max="300"
            :step="5"
          />
        </el-form-item>

        <el-form-item>
          <el-button
            type="primary"
            :loading="loading"
            :disabled="!sqlValidated"
            @click="handleSave"
          >
            保存
          </el-button>
          <el-button @click="handleCancel">取消</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <el-dialog
      v-model="previewVisible"
      title="预览结果（前50条）"
      width="80%"
      destroy-on-close
    >
      <div v-loading="previewing">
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
        <el-empty v-else-if="!previewing" description="暂无数据" />
        <div v-if="previewData.errorMessage" class="preview-error">
          <el-alert :title="previewData.errorMessage" type="error" :closable="false" />
        </div>
        <div v-if="previewData.totalCount > 0" class="preview-footer">
          <span class="preview-count">显示前 {{ previewData.rows.length }} 条，共 {{ previewData.totalCount }} 条记录</span>
        </div>
      </div>
    </el-dialog>
  </div>
</template>

<style scoped>
.endpoint-form {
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

.sql-textarea :deep(.el-textarea__inner) {
  font-family: 'Courier New', Courier, monospace;
  font-size: 13px;
  line-height: 1.6;
}

.sql-actions {
  margin-top: 8px;
  display: flex;
  gap: 8px;
}

.sql-validation-info {
  margin-top: 8px;
  display: flex;
  align-items: center;
  gap: 8px;
}

.validation-detail {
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