import { defineStore } from 'pinia'
import http from '@/api/http'

function readUser() {
  try {
    return JSON.parse(localStorage.getItem('gcd_user') || 'null')
  } catch {
    return null
  }
}

export const useAuthStore = defineStore('auth', {
  state: () => ({
    token: localStorage.getItem('gcd_token') || '',
    user: readUser()
  }),
  getters: {
    isLogin: (s) => !!s.token,
    role: (s) => s.user?.role || '',
    roleText: (s) => s.user?.roleText || '',
    displayName: (s) => s.user?.realName || s.user?.username || '未登录'
  },
  actions: {
    persist() {
      if (this.token) localStorage.setItem('gcd_token', this.token)
      else localStorage.removeItem('gcd_token')
      if (this.user) localStorage.setItem('gcd_user', JSON.stringify(this.user))
      else localStorage.removeItem('gcd_user')
    },
    async login(payload) {
      const data = await http.post('/auth/login', payload)
      this.token = data.token
      this.user = data.user
      this.persist()
      return data
    },
    async refresh() {
      if (!this.token) return
      try {
        const me = await http.get('/auth/me')
        this.user = me
        this.persist()
      } catch {
        /* 令牌失效由拦截器处理 */
      }
    },
    clear() {
      this.token = ''
      this.user = null
      this.persist()
    },
    async logout() {
      try {
        await http.post('/auth/logout')
      } catch {
        /* ignore */
      }
      this.clear()
    }
  }
})
