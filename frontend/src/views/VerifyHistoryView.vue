<template>
  <div class="history-page">
    <div class="page-head fade-up">
      <div>
        <h1 class="title-xl">校验历史</h1>
        <p class="muted">所有校验行为均已留痕，可追溯校验方式、结果、操作人与来源 IP</p>
      </div>
      <div class="head-actions">
        <el-radio-group v-if="isAdmin" v-model="scope" @change="load">
          <el-radio-button value="mine">我的校验</el-radio-button>
          <el-radio-button value="all">全部记录</el-radio-button>
        </el-radio-group>
        <el-button round @click="load" :loading="loading">
          <el-icon class="mr"><Refresh /></el-icon>刷新
        </el-button>
      </div>
    </div>

    <div class="summary stagger">
      <div class="glass sum-card">
        <div class="sum-label">校验总次数</div>
        <div class="sum-value count-num">{{ list.length }}</div>
      </div>
      <div class="glass sum-card">
        <div class="sum-label">校验通过</div>
        <div class="sum-value count-num ok">{{ countOf('VALID') }}</div>
      </div>
      <div class="glass sum-card">
        <div class="sum-label">未通过</div>
        <div class="sum-value count-num bad">{{ countOf('INVALID') }}</div>
      </div>
      <div class="glass sum-card">
        <div class="sum-label">未找到存证</div>
        <div class="sum-value count-num warn">{{ countOf('NOT_FOUND') }}</div>
      </div>
    </div>

    <div v-loading="loading" class="log-list">
      <article v-for="(v, i) in list" :key="v.id" class="log-card glass" :style="{ animationDelay: i * 0.04 + 's' }">
        <div class="log-icon" :class="v.result.toLowerCase()">
          <el-icon>
            <component :is="v.result === 'VALID' ? 'CircleCheckFilled' : v.result === 'INVALID' ? 'CircleCloseFilled' : 'QuestionFilled'" />
          </el-icon>
        </div>
        <div class="log-main">
          <div class="log-top">
            <span class="log-cert mono">{{ v.certNo || '未知编号' }}</span>
            <el-tag :type="resultType(v.result)" effect="light" round size="small">{{ resultText(v.result) }}</el-tag>
            <span class="method-pill">{{ methodText(v.method) }}</span>
          </div>
          <div class="log-summary">{{ v.summary }}</div>
          <div class="log-meta">
            <span><el-icon><User /></el-icon>{{ v.verifier }}</span>
            <span><el-icon><Monitor /></el-icon>{{ v.ip }}</span>
            <span><el-icon><Clock /></el-icon>{{ v.createdAt }}</span>
          </div>
        </div>
      </article>

      <div v-if="!loading && !list.length" class="glass empty-card">
        <el-empty description="暂无校验记录" :image-size="96">
          <el-button type="primary" round @click="$router.push('/verify')">去校验证书</el-button>
        </el-empty>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import http from '@/api/http'
import { useAuthStore } from '@/stores/auth'
import { methodText, resultText, resultType } from '@/utils/format'

const auth = useAuthStore()
const loading = ref(false)
const list = ref([])
const scope = ref('mine')

const isAdmin = computed(() => ['ACADEMIC', 'SUPER_ADMIN'].includes(auth.role))
const countOf = (r) => list.value.filter((v) => v.result === r).length

const load = async () => {
  loading.value = true
  try {
    list.value = await http.get('/certs/verify-logs', { params: { scope: scope.value } })
  } finally {
    loading.value = false
  }
}

onMounted(load)
</script>

<style scoped>
.history-page {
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

.head-actions {
  display: flex;
  gap: 10px;
  align-items: center;
}

.summary {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(160px, 1fr));
  gap: 14px;
}

.sum-card {
  padding: 15px 18px;
  border-radius: 18px;
}

.sum-label {
  font-size: 12px;
  color: var(--ink-3);
}

.sum-value {
  font-size: 25px;
  font-weight: 750;
  letter-spacing: -0.8px;
  margin-top: 3px;
}

.sum-value.ok { color: #1f9a4b; }
.sum-value.bad { color: #c0392b; }
.sum-value.warn { color: #c47a05; }

.log-list {
  display: flex;
  flex-direction: column;
  gap: 10px;
  min-height: 180px;
}

.log-card {
  display: flex;
  gap: 14px;
  padding: 15px 18px;
  border-radius: 18px;
  animation: fadeUp 0.5s var(--ease-spring) both;
  transition: transform 0.4s var(--ease-spring), box-shadow 0.4s var(--ease-spring);
}

.log-card:hover {
  transform: translateY(-2px);
  box-shadow: 0 24px 50px -32px rgba(23, 48, 82, 0.5);
}

.log-icon {
  width: 38px;
  height: 38px;
  flex: 0 0 38px;
  border-radius: 12px;
  display: grid;
  place-items: center;
  font-size: 18px;
}

.log-icon.valid {
  color: #1f9a4b;
  background: rgba(48, 209, 88, 0.13);
}

.log-icon.invalid {
  color: #c0392b;
  background: rgba(255, 69, 58, 0.12);
}

.log-icon.not_found {
  color: #7f8da3;
  background: rgba(148, 168, 195, 0.16);
}

.log-main {
  flex: 1;
  min-width: 0;
}

.log-top {
  display: flex;
  align-items: center;
  gap: 9px;
  flex-wrap: wrap;
}

.log-cert {
  font-size: 13px;
  font-weight: 700;
  color: #08325c;
}

.method-pill {
  font-size: 10.5px;
  color: var(--ink-2);
  background: rgba(148, 168, 195, 0.14);
  padding: 2px 9px;
  border-radius: 99px;
}

.log-summary {
  font-size: 12.5px;
  color: var(--ink-2);
  margin-top: 6px;
  line-height: 1.6;
}

.log-meta {
  display: flex;
  gap: 16px;
  flex-wrap: wrap;
  margin-top: 7px;
  font-size: 11px;
  color: var(--ink-3);
}

.log-meta span {
  display: inline-flex;
  align-items: center;
  gap: 4px;
}

.empty-card {
  border-radius: 20px;
  padding: 26px;
}

.mr {
  margin-right: 5px;
}
</style>
