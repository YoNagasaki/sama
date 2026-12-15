import request from './request'

export function pageStudents(params) {
  return request.get('/student/page', { params })
}

export function listStudents() {
  return request.get('/student/list')
}

export function listClasses() {
  return request.get('/student/classes')
}

export function createStudent(data) {
  return request.post('/student', data)
}

export function updateStudent(id, data) {
  return request.put('/student/' + id, data)
}

export function deleteStudent(id) {
  return request.delete('/student/' + id)
}

export function getMyStudent() {
  return request.get('/student/me')
}

export function updateMyStudent(data) {
  return request.put('/student/me', data)
}
