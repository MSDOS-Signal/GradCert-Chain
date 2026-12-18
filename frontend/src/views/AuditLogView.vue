<template>
  <div class="logs-page">
    <div class="page-head fade-up">
      <div>
        <h1 class="title-xl">日志审计</h1>
        <p class="muted">系统全量操作留痕：登录、存证提交、审核、撤销、批量导入、用户管理与链演示操作</p>
      </div>
      <el-button round @click="load" :loading="loading">
        <el-icon class="mr"><Refresh /></el-icon>刷新
      </el-button>
    </div>

    <div class="glass toolbar fade-up">
      <el-input v-model="keyword" placeholder="搜索操作人 / 动作 / 目标" clearable style="width: 280px">
        <template #prefix><el-icon><Search /></el-icon></template>
      </el-input>
      <el-select v-model="action" placeholder="操作类型" clearable style="width: 170px">
        <el-option v-for="a in actions" :key="a" :label="a" :value="a" />
      </el-select>
      <div class="flex-1"></div>
      <span class="muted">共 {{ filtered.length }} 条日志</span>
    </div>

    <div class="glass table-card fade-up">
      <el-table :data="filtered" v-loading="loading" row-key="id" style="width: 100%">
        <el-table-column label="时间" width="180">
          <template #default="{ row }">
            <span class="mono small">{{ row.createdAt }}</span>
          </template>
        </el-table-column>
        <el-table-column label="操作人" width="150">
          <template #default="{ row }">
            <div class="op-cell">
              <span class="op-dot" :class="roleClass(row.role)"></span>
              <div>
                <div class="small">{{ row.username }}</div>
                <div class="muted small">{{ row.roleText }}</div>
              </div>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="操作动作" width="150">
          <template #default="{ row }">
            <span class="action-pill">{{ row.action }}</span>
          </template>
        </el-table-column>
        <el-table-column label="操作对象" min-width="180" prop="target" />
        <el-table-column label="详情" min-width="260">
          <template #default="{ row }">
            <span class="muted small">{{ row.detail || '—' }}</span>
          </template>
        </el-table-column>
        <el-table-column label="IP" width="140">
          <template #default="{ row }">
            <span class="mono small">{{ row.ip }}</span>
          </template>
        </el-table-column>
      </el-table>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import http from '@/api/http'

const loading = ref(false)
const list = ref([])
const keyword = ref('')
const action = ref('')

const actions = [
  '登录系统',
  '提交存证',
  '审核通过',
  '审核驳回',
  '撤销存证',
  '证书更正',
  '批量导入',
  '新增用户',
  '删除用户',
  '分配角色',
  '冻结用户',
  '解冻用户',
  '重置密码',
  '修改密码',
  '退出登录'
]

const filtered = computed(() =>
  list.value
    .filter((l) => !action.value || l.action === action.value)
    .filter(
      (l) =>
        !keyword.value ||
        (l.username || '').includes(keyword.value) ||
        (l.action || '').includes(keyword.value) ||
        (l.target || '').includes(keyword.value) ||
        (l.detail || '').includes(keyword.value)
    )
)

const roleClass = (role) =>
  ({ GRADUATE: 'blue', ACADEMIC: 'green', EMPLOYER: 'amber', SUPER_ADMIN: 'violet' })[role] || 'gray'

const load = async () => {
  loading.value = true
  try {
    list.value = await http.get('/stats/logs')
  } finally {
    loading.value = false
  }
}

onMounted(load)
</script>

<style scoped>
.logs-page {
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

.table-card {
  border-radius: 22px;
  padding: 8px 10px 12px;
}

.small {
  font-size: 11.5px;
}

.op-cell {
  display: flex;
  align-items: center;
  gap: 8px;
}

.op-dot {
  width: 7px;
  height: 7px;
  border-radius: 50%;
  flex: 0 0 7px;
}

.op-dot.blue { background: #0a84ff; }
.op-dot.green { background: #30d158; }
.op-dot.amber { background: #ff9f0a; }
.op-dot.violet { background: #6e7cf5; }
.op-dot.gray { background: #8c9bb0; }

.action-pill {
  font-size: 11.5px;
  font-weight: 600;
  color: #0a6fd1;
  background: rgba(10, 132, 255, 0.09);
  padding: 3px 10px;
  border-radius: 99px;
}

.mr {
  margin-right: 5px;
}
</style>
