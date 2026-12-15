import axios from 'axios'
import { ElMessage } from 'element-plus'
import { readToken, clearAuth } from '@/utils/auth'

const request = axios.create({
  baseURL: '/api',
  timeout: 15000
})

request.interceptors.request.use((config) => {
  const token = readToken()
  if (token) {
    config.headers.Authorization = 'Bearer ' + token
  }
  return config
})

request.interceptors.response.use(
  (response) => {
    const body = response.data
    if (!body || typeof body.code === 'undefined') {
      return body
    }
    if (body.code === 0) {
      return body.data
    }
    if (body.code === 401) {
      clearAuth()
      if (window.location.pathname !== '/login') {
        ElMessage.warning('登录已失效，请重新登录')
        window.location.href = '/login'
      }
      return Promise.reject(new Error(body.message || '未登录'))
    }
    ElMessage.error(body.message || '操作失败')
    return Promise.reject(new Error(body.message || '操作失败'))
  },
  (error) => {
    const message = error.response?.data?.message || '网络异常，请检查后端服务是否启动'
    ElMessage.error(message)
    return Promise.reject(error)
  }
)

export default request
