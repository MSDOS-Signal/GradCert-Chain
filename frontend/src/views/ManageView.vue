<template>
  <div class="manage-page">
    <div class="page-head fade-up">
      <div>
        <h1 class="title-xl">存证管理</h1>
        <p class="muted">管理全部毕业证存证记录，支持批量导入 Excel、证书更正、撤销与凭证导出</p>
      </div>
      <div class="head-actions">
        <el-button round @click="downloadTemplate">
          <el-icon class="mr"><Document /></el-icon>下载导入模板
        </el-button>
        <el-button type="primary" round @click="importVisible = true">
          <el-icon class="mr"><Upload /></el-icon>Excel 批量导入
        </el-button>
      </div>
    </div>

    <div class="glass toolbar fade-up">
      <el-input v-model="keyword" placeholder="搜索姓名 / 证书编号 / 学号" clearable style="width: 260px" @keyup.enter="load">
        <template #prefix><el-icon><Search /></el-icon></template>
      </el-input>
      <el-select v-model="status" placeholder="全部状态" clearable style="width: 150px" @change="load">
        <el-option label="待审核" value="pending" />
        <el-option label="已生效" value="approved" />
        <el-option label="已驳回" value="rejected" />
        <el-option label="已撤销" value="revoked" />
      </el-select>
      <el-button type="primary" round @click="load">查询</el-button>
      <div class="flex-1"></div>
      <span class="muted">共 {{ list.length }} 条记录</span>
    </div>

    <div class="glass table-card fade-up">
      <el-table :data="list" v-loading="loading" style="width: 100%" row-key="id">
        <el-table-column label="证书编号" min-width="150">
          <template #default="{ row }">
            <span class="mono table-no">{{ row.certNo }}</span>
          </template>
        </el-table-column>
        <el-table-column label="姓名" width="92" prop="studentName" />
        <el-table-column label="专业 / 学位" min-width="155">
          <template #default="{ row }">
            <div class="cell-2">{{ row.major }}</div>
            <div class="muted small">{{ row.degree }}</div>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="90">
          <template #default="{ row }">
            <el-tag :type="statusType(row.status)" effect="light" round size="small">{{ row.statusText }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="版本" width="62">
          <template #default="{ row }">V{{ row.version }}</template>
        </el-table-column>
        <el-table-column label="链上哈希" min-width="145">
          <template #default="{ row }">
            <span class="hash-chip mono" @click="copyText(row.chainHash)">{{ shortHash(row.chainHash, 8, 6) }}</span>
          </template>
        </el-table-column>
        <el-table-column label="区块" width="72">
          <template #default="{ row }">
            <span class="tag-idx">#{{ row.blockIndex }}</span>
          </template>
        </el-table-column>
        <el-table-column label="有效期至" width="112">
          <template #default="{ row }">
            <span :class="{ 'text-warn': row.validUntil && isNear(row.validUntil) }">
              {{ row.validUntil || '长期' }}
            </span>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="205">
          <template #default="{ row }">
            <el-button link type="primary" size="small" @click="openDetail(row)">详情</el-button>
            <el-button link type="primary" size="small" @click="downloadPdf(row)">PDF</el-button>
            <el-dropdown trigger="click" @command="(cmd) => onMore(cmd, row)">
              <el-button link type="primary" size="small">更多<el-icon><ArrowDown /></el-icon></el-button>
              <template #dropdown>
                <el-dropdown-menu>
                  <el-dropdown-item command="qr">二维码</el-dropdown-item>
                  <el-dropdown-item v-if="row.status === 'approved'" command="revoke">撤销存证</el-dropdown-item>
                </el-dropdown-menu>
              </template>
            </el-dropdown>
          </template>
        </el-table-column>
      </el-table>
    </div>

    <CertDetailDialog v-model="detailVisible" :cert-id="detailId" />

    <!-- 批量导入 -->
    <el-dialog v-model="importVisible" title="Excel 批量导入存证" width="620px">
      <el-alert
        type="info"
        :closable="false"
        show-icon
        title="支持 .xlsx 文件，表头依次为：证书编号、姓名、学号、专业、学位、毕业时间、有效期至（可选）"
        class="mb"
      />
      <el-upload drag :auto-upload="false" :show-file-list="false" accept=".xlsx,.xls" :on-change="onImportFile">
        <div class="upload-inner">
          <div class="upload-icon"><el-icon><UploadFilled /></el-icon></div>
          <div class="upload-text">拖拽 Excel 到此处，或<em>点击选择</em></div>
          <div class="muted">导入的记录将直接生效并写入区块链</div>
        </div>
      </el-upload>
      <div v-if="importFile" class="import-file mono">{{ importFile.name }}</div>

      <div v-if="importResult" class="import-result">
        <div class="ir-head">
          <span class="ok">成功 {{ importResult.successCount }} 条</span>
          <span class="bad">失败 {{ importResult.failedCount }} 条</span>
        </div>
        <div v-if="importResult.failed.length" class="fail-list">
          <div v-for="(f, i) in importResult.failed" :key="i" class="fail-row">
            <span class="tag-idx">第 {{ f.row }} 行</span>
            <span class="mono">{{ f.certNo || '-' }}</span>
            <span class="fail-reason">{{ f.reason }}</span>
          </div>
        </div>
        <div v-if="importResult.success.length" class="success-list">
          <div v-for="(s, i) in importResult.success" :key="i" class="success-row">
            <el-icon><CircleCheckFilled /></el-icon>
            <span class="mono">{{ s.certNo }}</span>
            <span class="muted">{{ s.studentName }} · 区块 #{{ s.blockIndex }}</span>
          </div>
        </div>
      </div>

      <template #footer>
        <el-button round @click="importVisible = false">关闭</el-button>
        <el-button type="primary" round :loading="importing" @click="doImport">开始导入</el-button>
      </template>
    </el-dialog>

    <!-- 二维码 -->
    <el-dialog v-model="qrVisible" title="证书二维码" width="380px" align-center>
      <div class="qr-dialog">
        <img v-if="qrUrl" :src="qrUrl" alt="二维码" />
        <div class="muted">{{ qrCert?.certNo }}</div>
      </div>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import http from '@/api/http'
import { downloadFile, fetchObjectUrl } from '@/api/download'
import CertDetailDialog from '@/components/CertDetailDialog.vue'
import { copyText, shortHash, statusType } from '@/utils/format'

const loading = ref(false)
const list = ref([])
const status = ref('')
const keyword = ref('')

const isNear = (d) => {
  const diff = (new Date(d).getTime() - Date.now()) / 86400000
  return diff >= 0 && diff <= 30
}

const load = async () => {
  loading.value = true
  try {
    list.value = await http.get('/certs', { params: { status: status.value || undefined, keyword: keyword.value || undefined } })
  } finally {
    loading.value = false
  }
}

const detailVisible = ref(false)
const detailId = ref(null)
const openDetail = (row) => {
  detailId.value = row.id
  detailVisible.value = true
}

const downloadPdf = async (row) => {
  await downloadFile(`/certs/${row.id}/pdf`, `存证凭证-${row.certNo}.pdf`)
  ElMessage.success('PDF 已开始下载')
}

const qrVisible = ref(false)
const qrUrl = ref('')
const qrCert = ref(null)
const showQr = async (row) => {
  qrCert.value = row
  qrVisible.value = true
  if (qrUrl.value) URL.revokeObjectURL(qrUrl.value)
  qrUrl.value = await fetchObjectUrl(`/certs/${row.id}/qrcode`)
}

const onMore = async (cmd, row) => {
  if (cmd === 'qr') return showQr(row)
  if (cmd === 'revoke') {
    try {
      const { value } = await ElMessageBox.prompt('请填写撤销原因', '撤销存证', {
        confirmButtonText: '确认撤销',
        cancelButtonText: '取消',
        inputPlaceholder: '如：信息有误，需重新签发'
      })
      await http.post(`/certs/${row.id}/revoke`, { reason: value })
      ElMessage.success('存证已撤销')
      load()
    } catch {
      /* 取消 */
    }
  }
}

const importVisible = ref(false)
const importFile = ref(null)
const importing = ref(false)
const importResult = ref(null)

const onImportFile = (f) => {
  importFile.value = f.raw
  importResult.value = null
}

const doImport = async () => {
  if (!importFile.value) {
    ElMessage.warning('请先选择 Excel 文件')
    return
  }
  importing.value = true
  try {
    const fd = new FormData()
    fd.append('file', importFile.value)
    importResult.value = await http.post('/certs/import', fd)
    ElMessage.success(importResult.value.message)
    load()
  } finally {
    importing.value = false
  }
}

const downloadTemplate = async () => {
  await downloadFile('/certs/import/template', '毕业证批量导入模板.xlsx')
  ElMessage.success('模板已下载')
}

onMounted(load)
</script>

<style scoped>
.manage-page {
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
  flex-shrink: 0;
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

.table-no {
  font-size: 12px;
  font-weight: 600;
  color: #08325c;
}

.cell-2 {
  font-size: 12.5px;
}

.small {
  font-size: 11px;
}

.tag-idx {
  font-size: 11px;
  font-weight: 700;
  color: #0a6fd1;
  background: rgba(10, 132, 255, 0.1);
  padding: 2px 8px;
  border-radius: 99px;
}

.text-warn {
  color: #b87400;
  font-weight: 600;
}

.upload-inner {
  display: grid;
  justify-items: center;
  gap: 7px;
}

.upload-icon {
  font-size: 30px;
  color: #0a84ff;
}

.upload-text {
  font-size: 13px;
  color: var(--ink-2);
}

.upload-text em {
  font-style: normal;
  color: #0a84ff;
  font-weight: 650;
}

.import-file {
  margin-top: 12px;
  font-size: 12px;
  color: #0a6fd1;
  background: rgba(10, 132, 255, 0.08);
  padding: 8px 12px;
  border-radius: 10px;
}

.import-result {
  margin-top: 14px;
  max-height: 240px;
  overflow: auto;
  border-radius: 13px;
  background: rgba(246, 249, 253, 0.9);
  padding: 12px;
}

.ir-head {
  display: flex;
  gap: 16px;
  font-size: 12.5px;
  font-weight: 700;
  margin-bottom: 8px;
}

.ir-head .ok { color: #1f9a4b; }
.ir-head .bad { color: #c0392b; }

.fail-list,
.success-list {
  display: flex;
  flex-direction: column;
  gap: 5px;
}

.fail-row,
.success-row {
  display: flex;
  align-items: center;
  gap: 9px;
  font-size: 11.5px;
  padding: 5px 8px;
  border-radius: 8px;
  background: #fff;
}

.success-row .el-icon {
  color: #30d158;
}

.fail-reason {
  margin-left: auto;
  color: #c0392b;
  font-size: 11px;
}

.qr-dialog {
  display: grid;
  justify-items: center;
  gap: 8px;
}

.qr-dialog img {
  width: 200px;
  height: 200px;
  padding: 8px;
  background: #fff;
  border-radius: 14px;
}

.mb {
  margin-bottom: 14px;
  border-radius: 12px;
}

.mr {
  margin-right: 5px;
}
</style>
