import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import { login as apiLogin, logout as apiLogout } from '../api/auth'

export const useAuthStore = defineStore('auth', () => {
  const token = ref(localStorage.getItem('token') || '')
  const username = ref(localStorage.getItem('username') || '')

  const isAuthenticated = computed(() => !!token.value)

  const login = async (credentials) => {
    const result = await apiLogin(credentials)
    if (result.code === 200) {
      token.value = result.data.token
      username.value = result.data.username
      localStorage.setItem('token', result.data.token)
      localStorage.setItem('username', result.data.username)
    }
    return result
  }

  const logout = () => {
    token.value = ''
    username.value = ''
    localStorage.removeItem('token')
    localStorage.removeItem('username')
    apiLogout()
  }

  return {
    token,
    username,
    isAuthenticated,
    login,
    logout
  }
})