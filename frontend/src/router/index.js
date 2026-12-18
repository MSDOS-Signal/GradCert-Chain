import { createRouter, createWebHistory } from 'vue-router'
import { useAuthStore } from '@/stores/auth'

export const roleHome = (role) => {
  switch (role) {
    case 'GRADUATE':
      return '/my-certs'
    case 'ACADEMIC':
    case 'SUPER_ADMIN':
      return '/dashboard'
    case 'EMPLOYER':
      return '/verify'
    default:
      return '/my-certs'
  }
}

const routes = [
  {
    path: '/login',
    name: 'login',
    component: () => import('@/views/LoginView.vue'),
    meta: { public: true, title: '登录' }
  },
  {
    path: '/403',
    name: 'forbidden',
    component: () => import('@/views/ForbiddenView.vue'),
    meta: { public: true, title: '越权拦截' }
  },
  {
    path: '/',
    component: () => import('@/layout/AppLayout.vue'),
    children: [
      {
        path: '',
        name: 'home',
        component: () => import('@/views/HomeRedirect.vue'),
        meta: { title: '首页' }
      },
      {
        path: 'apply',
        name: 'apply',
        component: () => import('@/views/ApplyView.vue'),
        meta: { title: '存证申请', roles: ['GRADUATE'] }
      },
      {
        path: 'my-certs',
        name: 'my-certs',
        component: () => import('@/views/MyCertsView.vue'),
        meta: { title: '我的存证', roles: ['GRADUATE', 'ACADEMIC', 'SUPER_ADMIN'] }
      },
      {
        path: 'verify',
        name: 'verify',
        component: () => import('@/views/VerifyView.vue'),
        meta: { title: '证书校验', public: true }
      },
      {
        path: 'verify/result',
        name: 'verify-result',
        component: () => import('@/views/VerifyResultView.vue'),
        meta: { title: '校验结果', public: true }
      },
      {
        path: 'verify-history',
        name: 'verify-history',
        component: () => import('@/views/VerifyHistoryView.vue'),
        meta: { title: '校验历史', roles: ['GRADUATE', 'ACADEMIC', 'EMPLOYER', 'SUPER_ADMIN'] }
      },
      {
        path: 'chain',
        name: 'chain',
        component: () => import('@/views/ChainView.vue'),
        meta: { title: '链信息', roles: ['GRADUATE', 'ACADEMIC', 'EMPLOYER', 'SUPER_ADMIN'] }
      },
      {
        path: 'hash-demo',
        name: 'hash-demo',
        component: () => import('@/views/HashDemoView.vue'),
        meta: { title: '哈希演示', roles: ['GRADUATE', 'ACADEMIC', 'EMPLOYER', 'SUPER_ADMIN'] }
      },
      {
        path: 'review',
        name: 'review',
        component: () => import('@/views/ReviewView.vue'),
        meta: { title: '审核中心', roles: ['ACADEMIC'] }
      },
      {
        path: 'manage',
        name: 'manage',
        component: () => import('@/views/ManageView.vue'),
        meta: { title: '存证管理', roles: ['ACADEMIC', 'SUPER_ADMIN'] }
      },
      {
        path: 'dashboard',
        name: 'dashboard',
        component: () => import('@/views/DashboardView.vue'),
        meta: { title: '统计看板', roles: ['ACADEMIC', 'SUPER_ADMIN'] }
      },
      {
        path: 'consensus',
        name: 'consensus',
        component: () => import('@/views/ConsensusView.vue'),
        meta: { title: '共识演示', roles: ['ACADEMIC', 'SUPER_ADMIN'] }
      },
      {
        path: 'logs',
        name: 'logs',
        component: () => import('@/views/AuditLogView.vue'),
        meta: { title: '日志审计', roles: ['SUPER_ADMIN'] }
      },
      {
        path: 'users',
        name: 'users',
        component: () => import('@/views/UsersView.vue'),
        meta: { title: '用户管理', roles: ['SUPER_ADMIN'] }
      },
      {
        path: 'profile',
        name: 'profile',
        component: () => import('@/views/ProfileView.vue'),
        meta: { title: '个人中心', roles: ['GRADUATE', 'ACADEMIC', 'EMPLOYER', 'SUPER_ADMIN'] }
      }
    ]
  },
  { path: '/:pathMatch(.*)*', redirect: '/' }
]

const router = createRouter({
  history: createWebHistory(),
  routes,
  scrollBehavior: () => ({ top: 0 })
})

router.beforeEach((to) => {
  const auth = useAuthStore()
  document.title = (to.meta.title ? to.meta.title + ' · ' : '') + '毕业证存证与校验系统'

  if (to.meta.public) {
    // 公开页允许匿名访问；已登录时补拉用户信息
    return true
  }
  if (!auth.isLogin) {
    return { path: '/login', query: { redirect: to.fullPath } }
  }
  if (to.path === '/') {
    return roleHome(auth.role)
  }
  const roles = to.meta.roles
  if (roles && !roles.includes(auth.role)) {
    return { path: '/403', query: { from: to.fullPath, need: roles.join(',') } }
  }
  return true
})

export default router
