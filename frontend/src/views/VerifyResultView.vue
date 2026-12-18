<template>
  <div class="result-page">
    <transition name="page" mode="out-in">
      <!-- 无数据 -->
      <div v-if="!data" key="empty" class="glass card-pad empty-card fade-up">
        <el-empty description="暂无可展示的校验结果，请先发起一次校验">
          <el-button type="primary" round @click="$router.push('/verify')">去校验</el-button>
        </el-empty>
      </div>

      <div v-else key="result" class="result-wrap">
        <!-- 结论横幅 -->
        <section class="verdict glass" :class="data.valid ? 'ok' : 'bad'">
          <div class="verdict-bg"></div>
          <div class="verdict-main">
            <div class="verdict-icon" :class="data.valid ? 'ok' : 'bad'">
              <el-icon><component :is="data.valid ? 'Select' : data.found ? 'CloseBold' : 'QuestionFilled'" /></el-icon>
            </div>
            <div class="verdict-text">
              <div class="verdict-tag">{{ methodText(data.method) }} · {{ data.verifiedAt }}</div>
              <h1 class="verdict-title">{{ data.valid ? '证书真实有效' : data.found ? '校验未通过' : '未找到存证记录' }}</h1>
              <p class="verdict-msg">{{ data.message }}</p>
            </div>
          </div>
          <div class="verdict-actions">
            <el-button round @click="$router.push('/verify')">
              <el-icon class="mr"><RefreshLeft /></el-icon>重新校验
            </el-button>
            <el-button v-if="data.cert && auth.isLogin" type="primary" round @click="downloadPdf">
              <el-icon class="mr"><Download /></el-icon>下载 PDF 凭证
            </el-button>
            <el-button round @click="$router.push(auth.isLogin ? '/chain' : '/login')">
              <el-icon class="mr"><Link /></el-icon>查看区块链
            </el-button>
          </div>
        </section>

        <div class="cards">
          <!-- 证书信息 -->
          <section v-if="data.cert" class="glass card-pad info-card fade-up">
            <div class="card-title">
              <el-icon><Postcard /></el-icon> 存证信息
              <el-tag :type="statusType(data.cert.status)" effect="light" round size="small" class="ml">
                {{ data.cert.statusText }}
              </el-tag>
            </div>
            <div class="info-grid">
              <div class="cell"><span>证书编号</span><b class="mono">{{ data.cert.certNo }}</b></div>
              <div class="cell"><span>姓名</span><b>{{ data.cert.studentName }}</b></div>
              <div class="cell"><span>学号</span><b>{{ data.cert.studentNo }}</b></div>
              <div class="cell"><span>专业</span><b>{{ data.cert.major }}</b></div>
              <div class="cell"><span>学位</span><b>{{ data.cert.degree }}</b></div>
              <div class="cell"><span>毕业时间</span><b>{{ data.cert.graduateDate }}</b></div>
              <div class="cell"><span>版本</span><b>V{{ data.cert.version }}</b></div>
              <div class="cell"><span>有效期至</span><b>{{ data.cert.validUntil || '长期有效' }}</b></div>
              <div class="cell span-2"><span>文件哈希</span>
                <span class="hash-chip mono" @click="copyText(data.cert.fileHash)">{{ data.cert.fileHash }}</span>
              </div>
            </div>
          </section>

          <!-- 链上证据 -->
          <section v-if="data.block" class="glass card-pad evidence-card fade-up">
            <div class="card-title"><el-icon><Link /></el-icon> 链上证据</div>
            <div class="ev-row">
              <span class="k">区块高度</span>
              <span class="v mono">#{{ data.block.index }}</span>
            </div>
            <div class="ev-row">
              <span class="k">timestamp</span>
              <span class="v mono">{{ data.block.timestampText }}</span>
            </div>
            <div class="ev-row">
              <span class="k">prevHash</span>
              <span class="v hash-chip mono" @click="copyText(data.block.prevHash)">{{ shortHash(data.block.prevHash, 14, 14) }}</span>
            </div>
            <div class="ev-row">
              <span class="k">hash</span>
              <span class="v hash-chip mono" @click="copyText(data.block.hash)">{{ shortHash(data.block.hash, 16, 16) }}</span>
            </div>
            <div class="ev-row">
              <span class="k">重算哈希</span>
              <span class="v mono">{{ shortHash(data.evidence?.calcHash, 16, 16) }}</span>
            </div>
            <div class="ev-row">
              <span class="k">校验结论</span>
              <span class="v">
                <span class="match" :class="data.evidence?.hashMatch ? 'yes' : 'no'">
                  <el-icon><component :is="data.evidence?.hashMatch ? 'CircleCheckFilled' : 'CircleCloseFilled'" /></el-icon>
                  {{ data.evidence?.hashMatch ? 'SHA-256 重算一致' : '哈希不一致，数据疑似被篡改' }}
                </span>
              </span>
            </div>
            <div class="ev-row">
              <span class="k">文件比对</span>
              <span class="v">
                <span class="match" :class="data.evidence?.fileMatch ? 'yes' : 'no'">
                  <el-icon><component :is="data.evidence?.fileMatch ? 'CircleCheckFilled' : 'CircleCloseFilled'" /></el-icon>
                  {{ data.evidence?.fileMatch ? '文件指纹一致' : '文件指纹不一致' }}
                </span>
              </span>
            </div>
            <div class="formula">
              <span class="muted">哈希规则</span>
              <code>SHA-256(index + prevHash + timestamp + data)</code>
            </div>
          </section>
        </div>

        <!-- 共识 + 链完整性 -->
        <div class="cards">
          <section v-if="data.evidence?.consensus?.length" class="glass card-pad fade-up">
            <div class="card-title"><el-icon><Share /></el-icon> 三节点共识投票</div>
            <div class="node-grid">
              <div v-for="(n, i) in data.evidence.consensus" :key="i" class="node-box" :class="n.valid ? 'ok' : 'bad'">
                <div class="node-top">
                  <span class="node-dot"></span>
                  <span class="node-name">{{ n.node }}</span>
                </div>
                <div class="node-status">
                  <el-icon><component :is="n.valid ? 'Check' : 'Close'" /></el-icon>
                  {{ n.valid ? '验证通过' : '投票弃权' }}
                </div>
                <div class="node-msg muted">{{ n.message }}</div>
                <div class="node-cost mono">{{ n.costMs }} ms</div>
              </div>
            </div>
          </section>

          <section v-if="data.integrity" class="glass card-pad fade-up">
            <div class="card-title"><el-icon><Grid /></el-icon> 链完整性状态</div>
            <div class="integrity" :class="data.integrity.valid ? 'ok' : 'bad'">
              <div class="integrity-icon">
                <el-icon><component :is="data.integrity.valid ? 'CircleCheckFilled' : 'WarningFilled'" /></el-icon>
              </div>
              <div>
                <div class="integrity-title">{{ data.integrity.valid ? '链完整' : data.integrity.message }}</div>
                <div class="muted">
                  当前链高度 {{ data.integrity.height }} 个区块 · 校验时间 {{ data.verifiedAt }}
                </div>
              </div>
            </div>
            <div class="trace-note">
              <el-icon><Document /></el-icon>
              本次校验已写入校验日志（方式：{{ methodText(data.method) }}，结果：
              {{ data.valid ? '通过' : '未通过' }}），可用于后续追溯与审计。
            </div>
          </section>
        </div>
      </div>
    </transition>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage } from 'element-plus'
import http from '@/api/http'
import { downloadFile } from '@/api/download'
import { useAuthStore } from '@/stores/auth'
import { copyText, methodText, shortHash, statusType } from '@/utils/format'

const auth = useAuthStore()
const route = useRoute()
const data = ref(null)

const downloadPdf = async () => {
  try {
    await downloadFile(`/certs/${data.value.cert.id}/pdf`, `存证凭证-${data.value.cert.certNo}.pdf`)
    ElMessage.success('PDF 凭证已开始下载')
  } catch {
    /* ignore */
  }
}

onMounted(async () => {
  const raw = sessionStorage.getItem('verifyResult')
  if (raw) {
    data.value = JSON.parse(raw)
    return
  }
  if (route.query.certNo) {
    data.value = await http.get('/public/verify', {
      params: { certNo: route.query.certNo, method: route.query.method || 'CERT_NO' }
    })
  }
})
</script>

<style scoped>
.result-page {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.empty-card {
  border-radius: 22px;
  min-height: 320px;
  display: grid;
  place-items: center;
}

.result-wrap {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.verdict {
  position: relative;
  border-radius: 26px;
  padding: 28px 32px;
  overflow: hidden;
}

.verdict-bg {
  position: absolute;
  inset: 0;
  opacity: 0.9;
}

.verdict.ok .verdict-bg {
  background: linear-gradient(115deg, rgba(48, 209, 88, 0.16), rgba(255, 255, 255, 0) 62%);
}

.verdict.bad .verdict-bg {
  background: linear-gradient(115deg, rgba(255, 69, 58, 0.15), rgba(255, 255, 255, 0) 62%);
}

.verdict-main {
  position: relative;
  display: flex;
  align-items: center;
  gap: 20px;
}

.verdict-icon {
  width: 68px;
  height: 68px;
  flex: 0 0 68px;
  border-radius: 22px;
  display: grid;
  place-items: center;
  font-size: 32px;
  color: #fff;
  animation: popIn 0.65s var(--ease-spring);
}

.verdict-icon.ok {
  background: linear-gradient(135deg, #34d067, #26b45f);
  box-shadow: 0 22px 44px -20px rgba(48, 209, 88, 0.95);
}

.verdict-icon.bad {
  background: linear-gradient(135deg, #ff6b5e, #e0352b);
  box-shadow: 0 22px 44px -20px rgba(255, 69, 58, 0.9);
}

@keyframes popIn {
  0% { transform: scale(0.35) rotate(-12deg); opacity: 0; }
  60% { transform: scale(1.08) rotate(3deg); }
  100% { transform: scale(1) rotate(0); opacity: 1; }
}

.verdict-tag {
  font-size: 11.5px;
  color: var(--ink-3);
  letter-spacing: 0.3px;
}

.verdict-title {
  font-size: 30px;
  font-weight: 800;
  letter-spacing: -1px;
  margin: 5px 0 6px;
}

.verdict.ok .verdict-title {
  color: #128a45;
}

.verdict.bad .verdict-title {
  color: #c0392b;
}

.verdict-msg {
  font-size: 13.5px;
  color: var(--ink-2);
  margin: 0;
  line-height: 1.6;
}

.verdict-actions {
  position: relative;
  display: flex;
  gap: 10px;
  margin-top: 20px;
  flex-wrap: wrap;
}

.cards {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 16px;
  align-items: start;
}

.card-title {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 14px;
  font-weight: 700;
  margin-bottom: 14px;
}

.card-title .el-icon {
  color: #0a84ff;
}

.ml {
  margin-left: 4px;
}

.info-card,
.evidence-card {
  border-radius: 22px;
}

.info-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 1px;
  background: rgba(148, 168, 195, 0.16);
  border-radius: 14px;
  overflow: hidden;
}

.cell {
  background: rgba(255, 255, 255, 0.88);
  padding: 10px 13px;
  display: flex;
  flex-direction: column;
  gap: 3px;
}

.cell.span-2 {
  grid-column: 1 / -1;
}

.cell span {
  font-size: 11px;
  color: var(--ink-3);
}

.cell b {
  font-size: 12.5px;
  font-weight: 650;
  word-break: break-all;
}

.ev-row {
  display: flex;
  gap: 12px;
  padding: 7px 0;
  border-bottom: 1px dashed rgba(148, 168, 195, 0.2);
  align-items: center;
}

.ev-row:last-of-type {
  border-bottom: none;
}

.ev-row .k {
  flex: 0 0 76px;
  font-size: 11.5px;
  color: var(--ink-3);
}

.ev-row .v {
  flex: 1;
  min-width: 0;
  font-size: 12px;
  word-break: break-all;
}

.match {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  font-size: 12px;
  font-weight: 600;
}

.match.yes {
  color: #1f9a4b;
}

.match.no {
  color: #c0392b;
}

.formula {
  margin-top: 12px;
  padding: 10px 12px;
  border-radius: 11px;
  background: rgba(10, 132, 255, 0.06);
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.formula code {
  font-family: 'SF Mono', Consolas, monospace;
  font-size: 11.5px;
  color: #2b4a6f;
}

.node-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(180px, 1fr));
  gap: 11px;
}

.node-box {
  border-radius: 15px;
  padding: 13px 15px;
  background: rgba(255, 255, 255, 0.7);
  border: 1px solid rgba(255, 255, 255, 0.95);
  transition: transform 0.4s var(--ease-spring);
}

.node-box:hover {
  transform: translateY(-3px);
}

.node-top {
  display: flex;
  align-items: center;
  gap: 7px;
  font-size: 12.5px;
  font-weight: 650;
}

.node-dot {
  width: 7px;
  height: 7px;
  border-radius: 50%;
  background: #30d158;
  box-shadow: 0 0 0 3px rgba(48, 209, 88, 0.18);
}

.node-box.bad .node-dot {
  background: #ff9f0a;
  box-shadow: 0 0 0 3px rgba(255, 159, 10, 0.18);
}

.node-status {
  display: flex;
  align-items: center;
  gap: 5px;
  font-size: 12px;
  font-weight: 650;
  margin-top: 9px;
  color: #1f9a4b;
}

.node-box.bad .node-status {
  color: #b87400;
}

.node-msg {
  font-size: 11px;
  margin-top: 4px;
  line-height: 1.5;
}

.node-cost {
  font-size: 10.5px;
  color: var(--ink-3);
  margin-top: 6px;
}

.integrity {
  display: flex;
  align-items: center;
  gap: 14px;
  padding: 16px;
  border-radius: 16px;
  background: rgba(255, 255, 255, 0.7);
  border: 1px solid rgba(255, 255, 255, 0.95);
}

.integrity-icon {
  font-size: 30px;
}

.integrity.ok .integrity-icon {
  color: #30d158;
}

.integrity.bad .integrity-icon {
  color: #ff453a;
}

.integrity-title {
  font-size: 15px;
  font-weight: 700;
  margin-bottom: 3px;
}

.trace-note {
  display: flex;
  align-items: flex-start;
  gap: 7px;
  margin-top: 12px;
  font-size: 11.5px;
  color: var(--ink-3);
  line-height: 1.6;
}

.mr {
  margin-right: 5px;
}

@media (max-width: 1000px) {
  .cards {
    grid-template-columns: 1fr;
  }
}
</style>
