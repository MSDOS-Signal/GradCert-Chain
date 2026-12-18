<template>
  <div class="chain-page">
    <div class="page-head fade-up">
      <div>
        <h1 class="title-xl">链信息 · 区块链浏览器</h1>
        <p class="muted">
          每条记录包含 index、prevHash、timestamp、data、hash 五个字段，后一条的 prevHash 等于前一条的 hash
        </p>
      </div>
      <div class="head-actions">
        <el-button round @click="load" :loading="loading">
          <el-icon class="mr"><Refresh /></el-icon>刷新
        </el-button>
        <el-button v-if="canManage" type="primary" round @click="checkIntegrity" :loading="checking">
          <el-icon class="mr"><CircleCheck /></el-icon>校验链完整性
        </el-button>
      </div>
    </div>

    <!-- 概览 -->
    <div class="overview stagger">
      <div class="glass ov-card">
        <div class="ov-icon blue"><el-icon><Link /></el-icon></div>
        <div>
          <div class="ov-label">链高度</div>
          <div class="ov-value count-num">{{ blocks.length }}</div>
        </div>
      </div>
      <div class="glass ov-card">
        <div class="ov-icon green"><el-icon><CircleCheck /></el-icon></div>
        <div>
          <div class="ov-label">完整性状态</div>
          <div class="ov-value" :class="integrityOk ? 'ok' : 'bad'">
            {{ integrityOk ? '链完整' : '存在断裂' }}
          </div>
        </div>
      </div>
      <div class="glass ov-card">
        <div class="ov-icon amber"><el-icon><WarningFilled /></el-icon></div>
        <div>
          <div class="ov-label">被篡改区块</div>
          <div class="ov-value">{{ tamperedCount }} 个</div>
        </div>
      </div>
      <div class="glass ov-card">
        <div class="ov-icon violet"><el-icon><Cpu /></el-icon></div>
        <div>
          <div class="ov-label">哈希算法</div>
          <div class="ov-value small">SHA-256</div>
        </div>
      </div>
    </div>

    <!-- 操作区 -->
    <div v-if="canManage" class="glass card-pad ops-card fade-up">
      <div class="ops-left">
        <div class="ops-title"><el-icon><Operation /></el-icon> 区块链原理演示</div>
        <div class="muted">模拟篡改会修改区块数据而保留原哈希，校验时即可发现断裂；点击恢复可还原数据</div>
      </div>
      <div class="ops-right">
        <el-select v-model="targetIndex" placeholder="选择区块" style="width: 160px">
          <el-option
            v-for="b in blocks"
            :key="b.index"
            :label="`区块 #${b.index}${b.tampered ? ' · 已篡改' : ''}`"
            :value="b.index"
          />
        </el-select>
        <el-button type="danger" plain round :loading="tampering" @click="doTamper">
          <el-icon class="mr"><Edit /></el-icon>模拟篡改
        </el-button>
        <el-button type="success" plain round :loading="restoring" @click="doRestore">
          <el-icon class="mr"><RefreshLeft /></el-icon>恢复数据
        </el-button>
      </div>
    </div>

    <!-- 完整性结果 -->
    <transition name="page">
      <div v-if="checkResult" class="glass result-banner fade-up" :class="checkResult.valid ? 'ok' : 'bad'">
        <div class="rb-icon">
          <el-icon><component :is="checkResult.valid ? 'CircleCheckFilled' : 'WarningFilled'" /></el-icon>
        </div>
        <div class="rb-body">
          <div class="rb-title">{{ checkResult.valid ? '链完整' : checkResult.message }}</div>
          <div class="rb-sub">
            共校验 {{ checkResult.height }} 个区块 · 校验时间 {{ checkResult.checkedAt }}
            <span v-if="!checkResult.valid" class="broken">断裂位置：#{{ checkResult.brokenIndex }}</span>
          </div>
        </div>
        <el-button v-if="!checkResult.valid" size="small" round @click="doRestore">
          一键恢复
        </el-button>
      </div>
    </transition>

    <!-- 区块时间线 -->
    <div v-loading="loading" class="chain-list" :class="{ scanning }">
      <div class="chain-beam" v-if="scanning"></div>
      <article
        v-for="(b, i) in blocks"
        :key="b.index"
        class="block-card glass"
        :class="{
          broken: isBroken(b.index),
          tampered: b.tampered,
          active: expanded === b.index
        }"
        :style="{ animationDelay: i * 0.05 + 's' }"
      >
        <div class="chain-connector" v-if="i < blocks.length - 1">
          <span class="connector-line"></span>
          <span class="connector-arrow">↓</span>
          <span class="connector-hash mono">{{ shortHash(b.hash, 10, 6) }}</span>
        </div>

        <div class="block-head" @click="toggle(b.index)">
          <div class="bh-left">
            <div class="index-badge">#{{ b.index }}</div>
            <div>
              <div class="bh-title">
                {{ b.index === 0 ? '创世区块' : b.certNo || '业务存证' }}
                <el-tag v-if="b.tampered" size="small" type="danger" effect="light" round class="tag-ml">
                  已篡改
                </el-tag>
                <el-tag v-if="isBroken(b.index)" size="small" type="warning" effect="light" round class="tag-ml">
                  断裂点
                </el-tag>
              </div>
              <div class="bh-sub mono">{{ b.timestampText }} · {{ b.operator || 'SYSTEM' }}</div>
            </div>
          </div>
          <div class="bh-right">
            <span class="hash-ok" :class="b.hashOk ? 'yes' : 'no'">
              <el-icon><component :is="b.hashOk ? 'CircleCheckFilled' : 'CircleCloseFilled'" /></el-icon>
              {{ b.hashOk ? '哈希一致' : '哈希不匹配' }}
            </span>
            <el-icon class="expand-ic" :class="{ open: expanded === b.index }"><ArrowDown /></el-icon>
          </div>
        </div>

        <transition name="page">
          <div v-if="expanded === b.index" class="block-body">
            <div class="field-grid">
              <div class="field">
                <span class="f-label">index</span>
                <span class="f-value mono">{{ b.index }}</span>
              </div>
              <div class="field">
                <span class="f-label">timestamp</span>
                <span class="f-value mono">{{ b.timestamp }} · {{ b.timestampText }}</span>
              </div>
              <div class="field span-2">
                <span class="f-label">prevHash</span>
                <span class="f-value mono copyable" @click="copyText(b.prevHash)">
                  {{ b.prevHash }}<el-icon><CopyDocument /></el-icon>
                </span>
              </div>
              <div class="field span-2">
                <span class="f-label">hash</span>
                <span class="f-value mono copyable" :class="{ mismatch: !b.hashOk }" @click="copyText(b.hash)">
                  {{ b.hash }}<el-icon><CopyDocument /></el-icon>
                </span>
              </div>
              <div class="field span-2">
                <span class="f-label">data（业务字段）</span>
                <pre class="data-pre">{{ pretty(b.data) }}</pre>
              </div>
            </div>

            <div class="calc-row">
              <div class="calc-label">
                <el-icon><Cpu /></el-icon>
                重算哈希 SHA-256(index + prevHash + timestamp + data)
              </div>
              <div class="calc-hash mono" :class="{ mismatch: !b.hashOk }">{{ b.calcHash }}</div>
            </div>

            <div class="consensus-row">
              <span class="f-label">三节点共识</span>
              <div class="node-chips">
                <span v-for="(n, idx) in b.consensus" :key="idx" class="node-chip" :class="n.valid ? 'ok' : 'bad'">
                  {{ n.node }} · {{ n.valid ? '通过' : '弃权' }}
                </span>
                <span v-if="!b.consensus?.length" class="muted">该区块无共识记录</span>
              </div>
            </div>

            <div class="block-actions">
              <el-button size="small" round @click.stop="copyText(b.hash)">复制哈希</el-button>
              <el-button size="small" round @click.stop="$router.push('/hash-demo')">前往哈希演示</el-button>
            </div>
          </div>
        </transition>
      </article>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import http from '@/api/http'
import { useAuthStore } from '@/stores/auth'
import { copyText, shortHash } from '@/utils/format'

const auth = useAuthStore()
const blocks = ref([])
const loading = ref(false)
const checking = ref(false)
const scanning = ref(false)
const tampering = ref(false)
const restoring = ref(false)
const expanded = ref(null)
const targetIndex = ref(1)
const checkResult = ref(null)

const canManage = computed(() => ['ACADEMIC', 'SUPER_ADMIN'].includes(auth.role))
const integrityOk = computed(() => !checkResult.value || checkResult.value.valid)
const tamperedCount = computed(() => blocks.value.filter((b) => b.tampered).length)

const isBroken = (idx) => checkResult.value && !checkResult.value.valid && checkResult.value.brokenIndex === idx

const pretty = (s) => {
  try {
    return JSON.stringify(JSON.parse(s), null, 2)
  } catch {
    return s
  }
}

const toggle = (idx) => {
  expanded.value = expanded.value === idx ? null : idx
}

const load = async () => {
  loading.value = true
  try {
    const r = await http.get('/chain/blocks')
    blocks.value = r.blocks
    if (!blocks.value.some((b) => b.index === targetIndex.value)) {
      targetIndex.value = blocks.value.length > 1 ? blocks.value[1].index : 0
    }
  } finally {
    loading.value = false
  }
}

const readIntegrity = async () => {
  try {
    return await http.get('/chain/blocks')
  } catch {
    return null
  }
}

const checkIntegrity = async () => {
  checking.value = true
  scanning.value = true
  try {
    // 逐块扫描动画
    for (let i = 0; i < blocks.value.length; i++) {
      expanded.value = blocks.value[i].index
      await new Promise((r) => setTimeout(r, 130))
    }
    const res = await http.post('/chain/integrity')
    checkResult.value = res
    const simple = await readIntegrity()
    if (simple) blocks.value = simple.blocks
    if (res.valid) {
      ElMessage.success('链完整，所有区块哈希校验一致')
    } else {
      ElMessage.error(res.message)
    }
  } finally {
    checking.value = false
    scanning.value = false
  }
}

const doTamper = async () => {
  try {
    await ElMessageBox.confirm(
      `将修改区块 #${targetIndex.value} 的 data（姓名与学位），但保留原 hash。是否继续？`,
      '模拟篡改',
      { confirmButtonText: '确认篡改', cancelButtonText: '取消', type: 'warning' }
    )
  } catch {
    return
  }
  tampering.value = true
  try {
    const res = await http.post('/chain/tamper', { index: targetIndex.value })
    ElMessage.warning(res.message)
    await load()
    expanded.value = targetIndex.value
    const r = await http.post('/chain/integrity')
    checkResult.value = r
    const simple = await readIntegrity()
    if (simple) blocks.value = simple.blocks
  } finally {
    tampering.value = false
  }
}

const doRestore = async () => {
  restoring.value = true
  try {
    const res = await http.post('/chain/restore', {})
    ElMessage.success(res.message)
    await load()
    const r = await http.post('/chain/integrity')
    checkResult.value = r
    expanded.value = null
  } finally {
    restoring.value = false
  }
}

onMounted(load)
</script>

<style scoped>
.chain-page {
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

.head-actions {
  display: flex;
  gap: 10px;
  flex-shrink: 0;
}

.overview {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(180px, 1fr));
  gap: 14px;
}

.ov-card {
  display: flex;
  align-items: center;
  gap: 13px;
  padding: 15px 18px;
  border-radius: 18px;
}

.ov-icon {
  width: 42px;
  height: 42px;
  border-radius: 13px;
  display: grid;
  place-items: center;
  font-size: 19px;
}

.ov-icon.blue { color: #0a84ff; background: rgba(10, 132, 255, 0.12); }
.ov-icon.green { color: #1f9a4b; background: rgba(48, 209, 88, 0.13); }
.ov-icon.amber { color: #b87400; background: rgba(255, 159, 10, 0.15); }
.ov-icon.violet { color: #5b63d3; background: rgba(110, 124, 245, 0.13); }

.ov-label {
  font-size: 11.5px;
  color: var(--ink-3);
}

.ov-value {
  font-size: 21px;
  font-weight: 750;
  letter-spacing: -0.6px;
  margin-top: 2px;
}

.ov-value.small {
  font-size: 16px;
}

.ov-value.ok { color: #1f9a4b; }
.ov-value.bad { color: #c0392b; }

.ops-card {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 18px;
  border-radius: 20px;
  flex-wrap: wrap;
}

.ops-title {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 14px;
  font-weight: 700;
  margin-bottom: 5px;
}

.ops-title .el-icon {
  color: #0a84ff;
}

.ops-right {
  display: flex;
  gap: 10px;
  align-items: center;
  flex-wrap: wrap;
}

.result-banner {
  display: flex;
  align-items: center;
  gap: 14px;
  padding: 15px 20px;
  border-radius: 18px;
}

.result-banner.ok {
  background: rgba(48, 209, 88, 0.1);
  border-color: rgba(48, 209, 88, 0.28);
}

.result-banner.bad {
  background: rgba(255, 69, 58, 0.09);
  border-color: rgba(255, 69, 58, 0.26);
}

.rb-icon {
  font-size: 26px;
}

.result-banner.ok .rb-icon { color: #26b45f; }
.result-banner.bad .rb-icon { color: #e0352b; }

.rb-body {
  flex: 1;
}

.rb-title {
  font-size: 15px;
  font-weight: 700;
}

.rb-sub {
  font-size: 11.5px;
  color: var(--ink-3);
  margin-top: 3px;
}

.broken {
  margin-left: 10px;
  color: #c0392b;
  font-weight: 700;
}

.chain-list {
  position: relative;
  display: flex;
  flex-direction: column;
  gap: 14px;
  min-height: 200px;
  padding-bottom: 10px;
}

.chain-beam {
  position: absolute;
  left: 0;
  right: 0;
  height: 90px;
  background: linear-gradient(180deg, transparent, rgba(10, 132, 255, 0.16), transparent);
  animation: beamMove 1.1s linear infinite;
  pointer-events: none;
  z-index: 3;
}

@keyframes beamMove {
  from { top: -90px; }
  to { top: 100%; }
}

.block-card.glass {
  position: relative;
  overflow: visible;
  padding: 0;
  border-radius: 20px;
  transition: all 0.45s var(--ease-spring);
  animation: fadeUp 0.55s var(--ease-spring) both;
}

.block-card::after {
  border-radius: 20px;
}

.block-card.tampered {
  border-color: rgba(255, 159, 10, 0.4);
}

.block-card.broken {
  border-color: rgba(255, 69, 58, 0.55);
  box-shadow: 0 0 0 3px rgba(255, 69, 58, 0.1), var(--glass-shadow);
  animation: brokenPulse 2s ease-in-out infinite;
}

@keyframes brokenPulse {
  0%, 100% { box-shadow: 0 0 0 2px rgba(255, 69, 58, 0.12), var(--glass-shadow); }
  50% { box-shadow: 0 0 0 6px rgba(255, 69, 58, 0.06), var(--glass-shadow); }
}

.chain-connector {
  position: absolute;
  left: 40px;
  bottom: -15px;
  width: 2px;
  height: 15px;
  display: flex;
  align-items: flex-end;
}

.connector-line {
  position: absolute;
  left: 0;
  top: 0;
  bottom: 0;
  width: 2px;
  background: linear-gradient(180deg, rgba(10, 132, 255, 0.75), rgba(48, 213, 200, 0.8));
  box-shadow: 0 0 8px rgba(10, 132, 255, 0.45);
}

.connector-arrow {
  position: absolute;
  left: -5px;
  bottom: -10px;
  font-size: 11px;
  color: #0a84ff;
  opacity: 0.9;
}

.connector-hash {
  position: absolute;
  left: 16px;
  bottom: -7px;
  font-size: 9.5px;
  color: #0a6fd1;
  white-space: nowrap;
  background: rgba(255, 255, 255, 0.92);
  border: 1px solid rgba(10, 132, 255, 0.16);
  padding: 1px 7px;
  border-radius: 99px;
}

.block-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 14px;
  padding: 16px 20px;
  cursor: pointer;
  user-select: none;
}

.bh-left {
  display: flex;
  align-items: center;
  gap: 13px;
  min-width: 0;
}

.index-badge {
  width: 44px;
  height: 44px;
  flex: 0 0 44px;
  border-radius: 13px;
  display: grid;
  place-items: center;
  font-size: 13px;
  font-weight: 750;
  color: #0a6fd1;
  background: linear-gradient(135deg, rgba(10, 132, 255, 0.14), rgba(48, 213, 200, 0.14));
  border: 1px solid rgba(10, 132, 255, 0.16);
  font-variant-numeric: tabular-nums;
}

.bh-title {
  font-size: 14px;
  font-weight: 700;
  display: flex;
  align-items: center;
  gap: 6px;
  flex-wrap: wrap;
}

.tag-ml {
  margin-left: 2px;
}

.bh-sub {
  font-size: 11px;
  color: var(--ink-3);
  margin-top: 3px;
}

.bh-right {
  display: flex;
  align-items: center;
  gap: 12px;
}

.hash-ok {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  font-size: 11.5px;
  font-weight: 600;
  padding: 4px 10px;
  border-radius: 99px;
}

.hash-ok.yes {
  color: #1f9a4b;
  background: rgba(48, 209, 88, 0.12);
}

.hash-ok.no {
  color: #c0392b;
  background: rgba(255, 69, 58, 0.12);
}

.expand-ic {
  font-size: 13px;
  color: var(--ink-3);
  transition: transform 0.4s var(--ease-spring);
}

.expand-ic.open {
  transform: rotate(180deg);
}

.block-body {
  padding: 0 20px 18px;
}

.field-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 10px;
  margin-bottom: 12px;
}

.field {
  background: rgba(255, 255, 255, 0.66);
  border: 1px solid rgba(255, 255, 255, 0.95);
  border-radius: 12px;
  padding: 9px 12px;
  display: flex;
  flex-direction: column;
  gap: 4px;
  min-width: 0;
}

.field.span-2 {
  grid-column: 1 / -1;
}

.f-label {
  font-size: 10.5px;
  letter-spacing: 0.4px;
  color: var(--ink-3);
  text-transform: uppercase;
}

.f-value {
  font-size: 12px;
  word-break: break-all;
  line-height: 1.55;
}

.copyable {
  cursor: pointer;
  display: flex;
  align-items: flex-start;
  gap: 7px;
}

.copyable .el-icon {
  flex: 0 0 auto;
  margin-top: 3px;
  opacity: 0.45;
  transition: opacity 0.3s;
}

.copyable:hover .el-icon {
  opacity: 1;
  color: #0a84ff;
}

.f-value.mismatch {
  color: #c0392b;
}

.data-pre {
  margin: 2px 0 0;
  font-family: 'SF Mono', Consolas, monospace;
  font-size: 11px;
  line-height: 1.6;
  color: #2b4a6f;
  background: rgba(10, 132, 255, 0.05);
  border-radius: 9px;
  padding: 9px 11px;
  max-height: 190px;
  overflow: auto;
  white-space: pre-wrap;
}

.calc-row {
  background: linear-gradient(120deg, rgba(10, 132, 255, 0.07), rgba(48, 213, 200, 0.06));
  border: 1px solid rgba(10, 132, 255, 0.14);
  border-radius: 12px;
  padding: 11px 13px;
  margin-bottom: 10px;
}

.calc-label {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 11px;
  color: var(--ink-2);
  margin-bottom: 5px;
}

.calc-hash {
  font-size: 11px;
  word-break: break-all;
  color: #1f6b4b;
}

.calc-hash.mismatch {
  color: #c0392b;
}

.consensus-row {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-wrap: wrap;
  margin-bottom: 12px;
}

.node-chips {
  display: flex;
  gap: 6px;
  flex-wrap: wrap;
}

.node-chip {
  font-size: 10.5px;
  font-weight: 600;
  padding: 3px 9px;
  border-radius: 99px;
}

.node-chip.ok {
  color: #1f9a4b;
  background: rgba(48, 209, 88, 0.12);
}

.node-chip.bad {
  color: #b87400;
  background: rgba(255, 159, 10, 0.16);
}

.block-actions {
  display: flex;
  gap: 8px;
}

.mr {
  margin-right: 5px;
}

@media (max-width: 900px) {
  .page-head {
    flex-direction: column;
  }
  .field-grid {
    grid-template-columns: 1fr;
  }
  .ops-card {
    flex-direction: column;
    align-items: flex-start;
  }
}
</style>
