<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { useDatasourceStore } from '../../store/datasource'
import { ElMessage } from 'element-plus'

const router = useRouter()
const route = useRoute()
const datasourceStore = useDatasourceStore()

const formRef = ref(null)
const saving = ref(false)
const testing = ref(false)

const isEdit = computed(() => !!route.params.id)
const pageTitle = computed(() => isEdit.value ? '编辑数据源' : '新增数据源')

const form = reactive({
  name: '',
  type: '',
  url: '',
  username: '',
  password: '',
  poolConfig: {
    maxPoolSize: 10,
    minIdle: 2,
    timeout: 30000
  }
})

const rules = {
  name: [
    { required: true, message: '请输入数据源名称', trigger: 'blur' },
    { pattern: /^[a-zA-Z0-9_]+$/, message: '名称仅支持英文字母、数字和下划线', trigger: 'blur' }
  ],
  type: [
    { required: true, message: '请选择数据源类型', trigger: 'change' }
  ],
  url: [
    { required: true, message: '请输入数据源URL', trigger: 'blur' }
  ],
  username: [
    { required: true, message: '请输入用户名', trigger: 'blur' }
  ],
  password: []
}

const typeOptions = [
  { label: 'MySQL', value: 'MYSQL' },
  { label: 'Oracle', value: 'ORACLE' },
  { label: 'MS SQL Server', value: 'MSSQL' }
]

const handleSave = async () => {
  const formEl = formRef.value
  if (!formEl) return

  await formEl.validate(async (valid) => {
    if (!valid) return

    saving.value = true
    try {
      let result
      if (isEdit.value) {
        result = await datasourceStore.updateDatasource(route.params.id, { ...form })
      } else {
        result = await datasourceStore.addDatasource({ ...form })
      }

      if (result.code === 200) {
        ElMessage.success(isEdit.value ? '更新成功' : '创建成功')
        router.push('/datasource')
      } else {
        ElMessage.error(result.message || (isEdit.value ? '更新失败' : '创建失败'))
      }
    } catch (e) {
      ElMessage.error('网络错误，请稍后重试')
    } finally {
      saving.value = false
    }
  })
}

const handleTest = async () => {
  if (isEdit.value && route.params.id) {
    testing.value = true
    try {
      const result = await datasourceStore.testConnection(route.params.id)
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
      testing.value = false
    }
  } else {
    ElMessage.warning('请先保存数据源后再测试连接')
  }
}

const handleBack = () => {
  router.push('/datasource')
}

onMounted(async () => {
  if (isEdit.value && route.params.id) {
    try {
      const result = await datasourceStore.getDatasource(route.params.id)
      if (result.code === 200 && result.data) {
        const ds = result.data
        form.name = ds.name || ''
        form.type = ds.type || ''
        form.url = ds.url || ''
        form.username = ds.username || ''
        form.password = ds.password || ''
        form.poolConfig = ds.poolConfig || { maxPoolSize: 10, minIdle: 2, timeout: 30000 }
      } else {
        ElMessage.error('加载数据源信息失败')
        router.push('/datasource')
      }
    } catch (e) {
      ElMessage.error('加载数据源信息失败')
      router.push('/datasource')
    }
  }
})
</script>

<template>
  <div class="datasource-form">
    <div class="form-header">
      <el-button icon="ArrowLeft" @click="handleBack">返回</el-button>
      <h2 class="page-title">{{ pageTitle }}</h2>
    </div>

    <el-card shadow="never">
      <el-form
        ref="formRef"
        :model="form"
        :rules="rules"
        label-width="120px"
        style="max-width: 600px;"
      >
        <el-form-item label="名称" prop="name">
          <el-input v-model="form.name" placeholder="请输入数据源名称（英文、数字、下划线）" />
        </el-form-item>

        <el-form-item label="类型" prop="type">
          <el-select v-model="form.type" placeholder="请选择数据源类型" style="width: 100%;">
            <el-option
              v-for="opt in typeOptions"
              :key="opt.value"
              :label="opt.label"
              :value="opt.value"
            />
          </el-select>
        </el-form-item>

        <el-form-item label="URL" prop="url">
          <el-input v-model="form.url" placeholder="请输入数据源连接URL" />
        </el-form-item>

        <el-form-item label="用户名" prop="username">
          <el-input v-model="form.username" placeholder="请输入用户名" />
        </el-form-item>

        <el-form-item label="密码" prop="password">
          <el-input v-model="form.password" type="password" placeholder="请输入密码" show-password />
        </el-form-item>

        <el-divider content-position="left">连接池配置（可选）</el-divider>

        <el-form-item label="最大连接数">
          <el-input-number v-model="form.poolConfig.maxPoolSize" :min="1" :max="100" />
        </el-form-item>

        <el-form-item label="最小空闲连接">
          <el-input-number v-model="form.poolConfig.minIdle" :min="0" :max="50" />
        </el-form-item>

        <el-form-item label="超时时间(ms)">
          <el-input-number v-model="form.poolConfig.timeout" :min="1000" :max="300000" :step="1000" />
        </el-form-item>

        <el-form-item>
          <el-button type="primary" :loading="saving" @click="handleSave">保存</el-button>
          <el-button type="success" :loading="testing" @click="handleTest">测试连接</el-button>
          <el-button @click="handleBack">取消</el-button>
        </el-form-item>
      </el-form>
    </el-card>
  </div>
</template>

<style scoped>
.datasource-form {
  padding: 0;
}

.form-header {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 20px;
}

.page-title {
  margin: 0;
  font-size: 20px;
  color: #303133;
}
</style>