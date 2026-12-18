<template>
  <div class="login-page">
    <div class="login-shell">
      <!-- 左侧品牌区 -->
      <section class="hero fade-up">
        <div class="hero-top">
          <div class="logo">
            <svg viewBox="0 0 24 24" width="26" height="26" fill="none">
              <path d="M4 15l4-7 3 5 2-3 3 5" stroke="#fff" stroke-width="2.1"
                    stroke-linecap="round" stroke-linejoin="round" />
              <circle cx="19" cy="7" r="1.8" fill="#fff" opacity=".92" />
            </svg>
          </div>
          <div>
            <div class="school">石家庄信息工程职业学院</div>
            <div class="system-name">毕业证存证与校验系统</div>
          </div>
        </div>

        <h1 class="hero-title">
          让每一份毕业证<br />
          <span class="gradient-text">上链存证 · 一键验真</span>
        </h1>
        <p class="hero-desc">
          基于 SHA-256 哈希与链式区块结构的毕业证存证平台，覆盖存证申请、教务审核、扫码校验、
          链完整性验证与三节点共识演示，为学历真实性提供不可篡改的技术背书。
        </p>

        <div class="feature-row">
          <div class="feature" v-for="f in features" :key="f.title">
            <div class="feature-icon"><el-icon><component :is="f.icon" /></el-icon></div>
            <div>
              <div class="feature-title">{{ f.title }}</div>
              <div class="feature-sub">{{ f.sub }}</div>
            </div>
          </div>
        </div>

        <div class="chain-visual">
          <div class="chain-line"></div>
          <div class="chain-node" v-for="(n, i) in nodes" :key="i" :style="{ animationDelay: i * 0.35 + 's' }">
            <div class="node-dot"></div>
            <div class="node-label">区块 #{{ n }}</div>
            <div class="node-hash mono">{{ hashes[i] }}</div>
          </div>
        </div>
      </section>

      <!-- 右侧登录卡 -->
      <section class="login-card glass fade-up">
        <div class="card-head">
          <h2 class="title-lg">欢迎回来</h2>
          <p class="muted">请使用统一身份账号登录，系统将按角色加载对应功能菜单</p>
        </div>

        <el-form :model="form" :rules="rules" ref="formRef" label-position="top" @submit.prevent>
          <el-form-item label="账号" prop="username">
            <el-input v-model="form.username" size="large" placeholder="请输入用户名" clearable>
              <template #prefix><el-icon><User /></el-icon></template>
            </el-input>
          </el-form-item>
          <el-form-item label="密码" prop="password">
            <el-input
              v-model="form.password"
              size="large"
              type="password"
              show-password
              placeholder="请输入密码"
              @keyup.enter="submit"
            >
              <template #prefix><el-icon><Lock /></el-icon></template>
            </el-input>
          </el-form-item>
        </el-form>

        <el-button type="primary" size="large" class="login-btn" :loading="loading" @click="submit">
          {{ loading ? '正在校验身份…' : '登录系统' }}
        </el-button>

        <div class="divider"><span>演示账号 · 一键填充</span></div>

        <div class="account-grid">
          <button
            v-for="a in accounts"
            :key="a.username"
            class="account"
            :class="{ active: form.username === a.username }"
            @click="fill(a)"
          >
            <span class="acc-dot" :style="{ background: a.color }"></span>
            <span class="acc-name">{{ a.role }}</span>
            <span class="acc-user mono">{{ a.username }}</span>
          </button>
        </div>

        <div class="card-foot">
          <router-link to="/verify" class="public-link">
            <el-icon><Search /></el-icon>
            无需登录 · 直接进入公开校验
          </router-link>
        </div>
      </section>
    </div>
  </div>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useAuthStore } from '@/stores/auth'
import { roleHome } from '@/router'

const auth = useAuthStore()
const router = useRouter()
const route = useRoute()

const formRef = ref()
const loading = ref(false)
const form = reactive({ username: '', password: '' })
const rules = {
  username: [{ required: true, message: '请输入用户名', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }]
}

const features = [
  { icon: 'Lock', title: 'SHA-256 存证', sub: '文件指纹不可篡改' },
  { icon: 'Link', title: '链式结构', sub: '前后哈希环环相扣' },
  { icon: 'Search', title: '四种校验', sub: '编号 / 扫码 / 哈希 / 文件' }
]

const nodes = [0, 1, 2]
const hashes = ['4f3c…c6e4', '13ec…16bb', '8b21…77a0']

const accounts = [
  { role: '毕业生', username: 'graduate', color: '#0a84ff' },
  { role: '教务处', username: 'admin', color: '#30d158' },
  { role: '用人单位', username: 'employer', color: '#ff9f0a' },
  { role: '超级管理员', username: 'superadmin', color: '#6e7cf5' }
]

const fill = (a) => {
  form.username = a.username
  form.password = '123456'
  ElMessage.success(`已填充${a.role}演示账号`)
}

const submit = async () => {
  if (!form.username || !form.password) {
    ElMessage.warning('请输入账号和密码')
    return
  }
  loading.value = true
  try {
    const data = await auth.login({ username: form.username, password: form.password })
    ElMessage.success(`欢迎回来，${data.user.realName}`)
    const target = route.query.redirect
    await router.replace(target && target !== '/' ? target : roleHome(data.user.role))
  } catch {
    /* 错误提示已由拦截器处理 */
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.login-page {
  height: 100vh;
  display: grid;
  place-items: center;
  padding: 26px;
  overflow-y: auto;
}

.login-shell {
  width: min(1200px, 100%);
  display: grid;
  grid-template-columns: 1.15fr 0.85fr;
  gap: 44px;
  align-items: center;
}

/* ---- 左侧 ---- */
.hero {
  padding: 8px 6px;
}

.hero-top {
  display: flex;
  align-items: center;
  gap: 13px;
  margin-bottom: 30px;
}

.logo {
  width: 52px;
  height: 52px;
  border-radius: 16px;
  display: grid;
  place-items: center;
  background: linear-gradient(135deg, #0a84ff, #30d5c8);
  box-shadow: 0 20px 44px -18px rgba(10, 132, 255, 0.9);
  animation: logoFloat 6s ease-in-out infinite;
}

@keyframes logoFloat {
  0%, 100% { transform: translateY(0) rotate(0); }
  50% { transform: translateY(-4px) rotate(-2deg); }
}

.school {
  font-size: 12px;
  color: var(--ink-3);
  letter-spacing: 0.6px;
  line-height: 1.3;
}

.system-name {
  font-size: 17px;
  font-weight: 700;
  letter-spacing: -0.3px;
  line-height: 1.35;
  margin-top: 5px;
}

.hero-title {
  font-size: clamp(30px, 3.4vw, 44px);
  line-height: 1.22;
  font-weight: 800;
  letter-spacing: -1.2px;
  margin: 0 0 18px;
}

.gradient-text {
  background: linear-gradient(100deg, #0a84ff 0%, #1fb8e8 42%, #30d5c8 78%, #34c759 100%);
  background-size: 200% auto;
  -webkit-background-clip: text;
  background-clip: text;
  -webkit-text-fill-color: transparent;
  animation: gradientMove 7s linear infinite;
}

@keyframes gradientMove {
  0% { background-position: 0% center; }
  100% { background-position: 200% center; }
}

.hero-desc {
  font-size: 14.5px;
  line-height: 1.85;
  color: var(--ink-2);
  max-width: 520px;
  margin: 0 0 26px;
}

.feature-row {
  display: flex;
  gap: 12px;
  flex-wrap: wrap;
  margin-bottom: 34px;
}

.feature {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 11px 15px 11px 12px;
  border-radius: 15px;
  background: rgba(255, 255, 255, 0.6);
  border: 1px solid rgba(255, 255, 255, 0.9);
  backdrop-filter: blur(18px);
  box-shadow: 0 14px 30px -24px rgba(23, 48, 82, 0.6);
  transition: transform 0.4s var(--ease-spring);
}

.feature:hover {
  transform: translateY(-3px);
}

.feature-icon {
  width: 32px;
  height: 32px;
  border-radius: 10px;
  display: grid;
  place-items: center;
  color: #0a84ff;
  background: rgba(10, 132, 255, 0.11);
  font-size: 15px;
}

.feature-title {
  font-size: 12.5px;
  font-weight: 700;
}

.feature-sub {
  font-size: 11px;
  color: var(--ink-3);
}

.chain-visual {
  position: relative;
  display: flex;
  align-items: flex-start;
  gap: 0;
  padding-left: 4px;
}

.chain-line {
  position: absolute;
  left: 12px;
  right: 12px;
  top: 7px;
  height: 2px;
  background: linear-gradient(90deg, rgba(10, 132, 255, 0.15), rgba(10, 132, 255, 0.6), rgba(48, 213, 200, 0.6), rgba(48, 213, 200, 0.15));
  overflow: hidden;
}

.chain-line::after {
  content: '';
  position: absolute;
  inset: 0;
  width: 30%;
  background: linear-gradient(90deg, transparent, #fff, transparent);
  animation: flow 2.6s linear infinite;
}

@keyframes flow {
  from { transform: translateX(-100%); }
  to { transform: translateX(400%); }
}

.chain-node {
  flex: 1;
  animation: fadeUp 0.8s var(--ease-spring) both;
}

.node-dot {
  width: 14px;
  height: 14px;
  border-radius: 50%;
  background: #fff;
  border: 3px solid #0a84ff;
  margin-bottom: 10px;
  box-shadow: 0 0 0 5px rgba(10, 132, 255, 0.1);
  animation: nodePulse 2.4s ease-in-out infinite;
}

.chain-node:nth-child(3) .node-dot {
  border-color: #30d5c8;
}

.chain-node:nth-child(4) .node-dot {
  border-color: #34c759;
}

@keyframes nodePulse {
  0%, 100% { box-shadow: 0 0 0 5px rgba(10, 132, 255, 0.1); }
  50% { box-shadow: 0 0 0 9px rgba(10, 132, 255, 0.05); }
}

.node-label {
  font-size: 11.5px;
  font-weight: 650;
  color: var(--ink-2);
}

.node-hash {
  font-size: 10.5px;
  color: var(--ink-3);
}

/* ---- 右侧卡片 ---- */
.login-card {
  padding: 32px 30px 26px;
  border-radius: 30px;
  animation: cardIn 0.9s var(--ease-spring) both;
  animation-delay: 0.12s;
}

@keyframes cardIn {
  from {
    opacity: 0;
    transform: translateY(26px) scale(0.96);
    filter: blur(10px);
  }
  to {
    opacity: 1;
    transform: none;
    filter: blur(0);
  }
}

.card-head {
  margin-bottom: 20px;
}

.card-head p {
  margin: 7px 0 0;
  line-height: 1.6;
}

.login-btn {
  width: 100%;
  height: 46px;
  font-size: 15px;
  letter-spacing: 1px;
  border-radius: 14px;
  margin-top: 4px;
}

.divider {
  display: flex;
  align-items: center;
  gap: 12px;
  margin: 22px 0 14px;
  color: var(--ink-3);
  font-size: 11.5px;
}

.divider::before,
.divider::after {
  content: '';
  flex: 1;
  height: 1px;
  background: linear-gradient(90deg, transparent, rgba(148, 168, 195, 0.32), transparent);
}

.account-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 9px;
}

.account {
  display: flex;
  align-items: center;
  gap: 7px;
  padding: 9px 11px;
  border-radius: 12px;
  border: 1px solid rgba(255, 255, 255, 0.9);
  background: rgba(255, 255, 255, 0.6);
  cursor: pointer;
  font-family: inherit;
  transition: all 0.35s var(--ease-spring);
}

.account:hover {
  transform: translateY(-2px);
  background: #fff;
  box-shadow: 0 14px 28px -20px rgba(23, 48, 82, 0.6);
}

.account.active {
  border-color: rgba(10, 132, 255, 0.4);
  background: rgba(234, 244, 255, 0.9);
  box-shadow: 0 0 0 3px rgba(10, 132, 255, 0.1);
}

.acc-dot {
  width: 7px;
  height: 7px;
  border-radius: 50%;
}

.acc-name {
  font-size: 12.5px;
  font-weight: 650;
  color: var(--ink);
}

.acc-user {
  font-size: 10.5px;
  color: var(--ink-3);
  margin-left: auto;
}

.card-foot {
  margin-top: 20px;
  padding-top: 16px;
  border-top: 1px solid rgba(148, 168, 195, 0.18);
  display: flex;
  justify-content: center;
}

.public-link {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  font-size: 12.5px;
  color: #0a6fd1;
  text-decoration: none;
  transition: all 0.3s var(--ease-soft);
}

.public-link:hover {
  color: #0a84ff;
  transform: translateY(-1px);
}

@media (max-width: 980px) {
  .login-shell {
    grid-template-columns: 1fr;
    gap: 24px;
    max-width: 520px;
  }
  .chain-visual,
  .hero-desc {
    display: none;
  }
  .hero-title {
    font-size: 30px;
  }
  .login-page {
    place-items: start center;
    padding: 20px;
  }
}
</style>
