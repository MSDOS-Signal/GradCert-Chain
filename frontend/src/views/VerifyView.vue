<template>
  <div class="verify-page">
    <section class="hero glass fade-up">
      <div class="hero-glow"></div>
      <div class="hero-content">
        <div class="hero-tag">
          <span class="dot"></span>
          {{ auth.isLogin ? '在线校验通道' : '公开校验通道 · 无需登录' }}
        </div>
        <h1 class="hero-title">毕业证真伪校验</h1>
        <p class="hero-sub">
          输入证书编号、扫描二维码、粘贴链上哈希或直接上传毕业证文件，秒级比对区块链存证
        </p>

        <div class="method-tabs">
          <button
            v-for="m in methods"
            :key="m.key"
            class="method-tab"
            :class="{ active: method === m.key }"
            @click="method = m.key"
          >
            <el-icon><component :is="m.icon" /></el-icon>
            <span>{{ m.label }}</span>
          </button>
        </div>

        <div class="verify-box">
          <!-- 证书编号 -->
          <div v-if="method === 'CERT_NO'" class="input-row">
            <el-input
              v-model="certNo"
              size="large"
              placeholder="请输入证书编号，例如 XHXX-2024-BC-0001"
              clearable
              class="big-input"
              @keyup.enter="doVerify"
            >
              <template #prefix><el-icon><Tickets /></el-icon></template>
            </el-input>
            <el-button type="primary" size="large" round :loading="loading" @click="doVerify">
              立即校验
            </el-button>
          </div>

          <!-- 二维码 -->
          <div v-else-if="method === 'QR'" class="qr-panel">
            <div class="qr-hint">
              <div class="qr-frame">
                <div class="scan-line"></div>
                <el-icon class="qr-icon"><FullScreen /></el-icon>
              </div>
              <div>
                <div class="qr-title">扫码 / 粘贴二维码内容</div>
                <div class="muted">使用手机扫描 PDF 凭证或存证页面上的二维码，将解析结果粘贴到下方输入框</div>
              </div>
            </div>
            <div class="input-row">
              <el-input
                v-model="qrRaw"
                size="large"
                placeholder="粘贴二维码内容，如 http://localhost:5173/verify?certNo=XHXX-2024-BC-0001"
                class="big-input"
                clearable
              />
              <el-button type="primary" size="large" round :loading="loading" @click="doVerify">解析并校验</el-button>
            </div>
          </div>

          <!-- 链上哈希 -->
          <div v-else-if="method === 'CHAIN_HASH'" class="input-row">
            <el-input
              v-model="hashInput"
              size="large"
              placeholder="粘贴 64 位区块哈希或文件哈希"
              clearable
              class="big-input mono"
              @keyup.enter="doVerify"
            >
              <template #prefix><el-icon><Link /></el-icon></template>
            </el-input>
            <el-button type="primary" size="large" round :loading="loading" @click="doVerify">
              校验哈希
            </el-button>
          </div>

          <!-- 文件哈希 -->
          <div v-else class="file-panel">
            <el-upload
              drag
              :auto-upload="false"
              :show-file-list="false"
              accept="image/*,.pdf"
              :on-change="onFile"
            >
              <div class="upload-inner">
                <div class="upload-icon"><el-icon><UploadFilled /></el-icon></div>
                <div class="upload-text">
                  将毕业证文件拖到此处，或<em>点击选择</em>
                </div>
                <div class="muted">系统将在浏览器本地计算 SHA-256，再与链上存证比对</div>
              </div>
            </el-upload>
            <transition name="page">
              <div v-if="file" class="file-strip">
                <el-icon class="file-ic"><Document /></el-icon>
                <div class="file-info">
                  <div class="file-name">{{ file.name }}</div>
                  <div class="muted mono">{{ shortHash(fileHash, 16, 16) }}</div>
                </div>
                <el-button type="primary" round :loading="loading" @click="doVerify">校验该文件</el-button>
              </div>
            </transition>
          </div>
        </div>

        <div class="quick-row">
          <span class="muted">演示数据：</span>
          <button class="quick-chip" @click="useDemo('XHXX-2024-BC-0001')">XHXX-2024-BC-0001（有效）</button>
          <button class="quick-chip" @click="useDemo('XHXX-2024-BC-0003')">XHXX-2024-BC-0003（待审核）</button>
          <button class="quick-chip" @click="useDemo('XHXX-9999-BC-0000')">不存在的编号</button>
        </div>
      </div>
    </section>

    <div class="grid-cards">
      <div class="glass card-pad feature-card fade-up" v-for="(f, i) in features" :key="i" :style="{ animationDelay: i * 0.08 + 's' }">
        <div class="feature-icon"><el-icon><component :is="f.icon" /></el-icon></div>
        <div class="feature-title">{{ f.title }}</div>
        <div class="feature-desc">{{ f.desc }}</div>
      </div>
    </div>

    <div class="glass card-pad live-card fade-up">
      <div class="flex-between">
        <div>
          <div class="title-lg">链上存证概况</div>
          <div class="muted">所有校验记录均留痕，可追溯校验人、方式与结果</div>
        </div>
        <el-button round @click="$router.push(auth.isLogin ? '/chain' : '/login')">
          <el-icon class="mr"><Link /></el-icon>浏览区块链
        </el-button>
      </div>
      <div class="live-stats">
        <div class="live-item">
          <div class="live-num count-num">{{ chainHeight }}</div>
          <div class="live-label">链上区块高度</div>
        </div>
        <div class="live-item">
          <div class="live-num count-num">{{ methods.length }}</div>
          <div class="live-label">支持校验方式</div>
        </div>
        <div class="live-item">
          <div class="live-num count-num">SHA-256</div>
          <div class="live-label">哈希算法</div>
        </div>
        <div class="live-item">
          <div class="live-num count-num">2/3</div>
          <div class="live-label">多节点共识阈值</div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import http from '@/api/http'
import { useAuthStore } from '@/stores/auth'
import { sha256HexOfFile, shortHash } from '@/utils/format'

const auth = useAuthStore()
const route = useRoute()
const router = useRouter()

const method = ref('CERT_NO')
const certNo = ref('')
const qrRaw = ref('')
const hashInput = ref('')
const file = ref(null)
const fileHash = ref('')
const loading = ref(false)
const chainHeight = ref(0)

const methods = [
  { key: 'CERT_NO', label: '证书编号', icon: 'Tickets' },
  { key: 'QR', label: '二维码', icon: 'FullScreen' },
  { key: 'CHAIN_HASH', label: '链上哈希', icon: 'Link' },
  { key: 'FILE_HASH', label: '文件校验', icon: 'Document' }
]

const features = [
  { icon: 'Lock', title: '不可篡改', desc: '文件 SHA-256 指纹随业务数据一并写入区块，任何改动都会导致校验失败。' },
  { icon: 'Connection', title: '链式存证', desc: '每条记录包含 index、prevHash、timestamp、data、hash 五字段，前后哈希环环相扣。' },
  { icon: 'Medal', title: '教务审核', desc: '存证需经教务处审核通过后才生效，状态流转全程留痕、可追溯。' },
  { icon: 'Clock', title: '校验留痕', desc: '每次校验都会记录方式、结果与操作人，方便后续审计与统计分析。' }
]

const useDemo = (no) => {
  method.value = 'CERT_NO'
  certNo.value = no
  doVerify()
}

const onFile = async (uploadFile) => {
  const raw = uploadFile.raw
  if (!raw) return
  file.value = raw
  fileHash.value = await sha256HexOfFile(raw)
}

const parseQr = (raw) => {
  const text = (raw || '').trim()
  if (!text) return ''
  const m = text.match(/certNo=([^&]+)/)
  if (m) return decodeURIComponent(m[1])
  if (/^[A-Za-z0-9\-_]+$/.test(text)) return text
  return ''
}

const goResult = (data) => {
  sessionStorage.setItem('verifyResult', JSON.stringify(data))
  router.push({ path: '/verify/result', query: { from: 'verify' } })
}

const doVerify = async () => {
  loading.value = true
  try {
    let res
    if (method.value === 'CERT_NO') {
      if (!certNo.value.trim()) {
        ElMessage.warning('请输入证书编号')
        return
      }
      res = await http.get('/public/verify', { params: { certNo: certNo.value.trim(), method: 'CERT_NO' } })
    } else if (method.value === 'QR') {
      const no = parseQr(qrRaw.value)
      if (!no) {
        ElMessage.warning('无法从二维码内容中解析出证书编号')
        return
      }
      res = await http.get('/public/verify', { params: { certNo: no, method: 'QR' } })
    } else if (method.value === 'CHAIN_HASH') {
      if (!hashInput.value.trim()) {
        ElMessage.warning('请粘贴哈希值')
        return
      }
      res = await http.get('/public/verify/hash', { params: { hash: hashInput.value.trim() } })
    } else {
      if (!file.value) {
        ElMessage.warning('请先选择需要校验的文件')
        return
      }
      const fd = new FormData()
      fd.append('file', file.value)
      res = await http.post('/public/verify/file', fd)
    }
    goResult(res)
  } finally {
    loading.value = false
  }
}

onMounted(async () => {
  if (route.query.certNo) {
    certNo.value = route.query.certNo
    if (route.query.method === 'QR') method.value = 'QR'
    qrRaw.value = `http://localhost:5173/verify?certNo=${route.query.certNo}`
  }
  try {
    const r = await http.get('/chain/blocks')
    chainHeight.value = r.height
  } catch {
    try {
      const p = await http.get('/public/stats')
      chainHeight.value = p ? 6 : 0
    } catch {
      chainHeight.value = 0
    }
  }
  if (route.query.auto === '1') doVerify()
})
</script>

<style scoped>
.verify-page {
  display: flex;
  flex-direction: column;
  gap: 18px;
}

.hero {
  position: relative;
  border-radius: 28px;
  padding: 34px 40px 30px;
  overflow: hidden;
}

.hero-glow {
  position: absolute;
  width: 460px;
  height: 460px;
  right: -120px;
  top: -180px;
  border-radius: 50%;
  background: radial-gradient(circle, rgba(10, 132, 255, 0.22), transparent 65%);
  filter: blur(30px);
  animation: blobFloat 18s ease-in-out infinite alternate;
}

.hero-content {
  position: relative;
}

.hero-tag {
  display: inline-flex;
  align-items: center;
  gap: 7px;
  font-size: 11.5px;
  font-weight: 600;
  color: #0a6fd1;
  background: rgba(10, 132, 255, 0.09);
  border: 1px solid rgba(10, 132, 255, 0.18);
  padding: 5px 11px;
  border-radius: 99px;
}

.hero-tag .dot {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: #30d158;
  box-shadow: 0 0 0 3px rgba(48, 209, 88, 0.2);
  animation: glowPulse 2s ease-in-out infinite;
}

@keyframes glowPulse {
  0%, 100% { opacity: 0.6; transform: scale(1); }
  50% { opacity: 1; transform: scale(1.3); }
}

.hero-title {
  font-size: 38px;
  font-weight: 800;
  letter-spacing: -1.2px;
  margin: 14px 0 8px;
  background: linear-gradient(100deg, #0d1b2a, #16457a 55%, #0a84ff);
  -webkit-background-clip: text;
  background-clip: text;
  -webkit-text-fill-color: transparent;
}

.hero-sub {
  color: var(--ink-2);
  font-size: 14px;
  margin: 0 0 22px;
  line-height: 1.7;
}

.method-tabs {
  display: inline-flex;
  gap: 4px;
  padding: 5px;
  border-radius: 15px;
  background: rgba(238, 243, 251, 0.86);
  margin-bottom: 16px;
  flex-wrap: wrap;
}

.method-tab {
  display: flex;
  align-items: center;
  gap: 7px;
  border: none;
  background: transparent;
  font-family: inherit;
  font-size: 13px;
  font-weight: 600;
  color: var(--ink-2);
  padding: 9px 16px;
  border-radius: 11px;
  cursor: pointer;
  transition: all 0.4s var(--ease-spring);
}

.method-tab:hover {
  color: var(--ink);
}

.method-tab.active {
  background: #fff;
  color: #0a6fd1;
  box-shadow: 0 10px 22px -14px rgba(23, 48, 82, 0.7);
}

.verify-box {
  margin-top: 4px;
}

.input-row {
  display: flex;
  gap: 10px;
  max-width: 780px;
}

.big-input :deep(.el-input__wrapper) {
  height: 50px;
  border-radius: 14px !important;
  font-size: 14px;
}

.input-row .el-button {
  height: 50px;
  padding: 0 26px;
}

.qr-panel {
  display: flex;
  flex-direction: column;
  gap: 12px;
  max-width: 780px;
}

.qr-hint {
  display: flex;
  align-items: center;
  gap: 16px;
}

.qr-frame {
  position: relative;
  width: 72px;
  height: 72px;
  border-radius: 18px;
  border: 2px solid rgba(10, 132, 255, 0.35);
  display: grid;
  place-items: center;
  background: rgba(255, 255, 255, 0.7);
  overflow: hidden;
  flex: 0 0 72px;
}

.qr-icon {
  font-size: 30px;
  color: #0a84ff;
  opacity: 0.6;
}

.scan-line {
  position: absolute;
  left: 0;
  right: 0;
  height: 2px;
  background: linear-gradient(90deg, transparent, #30d5c8, transparent);
  box-shadow: 0 0 10px #30d5c8;
  animation: scan 2.4s ease-in-out infinite;
}

@keyframes scan {
  0%, 100% { top: 8px; }
  50% { top: 60px; }
}

.qr-title {
  font-size: 13.5px;
  font-weight: 700;
  margin-bottom: 4px;
}

.file-panel :deep(.el-upload-dragger) {
  padding: 22px 16px;
  background: rgba(255, 255, 255, 0.5);
}

.upload-inner {
  display: grid;
  justify-items: center;
  gap: 6px;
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

.file-strip {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-top: 12px;
  padding: 12px 16px;
  border-radius: 14px;
  background: rgba(255, 255, 255, 0.78);
  border: 1px solid rgba(255, 255, 255, 0.95);
}

.file-ic {
  font-size: 22px;
  color: #0a84ff;
}

.file-info {
  flex: 1;
  min-width: 0;
}

.file-name {
  font-size: 13px;
  font-weight: 650;
}

.quick-row {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-top: 16px;
  flex-wrap: wrap;
}

.quick-chip {
  border: 1px solid rgba(148, 168, 195, 0.3);
  background: rgba(255, 255, 255, 0.6);
  font-family: inherit;
  font-size: 11.5px;
  color: var(--ink-2);
  padding: 5px 11px;
  border-radius: 99px;
  cursor: pointer;
  transition: all 0.3s var(--ease-spring);
}

.quick-chip:hover {
  background: #fff;
  color: #0a6fd1;
  border-color: rgba(10, 132, 255, 0.35);
  transform: translateY(-1px);
}

.feature-card {
  border-radius: 20px;
}

.feature-icon {
  width: 38px;
  height: 38px;
  border-radius: 12px;
  display: grid;
  place-items: center;
  font-size: 18px;
  color: #0a84ff;
  background: rgba(10, 132, 255, 0.1);
  margin-bottom: 11px;
}

.feature-title {
  font-size: 14px;
  font-weight: 700;
  margin-bottom: 6px;
}

.feature-desc {
  font-size: 12.5px;
  color: var(--ink-2);
  line-height: 1.65;
}

.live-card {
  border-radius: 22px;
}

.live-stats {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(150px, 1fr));
  gap: 12px;
  margin-top: 16px;
}

.live-item {
  padding: 14px 16px;
  border-radius: 15px;
  background: rgba(255, 255, 255, 0.65);
  border: 1px solid rgba(255, 255, 255, 0.95);
}

.live-num {
  font-size: 22px;
  font-weight: 750;
  letter-spacing: -0.6px;
  background: linear-gradient(120deg, #0a84ff, #30d5c8);
  -webkit-background-clip: text;
  background-clip: text;
  -webkit-text-fill-color: transparent;
}

.live-label {
  font-size: 11.5px;
  color: var(--ink-3);
  margin-top: 2px;
}

.mr {
  margin-right: 5px;
}

@media (max-width: 760px) {
  .hero {
    padding: 24px 20px;
  }
  .hero-title {
    font-size: 27px;
  }
  .input-row {
    flex-direction: column;
  }
}
</style>
