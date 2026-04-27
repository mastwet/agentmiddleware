import request from './request'

export const getEndpointData = (endpointCode) => {
  return request.get(`/v1/data/${endpointCode}`)
}

export const getEndpointMeta = (endpointCode) => {
  return request.get(`/v1/data/${endpointCode}/meta`)
}