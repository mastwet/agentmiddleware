import { defineStore } from 'pinia'
import { ref } from 'vue'
import { getDashboardOverview } from '../api/dashboard'

export const useDashboardStore = defineStore('dashboard', () => {
  const overview = ref(null)
  const loading = ref(false)

  const fetchOverview = async () => {
    loading.value = true
    try {
      const result = await getDashboardOverview()
      if (result.code === 200) {
        overview.value = result.data
      }
      return result
    } finally {
      loading.value = false
    }
  }

  return {
    overview,
    loading,
    fetchOverview
  }
})