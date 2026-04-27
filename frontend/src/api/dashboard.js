import request from './request'

export const getDashboardStats = () => {
  return request.get('/dashboard/stats')
}

export const getDashboardOverview = () => {
  return request.get('/dashboard/overview')
}