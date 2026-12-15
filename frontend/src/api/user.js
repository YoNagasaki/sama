import request from './request'

export function pageUsers(params) {
  return request.get('/user/page', { params })
}

export function createUser(data) {
  return request.post('/user', data)
}

export function updateUser(id, data) {
  return request.put('/user/' + id, data)
}

export function deleteUser(id) {
  return request.delete('/user/' + id)
}

export function resetPassword(id) {
  return request.put('/user/' + id + '/reset-password')
}

export function listRoles() {
  return request.get('/user/roles')
}
