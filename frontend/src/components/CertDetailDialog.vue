<template>
  <el-dialog
    :model-value="modelValue"
    width="760px"
    top="6vh"
    class="cert-detail-dialog"
    @update:model-value="$emit('update:modelValue', $event)"
    @open="load"
  >
    <template #header>
      <div class="dlg-head">
        <div class="dlg-title">
          <span class="title-lg">{{ data?.cert?.certNo || '存证详情' }}</span>
          <el-tag v-if="data" :type="statusType(data.cert.status)" effect="light" round size="small">
            {{ data.cert.statusText }}
          </el-tag>
          <el-tag v-if="data" type="info" effect="plain" round size="small">
            V{{ data.cert.version }}
          </el-tag>
        </div>
        <div class="muted" v-if="data">创建于 {{ data.cert.createdAt }}</div>
      </div>
    </template>

    <div v-loading="loading" class="dlg-body">
      <template v-if="data">
        <el-alert
          v-if="data.cert.status === 'rejected'"
          type="error"
          :closable="false"
          show-icon
          :title="'驳回原因：' + (data.cert.rejectReason || '未填写')"
          class="mb"
        />
        <el-alert
          v-if="data.cert.status === 'revoked'"
          type="warning"
          :closable="false"
          show-icon
          :title="'撤销原因：' + (data.cert.revokeReason || '未填写')"
          class="mb"
        />
        <el-alert
          v-if="data.cert.expired"
          type="warning"
          :closable="false"
          show-icon
          :title="'该证书已超过有效期（' + data.cert.validUntil + '）'"
          class="mb"
        />

        <div class="info-grid">
          <div class="cell"><span>姓名</span><b>{{ data.cert.studentName }}</b></div>
          <div class="cell"><span>学号</span><b>{{ data.cert.studentNo }}</b></div>
          <div class="cell"><span>专业</span><b>{{ data.cert.major }}</b></div>
          <div class="cell"><span>学位</span><b>{{ data.cert.degree }}</b></div>
          <div class="cell"><span>毕业时间</span><b>{{ data.cert.graduateDate }}</b></div>
          <div class="cell"><span>有效期至</span><b>{{ data.cert.validUntil || '长期有效' }}</b></div>
          <div class="cell"><span>文件哈希</span>
            <span class="hash-chip mono" @click="copyText(data.cert.fileHash)">{{ shortHash(data.cert.fileHash, 10, 10) }}</span>
          </div>
          <div class="cell"><span>附件</span>
            <a v-if="data.cert.filePath" :href="data.cert.filePath" target="_blank" class="link">查看扫描件</a>
            <b v-else class="muted">{{ data.cert.fileName }}</b>
          </div>
        </div>

        <div class="block-card">
          <div class="block-head">
            <div class="block-title">
              <el-icon><Link /></el-icon> 链上存证证据
            </div>
            <el-tag v-if="data.block" :type="data.block.hashOk ? 'success' : 'danger'" effect="light" round size="small">
              {{ data.block.hashOk ? '哈希校验一致' : '哈希校验失败' }}
            </el-tag>
          </div>
          <div v-if="!data.block" class="muted">暂无链上记录</div>
          <template v-else>
            <div class="block-row">
              <span class="k">区块高度</span>
              <span class="v mono">#{{ data.block.index }}</span>
            </div>
            <div class="block-row">
              <span class="k">timestamp</span>
              <span class="v mono">{{ data.block.timestamp }} · {{ data.block.timestampText }}</span>
            </div>
            <div class="block-row">
              <span class="k">prevHash</span>
              <span class="v hash-chip mono" @click="copyText(data.block.prevHash)">{{ data.block.prevHash }}</span>
            </div>
            <div class="block-row">
              <span class="k">hash</span>
              <span class="v hash-chip mono" @click="copyText(data.block.hash)">{{ data.block.hash }}</span>
            </div>
            <div class="block-row">
              <span class="k">data</span>
              <pre class="data-pre">{{ prettyData(data.block.data) }}</pre>
            </div>
            <div class="block-row">
              <span class="k">三节点共识</span>
              <span class="v">
                <el-tag v-for="(n, i) in data.block.consensus" :key="i" size="small" round
                        :type="n.valid ? 'success' : 'danger'" effect="light" class="consensus-tag">
                  {{ n.node }} · {{ n.valid ? '通过' : '弃权' }}
                </el-tag>
              </span>
            </div>
          </template>
        </div>

        <div class="extra-row">
          <div class="qr-box">
            <img v-if="qrUrl" :src="qrUrl" alt="二维码" />
            <div v-else class="qr-loading">二维码生成中…</div>
            <div class="muted qr-tip">扫码即可校验</div>
          </div>
          <div class="version-box">
            <div class="block-title"><el-icon><Files /></el-icon> 版本历史</div>
            <el-timeline class="ver-timeline">
              <el-timeline-item
                v-for="v in data.versions"
                :key="v.id"
                :timestamp="v.createdAt"
                :type="v.version === data.cert.version ? 'primary' : 'info'"
                size="normal"
              >
                <div class="ver-line">
                  <b>V{{ v.version }}</b>
                  <el-tag size="small" :type="statusType(v.status)" effect="light" round>{{ v.statusText }}</el-tag>
                  <span class="muted mono">{{ shortHash(v.chainHash) }}</span>
                </div>
              </el-timeline-item>
            </el-timeline>
          </div>
        </div>
      </template>
    </div>

    <template #footer>
      <div class="dlg-foot">
        <el-button round @click="$emit('update:modelValue', false)">关闭</el-button>
        <el-button round type="primary" @click="downloadPdf">
          <el-icon class="mr"><Download /></el-icon>下载 PDF 凭证
        </el-button>
      </div>
    </template>
  </el-dialog>
</template>

<script setup>
import { ref, watch } from 'vue'
import { ElMessage } from 'element-plus'
import http from '@/api/http'
import { downloadFile, fetchObjectUrl } from '@/api/download'
import { copyText, shortHash, statusType } from '@/utils/format'

const props = defineProps({
  modelValue: Boolean,
  certId: [Number, String]
})
defineEmits(['update:modelValue'])

const loading = ref(false)
const data = ref(null)
const qrUrl = ref('')

const load = async () => {
  if (!props.certId) return
  loading.value = true
  try {
    data.value = await http.get(`/certs/${props.certId}`)
    if (qrUrl.value) URL.revokeObjectURL(qrUrl.value)
    qrUrl.value = await fetchObjectUrl(`/certs/${props.certId}/qrcode`)
  } finally {
    loading.value = false
  }
}

watch(() => props.certId, () => {
  if (props.modelValue) load()
})

const prettyData = (s) => {
  try {
    return JSON.stringify(JSON.parse(s), null, 2)
  } catch {
    return s
  }
}

const downloadPdf = async () => {
  try {
    await downloadFile(`/certs/${props.certId}/pdf`, `存证凭证-${data.value.cert.certNo}.pdf`)
    ElMessage.success('PDF 凭证已开始下载')
  } catch {
    /* ignore */
  }
}
</script>

<style scoped>
.dlg-head {
  display: flex;
  flex-direction: column;
  gap: 5px;
}

.dlg-title {
  display: flex;
  align-items: center;
  gap: 9px;
}

.dlg-body {
  max-height: 66vh;
  overflow-y: auto;
  padding-right: 6px;
}

.mb {
  margin-bottom: 12px;
  border-radius: 12px;
}

.info-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 1px;
  background: rgba(148, 168, 195, 0.16);
  border-radius: 14px;
  overflow: hidden;
  margin-bottom: 16px;
}

.cell {
  background: rgba(255, 255, 255, 0.86);
  padding: 11px 14px;
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.cell span {
  font-size: 11.5px;
  color: var(--ink-3);
}

.cell b {
  font-size: 13px;
  font-weight: 650;
}

.link {
  font-size: 13px;
  color: #0a84ff;
}

.block-card {
  background: rgba(255, 255, 255, 0.72);
  border: 1px solid rgba(255, 255, 255, 0.95);
  border-radius: 16px;
  padding: 14px 16px;
  margin-bottom: 16px;
}

.block-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 10px;
}

.block-title {
  display: flex;
  align-items: center;
  gap: 7px;
  font-size: 13px;
  font-weight: 700;
}

.block-title .el-icon {
  color: #0a84ff;
}

.block-row {
  display: flex;
  gap: 12px;
  padding: 6px 0;
  border-bottom: 1px dashed rgba(148, 168, 195, 0.2);
  align-items: flex-start;
}

.block-row:last-child {
  border-bottom: none;
}

.block-row .k {
  flex: 0 0 82px;
  font-size: 11.5px;
  color: var(--ink-3);
  padding-top: 2px;
}

.block-row .v {
  min-width: 0;
  flex: 1;
  font-size: 12px;
  word-break: break-all;
}

.data-pre {
  margin: 0;
  font-family: 'SF Mono', Consolas, monospace;
  font-size: 11px;
  line-height: 1.65;
  color: #2b4a6f;
  background: rgba(10, 132, 255, 0.05);
  padding: 9px 11px;
  border-radius: 9px;
  max-height: 180px;
  overflow: auto;
  white-space: pre-wrap;
}

.consensus-tag {
  margin: 2px 4px 2px 0;
}

.extra-row {
  display: flex;
  gap: 18px;
  align-items: flex-start;
}

.qr-box {
  text-align: center;
  flex: 0 0 128px;
}

.qr-box img {
  width: 120px;
  height: 120px;
  border-radius: 12px;
  background: #fff;
  padding: 6px;
  box-shadow: 0 14px 30px -22px rgba(23, 48, 82, 0.6);
}

.qr-loading {
  width: 120px;
  height: 120px;
  display: grid;
  place-items: center;
  font-size: 11px;
  color: var(--ink-3);
  background: rgba(255, 255, 255, 0.7);
  border-radius: 12px;
}

.qr-tip {
  margin-top: 6px;
  font-size: 11px;
}

.version-box {
  flex: 1;
  min-width: 0;
}

.ver-timeline {
  padding-left: 4px;
  margin-top: 10px;
  max-height: 210px;
  overflow-y: auto;
}

.ver-line {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 12px;
}

.dlg-foot {
  display: flex;
  justify-content: flex-end;
  gap: 10px;
}

.mr {
  margin-right: 5px;
}
</style>
