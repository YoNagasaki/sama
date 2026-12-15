import request from './request'

export function pageScores(params) {
  return request.get('/score/page', { params })
}

export function createScore(data) {
  return request.post('/score', data)
}

export function updateScore(id, data) {
  return request.put('/score/' + id, data)
}

export function deleteScore(id) {
  return request.delete('/score/' + id)
}

export function getMyScores() {
  return request.get('/score/my')
}

export function getScoreRoster(params) {
  return request.get('/score/batch', { params })
}

export function saveBatchScores(data) {
  return request.post('/score/batch', data)
}
