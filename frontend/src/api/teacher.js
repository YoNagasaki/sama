import request from './request'

export function pageTeachers(params) {
  return request.get('/teacher/page', { params })
}

export function listTeachers() {
  return request.get('/teacher/list')
}

export function createTeacher(data) {
  return request.post('/teacher', data)
}

export function updateTeacher(id, data) {
  return request.put('/teacher/' + id, data)
}

export function deleteTeacher(id) {
  return request.delete('/teacher/' + id)
}

export function getMyTeacher() {
  return request.get('/teacher/me')
}

export function updateMyTeacher(data) {
  return request.put('/teacher/me', data)
}
