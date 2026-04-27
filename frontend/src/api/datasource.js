import request from './request'

export const getDatasources = () => {
  return request.get('/datasource/list')
}

export const getDatasource = (id) => {
  return request.get(`/datasource/${id}`)
}

export const addDatasource = (data) => {
  return request.post('/datasource', data)
}

export const updateDatasource = (id, data) => {
  return request.put(`/datasource/${id}`, data)
}

export const deleteDatasource = (id) => {
  return request.delete(`/datasource/${id}`)
}

export const testConnection = (id) => {
  return request.get(`/datasource/${id}/test`)
}