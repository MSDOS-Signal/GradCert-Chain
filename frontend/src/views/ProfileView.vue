<template>
  <div class="profile-page">
    <div class="page-head fade-up">
      <div>
        <h1 class="title-xl">个人中心</h1>
        <p class="muted">查看账号信息、角色权限，并管理登录密码</p>
      </div>
    </div>

    <div class="profile-grid">
      <section class="glass profile-card fade-up">
        <div class="cover"></div>
        <div class="avatar-lg">{{ (auth.displayName || 'U').slice(0, 2) }}</div>
        <div class="p-name">{{ auth.displayName }}</div>
        <div class="p-user mono">@{{ auth.user?.username }}</div>
        <el-tag :type="roleType" effect="light" round class="p-role">{{ auth.roleText }}</el-tag>

        <div class="p-info">
          <div class="pi-row">
            <span>学号 / 工号</span>
            <b>{{ auth.user?.studentNo || '—' }}</b>
          </div>
          <div class="pi-row">
            <span>所属学院 / 单位</span>
            <b>{{ auth.user?.college || '—' }}</b>
          </div>
          <div class="pi-row">
            <span>最近登录</span>
            <b>{{ auth.user?.lastLoginAt || '—' }}</b>
          </div>
          <div class="pi-row">
            <span>账号状态</span>
            <b :class="auth.user?.frozen ? 'bad' : 'ok'">{{ auth.user?.frozen ? '已冻结' : '正常' }}</b>
          </div>
        </div>

        <div class="p-perm">
          <div class="pp-title"><el-icon><Key /></el-icon> 当前角色权限</div>
          <div class="pp-tags">
            <el-tag v-for="p in permissions" :key="p" size="small" round effect="plain" class="pp-tag">{{ p }}</el-tag>
          </div>
        </div>
      </section>

      <section class="glass card-pad pwd-card fade-up">
        <div class="section-title"><span class="num">01</span> 修改登录密码</div>
        <el-form ref="pwdFormRef" :model="pwdForm" :rules="pwdRules" label-position="top">
          <el-form-item label="原密码" prop="oldPassword">
            <el-input v-model="pwdForm.oldPassword" type="password" show-password size="large" placeholder="请输入当前密码">
              <template #prefix><el-icon><Lock /></el-icon></template>
            </el-input>
          </el-form-item>
          <el-form-item label="新密码" prop="newPassword">
            <el-input v-model="pwdForm.newPassword" type="password" show-password size="large" placeholder="至少 6 位">
              <template #prefix><el-icon><Key /></el-icon></template>
            </el-input>
          </el-form-item>
          <el-form-item label="确认新密码" prop="confirm">
            <el-input v-model="pwdForm.confirm" type="password" show-password size="large" placeholder="再次输入新密码">
              <template #prefix><el-icon><Key /></el-icon></template>
            </el-input>
          </el-form-item>
        </el-form>

        <div class="strength">
          <div class="st-bar">
            <span v-for="i in 4" :key="i" :class="{ on: strength >= i }"></span>
          </div>
          <span class="muted">{{ strengthText }}</span>
        </div>

        <el-button type="primary" round size="large" class="pwd-btn" :loading="submitting" @click="submitPwd">
          保存新密码
        </el-button>

        <div class="security-tips">
          <div class="st-title"><el-icon><InfoFilled /></el-icon> 安全建议</div>
          <ul>
            <li>密码建议包含大小写字母、数字与特殊符号，长度不少于 8 位。</li>
            <li>请勿将账号借给他人使用，所有操作都会记录操作人与 IP。</li>
            <li>修改密码后需要重新登录。</li>
          </ul>
        </div>
      </section>
    </div>
  </div>
</template>

<script setup>
import { computed, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { useRouter } from 'vue-router'
import http from '@/api/http'
import { useAuthStore } from '@/stores/auth'

const auth = useAuthStore()
const router = useRouter()

const roleType = computed(
  () => ({ GRADUATE: 'primary', ACADEMIC: 'success', EMPLOYER: 'warning', SUPER_ADMIN: 'info' })[auth.role] || 'info'
)

const permissions = computed(
  () =>
    ({
      GRADUATE: ['存证申请', '我的存证', '证书校验', '链信息浏览', '修改密码'],
      ACADEMIC: ['审核存证', '存证管理', '批量导入', '统计看板', '链完整性校验', '模拟篡改与恢复'],
      EMPLOYER: ['证书校验', '校验历史', '链信息浏览', '哈希演示'],
      SUPER_ADMIN: ['用户管理', '日志审计', '统计看板', '全部存证管理', '区块链演示']
    })[auth.role] || []
)

const pwdFormRef = ref()
const submitting = ref(false)
const pwdForm = reactive({ oldPassword: '', newPassword: '', confirm: '' })

const pwdRules = {
  oldPassword: [{ required: true, message: '请输入原密码', trigger: 'blur' }],
  newPassword: [
    { required: true, message: '请输入新密码', trigger: 'blur' },
    { min: 6, message: '密码长度不能少于 6 位', trigger: 'blur' }
  ],
  confirm: [
    { required: true, message: '请再次输入新密码', trigger: 'blur' },
    {
      validator: (rule, value, cb) =>
        value === pwdForm.newPassword ? cb() : cb(new Error('两次输入的密码不一致')),
      trigger: 'blur'
    }
  ]
}

const strength = computed(() => {
  const p = pwdForm.newPassword
  let s = 0
  if (p.length >= 6) s++
  if (p.length >= 10) s++
  if (/[A-Z]/.test(p) && /[a-z]/.test(p)) s++
  if (/\d/.test(p) && /[^\w]/.test(p)) s++
  return s
})

const strengthText = computed(() => ['请输入新密码', '弱', '一般', '较强', '很强'][strength.value])

const submitPwd = async () => {
  try {
    await pwdFormRef.value.validate()
  } catch {
    return
  }
  submitting.value = true
  try {
    const res = await http.post('/auth/password', {
      oldPassword: pwdForm.oldPassword,
      newPassword: pwdForm.newPassword
    })
    ElMessage.success(res.message)
    await auth.logout()
    router.replace('/login')
  } finally {
    submitting.value = false
  }
}
</script>

<style scoped>
.profile-page {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.page-head {
  padding: 4px 6px 0;
}

.page-head p {
  margin: 8px 0 0;
}

.profile-grid {
  display: grid;
  grid-template-columns: 340px 1fr;
  gap: 16px;
  align-items: start;
}

.profile-card {
  position: relative;
  border-radius: 24px;
  padding: 0 22px 22px;
  text-align: center;
  overflow: hidden;
}

.cover {
  height: 96px;
  margin: 0 -22px 0;
  background: linear-gradient(125deg, #0a84ff, #30d5c8 55%, #34c759);
  opacity: 0.85;
}

.avatar-lg {
  width: 76px;
  height: 76px;
  margin: -38px auto 10px;
  border-radius: 24px;
  display: grid;
  place-items: center;
  font-size: 24px;
  font-weight: 750;
  color: #fff;
  background: linear-gradient(135deg, #0a84ff, #30d5c8);
  border: 4px solid #fff;
  box-shadow: 0 18px 38px -20px rgba(10, 132, 255, 0.9);
  position: relative;
}

.p-name {
  font-size: 19px;
  font-weight: 750;
  letter-spacing: -0.3px;
}

.p-user {
  font-size: 11.5px;
  color: var(--ink-3);
  margin-top: 3px;
}

.p-role {
  margin-top: 10px;
}

.p-info {
  margin-top: 18px;
  text-align: left;
  display: flex;
  flex-direction: column;
  gap: 1px;
  background: rgba(148, 168, 195, 0.14);
  border-radius: 14px;
  overflow: hidden;
}

.pi-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  padding: 10px 13px;
  background: rgba(255, 255, 255, 0.8);
  font-size: 12px;
}

.pi-row span {
  color: var(--ink-3);
  font-size: 11.5px;
}

.pi-row b {
  font-weight: 650;
  font-size: 12px;
}

.pi-row b.ok { color: #1f9a4b; }
.pi-row b.bad { color: #c0392b; }

.p-perm {
  margin-top: 16px;
  text-align: left;
}

.pp-title {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 12px;
  font-weight: 700;
  margin-bottom: 8px;
  color: var(--ink-2);
}

.pp-title .el-icon {
  color: #0a84ff;
}

.pp-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
}

.pwd-card {
  border-radius: 24px;
}

.section-title {
  display: flex;
  align-items: center;
  gap: 9px;
  font-size: 15px;
  font-weight: 700;
  margin-bottom: 16px;
}

.section-title .num {
  width: 24px;
  height: 24px;
  border-radius: 8px;
  display: grid;
  place-items: center;
  font-size: 11px;
  font-weight: 800;
  color: #0a6fd1;
  background: rgba(10, 132, 255, 0.12);
}

.strength {
  display: flex;
  align-items: center;
  gap: 10px;
  margin: 4px 0 16px;
}

.st-bar {
  display: flex;
  gap: 4px;
  flex: 0 0 160px;
}

.st-bar span {
  flex: 1;
  height: 5px;
  border-radius: 99px;
  background: rgba(148, 168, 195, 0.22);
  transition: background 0.4s var(--ease-soft);
}

.st-bar span.on {
  background: linear-gradient(90deg, #0a84ff, #30d5c8);
}

.pwd-btn {
  width: 220px;
  height: 44px;
}

.security-tips {
  margin-top: 22px;
  padding: 14px 16px;
  border-radius: 14px;
  background: rgba(10, 132, 255, 0.05);
  border: 1px solid rgba(10, 132, 255, 0.12);
}

.st-title {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 12.5px;
  font-weight: 700;
  color: #0a6fd1;
  margin-bottom: 8px;
}

.security-tips ul {
  margin: 0;
  padding-left: 17px;
  display: flex;
  flex-direction: column;
  gap: 5px;
}

.security-tips li {
  font-size: 11.5px;
  color: var(--ink-2);
  line-height: 1.6;
}

@media (max-width: 980px) {
  .profile-grid {
    grid-template-columns: 1fr;
  }
}
</style>
