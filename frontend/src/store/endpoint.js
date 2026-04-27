import { defineStore } from 'pinia'
import { ref } from 'vue'
import {
  getEndpoints,
  getEndpoint as apiGetEndpoint,
  addEndpoint as apiAddEndpoint,
  updateEndpoint as apiUpdateEndpoint,
  deleteEndpoint as apiDeleteEndpoint,
  validateSql as apiValidateSql,
  previewEndpoint as apiPreviewEndpoint
} from '../api/endpoint'

export const useEndpointStore = defineStore('endpoint', () => {
  const endpointList = ref([])
  const currentEndpoint = ref(null)
  const sqlValidation = ref({ valid: false, info: null })
  const previewData = ref(null)

  const fetchEndpoints = async (datasourceId = null) => {
    const result = await getEndpoints(datasourceId)
    if (result.code === 200) {
      endpointList.value = result.data.endpoints || result.data
    }
    return result
  }

  const fetchEndpoint = async (id) => {
    const result = await apiGetEndpoint(id)
    if (result.code === 200) {
      currentEndpoint.value = result.data
    }
    return result
  }

  const addEndpoint = async (data) => {
    const result = await apiAddEndpoint(data)
    if (result.code === 200) {
      await fetchEndpoints()
    }
    return result
  }

  const updateEndpoint = async (id, data) => {
    const result = await apiUpdateEndpoint(id, data)
    if (result.code === 200) {
      await fetchEndpoints()
    }
    return result
  }

  const deleteEndpoint = async (id) => {
    const result = await apiDeleteEndpoint(id)
    if (result.code === 200) {
      await fetchEndpoints()
    }
    return result
  }

  const toggleStatus = async (id, status) => {
    const result = await apiUpdateEndpoint(id, { status })
    if (result.code === 200) {
      await fetchEndpoints()
    }
    return result
  }

  const validateSql = async (sql) => {
    const result = await apiValidateSql(sql)
    if (result.code === 200) {
      sqlValidation.value = { valid: true, info: result.data }
    } else {
      sqlValidation.value = { valid: false, info: result.message || 'SQL验证失败' }
    }
    return result
  }

  const previewEndpointData = async (id) => {
    const result = await apiPreviewEndpoint(id)
    if (result.code === 200) {
      previewData.value = result.data
    }
    return result
  }

  return {
    endpointList,
    currentEndpoint,
    sqlValidation,
    previewData,
    fetchEndpoints,
    fetchEndpoint,
    addEndpoint,
    updateEndpoint,
    deleteEndpoint,
    toggleStatus,
    validateSql,
    previewEndpointData
  }
})