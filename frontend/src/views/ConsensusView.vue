<template>
  <div class="consensus-page">
    <div class="page-head fade-up">
      <div>
        <h1 class="title-xl">三节点共识演示</h1>
        <p class="muted">
          存证写入前由三个模拟节点依次校验哈希，达到 2/3 通过阈值才允许上链，体现联盟链的容错共识机制
        </p>
      </div>
      <el-tag round effect="light" class="head-tag">
        <el-icon><Share /></el-icon> 阈值 2/3
      </el-tag>
    </div>

    <div class="cons-grid">
      <!-- 参数 -->
      <section class="glass card-pad fade-up">
        <div class="section-title"><span class="num">01</span> 待共识的存证数据</div>
        <el-form label-position="top">
          <div class="grid-2">
            <el-form-item label="证书编号">
              <el-input v-model="payload.certNo" />
            </el-form-item>
            <el-form-item label="姓名">
              <el-input v-model="payload.studentName" />
            </el-form-item>
            <el-form-item label="专业">
              <el-input v-model="payload.major" />
            </el-form-item>
            <el-form-item label="学位">
              <el-input v-model="payload.degree" />
            </el-form-item>
          </div>
        </el-form>

        <el-button type="primary" round size="large" :loading="running" class="run-btn" @click="run">
          <el-icon class="mr"><VideoPlay /></el-icon>
          {{ running ? '节点验证中…' : '开始三节点共识演练' }}
        </el-button>

        <div v-if="result" class="hash-block">
          <div class="hb-row">
            <span class="hb-k">区块高度</span>
            <span class="hb-v mono">#{{ result.index }}</span>
          </div>
          <div class="hb-row">
            <span class="hb-k">拼接输入</span>
            <span class="hb-v mono small">{{ shortHash(result.input, 30, 20) }}</span>
          </div>
          <div class="hb-row">
            <span class="hb-k">候选哈希</span>
            <span class="hb-v mono hash-chip" @click="copyText(result.hash)">{{ shortHash(result.hash, 20, 16) }}</span>
          </div>
          <div class="hb-row">
            <span class="hb-k">写入结果</span>
            <span class="hb-v" :class="result.agreed ? 'ok' : 'bad'">{{ result.message }}</span>
          </div>
        </div>

        <div class="latest-card" v-if="latest.nodes?.length">
          <div class="lc-title"><el-icon><Clock /></el-icon> 最近一次真实存证的共识记录</div>
          <div class="lc-body">
            <span class="mono">{{ latest.certNo }}</span>
            <span class="muted">区块 #{{ latest.blockIndex }}</span>
            <span class="lc-pass">{{ latest.nodes.filter((n) => n.valid).length }}/3 通过</span>
          </div>
        </div>
      </section>

      <!-- 节点 -->
      <section class="glass card-pad nodes-card fade-up">
        <div class="section-title"><span class="num">02</span> 节点验证过程</div>

        <div class="nodes">
          <div
            v-for="(n, i) in displayNodes"
            :key="i"
            class="node-card"
            :class="n.state"
          >
            <div class="node-head">
              <div class="node-av" :class="n.state">
                <el-icon><component :is="n.state === 'ok' ? 'Check' : n.state === 'bad' ? 'Close' : 'Cpu'" /></el-icon>
              </div>
              <div>
                <div class="node-name">{{ n.node }}</div>
                <div class="node-sub">{{ n.role }}</div>
              </div>
              <div class="node-state" :class="n.state">
                {{ n.state === 'pending' ? '等待' : n.state === 'running' ? '验证中' : n.state === 'ok' ? '通过' : '弃权' }}
              </div>
            </div>

            <div class="node-bar">
              <div class="bar-fill" :class="n.state" :style="{ width: n.progress + '%' }"></div>
            </div>

            <div class="node-lines">
              <div class="nl-row">
                <span>投票</span>
                <span :class="n.state === 'ok' ? 'ok' : n.state === 'bad' ? 'bad' : 'muted'">
                  {{ n.state === 'ok' ? '确认写入' : n.state === 'bad' ? '弃权' : '—' }}
                </span>
              </div>
              <div class="nl-row">
                <span>耗时</span>
                <span class="mono">{{ n.costMs ? n.costMs + ' ms' : '—' }}</span>
              </div>
              <div class="node-msg">{{ n.message || '等待验证' }}</div>
            </div>
          </div>
        </div>

        <div class="consensus-foot">
          <div class="cf-pass">
            <span class="cf-label">通过票数</span>
            <span class="cf-num count-num">{{ passCount }} / 3</span>
          </div>
          <div class="cf-bar">
            <div class="cf-fill" :style="{ width: (passCount / 3) * 100 + '%' }"></div>
          </div>
          <div class="cf-state" :class="passCount >= 2 ? 'ok' : ''">
            {{ running ? '正在进行共识投票…' : passCount >= 2 ? '共识达成 · 允许写入区块链' : '共识未达成' }}
          </div>
        </div>
      </section>
    </div>

    <div class="glass card-pad principle fade-up">
      <div class="section-title"><span class="num">03</span> 共识规则说明</div>
      <div class="principles">
        <div class="pr" v-for="(p, i) in principles" :key="i">
          <div class="pr-num">{{ String(i + 1).padStart(2, '0') }}</div>
          <div>
            <div class="pr-title">{{ p.title }}</div>
            <div class="pr-desc">{{ p.desc }}</div>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import http from '@/api/http'
import { copyText, shortHash } from '@/utils/format'

const payload = reactive({
  certNo: 'XHXX-2026-BC-9001',
  studentName: '演示学生',
  major: '区块链技术应用',
  degree: '专科'
})

const running = ref(false)
const result = ref(null)
const latest = ref({})

const idleNodes = [
  { node: '节点 A · 教务处', role: '主节点 · 教务处存证服务器' },
  { node: '节点 B · 校级联盟', role: '共识节点 · 校级联盟链' },
  { node: '节点 C · 学信节点', role: '观察节点 · 学信网校验' }
]

const nodes = ref(
  idleNodes.map((n) => ({ ...n, state: 'pending', progress: 0, costMs: 0, message: '' }))
)

const displayNodes = computed(() => nodes.value)
const passCount = computed(() => nodes.value.filter((n) => n.state === 'ok').length)

const sleep = (ms) => new Promise((r) => setTimeout(r, ms))

const principles = [
  { title: '依次广播验证', desc: '存证数据按顺序发送给三个节点，每个节点独立重算 SHA-256 并核验数据完整性。' },
  { title: '2/3 阈值通过', desc: '至少两个节点投出确认票，共识才达成；单节点故障不会影响系统可用性。' },
  { title: '写入后不可篡改', desc: '达成共识后生成新区块，prevHash 指向前一区块哈希，任何改动都会破坏链式结构。' }
]

const run = async () => {
  if (running.value) return
  running.value = true
  result.value = null
  nodes.value = idleNodes.map((n) => ({ ...n, state: 'pending', progress: 0, costMs: 0, message: '' }))

  let res
  try {
    res = await http.post('/chain/consensus', { ...payload, event: 'CONSENSUS_DEMO' })
  } catch {
    running.value = false
    return
  }

  for (let i = 0; i < 3; i++) {
    const n = nodes.value[i]
    n.state = 'running'
    n.message = '正在重算 SHA-256 并核验前序哈希…'
    for (let p = 0; p <= 100; p += 10) {
      n.progress = p
      await sleep(26)
    }
    const vote = res.nodes[i] || {}
    n.state = vote.valid ? 'ok' : 'bad'
    n.costMs = vote.costMs
    n.message = vote.message
    await sleep(160)
  }

  result.value = res
  running.value = false
  if (res.agreed) {
    ElMessage.success(`共识达成（${res.passCount}/3），演示未写入真实链`)
  } else {
    ElMessage.warning('共识未达成，存证将被拒绝')
  }
}

onMounted(async () => {
  try {
    latest.value = await http.get('/chain/consensus/latest')
  } catch {
    /* ignore */
  }
})
</script>

<style scoped>
.consensus-page {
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
  max-width: 720px;
  line-height: 1.6;
}

.head-tag {
  background: rgba(255, 255, 255, 0.72);
  border: 1px solid rgba(255, 255, 255, 0.92);
  color: var(--ink-2);
  padding: 8px 14px;
  height: auto;
}

.cons-grid {
  display: grid;
  grid-template-columns: minmax(0, 1fr) minmax(0, 1.05fr);
  gap: 16px;
  align-items: start;
}

.cons-grid > section {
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

.grid-2 {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 0 14px;
}

.run-btn {
  width: 100%;
  height: 46px;
  margin-top: 4px;
}

.hash-block {
  margin-top: 16px;
  background: rgba(255, 255, 255, 0.66);
  border: 1px solid rgba(255, 255, 255, 0.95);
  border-radius: 14px;
  padding: 12px 14px;
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.hb-row {
  display: flex;
  gap: 12px;
  align-items: center;
  font-size: 12px;
}

.hb-k {
  flex: 0 0 66px;
  color: var(--ink-3);
  font-size: 11px;
}

.hb-v {
  min-width: 0;
  word-break: break-all;
  font-size: 12px;
}

.hb-v.small {
  font-size: 10.5px;
  color: var(--ink-3);
}

.hb-v.ok { color: #1f9a4b; font-weight: 650; }
.hb-v.bad { color: #c0392b; font-weight: 650; }

.latest-card {
  margin-top: 14px;
  padding: 12px 14px;
  border-radius: 14px;
  background: linear-gradient(120deg, rgba(10, 132, 255, 0.07), rgba(48, 213, 200, 0.06));
  border: 1px solid rgba(10, 132, 255, 0.14);
}

.lc-title {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 12px;
  font-weight: 700;
  color: var(--ink-2);
  margin-bottom: 7px;
}

.lc-body {
  display: flex;
  align-items: center;
  gap: 12px;
  font-size: 11.5px;
  flex-wrap: wrap;
}

.lc-pass {
  margin-left: auto;
  font-size: 10.5px;
  font-weight: 700;
  color: #1f9a4b;
  background: rgba(48, 209, 88, 0.14);
  padding: 2px 9px;
  border-radius: 99px;
}

.nodes {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.node-card {
  border-radius: 16px;
  padding: 14px 16px;
  background: rgba(255, 255, 255, 0.68);
  border: 1px solid rgba(255, 255, 255, 0.95);
  transition: all 0.45s var(--ease-spring);
}

.node-card.ok {
  background: rgba(240, 253, 245, 0.85);
  border-color: rgba(48, 209, 88, 0.32);
  box-shadow: 0 18px 36px -28px rgba(48, 209, 88, 0.9);
}

.node-card.bad {
  background: rgba(255, 249, 240, 0.9);
  border-color: rgba(255, 159, 10, 0.3);
}

.node-card.running {
  border-color: rgba(10, 132, 255, 0.35);
  box-shadow: 0 0 0 3px rgba(10, 132, 255, 0.08);
}

.node-head {
  display: flex;
  align-items: center;
  gap: 11px;
}

.node-av {
  width: 36px;
  height: 36px;
  border-radius: 11px;
  display: grid;
  place-items: center;
  font-size: 16px;
  background: rgba(148, 168, 195, 0.16);
  color: var(--ink-3);
  transition: all 0.4s var(--ease-spring);
}

.node-av.running {
  background: rgba(10, 132, 255, 0.14);
  color: #0a84ff;
  animation: pulseAv 1.2s ease-in-out infinite;
}

@keyframes pulseAv {
  0%, 100% { transform: scale(1); }
  50% { transform: scale(1.08); }
}

.node-av.ok {
  background: rgba(48, 209, 88, 0.16);
  color: #1f9a4b;
}

.node-av.bad {
  background: rgba(255, 159, 10, 0.18);
  color: #b87400;
}

.node-name {
  font-size: 13px;
  font-weight: 700;
}

.node-sub {
  font-size: 10.5px;
  color: var(--ink-3);
  margin-top: 2px;
}

.node-state {
  margin-left: auto;
  font-size: 10.5px;
  font-weight: 700;
  padding: 3px 10px;
  border-radius: 99px;
  color: var(--ink-3);
  background: rgba(148, 168, 195, 0.14);
}

.node-state.running {
  color: #0a6fd1;
  background: rgba(10, 132, 255, 0.12);
}

.node-state.ok {
  color: #1f9a4b;
  background: rgba(48, 209, 88, 0.14);
}

.node-state.bad {
  color: #b87400;
  background: rgba(255, 159, 10, 0.18);
}

.node-bar {
  height: 4px;
  border-radius: 99px;
  background: rgba(148, 168, 195, 0.18);
  margin: 11px 0 9px;
  overflow: hidden;
}

.bar-fill {
  height: 100%;
  border-radius: 99px;
  background: linear-gradient(90deg, #0a84ff, #30d5c8);
  transition: width 0.12s linear;
}

.bar-fill.ok {
  background: linear-gradient(90deg, #30d158, #26b45f);
}

.bar-fill.bad {
  background: linear-gradient(90deg, #ff9f0a, #ffb340);
}

.node-lines {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.nl-row {
  display: flex;
  justify-content: space-between;
  font-size: 11px;
  color: var(--ink-3);
}

.nl-row .ok { color: #1f9a4b; font-weight: 650; }
.nl-row .bad { color: #b87400; font-weight: 650; }

.node-msg {
  font-size: 10.5px;
  color: var(--ink-3);
  line-height: 1.5;
  margin-top: 3px;
  min-height: 15px;
}

.consensus-foot {
  margin-top: 16px;
  padding-top: 14px;
  border-top: 1px dashed rgba(148, 168, 195, 0.24);
}

.cf-pass {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  margin-bottom: 7px;
}

.cf-label {
  font-size: 11.5px;
  color: var(--ink-3);
}

.cf-num {
  font-size: 19px;
  font-weight: 750;
  color: #08325c;
}

.cf-bar {
  height: 7px;
  border-radius: 99px;
  background: rgba(148, 168, 195, 0.18);
  overflow: hidden;
}

.cf-fill {
  height: 100%;
  border-radius: 99px;
  background: linear-gradient(90deg, #0a84ff, #30d5c8, #30d158);
  transition: width 0.6s var(--ease-spring);
}

.cf-state {
  margin-top: 8px;
  font-size: 11.5px;
  color: var(--ink-3);
  text-align: center;
}

.cf-state.ok {
  color: #1f9a4b;
  font-weight: 700;
}

.principle {
  border-radius: 22px;
}

.principles {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(240px, 1fr));
  gap: 16px;
}

.pr {
  display: flex;
  gap: 12px;
}

.pr-num {
  font-size: 22px;
  font-weight: 800;
  letter-spacing: -1px;
  background: linear-gradient(120deg, #0a84ff, #30d5c8);
  -webkit-background-clip: text;
  background-clip: text;
  -webkit-text-fill-color: transparent;
  line-height: 1;
}

.pr-title {
  font-size: 13px;
  font-weight: 700;
  margin-bottom: 4px;
}

.pr-desc {
  font-size: 11.5px;
  color: var(--ink-2);
  line-height: 1.65;
}

.mr {
  margin-right: 5px;
}

@media (max-width: 1000px) {
  .cons-grid {
    grid-template-columns: 1fr;
  }
  .grid-2 {
    grid-template-columns: 1fr;
  }
}
</style>
