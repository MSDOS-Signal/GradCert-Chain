import axios from 'axios'
import { ElMessage } from 'element-plus'

const http = axios.create({
  baseURL: '/api',
  timeout: 30000
})

http.interceptors.request.use((config) => {
  const token = localStorage.getItem('gcd_token')
  if (token) config.headers.Authorization = `Bearer ${token}`
  return config
})

http.interceptors.response.use(
  (res) => res.data,
  (error) => {
    const status = error.response?.status
    const msg = error.response?.data?.message || error.message || '请求失败'
    if (status === 401) {
      localStorage.removeItem('gcd_token')
      localStorage.removeItem('gcd_user')
      const p = window.location.pathname
      if (p !== '/login' && p !== '/verify' && p !== '/verify/result') {
        ElMessage.warning('登录状态已失效，请重新登录')
        window.location.replace('/login?redirect=' + encodeURIComponent(p + window.location.search))
        return Promise.reject(error)
      }
    } else {
      ElMessage.error(msg)
    }
    return Promise.reject(error)
  }
)

export default http
