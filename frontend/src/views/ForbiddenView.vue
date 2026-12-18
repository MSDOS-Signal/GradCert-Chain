<template>
  <div class="forbidden-page">
    <div class="glass card forbidden-card fade-up">
      <div class="shield">
        <svg viewBox="0 0 24 24" width="46" height="46" fill="none">
          <path d="M12 3l7 3v6c0 4.2-2.9 7.6-7 9-4.1-1.4-7-4.8-7-9V6l7-3z"
                stroke="url(#shieldGrad)" stroke-width="1.8" stroke-linejoin="round" />
          <path d="M12 9v4" stroke="#ff453a" stroke-width="2" stroke-linecap="round" />
          <circle cx="12" cy="16.4" r="1.1" fill="#ff453a" />
          <defs>
            <linearGradient id="shieldGrad" x1="5" y1="3" x2="19" y2="21">
              <stop stop-color="#0a84ff" />
              <stop offset="1" stop-color="#30d5c8" />
            </linearGradient>
          </defs>
        </svg>
      </div>
      <div class="code">403</div>
      <h2 class="title-lg">越权访问已被路由守卫拦截</h2>
      <p class="muted desc">
        当前账号角色为 <b>{{ auth.roleText || '未登录' }}</b>，无权访问
        <span class="path mono">{{ $route.query.from || '该页面' }}</span>
      </p>
      <div class="tips">
        <div class="tip-row">
          <el-icon><InfoFilled /></el-icon>
          前端路由守卫按角色校验菜单与地址栏，后端接口同时校验角色并返回 HTTP 403。
        </div>
      </div>
      <div class="actions">
        <el-button type="primary" round @click="goHome">返回我的工作台</el-button>
        <el-button round @click="switchAccount">切换其他角色账号</el-button>
      </div>
    </div>
  </div>
</template>

<script setup>
import { useRouter } from 'vue-router'
import { useAuthStore } from '@/stores/auth'
import { roleHome } from '@/router'

const auth = useAuthStore()
const router = useRouter()

const goHome = () => router.replace(roleHome(auth.role))
const switchAccount = async () => {
  await auth.logout()
  router.replace('/login')
}
</script>

<style scoped>
.forbidden-page {
  min-height: 100vh;
  display: grid;
  place-items: center;
  padding: 24px;
}

.forbidden-card {
  width: min(540px, 100%);
  padding: 40px 38px 34px;
  border-radius: 28px;
  text-align: center;
}

.shield {
  width: 84px;
  height: 84px;
  margin: 0 auto 14px;
  border-radius: 26px;
  display: grid;
  place-items: center;
  background: rgba(255, 255, 255, 0.75);
  box-shadow: 0 22px 46px -26px rgba(23, 48, 82, 0.55);
  animation: floatShield 3.6s ease-in-out infinite;
}

@keyframes floatShield {
  0%, 100% { transform: translateY(0); }
  50% { transform: translateY(-7px); }
}

.code {
  font-size: 62px;
  font-weight: 800;
  letter-spacing: -3px;
  background: linear-gradient(120deg, #0a84ff, #30d5c8);
  -webkit-background-clip: text;
  background-clip: text;
  -webkit-text-fill-color: transparent;
  line-height: 1;
  margin-bottom: 12px;
}

.desc {
  margin: 12px 0 18px;
  line-height: 1.7;
}

.path {
  color: #0a6fd1;
  background: rgba(10, 132, 255, 0.09);
  padding: 2px 7px;
  border-radius: 6px;
}

.tips {
  text-align: left;
  background: rgba(255, 255, 255, 0.6);
  border: 1px solid rgba(255, 255, 255, 0.9);
  border-radius: 14px;
  padding: 13px 15px;
  margin-bottom: 22px;
}

.tip-row {
  display: flex;
  gap: 9px;
  font-size: 12.5px;
  color: var(--ink-2);
  line-height: 1.65;
}

.tip-row .el-icon {
  color: #0a84ff;
  margin-top: 2px;
  flex: 0 0 auto;
}

.actions {
  display: flex;
  gap: 10px;
  justify-content: center;
}
</style>
