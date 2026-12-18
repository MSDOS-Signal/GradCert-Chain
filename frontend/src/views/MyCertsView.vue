<template>
  <div class="my-certs">
    <div class="page-head fade-up">
      <div>
        <h1 class="title-xl">我的存证</h1>
        <p class="muted">查看已上链的毕业证存证、审核状态与链上证据，可下载 PDF 凭证或生成二维码</p>
      </div>
      <el-button type="primary" round size="large" @click="$router.push('/apply')">
        <el-icon class="mr"><Plus /></el-icon>新建存证
      </el-button>
    </div>

    <div class="summary stagger">
      <div class="glass sum-card">
        <div class="sum-label">全部存证</div>
        <div class="sum-value count-num">{{ list.length }}</div>
      </div>
      <div class="glass sum-card">
        <div class="sum-label">已生效</div>
        <div class="sum-value count-num ok">{{ countOf('approved') }}</div>
      </div>
      <div class="glass sum-card">
        <div class="sum-label">待审核</div>
        <div class="sum-value count-num warn">{{ countOf('pending') }}</div>
      </div>
      <div class="glass sum-card">
        <div class="sum-label">已驳回 / 撤销</div>
        <div class="sum-value count-num bad">{{ countOf('rejected') + countOf('revoked') }}</div>
      </div>
    </div>

    <div class="filter-bar glass fade-up">
      <div class="seg">
        <button
          v-for="f in filters"
          :key="f.value"
          class="seg-item"
          :class="{ active: status === f.value }"
          @click="status = f.value"
        >
          {{ f.label }}
          <span class="seg-count">{{ f.value ? countOf(f.value) : list.length }}</span>
        </button>
      </div>
      <el-input v-model="keyword" placeholder="搜索证书编号 / 专业" clearable class="search">
        <template #prefix><el-icon><Search /></el-icon></template>
      </el-input>
    </div>

    <div v-loading="loading" class="cert-grid">
      <article
        v-for="(c, i) in filtered"
        :key="c.id"
        class="cert-card glass glass-hover"
        :style="{ animationDelay: i * 0.06 + 's' }"
      >
        <div class="card-glow" :class="c.status"></div>
        <div class="card-top">
          <div class="cert-no mono">{{ c.certNo }}</div>
          <el-tag :type="statusType(c.status)" effect="light" round size="small">{{ c.statusText }}</el-tag>
        </div>

        <div class="name-row">
          <span class="name">{{ c.studentName }}</span>
          <span class="major">{{ c.major }}</span>
        </div>

        <div class="meta-row">
          <span>{{ c.degree }}</span>
          <span class="sep">·</span>
          <span>毕业 {{ c.graduateDate }}</span>
          <span class="sep">·</span>
          <span>V{{ c.version }}</span>
        </div>

        <div class="hash-row">
          <span class="hash-label">链上哈希</span>
          <span class="hash-chip mono" @click="copyText(c.chainHash)">{{ shortHash(c.chainHash, 8, 8) }}</span>
          <span class="block-badge">#{{ c.blockIndex }}</span>
        </div>

        <div v-if="c.status === 'rejected'" class="reason">
          <el-icon><WarningFilled /></el-icon>
          <span>{{ c.rejectReason }}</span>
        </div>
        <div v-else-if="c.validUntil" class="expire" :class="{ near: isNearExpire(c.validUntil) }">
          <el-icon><Calendar /></el-icon>
          <span>有效期至 {{ c.validUntil }}</span>
          <span v-if="isNearExpire(c.validUntil)" class="near-tag">即将到期</span>
        </div>

        <div class="card-actions">
          <el-button size="small" round @click="openDetail(c)">查看证据</el-button>
          <el-button size="small" round type="primary" plain @click="downloadPdf(c)">
            <el-icon><Download /></el-icon>PDF
          </el-button>
          <el-button size="small" round plain @click="openQr(c)">
            <el-icon><Grid /></el-icon>二维码
          </el-button>
          <el-button
            v-if="auth.role === 'GRADUATE' && c.status !== 'revoked'"
            size="small"
            round
            plain
            @click="openCorrect(c)"
          >
            更正
          </el-button>
        </div>
      </article>

      <div v-if="!loading && !filtered.length" class="empty-wrap glass card-pad">
        <el-empty description="暂无符合条件的存证记录" :image-size="96">
          <el-button v-if="auth.role === 'GRADUATE'" type="primary" round @click="$router.push('/apply')">
            立即提交存证
          </el-button>
        </el-empty>
      </div>
    </div>

    <CertDetailDialog v-model="detailVisible" :cert-id="detailId" />

    <!-- 二维码 -->
    <el-dialog v-model="qrVisible" title="证书二维码" width="380px" align-center>
      <div class="qr-dialog">
        <img v-if="qrUrl" :src="qrUrl" alt="二维码" />
        <div class="muted">用人单位扫码即可进入公开校验页</div>
        <div class="qr-url mono">{{ qrLink }}</div>
      </div>
    </el-dialog>

    <!-- 证书更正 -->
    <el-dialog v-model="correctVisible" title="证书更正 · 生成新版本" width="620px">
      <el-alert
        type="info"
        :closable="false"
        show-icon
        title="更正后将生成新版本（Vn+1），旧版本仍保留在链上可查，新版本需重新审核"
        class="mb"
      />
      <el-form :model="correctForm" label-position="top">
        <div class="grid-2">
          <el-form-item label="姓名"><el-input v-model="correctForm.studentName" /></el-form-item>
          <el-form-item label="学号"><el-input v-model="correctForm.studentNo" /></el-form-item>
          <el-form-item label="专业"><el-input v-model="correctForm.major" /></el-form-item>
          <el-form-item label="学位">
            <el-select v-model="correctForm.degree" style="width: 100%">
              <el-option label="专科" value="专科" />
              <el-option label="本科 · 学士" value="本科 · 学士" />
              <el-option label="硕士研究生" value="硕士研究生" />
            </el-select>
          </el-form-item>
          <el-form-item label="毕业时间">
            <el-date-picker v-model="correctForm.graduateDate" type="date" value-format="YYYY-MM-DD" style="width: 100%" />
          </el-form-item>
          <el-form-item label="有效期至">
            <el-date-picker v-model="correctForm.validUntil" type="date" value-format="YYYY-MM-DD" style="width: 100%" />
          </el-form-item>
        </div>
        <el-form-item label="替换扫描件（可选，不上传则沿用原文件）">
          <el-upload :auto-upload="false" :show-file-list="true" :limit="1" accept="image/*,.pdf" :on-change="onCorrectFile">
            <el-button round>选择文件</el-button>
          </el-upload>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button round @click="correctVisible = false">取消</el-button>
        <el-button type="primary" round :loading="correcting" @click="submitCorrect">提交更正</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import http from '@/api/http'
import { downloadFile, fetchObjectUrl } from '@/api/download'
import CertDetailDialog from '@/components/CertDetailDialog.vue'
import { copyText, shortHash, statusType } from '@/utils/format'
import { useAuthStore } from '@/stores/auth'

const auth = useAuthStore()
const loading = ref(false)
const list = ref([])
const status = ref('')
const keyword = ref('')

const filters = [
  { label: '全部', value: '' },
  { label: '待审核', value: 'pending' },
  { label: '已生效', value: 'approved' },
  { label: '已驳回', value: 'rejected' },
  { label: '已撤销', value: 'revoked' }
]

const countOf = (s) => list.value.filter((c) => c.status === s).length

const filtered = computed(() =>
  list.value
    .filter((c) => !status.value || c.status === status.value)
    .filter(
      (c) =>
        !keyword.value ||
        c.certNo.includes(keyword.value) ||
        (c.major || '').includes(keyword.value) ||
        (c.studentName || '').includes(keyword.value)
    )
)

const isNearExpire = (d) => {
  if (!d) return false
  const diff = (new Date(d).getTime() - Date.now()) / 86400000
  return diff >= 0 && diff <= 30
}

const load = async () => {
  loading.value = true
  try {
    list.value = await http.get('/certs/mine')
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

const qrVisible = ref(false)
const qrUrl = ref('')
const qrLink = ref('')
const openQr = async (c) => {
  qrVisible.value = true
  if (qrUrl.value) URL.revokeObjectURL(qrUrl.value)
  qrUrl.value = await fetchObjectUrl(`/certs/${c.id}/qrcode`)
  qrLink.value = `http://localhost:5173/verify?certNo=${c.certNo}`
}

const downloadPdf = async (c) => {
  try {
    await downloadFile(`/certs/${c.id}/pdf`, `存证凭证-${c.certNo}.pdf`)
    ElMessage.success('PDF 凭证已开始下载')
  } catch {
    /* ignore */
  }
}

const correctVisible = ref(false)
const correcting = ref(false)
const correctTarget = ref(null)
const correctFile = ref(null)
const correctForm = reactive({
  studentName: '',
  studentNo: '',
  major: '',
  degree: '',
  graduateDate: '',
  validUntil: ''
})

const openCorrect = (c) => {
  correctTarget.value = c
  Object.assign(correctForm, {
    studentName: c.studentName,
    studentNo: c.studentNo,
    major: c.major,
    degree: c.degree,
    graduateDate: c.graduateDate,
    validUntil: c.validUntil || ''
  })
  correctFile.value = null
  correctVisible.value = true
}

const onCorrectFile = (f) => {
  correctFile.value = f.raw
}

const submitCorrect = async () => {
  correcting.value = true
  try {
    const fd = new FormData()
    Object.entries(correctForm).forEach(([k, v]) => {
      if (v) fd.append(k, v)
    })
    if (correctFile.value) fd.append('file', correctFile.value)
    const res = await http.post(`/certs/${correctTarget.value.id}/correct`, fd)
    ElMessage.success(res.message)
    correctVisible.value = false
    load()
  } finally {
    correcting.value = false
  }
}

onMounted(load)
</script>

<style scoped>
.my-certs {
  display: flex;
  flex-direction: column;
  gap: 18px;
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
  font-size: 26px;
  font-weight: 750;
  letter-spacing: -1px;
  margin-top: 3px;
}

.sum-value.ok { color: #1f9a4b; }
.sum-value.warn { color: #c47a05; }
.sum-value.bad { color: #d93a31; }

.filter-bar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 14px;
  padding: 10px 14px;
  border-radius: 18px;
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
  padding: 7px 13px;
  border-radius: 10px;
  cursor: pointer;
  transition: all 0.35s var(--ease-spring);
  display: flex;
  align-items: center;
  gap: 6px;
}

.seg-item:hover {
  color: var(--ink);
}

.seg-item.active {
  background: #fff;
  color: #0a6fd1;
  box-shadow: 0 8px 18px -12px rgba(23, 48, 82, 0.6);
}

.seg-count {
  font-size: 10.5px;
  background: rgba(10, 132, 255, 0.12);
  color: #0a6fd1;
  padding: 1px 6px;
  border-radius: 99px;
}

.search {
  width: 250px;
}

.cert-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(340px, 1fr));
  gap: 16px;
  min-height: 160px;
}

.cert-card {
  position: relative;
  padding: 18px 20px 16px;
  border-radius: 22px;
  animation: fadeUp 0.6s var(--ease-spring) both;
}

.card-glow {
  position: absolute;
  top: -40px;
  right: -40px;
  width: 130px;
  height: 130px;
  border-radius: 50%;
  filter: blur(38px);
  opacity: 0.5;
  background: #cfe3ff;
}

.card-glow.approved { background: #c3f2d3; }
.card-glow.pending { background: #ffe3b8; }
.card-glow.rejected,
.card-glow.revoked { background: #ffd0cc; }

.card-top {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  margin-bottom: 10px;
}

.cert-no {
  font-size: 13px;
  font-weight: 700;
  color: #08325c;
  letter-spacing: 0.2px;
}

.name-row {
  display: flex;
  align-items: baseline;
  gap: 9px;
}

.name {
  font-size: 21px;
  font-weight: 750;
  letter-spacing: -0.4px;
}

.major {
  font-size: 12.5px;
  color: var(--ink-2);
}

.meta-row {
  font-size: 12px;
  color: var(--ink-3);
  margin-top: 5px;
  display: flex;
  gap: 6px;
  align-items: center;
  flex-wrap: wrap;
}

.sep {
  opacity: 0.5;
}

.hash-row {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-top: 13px;
}

.hash-label {
  font-size: 11px;
  color: var(--ink-3);
}

.block-badge {
  margin-left: auto;
  font-size: 11px;
  font-weight: 700;
  color: #0a6fd1;
  background: rgba(10, 132, 255, 0.1);
  padding: 2px 8px;
  border-radius: 99px;
}

.reason,
.expire {
  display: flex;
  align-items: center;
  gap: 6px;
  margin-top: 11px;
  font-size: 11.5px;
  color: var(--ink-2);
  background: rgba(255, 255, 255, 0.62);
  border: 1px solid rgba(255, 255, 255, 0.9);
  padding: 7px 10px;
  border-radius: 10px;
  line-height: 1.5;
}

.reason {
  color: #c0392b;
}

.expire.near {
  color: #a86400;
  background: rgba(255, 227, 184, 0.5);
  border-color: rgba(255, 159, 10, 0.25);
}

.near-tag {
  margin-left: auto;
  font-size: 10px;
  font-weight: 700;
  background: rgba(255, 159, 10, 0.2);
  padding: 1px 7px;
  border-radius: 99px;
}

.card-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 7px;
  margin-top: 14px;
  padding-top: 13px;
  border-top: 1px dashed rgba(148, 168, 195, 0.24);
}

.empty-wrap {
  grid-column: 1 / -1;
  border-radius: 22px;
}

.qr-dialog {
  display: grid;
  justify-items: center;
  gap: 10px;
  padding: 6px 0 10px;
}

.qr-dialog img {
  width: 210px;
  height: 210px;
  border-radius: 16px;
  background: #fff;
  padding: 8px;
  box-shadow: 0 18px 40px -28px rgba(23, 48, 82, 0.7);
}

.qr-url {
  font-size: 11px;
  color: var(--ink-3);
  word-break: break-all;
  text-align: center;
}

.grid-2 {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 0 14px;
}

.mb {
  margin-bottom: 14px;
  border-radius: 12px;
}

.mr {
  margin-right: 5px;
}

@media (max-width: 820px) {
  .filter-bar {
    flex-direction: column;
    align-items: stretch;
  }
  .search {
    width: 100%;
  }
  .seg {
    overflow-x: auto;
  }
}
</style>
