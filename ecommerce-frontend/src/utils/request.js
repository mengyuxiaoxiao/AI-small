import axios from 'axios'
import { ElMessage } from 'element-plus'

const request = axios.create({
  baseURL: '/api',
  timeout: 15000
})

// 请求拦截器
request.interceptors.request.use(config => {
  const token = localStorage.getItem('token')
  if (token) {
    config.headers['Authorization'] = token
  }
  const userId = localStorage.getItem('userId')
  if (userId) {
    config.headers['X-User-Id'] = userId
  }
  return config
}, error => Promise.reject(error))

// 响应拦截器
request.interceptors.response.use(response => {
  const data = response.data
  if (data.code !== 200) {
    ElMessage.error(data.message || '请求失败')
    return Promise.reject(new Error(data.message))
  }
  return data.data
}, error => {
  ElMessage.error(error.message || '网络错误')
  return Promise.reject(error)
})

export default request
