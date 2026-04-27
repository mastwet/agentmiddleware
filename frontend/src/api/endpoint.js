import request from './request'

export const getEndpoints = (datasourceId = null) => {
  const params = datasourceId ? { datasourceId } : {}
  return request.get('/endpoint/list', { params })
}

export const getEndpoint = (id) => {
  return request.get(`/endpoint/${id}`)
}

export const addEndpoint = (data) => {
  return request.post('/endpoint', data)
}

export const updateEndpoint = (id, data) => {
  return request.put(`/endpoint/${id}`, data)
}

export const deleteEndpoint = (id) => {
  return request.delete(`/endpoint/${id}`)
}

export const validateSql = (sql) => {
  return request.post('/endpoint/validate-sql', { sql })
}

export const previewEndpoint = (id) => {
  return request.post(`/endpoint/${id}/preview`)
}