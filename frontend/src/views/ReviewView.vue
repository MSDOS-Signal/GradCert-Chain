<template>
  <div class="review-page">
    <div class="page-head fade-up">
      <div>
        <h1 class="title-xl">审核中心</h1>
        <p class="muted">审核毕业生提交的存证申请，驳回必须填写原因，审核结果将同步通知毕业生</p>
      </div>
      <div class="head-stats">
        <div class="hs-item">
          <span class="hs-num warn">{{ pendingCount }}</span>
          <span class="hs-label">待审核</span>
        </div>
        <div class="hs-divider"></div>
        <div class="hs-item">
          <span class="hs-num ok">{{ approvedCount }}</span>
          <span class="hs-label">已通过</span>
        </div>
        <div class="hs-divider"></div>
        <div class="hs-item">
          <span class="hs-num bad">{{ rejectedCount }}</span>
          <span class="hs-label">已驳回</span>
        </div>
      </div>
    </div>

    <div class="glass toolbar fade-up">
      <div class="seg">
        <button
          v-for="t in tabs"
          :key="t.value"
          class="seg-item"
          :class="{ active: status === t.value }"
          @click="status = t.value"
        >
          {{ t.label }}
        </button>
      </div>
      <el-input v-model="keyword" placeholder="搜索姓名 / 证书编号 / 学号" clearable style="width: 260px">
        <template #prefix><el-icon><Search /></el-icon></template>
      </el-input>
    </div>

    <div v-loading="loading" class="review-list">
      <article
        v-for="(c, i) in filtered"
        :key="c.id"
        class="review-card glass"
        :style="{ animationDelay: i * 0.05 + 's' }"
      >
        <div class="rc-preview">
          <img v-if="c.filePath" :src="c.filePath" :alt="c.studentName" @click="openPreview(c)" />
          <div v-else class="no-img"><el-icon><Picture /></el-icon></div>
          <div class="rc-block">#{{ c.blockIndex }}</div>
        </div>

        <div class="rc-body">
          <div class="rc-head">
            <div>
              <div class="rc-name">
                {{ c.studentName }}
                <span class="rc-major">{{ c.major }} · {{ c.degree }}</span>
              </div>
              <div class="rc-no mono">{{ c.certNo }}</div>
            </div>
            <el-tag :type="statusType(c.status)" effect="light" round size="small">{{ c.statusText }}</el-tag>
          </div>

          <div class="rc-meta">
            <span><el-icon><User /></el-icon>{{ c.ownerName || c.studentName }}（学号 {{ c.studentNo }}）</span>
            <span><el-icon><Calendar /></el-icon>毕业 {{ c.graduateDate }}</span>
            <span><el-icon><Clock /></el-icon>{{ c.createdAt }}</span>
          </div>

          <div class="rc-hash">
            <span class="k">文件哈希</span>
            <span class="hash-chip mono" @click="copyText(c.fileHash)">{{ shortHash(c.fileHash, 12, 12) }}</span>
            <span class="k" style="margin-left: 8px">链上哈希</span>
            <span class="hash-chip mono" @click="copyText(c.chainHash)">{{ shortHash(c.chainHash, 10, 10) }}</span>
          </div>

          <div v-if="c.status === 'rejected'" class="rc-reason">
            <el-icon><WarningFilled /></el-icon>驳回原因：{{ c.rejectReason }}
          </div>

          <div class="rc-actions">
            <el-button size="small" round @click="openDetail(c)">查看证据</el-button>
            <template v-if="c.status === 'pending'">
              <el-button size="small" round type="success" plain @click="approve(c)">
                <el-icon><Check /></el-icon>通过
              </el-button>
              <el-button size="small" round type="danger" plain @click="openReject(c)">
                <el-icon><Close /></el-icon>驳回
              </el-button>
            </template>
          </div>
        </div>
      </article>

      <div v-if="!loading && !filtered.length" class="glass empty-card">
        <el-empty description="当前分类下没有待处理的存证申请" :image-size="100" />
      </div>
    </div>

    <CertDetailDialog v-model="detailVisible" :cert-id="detailId" />

    <!-- 驳回 -->
    <el-dialog v-model="rejectVisible" title="驳回存证申请" width="520px">
      <el-alert type="warning" :closable="false" show-icon title="驳回必须填写原因，毕业生将收到通知并可修正后重新提交" class="mb" />
      <div class="quick-reasons">
        <button v-for="r in quickReasons" :key="r" class="qr-chip" @click="reason = r">{{ r }}</button>
      </div>
      <el-input v-model="reason" type="textarea" :rows="4" placeholder="请填写驳回原因" class="mt-12" />
      <template #footer>
        <el-button round @click="rejectVisible = false">取消</el-button>
        <el-button type="danger" round :loading="submitting" @click="submitReject">确认驳回</el-button>
      </template>
    </el-dialog>

    <!-- 图片预览 -->
    <el-dialog v-model="previewVisible" width="720px" align-center>
      <img v-if="previewUrl" :src="previewUrl" class="preview-img" alt="毕业证扫描件" />
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import http from '@/api/http'
import CertDetailDialog from '@/components/CertDetailDialog.vue'
import { copyText, shortHash, statusType } from '@/utils/format'

const loading = ref(false)
const list = ref([])
const status = ref('pending')
const keyword = ref('')

const tabs = [
  { label: '待审核', value: 'pending' },
  { label: '已通过', value: 'approved' },
  { label: '已驳回', value: 'rejected' },
  { label: '全部', value: '' }
]

const pendingCount = computed(() => list.value.filter((c) => c.status === 'pending').length)
const approvedCount = computed(() => list.value.filter((c) => c.status === 'approved').length)
const rejectedCount = computed(() => list.value.filter((c) => c.status === 'rejected').length)

const filtered = computed(() =>
  list.value
    .filter((c) => !status.value || c.status === status.value)
    .filter(
      (c) =>
        !keyword.value ||
        (c.studentName || '').includes(keyword.value) ||
        (c.certNo || '').includes(keyword.value) ||
        (c.studentNo || '').includes(keyword.value)
    )
)

const load = async () => {
  loading.value = true
  try {
    list.value = await http.get('/certs')
  } finally {
    loading.value = false
  }
}

const detailVisible = ref(false)
const detailId = ref(null)
const openDetail = (c) => {
  detailId.value = c.id
  detailVisible.value = true
}

const previewVisible = ref(false)
const previewUrl = ref('')
const openPreview = (c) => {
  previewUrl.value = c.filePath
  previewVisible.value = true
}

const approve = async (c) => {
  try {
    await ElMessageBox.confirm(
      `确认通过【${c.studentName} · ${c.certNo}】的存证申请？通过后该证书即可对外校验。`,
      '审核通过',
      { confirmButtonText: '确认通过', cancelButtonText: '取消', type: 'success' }
    )
  } catch {
    return
  }
  await http.post(`/certs/${c.id}/review`, { action: 'approve' })
  ElMessage.success('审核通过，已通知毕业生')
  load()
}

const rejectVisible = ref(false)
const reason = ref('')
const submitting = ref(false)
const rejectTarget = ref(null)

const quickReasons = [
  '毕业证照片模糊，关键信息不可辨认',
  '证书编号与学号信息不匹配',
  '上传文件与所填专业 / 学位不一致',
  '缺少学校公章或签发信息'
]

const openReject = (c) => {
  rejectTarget.value = c
  reason.value = ''
  rejectVisible.value = true
}

const submitReject = async () => {
  if (!reason.value.trim()) {
    ElMessage.warning('请填写驳回原因')
    return
  }
  submitting.value = true
  try {
    await http.post(`/certs/${rejectTarget.value.id}/review`, { action: 'reject', reason: reason.value })
    ElMessage.success('已驳回并通知毕业生')
    rejectVisible.value = false
    load()
  } finally {
    submitting.value = false
  }
}

onMounted(load)
</script>

<style scoped>
.review-page {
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

.head-stats {
  display: flex;
  align-items: center;
  gap: 18px;
  padding: 11px 20px;
  border-radius: 16px;
  background: rgba(255, 255, 255, 0.6);
  border: 1px solid rgba(255, 255, 255, 0.9);
  backdrop-filter: blur(18px);
}

.hs-item {
  display: flex;
  flex-direction: column;
  align-items: center;
  min-width: 52px;
}

.hs-num {
  font-size: 20px;
  font-weight: 750;
  font-variant-numeric: tabular-nums;
  letter-spacing: -0.5px;
}

.hs-num.warn { color: #c47a05; }
.hs-num.ok { color: #1f9a4b; }
.hs-num.bad { color: #c0392b; }

.hs-label {
  font-size: 10.5px;
  color: var(--ink-3);
  margin-top: 1px;
}

.hs-divider {
  width: 1px;
  height: 26px;
  background: rgba(148, 168, 195, 0.24);
}

.toolbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 14px;
  padding: 10px 14px;
  border-radius: 18px;
  flex-wrap: wrap;
}

.seg {
  display: flex;
  gap: 4px;
  background: rgba(238, 243, 251, 0.8);
  padding: 4px;
  border-radius: 13px;
}

.seg-item {
  border: none;
  background: transparent;
  font-family: inherit;
  font-size: 12.5px;
  font-weight: 600;
  color: var(--ink-2);
  padding: 7px 15px;
  border-radius: 10px;
  cursor: pointer;
  transition: all 0.35s var(--ease-spring);
}

.seg-item.active {
  background: #fff;
  color: #0a6fd1;
  box-shadow: 0 8px 18px -12px rgba(23, 48, 82, 0.6);
}

.review-list {
  display: flex;
  flex-direction: column;
  gap: 14px;
  min-height: 200px;
}

.review-card {
  display: flex;
  gap: 18px;
  padding: 16px 20px 16px 16px;
  border-radius: 20px;
  animation: fadeUp 0.55s var(--ease-spring) both;
  transition: transform 0.45s var(--ease-spring), box-shadow 0.45s var(--ease-spring);
}

.review-card:hover {
  transform: translateY(-3px);
  box-shadow: 0 30px 60px -34px rgba(23, 48, 82, 0.5);
}

.rc-preview {
  position: relative;
  width: 132px;
  height: 96px;
  flex: 0 0 132px;
  border-radius: 14px;
  overflow: hidden;
  background: #eef3fb;
  cursor: pointer;
}

.rc-preview img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  transition: transform 0.6s var(--ease-spring);
}

.rc-preview:hover img {
  transform: scale(1.08);
}

.no-img {
  height: 100%;
  display: grid;
  place-items: center;
  font-size: 26px;
  color: #b8c4d6;
}

.rc-block {
  position: absolute;
  right: 6px;
  bottom: 6px;
  font-size: 10px;
  font-weight: 700;
  color: #fff;
  background: rgba(13, 27, 42, 0.55);
  backdrop-filter: blur(8px);
  padding: 2px 7px;
  border-radius: 99px;
}

.rc-body {
  flex: 1;
  min-width: 0;
}

.rc-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 12px;
}

.rc-name {
  font-size: 16px;
  font-weight: 700;
  display: flex;
  align-items: baseline;
  gap: 10px;
}

.rc-major {
  font-size: 12px;
  font-weight: 500;
  color: var(--ink-2);
}

.rc-no {
  font-size: 12px;
  color: #0a6fd1;
  margin-top: 3px;
}

.rc-meta {
  display: flex;
  gap: 16px;
  flex-wrap: wrap;
  margin-top: 9px;
  font-size: 11.5px;
  color: var(--ink-3);
}

.rc-meta span {
  display: inline-flex;
  align-items: center;
  gap: 5px;
}

.rc-hash {
  display: flex;
  align-items: center;
  gap: 7px;
  flex-wrap: wrap;
  margin-top: 10px;
}

.rc-hash .k {
  font-size: 10.5px;
  color: var(--ink-3);
}

.rc-reason {
  display: flex;
  align-items: center;
  gap: 6px;
  margin-top: 10px;
  font-size: 11.5px;
  color: #c0392b;
  background: rgba(255, 69, 58, 0.08);
  border-radius: 10px;
  padding: 7px 11px;
}

.rc-actions {
  display: flex;
  gap: 8px;
  margin-top: 12px;
  flex-wrap: wrap;
}

.empty-card {
  border-radius: 20px;
  padding: 30px;
}

.quick-reasons {
  display: flex;
  flex-wrap: wrap;
  gap: 7px;
}

.qr-chip {
  border: 1px solid rgba(148, 168, 195, 0.3);
  background: rgba(255, 255, 255, 0.7);
  font-family: inherit;
  font-size: 11.5px;
  color: var(--ink-2);
  padding: 5px 10px;
  border-radius: 99px;
  cursor: pointer;
  transition: all 0.3s var(--ease-spring);
}

.qr-chip:hover {
  background: #fff;
  color: #0a6fd1;
  border-color: rgba(10, 132, 255, 0.35);
}

.mb {
  margin-bottom: 14px;
  border-radius: 12px;
}

.preview-img {
  width: 100%;
  border-radius: 14px;
}

@media (max-width: 760px) {
  .review-card {
    flex-direction: column;
  }
  .rc-preview {
    width: 100%;
    height: 140px;
  }
}
</style>
