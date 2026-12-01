import axios from 'axios'
import { ElMessage } from 'element-plus'

// 统一 axios 实例：基址 /api，由 Vite 代理到 http://localhost:8080
const service = axios.create({
  baseURL: '/api',
  timeout: 30000
})

// 请求拦截器：注入 JWT
service.interceptors.request.use(
  (config) => {
    const token = localStorage.getItem('token')
    if (token) {
      config.headers.Authorization = `Bearer ${token}`
    }
    return config
  },
  (error) => Promise.reject(error)
)

function handleUnauthorized() {
  localStorage.removeItem('token')
  localStorage.removeItem('user')
  ElMessage.error('登录已过期，请重新登录')
  if (!window.location.pathname.startsWith('/login')) {
    window.location.href = '/login'
  }
}

// 响应拦截器：统一处理 Result<T>
service.interceptors.response.use(
  (response) => {
    const res = response.data
    // 后端统一返回 { code, message, data }，非 200 即业务错误
    if (res && typeof res === 'object' && 'code' in res) {
      if (res.code === 200) {
        return res.data
      }
      if (res.code === 401) {
        handleUnauthorized()
        return Promise.reject(new Error(res.message || '未登录'))
      }
      ElMessage.error(res.message || '请求失败')
      return Promise.reject(new Error(res.message || '请求失败'))
    }
    // 兼容非统一结构（如文件流/第三方），直接透传
    return res
  },
  (error) => {
    const status = error.response?.status
    if (status === 401) {
      handleUnauthorized()
    } else {
      const msg =
        error.response?.data?.message || error.message || '网络异常，请稍后重试'
      ElMessage.error(msg)
    }
    return Promise.reject(error)
  }
)

export default service
