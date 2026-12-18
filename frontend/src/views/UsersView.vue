<template>
  <div class="users-page">
    <div class="page-head fade-up">
      <div>
        <h1 class="title-xl">用户管理</h1>
        <p class="muted">新增、删除账号，分配角色与冻结解冻，全部操作都会写入审计日志</p>
      </div>
      <el-button type="primary" round @click="openCreate">
        <el-icon class="mr"><Plus /></el-icon>新增用户
      </el-button>
    </div>

    <div class="glass toolbar fade-up">
      <el-input v-model="keyword" placeholder="搜索用户名 / 姓名" clearable style="width: 240px">
        <template #prefix><el-icon><Search /></el-icon></template>
      </el-input>
      <el-select v-model="roleFilter" placeholder="全部角色" clearable style="width: 150px">
        <el-option v-for="r in roleOptions" :key="r.value" :label="r.label" :value="r.value" />
      </el-select>
      <div class="flex-1"></div>
      <div class="role-chips">
        <span v-for="r in roleOptions" :key="r.value" class="role-chip">
          <i :style="{ background: r.color }"></i>{{ r.label }} {{ countRole(r.value) }}
        </span>
      </div>
    </div>

    <div class="glass table-card fade-up">
      <el-table :data="filtered" v-loading="loading" row-key="id" style="width: 100%">
        <el-table-column label="用户" min-width="180">
          <template #default="{ row }">
            <div class="user-cell">
              <div class="avatar-sm" :style="{ background: roleColor(row.role) }">
                {{ (row.realName || row.username).slice(0, 2) }}
              </div>
              <div>
                <div class="u-name">{{ row.realName || '-' }}</div>
                <div class="muted small mono">{{ row.username }}</div>
              </div>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="角色" width="140">
          <template #default="{ row }">
            <el-tag :color="roleColor(row.role)" effect="dark" round size="small" class="role-tag">
              {{ row.roleText }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="学号 / 学院" min-width="160">
          <template #default="{ row }">
            <div class="small">{{ row.studentNo || '—' }}</div>
            <div class="muted small">{{ row.college || '—' }}</div>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="110">
          <template #default="{ row }">
            <span class="status-pill" :class="row.frozen ? 'frozen' : 'normal'">
              <i></i>{{ row.frozen ? '已冻结' : '正常' }}
            </span>
          </template>
        </el-table-column>
        <el-table-column label="最近登录" width="160">
          <template #default="{ row }">
            <span class="muted small">{{ row.lastLoginAt || '从未登录' }}</span>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="240">
          <template #default="{ row }">
            <el-button link type="primary" size="small" @click="openRole(row)">角色</el-button>
            <el-button link type="primary" size="small" @click="toggleFreeze(row)">
              {{ row.frozen ? '解冻' : '冻结' }}
            </el-button>
            <el-button link type="primary" size="small" @click="resetPwd(row)">重置</el-button>
            <el-button link type="danger" size="small" @click="remove(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
    </div>

    <!-- 新增 -->
    <el-dialog v-model="createVisible" title="新增用户" width="560px">
      <el-form :model="createForm" label-position="top">
        <div class="grid-2">
          <el-form-item label="用户名" required>
            <el-input v-model="createForm.username" placeholder="登录账号" />
          </el-form-item>
          <el-form-item label="真实姓名">
            <el-input v-model="createForm.realName" />
          </el-form-item>
          <el-form-item label="初始密码">
            <el-input v-model="createForm.password" />
          </el-form-item>
          <el-form-item label="角色">
            <el-select v-model="createForm.role" style="width: 100%">
              <el-option v-for="r in roleOptions" :key="r.value" :label="r.label" :value="r.value" />
            </el-select>
          </el-form-item>
          <el-form-item label="学号（毕业生）">
            <el-input v-model="createForm.studentNo" />
          </el-form-item>
          <el-form-item label="学院 / 单位">
            <el-input v-model="createForm.college" />
          </el-form-item>
        </div>
      </el-form>
      <template #footer>
        <el-button round @click="createVisible = false">取消</el-button>
        <el-button type="primary" round :loading="submitting" @click="create">创建用户</el-button>
      </template>
    </el-dialog>

    <!-- 角色 -->
    <el-dialog v-model="roleVisible" title="分配角色" width="440px">
      <div class="role-target">
        <div class="avatar-sm" :style="{ background: roleColor(current?.role) }">
          {{ (current?.realName || current?.username || '').slice(0, 2) }}
        </div>
        <div>
          <div class="u-name">{{ current?.realName }}</div>
          <div class="muted small">{{ current?.username }} · 当前 {{ current?.roleText }}</div>
        </div>
      </div>
      <el-radio-group v-model="newRole" class="role-radios">
        <el-radio v-for="r in roleOptions" :key="r.value" :value="r.value" class="role-radio">
          <span class="rr-dot" :style="{ background: r.color }"></span>
          <span class="rr-label">{{ r.label }}</span>
          <span class="muted small">{{ r.desc }}</span>
        </el-radio>
      </el-radio-group>
      <template #footer>
        <el-button round @click="roleVisible = false">取消</el-button>
        <el-button type="primary" round :loading="submitting" @click="saveRole">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import http from '@/api/http'

const loading = ref(false)
const submitting = ref(false)
const list = ref([])
const keyword = ref('')
const roleFilter = ref('')

const roleOptions = [
  { value: 'GRADUATE', label: '毕业生', color: '#0a84ff', desc: '提交与查看本人存证' },
  { value: 'ACADEMIC', label: '教务处管理员', color: '#30d158', desc: '审核、管理、统计与链演示' },
  { value: 'EMPLOYER', label: '用人单位', color: '#ff9f0a', desc: '校验证书真伪并留痕' },
  { value: 'SUPER_ADMIN', label: '超级管理员', color: '#6e7cf5', desc: '用户管理与日志审计' }
]

const roleColor = (role) => roleOptions.find((r) => r.value === role)?.color || '#8c9bb0'
const countRole = (role) => list.value.filter((u) => u.role === role).length

const filtered = computed(() =>
  list.value
    .filter((u) => !roleFilter.value || u.role === roleFilter.value)
    .filter(
      (u) =>
        !keyword.value ||
        (u.username || '').includes(keyword.value) ||
        (u.realName || '').includes(keyword.value)
    )
)

const load = async () => {
  loading.value = true
  try {
    list.value = await http.get('/users')
  } finally {
    loading.value = false
  }
}

const createVisible = ref(false)
const createForm = reactive({
  username: '',
  realName: '',
  password: '123456',
  role: 'GRADUATE',
  studentNo: '',
  college: ''
})

const openCreate = () => {
  Object.assign(createForm, { username: '', realName: '', password: '123456', role: 'GRADUATE', studentNo: '', college: '' })
  createVisible.value = true
}

const create = async () => {
  if (!createForm.username.trim()) {
    ElMessage.warning('请填写用户名')
    return
  }
  submitting.value = true
  try {
    const res = await http.post('/users', createForm)
    ElMessage.success(res.message)
    createVisible.value = false
    load()
  } finally {
    submitting.value = false
  }
}

const roleVisible = ref(false)
const current = ref(null)
const newRole = ref('')

const openRole = (row) => {
  current.value = row
  newRole.value = row.role
  roleVisible.value = true
}

const saveRole = async () => {
  submitting.value = true
  try {
    const res = await http.post(`/users/${current.value.id}/role`, { role: newRole.value })
    ElMessage.success(res.message)
    roleVisible.value = false
    load()
  } finally {
    submitting.value = false
  }
}

const toggleFreeze = async (row) => {
  const res = await http.post(`/users/${row.id}/freeze`, { frozen: !row.frozen })
  ElMessage.success(res.message)
  load()
}

const resetPwd = async (row) => {
  try {
    await ElMessageBox.confirm(`确认将 ${row.username} 的密码重置为 123456？`, '重置密码', {
      confirmButtonText: '确认重置',
      cancelButtonText: '取消',
      type: 'warning'
    })
  } catch {
    return
  }
  const res = await http.post(`/users/${row.id}/reset`, { password: '123456' })
  ElMessage.success(res.message)
}

const remove = async (row) => {
  try {
    await ElMessageBox.confirm(`确认删除用户 ${row.username}？该操作不可恢复。`, '删除用户', {
      confirmButtonText: '确认删除',
      cancelButtonText: '取消',
      type: 'error'
    })
  } catch {
    return
  }
  await http.delete(`/users/${row.id}`)
  ElMessage.success('用户已删除')
  load()
}

onMounted(load)
</script>

<style scoped>
.users-page {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.page-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 16px;
  padding: 4px 6px 0;
}

.page-head p {
  margin: 8px 0 0;
}

.toolbar {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 11px 14px;
  border-radius: 18px;
  flex-wrap: wrap;
}

.flex-1 {
  flex: 1;
}

.role-chips {
  display: flex;
  gap: 12px;
  flex-wrap: wrap;
}

.role-chip {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  font-size: 11.5px;
  color: var(--ink-2);
}

.role-chip i {
  width: 7px;
  height: 7px;
  border-radius: 50%;
}

.table-card {
  border-radius: 22px;
  padding: 8px 10px 12px;
}

.user-cell {
  display: flex;
  align-items: center;
  gap: 10px;
}

.avatar-sm {
  width: 34px;
  height: 34px;
  border-radius: 11px;
  display: grid;
  place-items: center;
  font-size: 11.5px;
  font-weight: 700;
  color: #fff;
  flex: 0 0 34px;
}

.u-name {
  font-size: 13px;
  font-weight: 650;
}

.small {
  font-size: 11px;
}

.role-tag {
  border: none;
  font-weight: 600;
}

.status-pill {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  font-size: 11.5px;
  font-weight: 600;
  padding: 3px 10px;
  border-radius: 99px;
}

.status-pill i {
  width: 6px;
  height: 6px;
  border-radius: 50%;
}

.status-pill.normal {
  color: #1f9a4b;
  background: rgba(48, 209, 88, 0.13);
}

.status-pill.normal i {
  background: #30d158;
}

.status-pill.frozen {
  color: #c0392b;
  background: rgba(255, 69, 58, 0.12);
}

.status-pill.frozen i {
  background: #ff453a;
}

.grid-2 {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 0 14px;
}

.role-target {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 12px;
  border-radius: 14px;
  background: rgba(255, 255, 255, 0.7);
  border: 1px solid rgba(255, 255, 255, 0.95);
  margin-bottom: 14px;
}

.role-radios {
  display: flex;
  flex-direction: column;
  gap: 8px;
  width: 100%;
}

.role-radio {
  width: 100%;
  height: auto;
  margin: 0;
  padding: 11px 13px;
  border-radius: 12px;
  background: rgba(255, 255, 255, 0.66);
  border: 1px solid rgba(255, 255, 255, 0.95);
  transition: all 0.3s var(--ease-soft);
}

.role-radio:hover {
  background: #fff;
}

.rr-dot {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  display: inline-block;
  margin-right: 3px;
}

.rr-label {
  font-size: 13px;
  font-weight: 650;
  margin-right: 8px;
}

.mr {
  margin-right: 5px;
}
</style>
