import request from './request'

export function pageCourses(params) {
  return request.get('/course/page', { params })
}

export function listCourses() {
  return request.get('/course/list')
}

export function listMyCourses() {
  return request.get('/course/my')
}

export function createCourse(data) {
  return request.post('/course', data)
}

export function updateCourse(id, data) {
  return request.put('/course/' + id, data)
}

export function deleteCourse(id) {
  return request.delete('/course/' + id)
}
