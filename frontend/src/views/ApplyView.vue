<template>
  <div class="apply-page">
    <!-- 顶部标题 -->
    <div class="page-head fade-up">
      <div>
        <h1 class="title-xl">存证申请</h1>
        <p class="muted">
          填写毕业证信息并上传扫描件，系统将计算文件 SHA-256 指纹，经三节点共识后写入区块链
        </p>
      </div>
      <el-tag class="head-tag" effect="light" round>
        <el-icon><Lock /></el-icon>
        文件哈希本地预计算
      </el-tag>
    </div>

    <div class="apply-grid">
      <!-- 表单 -->
      <section class="glass card-pad form-card fade-up">
        <div class="section-title">
          <span class="num">01</span> 证书信息
        </div>
        <el-form ref="formRef" :model="form" :rules="rules" label-position="top" class="form">
          <div class="grid-2">
            <el-form-item label="姓名" prop="studentName">
              <el-input v-model="form.studentName" placeholder="请输入毕业证上的姓名" />
            </el-form-item>
            <el-form-item label="学号" prop="studentNo">
              <el-input v-model="form.studentNo" placeholder="请输入学号" />
            </el-form-item>
            <el-form-item label="专业" prop="major">
              <el-input v-model="form.major" placeholder="如：区块链技术应用" />
            </el-form-item>
            <el-form-item label="学位 / 学历" prop="degree">
              <el-select v-model="form.degree" placeholder="请选择" style="width: 100%">
                <el-option label="专科" value="专科" />
                <el-option label="本科 · 学士" value="本科 · 学士" />
                <el-option label="硕士研究生" value="硕士研究生" />
              </el-select>
            </el-form-item>
            <el-form-item label="毕业时间" prop="graduateDate">
              <el-date-picker
                v-model="form.graduateDate"
                type="date"
                value-format="YYYY-MM-DD"
                placeholder="选择毕业时间"
                style="width: 100%"
              />
            </el-form-item>
            <el-form-item label="证书编号" prop="certNo">
              <el-input v-model="form.certNo" placeholder="如 XHXX-2026-BC-0001">
                <template #append>
                  <el-button @click="genCertNo">自动生成</el-button>
                </template>
              </el-input>
            </el-form-item>
            <el-form-item label="有效期至（可选）">
              <el-date-picker
                v-model="form.validUntil"
                type="date"
                value-format="YYYY-MM-DD"
                placeholder="不填则长期有效"
                style="width: 100%"
              />
            </el-form-item>
          </div>
        </el-form>

        <div class="section-title mt-sect">
          <span class="num">02</span> 上传毕业证扫描件
        </div>
        <el-upload
          v-show="!file"
          class="uploader"
          drag
          :auto-upload="false"
          :show-file-list="false"
          accept="image/*,.pdf"
          :on-change="onFileChange"
        >
          <div class="upload-inner">
            <div class="upload-icon"><el-icon><UploadFilled /></el-icon></div>
            <div class="upload-text">将毕业证照片拖到此处，或<em>点击选择文件</em></div>
            <div class="muted">支持 JPG / PNG / PDF，单个文件不超过 20MB</div>
          </div>
        </el-upload>

        <transition name="page">
          <div v-if="file" class="file-card">
            <div class="file-preview">
              <img v-if="previewUrl" :src="previewUrl" alt="预览" />
              <div v-else class="pdf-box"><el-icon><Document /></el-icon></div>
            </div>
            <div class="file-meta">
              <div class="file-name">{{ file.name }}</div>
              <div class="muted">{{ bytesText(file.size) }} · SHA-256 指纹已计算</div>
              <div class="hash-line">
                <span class="hash-chip mono" @click="copyText(localHash)">
                  {{ localHash }}
                  <el-icon><CopyDocument /></el-icon>
                </span>
              </div>
            </div>
            <button class="file-remove" @click="clearFile"><el-icon><Close /></el-icon></button>
          </div>
        </transition>

        <div class="actions">
          <el-button type="primary" size="large" round :loading="submitting" @click="submit">
            <el-icon class="mr"><Upload /></el-icon>
            {{ submitting ? '正在上链…' : '提交存证申请' }}
          </el-button>
          <el-button size="large" round @click="reset">重置表单</el-button>
        </div>
      </section>

      <!-- 右侧说明 / 结果 -->
      <aside class="side">
        <div class="glass card-pad flow-card fade-up">
          <div class="section-title"><span class="num">03</span> 存证流程</div>
          <div class="flow">
            <div
              v-for="(s, i) in steps"
              :key="i"
              class="flow-item"
              :class="{ done: stepDone(i), active: currentStep === i }"
            >
              <div class="flow-dot">
                <el-icon v-if="stepDone(i)"><Check /></el-icon>
                <span v-else>{{ i + 1 }}</span>
              </div>
              <div class="flow-body">
                <div class="flow-title">{{ s.title }}</div>
                <div class="flow-sub">{{ s.sub }}</div>
              </div>
            </div>
          </div>
        </div>

        <div v-if="result" class="glass card-pad result-card fade-up">
          <div class="result-head">
            <div class="ok-badge"><el-icon><Select /></el-icon></div>
            <div>
              <div class="title-lg">存证已上链</div>
              <div class="muted">等待教务处审核后即可对外校验</div>
            </div>
          </div>

          <div class="result-metrics">
            <div class="metric">
              <div class="metric-label">区块高度</div>
              <div class="metric-value count-num">#{{ result.blockIndex }}</div>
            </div>
            <div class="metric">
              <div class="metric-label">记录编号</div>
              <div class="metric-value">{{ result.record.certNo }}</div>
            </div>
          </div>

          <div class="kv">
            <span class="k">区块哈希</span>
            <span class="hash-chip mono" @click="copyText(result.hash)">
              {{ shortHash(result.hash, 12, 12) }}
              <el-icon><CopyDocument /></el-icon>
            </span>
          </div>
          <div class="kv">
            <span class="k">文件哈希</span>
            <span class="hash-chip mono" @click="copyText(result.record.fileHash)">
              {{ shortHash(result.record.fileHash, 12, 12) }}
              <el-icon><CopyDocument /></el-icon>
            </span>
          </div>

          <div class="consensus">
            <div class="consensus-title">
              三节点共识
              <span class="pass">{{ passCount }}/3 通过</span>
            </div>
            <div class="node-list">
              <div
                v-for="(n, i) in result.consensus"
                :key="i"
                class="node-row"
                :style="{ animationDelay: i * 0.18 + 's' }"
              >
                <span class="node-state" :class="n.valid ? 'ok' : 'bad'">
                  <el-icon><component :is="n.valid ? 'Check' : 'Close'" /></el-icon>
                </span>
                <span class="node-name">{{ n.node }}</span>
                <span class="node-msg muted">{{ n.message }}</span>
              </div>
            </div>
          </div>

          <div class="result-actions">
            <el-button type="primary" round @click="$router.push('/my-certs')">查看我的存证</el-button>
            <el-button round @click="$router.push('/chain')">浏览区块链</el-button>
          </div>
        </div>

        <div v-else class="glass card-pad tip-card fade-up">
          <div class="tip-title"><el-icon><MagicStick /></el-icon> 存证小贴士</div>
          <ul class="tip-list">
            <li>文件哈希在浏览器本地用 SHA-256 预计算，与服务端复核一致才会写入区块链。</li>
            <li>每条链记录包含 index、prevHash、timestamp、data、hash 五个字段。</li>
            <li>哈希规则：<code>SHA-256(index + prevHash + timestamp + data)</code>。</li>
            <li>提交后状态为「待审核」，教务处审核通过后才可作为有效证明对外出示。</li>
          </ul>
        </div>
      </aside>
    </div>
  </div>
</template>

<script setup>
import { computed, onBeforeUnmount, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import http from '@/api/http'
import { bytesText, copyText, sha256HexOfFile, shortHash } from '@/utils/format'

const formRef = ref()
const submitting = ref(false)
const file = ref(null)
const localHash = ref('')
const previewUrl = ref('')
const result = ref(null)
const currentStep = ref(0)

const form = reactive({
  studentName: '',
  studentNo: '',
  major: '',
  degree: '专科',
  graduateDate: '',
  certNo: '',
  validUntil: ''
})

const rules = {
  studentName: [{ required: true, message: '请输入姓名', trigger: 'blur' }],
  studentNo: [{ required: true, message: '请输入学号', trigger: 'blur' }],
  major: [{ required: true, message: '请输入专业', trigger: 'blur' }],
  degree: [{ required: true, message: '请选择学位', trigger: 'change' }],
  graduateDate: [{ required: true, message: '请选择毕业时间', trigger: 'change' }],
  certNo: [{ required: true, message: '请输入或生成证书编号', trigger: 'blur' }]
}

const steps = [
  { title: '填写证书信息', sub: '姓名、学号、专业、学位等业务字段' },
  { title: '上传毕业证扫描件', sub: '浏览器本地计算 SHA-256 文件指纹' },
  { title: '生成链上记录', sub: 'index / prevHash / timestamp / data / hash' },
  { title: '三节点共识验证', sub: '2/3 节点通过后写入区块链' },
  { title: '等待教务处审核', sub: '审核通过后存证正式生效' }
]

const stepDone = (i) => {
  if (result.value) return true
  if (i === 0) return !!form.studentName && !!form.certNo
  if (i === 1) return !!file.value
  return false
}

const passCount = computed(() => (result.value?.consensus || []).filter((n) => n.valid).length)

const genCertNo = () => {
  const y = new Date().getFullYear()
  const rand = String(Math.floor(Math.random() * 9000) + 1000)
  form.certNo = `XHXX-${y}-BC-${rand}`
}

const onFileChange = async (uploadFile) => {
  const raw = uploadFile.raw
  if (!raw) return
  if (raw.size > 20 * 1024 * 1024) {
    ElMessage.error('文件不能超过 20MB')
    return
  }
  file.value = raw
  result.value = null
  currentStep.value = 1
  if (previewUrl.value) URL.revokeObjectURL(previewUrl.value)
  previewUrl.value = raw.type.startsWith('image/') ? URL.createObjectURL(raw) : ''
  localHash.value = '计算中…'
  localHash.value = await sha256HexOfFile(raw)
  currentStep.value = 2
  ElMessage.success('文件 SHA-256 指纹已生成')
}

const clearFile = () => {
  file.value = null
  localHash.value = ''
  if (previewUrl.value) URL.revokeObjectURL(previewUrl.value)
  previewUrl.value = ''
  currentStep.value = 0
}

const submit = async () => {
  try {
    await formRef.value.validate()
  } catch {
    ElMessage.warning('请完整填写证书信息')
    return
  }
  if (!file.value) {
    ElMessage.warning('请上传毕业证扫描件')
    return
  }
  submitting.value = true
  currentStep.value = 3
  try {
    const fd = new FormData()
    Object.entries(form).forEach(([k, v]) => {
      if (v) fd.append(k, v)
    })
    fd.append('file', file.value)
    const data = await http.post('/certs/submit', fd, {
      headers: { 'Content-Type': 'multipart/form-data' }
    })
    result.value = data
    currentStep.value = 4
    ElMessage.success('存证已上链，等待教务处审核')
  } catch {
    currentStep.value = 2
  } finally {
    submitting.value = false
  }
}

const reset = () => {
  formRef.value?.resetFields()
  clearFile()
  result.value = null
  currentStep.value = 0
}

onBeforeUnmount(() => {
  if (previewUrl.value) URL.revokeObjectURL(previewUrl.value)
})
</script>

<style scoped>
.apply-page {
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
  line-height: 1.6;
}

.head-tag {
  background: rgba(255, 255, 255, 0.7);
  border: 1px solid rgba(255, 255, 255, 0.9);
  color: var(--ink-2);
  padding: 8px 14px;
  height: auto;
}

.apply-grid {
  display: grid;
  grid-template-columns: minmax(0, 1fr) 360px;
  gap: 18px;
  align-items: start;
}

.form-card {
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

.mt-sect {
  margin-top: 26px;
}

.grid-2 {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 0 16px;
}

.uploader :deep(.el-upload-dragger) {
  padding: 26px 16px;
}

.upload-inner {
  display: grid;
  justify-items: center;
  gap: 8px;
}

.upload-icon {
  font-size: 34px;
  color: #0a84ff;
  animation: bounceIcon 2.6s ease-in-out infinite;
}

@keyframes bounceIcon {
  0%, 100% { transform: translateY(0); }
  50% { transform: translateY(-5px); }
}

.upload-text {
  font-size: 13.5px;
  color: var(--ink-2);
}

.upload-text em {
  color: #0a84ff;
  font-style: normal;
  font-weight: 650;
}

.file-card {
  position: relative;
  display: flex;
  gap: 14px;
  align-items: center;
  margin-top: 14px;
  padding: 13px;
  border-radius: 16px;
  background: rgba(255, 255, 255, 0.7);
  border: 1px solid rgba(255, 255, 255, 0.95);
  box-shadow: 0 18px 36px -26px rgba(23, 48, 82, 0.5);
  animation: fadeUp 0.5s var(--ease-spring);
}

.file-preview {
  width: 92px;
  height: 66px;
  border-radius: 11px;
  overflow: hidden;
  background: #eef3fb;
  display: grid;
  place-items: center;
  flex: 0 0 auto;
}

.file-preview img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.pdf-box {
  font-size: 26px;
  color: #ff453a;
}

.file-meta {
  min-width: 0;
  flex: 1;
}

.file-name {
  font-size: 13px;
  font-weight: 650;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.hash-line {
  margin-top: 8px;
}

.file-remove {
  position: absolute;
  right: 10px;
  top: 10px;
  width: 26px;
  height: 26px;
  border-radius: 9px;
  border: none;
  background: rgba(255, 69, 58, 0.1);
  color: #ff453a;
  cursor: pointer;
  display: grid;
  place-items: center;
  transition: all 0.3s var(--ease-soft);
}

.file-remove:hover {
  background: rgba(255, 69, 58, 0.2);
  transform: rotate(90deg);
}

.actions {
  display: flex;
  gap: 12px;
  margin-top: 24px;
}

.mr {
  margin-right: 6px;
}

/* 侧栏 */
.side {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.flow-card,
.tip-card,
.result-card {
  border-radius: 24px;
}

.flow {
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.flow-item {
  display: flex;
  gap: 12px;
  padding: 9px 0;
  opacity: 0.55;
  transition: all 0.5s var(--ease-spring);
}

.flow-item.done,
.flow-item.active {
  opacity: 1;
}

.flow-item.active .flow-dot {
  transform: scale(1.06);
}

.flow-item.done .flow-dot {
  background: linear-gradient(135deg, #30d158, #26b45f);
  color: #fff;
  border-color: transparent;
  box-shadow: 0 8px 18px -10px rgba(48, 209, 88, 0.9);
}

.flow-dot {
  width: 26px;
  height: 26px;
  flex: 0 0 26px;
  border-radius: 50%;
  border: 1.5px solid rgba(148, 168, 195, 0.5);
  background: rgba(255, 255, 255, 0.85);
  display: grid;
  place-items: center;
  font-size: 11px;
  font-weight: 700;
  color: var(--ink-3);
  transition: all 0.5s var(--ease-spring);
}

.flow-title {
  font-size: 13px;
  font-weight: 650;
}

.flow-sub {
  font-size: 11.5px;
  color: var(--ink-3);
  margin-top: 2px;
  line-height: 1.5;
}

/* 结果 */
.result-head {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 16px;
}

.ok-badge {
  width: 42px;
  height: 42px;
  border-radius: 14px;
  display: grid;
  place-items: center;
  color: #fff;
  font-size: 19px;
  background: linear-gradient(135deg, #30d158, #26b45f);
  box-shadow: 0 16px 30px -16px rgba(48, 209, 88, 0.9);
  animation: popIn 0.6s var(--ease-spring);
}

@keyframes popIn {
  0% { transform: scale(0.4); opacity: 0; }
  100% { transform: scale(1); opacity: 1; }
}

.result-metrics {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 10px;
  margin-bottom: 14px;
}

.metric {
  padding: 11px 13px;
  border-radius: 13px;
  background: rgba(255, 255, 255, 0.7);
  border: 1px solid rgba(255, 255, 255, 0.95);
}

.metric-label {
  font-size: 11px;
  color: var(--ink-3);
}

.metric-value {
  font-size: 15px;
  font-weight: 700;
  margin-top: 3px;
}

.kv {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  padding: 7px 0;
  border-bottom: 1px dashed rgba(148, 168, 195, 0.22);
}

.kv .k {
  font-size: 12px;
  color: var(--ink-3);
  flex: 0 0 auto;
}

.consensus {
  margin-top: 14px;
}

.consensus-title {
  font-size: 12.5px;
  font-weight: 700;
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 8px;
}

.pass {
  font-size: 11px;
  color: #1f9a4b;
  background: rgba(48, 209, 88, 0.13);
  padding: 2px 8px;
  border-radius: 99px;
}

.node-list {
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.node-row {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 12px;
  padding: 7px 9px;
  border-radius: 10px;
  background: rgba(255, 255, 255, 0.6);
  animation: fadeUp 0.5s var(--ease-spring) both;
}

.node-state {
  width: 18px;
  height: 18px;
  border-radius: 50%;
  display: grid;
  place-items: center;
  font-size: 10px;
  flex: 0 0 18px;
}

.node-state.ok {
  background: rgba(48, 209, 88, 0.16);
  color: #1f9a4b;
}

.node-state.bad {
  background: rgba(255, 69, 58, 0.14);
  color: #d93a31;
}

.node-name {
  font-weight: 650;
  white-space: nowrap;
}

.node-msg {
  font-size: 11px;
  margin-left: auto;
  text-align: right;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.result-actions {
  display: flex;
  gap: 10px;
  margin-top: 16px;
}

.tip-title {
  display: flex;
  align-items: center;
  gap: 7px;
  font-size: 13px;
  font-weight: 700;
  margin-bottom: 10px;
  color: #0a6fd1;
}

.tip-list {
  margin: 0;
  padding-left: 17px;
  display: flex;
  flex-direction: column;
  gap: 7px;
}

.tip-list li {
  font-size: 12px;
  color: var(--ink-2);
  line-height: 1.6;
}

.tip-list code {
  font-family: 'SF Mono', Consolas, monospace;
  font-size: 11px;
  background: rgba(10, 132, 255, 0.08);
  padding: 1px 5px;
  border-radius: 5px;
}

@media (max-width: 1080px) {
  .apply-grid {
    grid-template-columns: 1fr;
  }
  .side {
    flex-direction: row;
    flex-wrap: wrap;
  }
  .side > * {
    flex: 1 1 300px;
  }
}

@media (max-width: 640px) {
  .grid-2 {
    grid-template-columns: 1fr;
  }
}
</style>
