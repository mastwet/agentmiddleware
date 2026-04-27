import { defineStore } from 'pinia'
import { ref } from 'vue'
import {
  getDatasources,
  getDatasource as apiGetDatasource,
  addDatasource as apiAddDatasource,
  updateDatasource as apiUpdateDatasource,
  deleteDatasource as apiDeleteDatasource,
  testConnection as apiTestConnection
} from '../api/datasource'

export const useDatasourceStore = defineStore('datasource', () => {
  const datasourceList = ref([])
  const loading = ref(false)

  const fetchDatasources = async () => {
    loading.value = true
    try {
      const result = await getDatasources()
      if (result.code === 200) {
        datasourceList.value = result.data
      }
      return result
    } finally {
      loading.value = false
    }
  }

  const getDatasource = async (id) => {
    return await apiGetDatasource(id)
  }

  const addDatasource = async (data) => {
    const result = await apiAddDatasource(data)
    if (result.code === 200) {
      await fetchDatasources()
    }
    return result
  }

  const updateDatasource = async (id, data) => {
    const result = await apiUpdateDatasource(id, data)
    if (result.code === 200) {
      await fetchDatasources()
    }
    return result
  }

  const deleteDatasource = async (id) => {
    const result = await apiDeleteDatasource(id)
    if (result.code === 200) {
      await fetchDatasources()
    }
    return result
  }

  const testConnection = async (id) => {
    return await apiTestConnection(id)
  }

  return {
    datasourceList,
    loading,
    fetchDatasources,
    getDatasource,
    addDatasource,
    updateDatasource,
    deleteDatasource,
    testConnection
  }
})