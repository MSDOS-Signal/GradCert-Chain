<template>
  <div class="hash-page">
    <div class="page-head fade-up">
      <div>
        <h1 class="title-xl">哈希演示</h1>
        <p class="muted">
          现场演示 SHA-256 的计算过程：改动任意一个字符，哈希结果都会发生雪崩式变化，这正是区块链不可篡改的基础
        </p>
      </div>
      <el-tag class="head-tag" round effect="light">
        <el-icon><Cpu /></el-icon> Web Crypto API · 浏览器本地计算
      </el-tag>
    </div>

    <div class="hash-grid">
      <!-- 计算器 -->
      <section class="glass card-pad calc-card fade-up">
        <div class="section-title"><span class="num">01</span> 区块哈希计算器</div>

        <div class="field-grid">
          <el-form-item label="index（区块高度）" class="f">
            <el-input v-model="form.index" @input="schedule" />
          </el-form-item>
          <el-form-item label="timestamp（毫秒时间戳）" class="f">
            <el-input v-model="form.timestamp" @input="schedule" />
          </el-form-item>
          <el-form-item label="prevHash（前序哈希）" class="f span-2">
            <el-input v-model="form.prevHash" class="mono-input" @input="schedule" />
          </el-form-item>
          <el-form-item label="data（业务数据 JSON）" class="f span-2">
            <el-input v-model="form.data" type="textarea" :rows="5" class="mono-input" @input="schedule" />
          </el-form-item>
        </div>

        <div class="calc-actions">
          <el-button type="primary" round :loading="computing" @click="compute">
            <el-icon class="mr"><Cpu /></el-icon>计算 SHA-256
          </el-button>
          <el-button round @click="loadFromChain">从链上载入真实区块</el-button>
          <el-button round @click="reset">重置示例</el-button>
        </div>

        <div class="concat-box">
          <div class="concat-label">拼接输入串 <code>index + prevHash + timestamp + data</code></div>
          <div class="concat-value mono">{{ concatText }}</div>
        </div>

        <transition name="page">
          <div v-if="hash" class="result-box">
            <div class="result-label">
              SHA-256 哈希结果
              <span class="len">{{ hash.length }} 位十六进制（256 bit）</span>
            </div>
            <div class="hash-display mono">
              <span
                v-for="(ch, i) in hash.split('')"
                :key="i"
                class="h-char"
                :class="{ changed: changedSet.has(i) }"
                :style="{ animationDelay: i * 0.004 + 's' }"
              >{{ ch }}</span>
            </div>
            <div class="hash-meta">
              <span class="muted">与上一次结果相比，<b class="diff">{{ diffCount }}</b> / 64 个字符发生变化</span>
              <el-button link type="primary" @click="copyText(hash)">复制哈希</el-button>
            </div>
          </div>
        </transition>
      </section>

      <!-- 原理 -->
      <aside class="side">
        <div class="glass card-pad fade-up">
          <div class="section-title"><span class="num">02</span> 修改一个字符会怎样？</div>
          <p class="muted tip">
            在下方输入框中修改姓名，观察哈希如何完全改变。链上任何数据的改动都会导致该区块哈希变化，
            从而使后一条区块的 prevHash 校验失败，链式结构因此断裂。
          </p>
          <el-input v-model="demoText" @input="demoHash" placeholder="试试修改这段文字">
            <template #prepend>data</template>
          </el-input>
          <div class="mini-hash">
            <div class="mini-label">SHA-256</div>
            <div class="mini-value mono">{{ demoDigest || '计算中…' }}</div>
          </div>
          <div class="avalanche">
            <span v-for="i in 24" :key="i" class="av-cell" :style="{ animationDelay: i * 0.035 + 's' }"></span>
          </div>
          <div class="muted avalanche-tip">雪崩效应：输入产生 1 bit 变化，输出约有一半 bit 翻转</div>
        </div>

        <div class="glass card-pad fade-up">
          <div class="section-title"><span class="num">03</span> 链式结构示意</div>
          <div class="mini-chain">
            <div class="mini-block">
              <div class="mb-title">区块 #1</div>
              <div class="mb-row"><span>prevHash</span><b class="mono">0000…0000</b></div>
              <div class="mb-row"><span>hash</span><b class="mono">{{ shortHash(block1.hash, 10, 8) }}</b></div>
            </div>
            <div class="mini-link">
              <span class="link-arrow">↓</span>
              <span class="mono link-hash">{{ shortHash(block1.hash, 8, 6) }}</span>
            </div>
            <div class="mini-block">
              <div class="mb-title">区块 #2</div>
              <div class="mb-row"><span>prevHash</span><b class="mono">{{ shortHash(block1.hash, 10, 8) }}</b></div>
              <div class="mb-row"><span>hash</span><b class="mono">{{ shortHash(block2.hash, 10, 8) }}</b></div>
            </div>
          </div>
          <el-button class="mt-12" round size="small" @click="$router.push('/chain')">
            在链信息页查看真实数据
          </el-button>
        </div>
      </aside>
    </div>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import http from '@/api/http'
import { copyText, shortHash } from '@/utils/format'

const form = reactive({
  index: '1',
  prevHash: '0000000000000000000000000000000000000000000000000000000000000000',
  timestamp: String(Date.now()),
  data: '{"certNo":"XHXX-2024-BC-0001","studentName":"张明","major":"区块链技术应用","degree":"专科"}'
})

const hash = ref('')
const prevHashValue = ref('')
const changedSet = ref(new Set())
const diffCount = ref(0)
const computing = ref(false)
const concatText = ref('')

const demoText = ref('张明 · 区块链技术应用 · 专科 · 2024-06-30')
const demoDigest = ref('')

const block1 = reactive({ hash: '' })
const block2 = reactive({ hash: '' })

const sha256 = async (text) => {
  const buf = await crypto.subtle.digest('SHA-256', new TextEncoder().encode(text))
  return Array.from(new Uint8Array(buf))
    .map((b) => b.toString(16).padStart(2, '0'))
    .join('')
}

let timer = null
const schedule = () => {
  clearTimeout(timer)
  timer = setTimeout(compute, 320)
}

const compute = async () => {
  computing.value = true
  const concat = `${form.index}${form.prevHash}${form.timestamp}${form.data}`
  concatText.value = concat
  const digest = await sha256(concat)
  const prev = prevHashValue.value
  const set = new Set()
  let diff = 0
  if (prev) {
    for (let i = 0; i < 64; i++) {
      if (prev[i] !== digest[i]) {
        set.add(i)
        diff++
      }
    }
  }
  changedSet.value = set
  diffCount.value = diff
  prevHashValue.value = digest
  hash.value = digest
  computing.value = false
}

const demoHash = async () => {
  demoDigest.value = await sha256(demoText.value)
}

const loadFromChain = async () => {
  try {
    const r = await http.get('/chain/blocks')
    const b = r.blocks.find((x) => x.index === 1) || r.blocks[1] || r.blocks[0]
    form.index = String(b.index)
    form.prevHash = b.prevHash
    form.timestamp = String(b.timestamp)
    try {
      form.data = JSON.stringify(JSON.parse(b.data))
    } catch {
      form.data = b.data
    }
    await compute()
  } catch {
    /* ignore */
  }
}

const reset = () => {
  form.index = '1'
  form.prevHash = '0'.repeat(64)
  form.timestamp = String(Date.now())
  form.data =
    '{"certNo":"XHXX-2024-BC-0001","studentName":"张明","major":"区块链技术应用","degree":"专科"}'
  compute()
}

onMounted(async () => {
  await compute()
  await demoHash()
  // 构造两个示意区块
  const t1 = Date.now() - 86400000
  block1.hash = await sha256(`1${'0'.repeat(64)}${t1}{"certNo":"XHXX-2024-BC-0001"}`)
  const t2 = Date.now()
  block2.hash = await sha256(`2${block1.hash}${t2}{"certNo":"XHXX-2024-BC-0002"}`)
})
</script>

<style scoped>
.hash-page {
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

.hash-grid {
  display: grid;
  grid-template-columns: minmax(0, 1fr) 360px;
  gap: 16px;
  align-items: start;
}

.calc-card {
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

.field-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 0 14px;
}

.f {
  margin-bottom: 14px;
}

.span-2 {
  grid-column: 1 / -1;
}

.mono-input :deep(input),
.mono-input :deep(textarea) {
  font-family: 'SF Mono', Consolas, monospace;
  font-size: 12px;
}

.calc-actions {
  display: flex;
  gap: 10px;
  flex-wrap: wrap;
  margin-bottom: 16px;
}

.concat-box {
  background: rgba(255, 255, 255, 0.66);
  border: 1px solid rgba(255, 255, 255, 0.95);
  border-radius: 14px;
  padding: 12px 14px;
  margin-bottom: 14px;
}

.concat-label {
  font-size: 11px;
  color: var(--ink-3);
  margin-bottom: 7px;
}

.concat-label code {
  font-family: 'SF Mono', Consolas, monospace;
  background: rgba(10, 132, 255, 0.08);
  padding: 1px 6px;
  border-radius: 5px;
  color: #0a6fd1;
  margin-left: 4px;
}

.concat-value {
  font-size: 11.5px;
  line-height: 1.7;
  color: #2b4a6f;
  word-break: break-all;
  max-height: 130px;
  overflow: auto;
}

.result-box {
  background: linear-gradient(125deg, rgba(10, 132, 255, 0.07), rgba(48, 213, 200, 0.06));
  border: 1px solid rgba(10, 132, 255, 0.16);
  border-radius: 16px;
  padding: 15px 17px;
}

.result-label {
  display: flex;
  align-items: center;
  justify-content: space-between;
  font-size: 12px;
  font-weight: 700;
  color: var(--ink-2);
  margin-bottom: 10px;
}

.len {
  font-weight: 500;
  font-size: 10.5px;
  color: var(--ink-3);
}

.hash-display {
  display: flex;
  flex-wrap: wrap;
  gap: 1px;
  font-size: 17px;
  letter-spacing: 0.6px;
  line-height: 1.5;
  color: #14395e;
}

.h-char {
  animation: charIn 0.4s var(--ease-soft) both;
  border-radius: 3px;
  padding: 0 1px;
}

.h-char.changed {
  color: #0a84ff;
  background: rgba(10, 132, 255, 0.12);
  font-weight: 700;
}

@keyframes charIn {
  from { opacity: 0; transform: translateY(-4px); }
  to { opacity: 1; transform: none; }
}

.hash-meta {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-top: 10px;
  font-size: 11.5px;
}

.diff {
  color: #0a84ff;
  font-size: 13px;
}

/* ---- 侧栏 ---- */
.side {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.side > div {
  border-radius: 22px;
}

.tip {
  line-height: 1.7;
  margin: 0 0 14px;
}

.mini-hash {
  margin-top: 12px;
  background: rgba(255, 255, 255, 0.7);
  border: 1px solid rgba(255, 255, 255, 0.95);
  border-radius: 12px;
  padding: 10px 12px;
}

.mini-label {
  font-size: 10.5px;
  color: var(--ink-3);
  margin-bottom: 4px;
}

.mini-value {
  font-size: 11px;
  color: #1f6b4b;
  word-break: break-all;
  line-height: 1.6;
}

.avalanche {
  display: flex;
  gap: 4px;
  margin-top: 14px;
}

.av-cell {
  flex: 1;
  height: 8px;
  border-radius: 99px;
  background: linear-gradient(90deg, #0a84ff, #30d5c8);
  animation: avPulse 2.4s ease-in-out infinite;
  opacity: 0.35;
}

@keyframes avPulse {
  0%, 100% { opacity: 0.25; transform: scaleY(0.8); }
  50% { opacity: 1; transform: scaleY(1.2); }
}

.avalanche-tip {
  font-size: 11px;
  margin-top: 8px;
  line-height: 1.5;
}

.mini-chain {
  display: flex;
  flex-direction: column;
}

.mini-block {
  background: rgba(255, 255, 255, 0.7);
  border: 1px solid rgba(255, 255, 255, 0.95);
  border-radius: 13px;
  padding: 11px 13px;
}

.mb-title {
  font-size: 12.5px;
  font-weight: 700;
  margin-bottom: 7px;
}

.mb-row {
  display: flex;
  justify-content: space-between;
  gap: 10px;
  font-size: 11px;
  color: var(--ink-3);
  padding: 2px 0;
}

.mb-row b {
  color: #2b4a6f;
  font-weight: 600;
}

.mini-link {
  position: relative;
  padding: 12px 0 12px 20px;
}

.link-arrow {
  position: absolute;
  left: 8px;
  top: 8px;
  color: #0a84ff;
  font-size: 13px;
}

.link-hash {
  font-size: 10px;
  color: var(--ink-3);
}

.mr {
  margin-right: 5px;
}

@media (max-width: 1080px) {
  .hash-grid {
    grid-template-columns: 1fr;
  }
  .side {
    flex-direction: row;
    flex-wrap: wrap;
  }
  .side > div {
    flex: 1 1 300px;
  }
}
</style>
