<template>
  <div class="layout" :class="{ collapsed, guest }">
    <!-- 侧边栏 -->
    <aside v-if="!guest" class="sidebar glass">
      <div class="brand">
        <div class="brand-logo">
          <svg viewBox="0 0 24 24" width="21" height="21" fill="none">
            <path d="M4 15l4-7 3 5 2-3 3 5" stroke="#fff" stroke-width="2.1"
                  stroke-linecap="round" stroke-linejoin="round" />
            <circle cx="19" cy="7" r="1.7" fill="#fff" opacity=".9" />
          </svg>
        </div>
        <transition name="fade">
          <div v-if="!collapsed" class="brand-text">
            <div class="brand-name">存证链</div>
            <div class="brand-sub">GradCert Chain</div>
          </div>
        </transition>
      </div>

      <div v-if="!collapsed" class="role-chip fade-in">
        <span class="dot" :style="{ background: roleColor }"></span>
        {{ auth.roleText }} · {{ auth.displayName }}
      </div>

      <nav class="menu">
        <template v-for="group in visibleGroups" :key="group.title">
          <div v-if="!collapsed" class="menu-group-title">{{ group.title }}</div>
          <el-tooltip
            v-for="item in group.items"
            :key="item.path"
            :content="item.title"
            placement="right"
            :disabled="!collapsed"
            :show-after="200"
          >
            <router-link :to="item.path" class="menu-item" :class="{ active: isActive(item.path) }">
              <span class="menu-icon"><component :is="item.icon" /></span>
              <transition name="fade">
                <span v-if="!collapsed" class="menu-label">{{ item.title }}</span>
              </transition>
              <span v-if="isActive(item.path)" class="active-glow"></span>
            </router-link>
          </el-tooltip>
        </template>
      </nav>

      <div class="sidebar-foot">
        <div class="chain-pill" :class="{ mini: collapsed }">
          <span class="chain-dot"></span>
          <template v-if="!collapsed">
            链高度 <b>{{ chainHeight }}</b>
          </template>
        </div>
        <button class="collapse-btn" @click="collapsed = !collapsed">
          <el-icon><component :is="collapsed ? 'ArrowRight' : 'ArrowLeft'" /></el-icon>
        </button>
      </div>
    </aside>

    <!-- 主区域 -->
    <div class="main">
      <header class="topbar glass">
        <div class="topbar-left">
          <div class="page-badge">
            <span class="badge-dot"></span>
            {{ $route.meta.title || '首页' }}
          </div>
          <div class="crumb muted">{{ crumb }}</div>
        </div>

        <div class="topbar-right">
          <div v-if="!guest" class="quick-search">
            <el-icon><Search /></el-icon>
            <input
              v-model="quickNo"
              placeholder="输入证书编号快速校验"
              @keyup.enter="quickVerify"
            />
          </div>

          <template v-if="!guest">
            <el-badge :value="unread" :hidden="unread === 0" class="bell-badge">
              <button class="icon-btn" @click="openMessages">
                <el-icon><Bell /></el-icon>
              </button>
            </el-badge>

            <el-dropdown trigger="click" @command="onCommand">
              <div class="avatar-box">
                <div class="avatar">{{ avatarText }}</div>
                <div class="avatar-meta">
                  <div class="avatar-name">{{ auth.displayName }}</div>
                  <div class="avatar-role">{{ auth.roleText }}</div>
                </div>
                <el-icon class="chev"><ArrowDown /></el-icon>
              </div>
              <template #dropdown>
                <el-dropdown-menu>
                  <el-dropdown-item command="profile">个人中心</el-dropdown-item>
                  <el-dropdown-item command="pwd">修改密码</el-dropdown-item>
                  <el-dropdown-item command="logout" divided>退出登录</el-dropdown-item>
                </el-dropdown-menu>
              </template>
            </el-dropdown>
          </template>

          <el-button v-else type="primary" round @click="$router.push('/login')">
            登录系统
          </el-button>
        </div>
      </header>

      <main class="content">
        <router-view v-slot="{ Component }">
          <transition name="page" mode="out-in">
            <component :is="Component" />
          </transition>
        </router-view>
      </main>
    </div>

    <!-- 消息抽屉 -->
    <el-drawer v-model="msgVisible" title="消息中心" direction="rtl" size="420px" class="msg-drawer">
      <div class="msg-toolbar">
        <span class="muted">共 {{ messages.length }} 条通知，{{ unread }} 条未读</span>
        <el-button link type="primary" @click="readAll">全部已读</el-button>
      </div>
      <div class="msg-list stagger">
        <div
          v-for="m in messages"
          :key="m.id"
          class="msg-item"
          :class="{ unread: !m.isRead }"
          @click="readOne(m)"
        >
          <div class="msg-icon" :class="m.type === 'REVIEW' ? 'review' : 'system'">
            <el-icon><component :is="m.type === 'REVIEW' ? 'Checked' : 'InfoFilled'" /></el-icon>
          </div>
          <div class="msg-body">
            <div class="msg-title">
              {{ m.title }}
              <span v-if="!m.isRead" class="msg-dot"></span>
            </div>
            <div class="msg-content">{{ m.content }}</div>
            <div class="msg-time">{{ m.createdAt }}</div>
          </div>
        </div>
        <el-empty v-if="!messages.length" description="暂无消息通知" :image-size="86" />
      </div>
    </el-drawer>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import http from '@/api/http'
import { useAuthStore } from '@/stores/auth'

const auth = useAuthStore()
const route = useRoute()
const router = useRouter()

const collapsed = ref(false)
const guest = computed(() => !auth.isLogin)
const chainHeight = ref(0)
const quickNo = ref('')
const avatarText = computed(() => (auth.displayName || 'U').slice(0, 2))

const roleColor = computed(
  () =>
    ({
      GRADUATE: '#0a84ff',
      ACADEMIC: '#30d158',
      EMPLOYER: '#ff9f0a',
      SUPER_ADMIN: '#6e7cf5'
    })[auth.role] || '#0a84ff'
)

const groups = [
  {
    title: '存证业务',
    items: [
      { path: '/apply', title: '存证申请', icon: 'DocumentAdd', roles: ['GRADUATE'] },
      { path: '/my-certs', title: '我的存证', icon: 'Files', roles: ['GRADUATE'] }
    ]
  },
  {
    title: '审核与管理',
    items: [
      { path: '/review', title: '审核中心', icon: 'Checked', roles: ['ACADEMIC'] },
      { path: '/manage', title: '存证管理', icon: 'FolderOpened', roles: ['ACADEMIC', 'SUPER_ADMIN'] }
    ]
  },
  {
    title: '校验与链浏览器',
    items: [
      { path: '/verify', title: '证书校验', icon: 'Search', roles: ['GRADUATE', 'ACADEMIC', 'EMPLOYER', 'SUPER_ADMIN'] },
      { path: '/verify-history', title: '校验历史', icon: 'Clock', roles: ['GRADUATE', 'ACADEMIC', 'EMPLOYER', 'SUPER_ADMIN'] },
      { path: '/chain', title: '链信息', icon: 'Link', roles: ['GRADUATE', 'ACADEMIC', 'EMPLOYER', 'SUPER_ADMIN'] },
      { path: '/hash-demo', title: '哈希演示', icon: 'Cpu', roles: ['GRADUATE', 'ACADEMIC', 'EMPLOYER', 'SUPER_ADMIN'] }
    ]
  },
  {
    title: '系统管理',
    items: [
      { path: '/dashboard', title: '统计看板', icon: 'DataAnalysis', roles: ['ACADEMIC', 'SUPER_ADMIN'] },
      { path: '/consensus', title: '共识演示', icon: 'Share', roles: ['ACADEMIC', 'SUPER_ADMIN'] },
      { path: '/users', title: '用户管理', icon: 'User', roles: ['SUPER_ADMIN'] },
      { path: '/logs', title: '日志审计', icon: 'Tickets', roles: ['SUPER_ADMIN'] }
    ]
  }
]

const visibleGroups = computed(() =>
  groups
    .map((g) => ({ ...g, items: g.items.filter((i) => !auth.role || i.roles.includes(auth.role)) }))
    .filter((g) => g.items.length)
)

const isActive = (path) => route.path === path

const crumb = computed(() => {
  const map = {
    GRADUATE: '毕业生工作台',
    ACADEMIC: '教务处管理工作台',
    EMPLOYER: '用人单位校验台',
    SUPER_ADMIN: '系统超级管理台'
  }
  return map[auth.role] || '毕业证存证与校验系统'
})

const messages = ref([])
const unread = ref(0)
const msgVisible = ref(false)

const loadUnread = async () => {
  if (guest.value) return
  try {
    const r = await http.get('/messages/unread')
    unread.value = r.count
  } catch {
    /* ignore */
  }
}

const loadChainHeight = async () => {
  if (guest.value) return
  try {
    const r = await http.get('/chain/blocks')
    chainHeight.value = r.height
  } catch {
    /* ignore */
  }
}

const openMessages = async () => {
  msgVisible.value = true
  try {
    messages.value = await http.get('/messages')
    unread.value = messages.value.filter((m) => !m.isRead).length
  } catch {
    /* ignore */
  }
}

const readOne = async (m) => {
  if (m.isRead) return
  try {
    await http.post(`/messages/${m.id}/read`)
    m.isRead = true
    unread.value = Math.max(0, unread.value - 1)
  } catch {
    /* ignore */
  }
}

const readAll = async () => {
  try {
    await http.post('/messages/read-all')
    messages.value.forEach((m) => (m.isRead = true))
    unread.value = 0
    ElMessage.success('已全部标记为已读')
  } catch {
    /* ignore */
  }
}

const quickVerify = () => {
  if (!quickNo.value.trim()) return
  router.push({ path: '/verify', query: { certNo: quickNo.value.trim(), method: 'CERT_NO' } })
  quickNo.value = ''
}

const onCommand = async (cmd) => {
  if (cmd === 'profile') {
    router.push('/profile')
  } else if (cmd === 'pwd') {
    router.push({ path: '/profile', query: { tab: 'password' } })
  } else if (cmd === 'logout') {
    try {
      await ElMessageBox.confirm('确定要退出当前账号吗？', '退出登录', {
        confirmButtonText: '退出',
        cancelButtonText: '取消',
        type: 'warning'
      })
      await auth.logout()
      router.replace('/login')
    } catch {
      /* 取消 */
    }
  }
}

onMounted(() => {
  if (!guest.value) {
    auth.refresh()
    loadUnread()
    loadChainHeight()
    setInterval(loadUnread, 30000)
  }
})
</script>

<style scoped>
.layout {
  display: flex;
  height: 100vh;
  padding: 14px;
  gap: 14px;
  overflow: hidden;
}

/* ---------- 侧边栏 ---------- */
.sidebar {
  width: 246px;
  flex: 0 0 246px;
  display: flex;
  flex-direction: column;
  padding: 18px 14px 14px;
  border-radius: 26px;
  transition: width 0.5s var(--ease-spring), flex-basis 0.5s var(--ease-spring);
}

.layout.collapsed .sidebar {
  width: 82px;
  flex-basis: 82px;
  padding: 18px 10px 14px;
}

.brand {
  display: flex;
  align-items: center;
  gap: 11px;
  padding: 2px 6px 10px;
}

.brand-logo {
  width: 40px;
  height: 40px;
  flex: 0 0 40px;
  border-radius: 13px;
  display: grid;
  place-items: center;
  background: linear-gradient(135deg, #0a84ff, #30d5c8);
  box-shadow: 0 12px 26px -12px rgba(10, 132, 255, 0.85);
  animation: logoFloat 6s ease-in-out infinite;
}

@keyframes logoFloat {
  0%, 100% { transform: translateY(0) rotate(0deg); }
  50% { transform: translateY(-3px) rotate(-2deg); }
}

.brand-name {
  font-size: 16.5px;
  font-weight: 750;
  letter-spacing: -0.3px;
  line-height: 1.15;
}

.brand-sub {
  font-size: 10.5px;
  color: var(--ink-3);
  letter-spacing: 1.1px;
  text-transform: uppercase;
}

.role-chip {
  margin: 4px 6px 12px;
  padding: 7px 11px;
  border-radius: 11px;
  font-size: 12px;
  color: var(--ink-2);
  background: rgba(255, 255, 255, 0.62);
  border: 1px solid rgba(255, 255, 255, 0.9);
  display: flex;
  align-items: center;
  gap: 7px;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.dot {
  width: 7px;
  height: 7px;
  border-radius: 50%;
  box-shadow: 0 0 0 3px rgba(10, 132, 255, 0.16);
}

.menu {
  flex: 1;
  overflow-y: auto;
  overflow-x: hidden;
  display: flex;
  flex-direction: column;
  gap: 2px;
  padding: 2px 2px 6px;
  margin: 0 -2px;
}

.menu-group-title {
  font-size: 10.5px;
  font-weight: 700;
  letter-spacing: 1.4px;
  color: #9aa8bd;
  padding: 14px 12px 7px;
  text-transform: uppercase;
}

.menu-item {
  position: relative;
  display: flex;
  align-items: center;
  gap: 11px;
  padding: 10px 12px;
  border-radius: 13px;
  color: var(--ink-2);
  text-decoration: none;
  font-size: 13.5px;
  font-weight: 550;
  transition: color 0.3s var(--ease-soft), background 0.35s var(--ease-soft),
    transform 0.35s var(--ease-spring);
  white-space: nowrap;
}

.menu-item:hover {
  background: rgba(255, 255, 255, 0.62);
  color: var(--ink);
  transform: translateX(2px);
}

.menu-item.active {
  color: #08325c;
  background: linear-gradient(120deg, rgba(255, 255, 255, 0.96), rgba(238, 246, 255, 0.9));
  box-shadow: 0 10px 24px -14px rgba(10, 132, 255, 0.65), inset 0 1px 0 #fff;
}

.menu-item.active::before {
  content: '';
  position: absolute;
  left: 3px;
  top: 50%;
  transform: translateY(-50%);
  width: 3px;
  height: 17px;
  border-radius: 3px;
  background: linear-gradient(180deg, #0a84ff, #30d5c8);
}

.active-glow {
  position: absolute;
  right: 12px;
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: #0a84ff;
  box-shadow: 0 0 0 4px rgba(10, 132, 255, 0.14);
  animation: glowPulse 2.4s ease-in-out infinite;
}

@keyframes glowPulse {
  0%, 100% { opacity: 0.55; transform: scale(1); }
  50% { opacity: 1; transform: scale(1.25); }
}

.menu-icon {
  display: grid;
  place-items: center;
  width: 18px;
  height: 18px;
  font-size: 16px;
  flex: 0 0 18px;
}

.layout.collapsed .menu-item {
  justify-content: center;
  padding: 11px 0;
}

.sidebar-foot {
  display: flex;
  align-items: center;
  gap: 8px;
  padding-top: 10px;
  border-top: 1px solid rgba(148, 168, 195, 0.18);
}

.chain-pill {
  flex: 1;
  display: flex;
  align-items: center;
  gap: 7px;
  font-size: 12px;
  color: var(--ink-2);
  background: rgba(255, 255, 255, 0.6);
  border: 1px solid rgba(255, 255, 255, 0.9);
  border-radius: 11px;
  padding: 7px 10px;
  white-space: nowrap;
  overflow: hidden;
}

.chain-pill.mini {
  justify-content: center;
  padding: 7px 0;
}

.chain-pill b {
  color: #08325c;
  font-variant-numeric: tabular-nums;
}

.chain-dot {
  width: 7px;
  height: 7px;
  border-radius: 50%;
  background: #30d158;
  box-shadow: 0 0 0 3px rgba(48, 209, 88, 0.18);
  animation: glowPulse 2s ease-in-out infinite;
}

.collapse-btn {
  width: 32px;
  height: 32px;
  flex: 0 0 32px;
  border-radius: 10px;
  border: 1px solid rgba(255, 255, 255, 0.9);
  background: rgba(255, 255, 255, 0.7);
  color: var(--ink-2);
  cursor: pointer;
  display: grid;
  place-items: center;
  transition: all 0.3s var(--ease-soft);
}

.collapse-btn:hover {
  color: #0a84ff;
  transform: scale(1.06);
}

/* ---------- 主区域 ---------- */
.main {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.topbar {
  height: 66px;
  flex: 0 0 66px;
  border-radius: 22px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 18px 0 22px;
}

.topbar-left {
  display: flex;
  align-items: center;
  gap: 14px;
  min-width: 0;
}

.page-badge {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 17px;
  font-weight: 700;
  letter-spacing: -0.3px;
  white-space: nowrap;
}

.badge-dot {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  background: linear-gradient(135deg, #0a84ff, #30d5c8);
  box-shadow: 0 0 0 4px rgba(10, 132, 255, 0.14);
}

.crumb {
  padding-left: 14px;
  border-left: 1px solid rgba(148, 168, 195, 0.28);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.topbar-right {
  display: flex;
  align-items: center;
  gap: 12px;
}

.quick-search {
  display: flex;
  align-items: center;
  gap: 8px;
  height: 38px;
  padding: 0 13px;
  border-radius: 12px;
  background: rgba(255, 255, 255, 0.66);
  border: 1px solid rgba(255, 255, 255, 0.9);
  color: var(--ink-3);
  transition: all 0.35s var(--ease-soft);
}

.quick-search:focus-within {
  background: #fff;
  box-shadow: 0 0 0 4px rgba(10, 132, 255, 0.12);
  color: #0a84ff;
}

.quick-search input {
  border: none;
  outline: none;
  background: transparent;
  font-size: 13px;
  color: var(--ink);
  width: 190px;
  font-family: inherit;
}

.icon-btn {
  width: 38px;
  height: 38px;
  border-radius: 12px;
  border: 1px solid rgba(255, 255, 255, 0.9);
  background: rgba(255, 255, 255, 0.66);
  color: var(--ink-2);
  cursor: pointer;
  display: grid;
  place-items: center;
  font-size: 16px;
  transition: all 0.3s var(--ease-spring);
}

.icon-btn:hover {
  color: #0a84ff;
  background: #fff;
  transform: translateY(-2px);
  box-shadow: 0 10px 22px -14px rgba(10, 132, 255, 0.8);
}

.avatar-box {
  display: flex;
  align-items: center;
  gap: 9px;
  padding: 5px 10px 5px 5px;
  border-radius: 13px;
  cursor: pointer;
  transition: background 0.3s var(--ease-soft);
}

.avatar-box:hover {
  background: rgba(255, 255, 255, 0.7);
}

.avatar {
  width: 34px;
  height: 34px;
  border-radius: 11px;
  display: grid;
  place-items: center;
  font-size: 12.5px;
  font-weight: 700;
  color: #fff;
  background: linear-gradient(135deg, #0a84ff, #30d5c8);
  box-shadow: 0 8px 18px -10px rgba(10, 132, 255, 0.9);
}

.avatar-meta {
  line-height: 1.25;
}

.avatar-name {
  font-size: 13px;
  font-weight: 650;
}

.avatar-role {
  font-size: 10.5px;
  color: var(--ink-3);
}

.chev {
  font-size: 11px;
  color: var(--ink-3);
}

.content {
  flex: 1;
  overflow-y: auto;
  overflow-x: hidden;
  padding: 2px 4px 24px 2px;
  scroll-behavior: smooth;
}

/* ---------- 消息 ---------- */
.msg-toolbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 2px 12px;
  border-bottom: 1px solid rgba(148, 168, 195, 0.16);
}

.msg-list {
  display: flex;
  flex-direction: column;
  gap: 10px;
  padding-top: 12px;
}

.msg-item {
  display: flex;
  gap: 11px;
  padding: 13px;
  border-radius: 14px;
  background: rgba(255, 255, 255, 0.6);
  border: 1px solid rgba(255, 255, 255, 0.9);
  cursor: pointer;
  transition: all 0.35s var(--ease-spring);
}

.msg-item:hover {
  transform: translateY(-2px);
  box-shadow: 0 16px 34px -22px rgba(23, 48, 82, 0.5);
  background: #fff;
}

.msg-item.unread {
  background: linear-gradient(120deg, rgba(234, 244, 255, 0.95), rgba(255, 255, 255, 0.8));
  border-color: rgba(10, 132, 255, 0.22);
}

.msg-icon {
  width: 34px;
  height: 34px;
  flex: 0 0 34px;
  border-radius: 11px;
  display: grid;
  place-items: center;
  font-size: 15px;
}

.msg-icon.review {
  background: rgba(48, 209, 88, 0.14);
  color: #1f9a4b;
}

.msg-icon.system {
  background: rgba(10, 132, 255, 0.13);
  color: #0a6fd1;
}

.msg-body {
  min-width: 0;
}

.msg-title {
  font-size: 13.5px;
  font-weight: 650;
  display: flex;
  align-items: center;
  gap: 7px;
}

.msg-dot {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: #ff453a;
}

.msg-content {
  font-size: 12.5px;
  color: var(--ink-2);
  line-height: 1.55;
  margin-top: 3px;
}

.msg-time {
  font-size: 11px;
  color: var(--ink-3);
  margin-top: 6px;
}

@media (max-width: 1180px) {
  .quick-search {
    display: none;
  }
  .crumb {
    display: none;
  }
}

@media (max-width: 900px) {
  .sidebar {
    position: fixed;
    z-index: 20;
    left: 12px;
    top: 12px;
    bottom: 12px;
    width: 78px;
    flex-basis: 78px;
    padding: 16px 8px;
  }
  .sidebar .brand-text,
  .sidebar .menu-label,
  .sidebar .menu-group-title,
  .sidebar .role-chip {
    display: none;
  }
  .sidebar .menu-item {
    justify-content: center;
    padding: 11px 0;
  }
  .main {
    margin-left: 96px;
  }
  .layout {
    padding: 10px;
  }
}
</style>
