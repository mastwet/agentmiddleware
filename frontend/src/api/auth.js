import request from './request'

export const login = (credentials) => {
  return request.post('/auth/login', credentials)
}

export const logout = () => {
  return request.post('/auth/logout')
}