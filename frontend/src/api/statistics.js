import request from './request'

export function getStatistics(params) {
  return request.get('/statistics', { params })
}
