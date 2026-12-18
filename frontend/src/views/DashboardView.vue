<template>
  <div class="dashboard">
    <div class="page-head fade-up">
      <div>
        <h1 class="title-xl">统计看板</h1>
        <p class="muted">存证业务全景数据 · 实时更新于 {{ updatedAt }}</p>
      </div>
      <el-button round @click="load" :loading="loading">
        <el-icon class="mr"><Refresh /></el-icon>刷新数据
      </el-button>
    </div>

    <div class="kpi-grid stagger">
      <div class="glass kpi" v-for="(k, i) in kpis" :key="i">
        <div class="kpi-icon" :style="{ background: k.bg, color: k.color }">
          <el-icon><component :is="k.icon" /></el-icon>
        </div>
        <div class="kpi-body">
          <div class="kpi-label">{{ k.label }}</div>
          <div class="kpi-value count-num">{{ k.value }}</div>
          <div class="kpi-sub muted">{{ k.sub }}</div>
        </div>
        <div class="kpi-spark" :style="{ background: k.spark }"></div>
      </div>
    </div>

    <div class="charts-row">
      <div class="glass card-pad chart-card fade-up">
        <div class="chart-head">
          <div>
            <div class="title-lg">近 7 天存证提交趋势</div>
            <div class="muted">按创建时间统计新增存证数量</div>
          </div>
          <el-tag round effect="light" size="small">实时</el-tag>
        </div>
        <ChartBox :option="trendOption" height="270px" />
      </div>

      <div class="glass card-pad chart-card fade-up">
        <div class="chart-head">
          <div>
            <div class="title-lg">存证状态分布</div>
            <div class="muted">待审核 / 已生效 / 已驳回 / 已撤销</div>
          </div>
        </div>
        <ChartBox :option="statusOption" height="270px" />
      </div>
    </div>

    <div class="charts-row">
      <div class="glass card-pad chart-card fade-up">
        <div class="chart-head">
          <div>
            <div class="title-lg">校验方式分布</div>
            <div class="muted">四种校验通道的使用次数</div>
          </div>
        </div>
        <ChartBox :option="methodOption" height="260px" />
      </div>

      <div class="glass card-pad chart-card fade-up">
        <div class="chart-head">
          <div>
            <div class="title-lg">系统角色分布</div>
            <div class="muted">平台账号与权限结构</div>
          </div>
        </div>
        <ChartBox :option="roleOption" height="260px" />
      </div>
    </div>

    <div class="bottom-row">
      <div class="glass card-pad fade-up">
        <div class="chart-head">
          <div>
            <div class="title-lg">到期提醒</div>
            <div class="muted">30 天内到期的存证证书</div>
          </div>
          <el-tag type="warning" effect="light" round size="small">{{ expiring.length }} 条</el-tag>
        </div>
        <div class="expire-list">
          <div v-for="e in expiring" :key="e.id" class="expire-row">
            <div class="er-dot"></div>
            <div class="er-main">
              <div class="er-name">{{ e.studentName }} <span class="mono muted">{{ e.certNo }}</span></div>
              <div class="muted">有效期至 {{ e.validUntil }}</div>
            </div>
            <el-tag :type="e.daysLeft <= 7 ? 'danger' : 'warning'" effect="light" round size="small">
              剩 {{ e.daysLeft }} 天
            </el-tag>
          </div>
          <el-empty v-if="!expiring.length" description="暂无临期证书" :image-size="70" />
        </div>
      </div>

      <div class="glass card-pad fade-up">
        <div class="chart-head">
          <div>
            <div class="title-lg">链运行状态</div>
            <div class="muted">完整性校验与共识</div>
          </div>
        </div>
        <div class="chain-state">
          <div class="cs-ring" :class="integrity.valid ? 'ok' : 'bad'">
            <div class="cs-inner">
              <el-icon><component :is="integrity.valid ? 'CircleCheckFilled' : 'WarningFilled'" /></el-icon>
            </div>
          </div>
          <div class="cs-text">
            <div class="cs-title">{{ integrity.valid ? '链完整' : integrity.message }}</div>
            <div class="muted">链高度 {{ stats.chainHeight }} · 三节点共识阈值 2/3</div>
            <div class="cs-tags">
              <el-tag size="small" round effect="light" type="success">共识正常</el-tag>
              <el-tag size="small" round effect="light">SHA-256</el-tag>
              <el-tag size="small" round effect="light" type="info">不可篡改</el-tag>
            </div>
          </div>
        </div>
        <div class="mini-timeline">
          <div v-for="(a, i) in stats.recentAudit || []" :key="i" class="mt-row">
            <span class="mt-dot"></span>
            <span class="mt-action">{{ a.action }}</span>
            <span class="mt-target mono">{{ a.target }}</span>
            <span class="mt-time muted">{{ a.createdAt }}</span>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import http from '@/api/http'
import ChartBox from '@/components/ChartBox.vue'

const loading = ref(false)
const stats = ref({})
const integrity = ref({ valid: true })
const updatedAt = ref('')

const kpis = computed(() => [
  {
    label: '存证总数',
    value: stats.value.total || 0,
    sub: `链上区块 ${stats.value.chainHeight || 0} 个`,
    icon: 'Files',
    color: '#0a84ff',
    bg: 'rgba(10,132,255,.12)',
    spark: 'linear-gradient(135deg, rgba(10,132,255,.18), transparent)'
  },
  {
    label: '已生效证书',
    value: stats.value.approved || 0,
    sub: '可对外校验',
    icon: 'CircleCheck',
    color: '#1f9a4b',
    bg: 'rgba(48,209,88,.14)',
    spark: 'linear-gradient(135deg, rgba(48,209,88,.18), transparent)'
  },
  {
    label: '待审核',
    value: stats.value.pending || 0,
    sub: '等待教务处处理',
    icon: 'Timer',
    color: '#b87400',
    bg: 'rgba(255,159,10,.16)',
    spark: 'linear-gradient(135deg, rgba(255,159,10,.18), transparent)'
  },
  {
    label: '累计校验次数',
    value: stats.value.verifyCount || 0,
    sub: `通过 ${stats.value.validVerify || 0} · 未通过 ${stats.value.invalidVerify || 0}`,
    icon: 'Search',
    color: '#5b63d3',
    bg: 'rgba(110,124,245,.14)',
    spark: 'linear-gradient(135deg, rgba(110,124,245,.18), transparent)'
  }
])

const commonText = { fontFamily: 'inherit', color: '#46536b' }

const trendOption = computed(() => ({
  tooltip: { trigger: 'axis' },
  grid: { left: 40, right: 18, top: 26, bottom: 28 },
  xAxis: {
    type: 'category',
    data: stats.value.trendDays || [],
    axisLine: { lineStyle: { color: 'rgba(148,168,195,.35)' } },
    axisLabel: commonText,
    axisTick: { show: false }
  },
  yAxis: {
    type: 'value',
    minInterval: 1,
    axisLabel: commonText,
    splitLine: { lineStyle: { color: 'rgba(148,168,195,.18)' } }
  },
  series: [
    {
      type: 'line',
      smooth: true,
      data: stats.value.trendCounts || [],
      symbolSize: 7,
      lineStyle: { width: 3, color: '#0a84ff' },
      itemStyle: { color: '#0a84ff', borderColor: '#fff', borderWidth: 2 },
      areaStyle: {
        color: {
          type: 'linear',
          x: 0, y: 0, x2: 0, y2: 1,
          colorStops: [
            { offset: 0, color: 'rgba(10,132,255,.28)' },
            { offset: 1, color: 'rgba(10,132,255,.02)' }
          ]
        }
      },
      animationDuration: 1400,
      animationEasing: 'cubicOut'
    }
  ]
}))

const statusOption = computed(() => ({
  tooltip: { trigger: 'item' },
  legend: { bottom: 0, icon: 'circle', textStyle: commonText, itemWidth: 8, itemHeight: 8 },
  color: ['#ff9f0a', '#30d158', '#ff453a', '#8c9bb0'],
  series: [
    {
      type: 'pie',
      radius: ['52%', '72%'],
      center: ['50%', '44%'],
      avoidLabelOverlap: true,
      itemStyle: { borderColor: '#fff', borderWidth: 3, borderRadius: 6 },
      label: { show: false },
      emphasis: { scale: true, scaleSize: 6, label: { show: true, fontSize: 14, fontWeight: 700 } },
      data: stats.value.statusPie || [],
      animationDuration: 1200
    }
  ]
}))

const methodOption = computed(() => ({
  tooltip: { trigger: 'axis', axisPointer: { type: 'shadow' } },
  grid: { left: 60, right: 20, top: 20, bottom: 26 },
  xAxis: {
    type: 'value',
    axisLabel: commonText,
    splitLine: { lineStyle: { color: 'rgba(148,168,195,.18)' } }
  },
  yAxis: {
    type: 'category',
    data: (stats.value.methodBar || []).map((m) => m.name),
    axisLabel: commonText,
    axisTick: { show: false },
    axisLine: { lineStyle: { color: 'rgba(148,168,195,.35)' } }
  },
  series: [
    {
      type: 'bar',
      data: (stats.value.methodBar || []).map((m) => m.value),
      barWidth: 14,
      itemStyle: {
        borderRadius: [0, 8, 8, 0],
        color: {
          type: 'linear',
          x: 0, y: 0, x2: 1, y2: 0,
          colorStops: [
            { offset: 0, color: '#0a84ff' },
            { offset: 1, color: '#30d5c8' }
          ]
        }
      },
      animationDuration: 1200
    }
  ]
}))

const roleOption = computed(() => ({
  tooltip: { trigger: 'item' },
  legend: { bottom: 0, icon: 'circle', textStyle: commonText, itemWidth: 8, itemHeight: 8 },
  color: ['#0a84ff', '#30d158', '#ff9f0a', '#6e7cf5'],
  series: [
    {
      type: 'pie',
      radius: '62%',
      center: ['50%', '44%'],
      itemStyle: { borderColor: '#fff', borderWidth: 3, borderRadius: 6 },
      label: { fontSize: 11, color: '#46536b' },
      data: stats.value.rolePie || [],
      animationDuration: 1200
    }
  ]
}))

const expiring = computed(() => stats.value.expiring || [])

const load = async () => {
  loading.value = true
  try {
    stats.value = await http.get('/stats/dashboard')
    integrity.value = stats.value.integrity || { valid: true }
    updatedAt.value = new Date().toLocaleTimeString('zh-CN')
  } finally {
    loading.value = false
  }
}

onMounted(load)
</script>

<style scoped>
.dashboard {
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

.kpi-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(230px, 1fr));
  gap: 15px;
}

.kpi {
  position: relative;
  display: flex;
  align-items: center;
  gap: 14px;
  padding: 18px 20px;
  border-radius: 20px;
  overflow: hidden;
}

.kpi-spark {
  position: absolute;
  right: -30px;
  top: -30px;
  width: 120px;
  height: 120px;
  border-radius: 50%;
  filter: blur(20px);
  opacity: 0.7;
}

.kpi-icon {
  width: 46px;
  height: 46px;
  border-radius: 14px;
  display: grid;
  place-items: center;
  font-size: 21px;
  flex: 0 0 46px;
}

.kpi-label {
  font-size: 12px;
  color: var(--ink-3);
}

.kpi-value {
  font-size: 27px;
  font-weight: 780;
  letter-spacing: -1px;
  line-height: 1.2;
  margin: 2px 0;
}

.kpi-sub {
  font-size: 10.5px;
}

.charts-row {
  display: grid;
  grid-template-columns: 1.25fr 1fr;
  gap: 16px;
}

.chart-card {
  border-radius: 22px;
}

.chart-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  margin-bottom: 8px;
}

.chart-head .muted {
  font-size: 11.5px;
  margin-top: 3px;
}

.bottom-row {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 16px;
}

.bottom-row > div {
  border-radius: 22px;
}

.expire-list {
  display: flex;
  flex-direction: column;
  gap: 7px;
  max-height: 240px;
  overflow-y: auto;
}

.expire-row {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 9px 12px;
  border-radius: 12px;
  background: rgba(255, 255, 255, 0.66);
  border: 1px solid rgba(255, 255, 255, 0.95);
  transition: transform 0.35s var(--ease-spring);
}

.expire-row:hover {
  transform: translateX(3px);
}

.er-dot {
  width: 7px;
  height: 7px;
  border-radius: 50%;
  background: #ff9f0a;
  box-shadow: 0 0 0 3px rgba(255, 159, 10, 0.18);
  flex: 0 0 7px;
}

.er-main {
  flex: 1;
  min-width: 0;
}

.er-name {
  font-size: 12.5px;
  font-weight: 650;
}

.er-name .mono {
  font-weight: 500;
  font-size: 10.5px;
  margin-left: 6px;
}

.er-main .muted {
  font-size: 10.5px;
}

.chain-state {
  display: flex;
  align-items: center;
  gap: 16px;
  padding: 14px 16px;
  border-radius: 16px;
  background: rgba(255, 255, 255, 0.66);
  border: 1px solid rgba(255, 255, 255, 0.95);
  margin-bottom: 12px;
}

.cs-ring {
  width: 58px;
  height: 58px;
  flex: 0 0 58px;
  border-radius: 50%;
  display: grid;
  place-items: center;
  position: relative;
}

.cs-ring.ok {
  background: conic-gradient(#30d158 0deg, #30d158 360deg);
}

.cs-ring.bad {
  background: conic-gradient(#ff453a 0deg, #ff453a 200deg, rgba(255, 69, 58, 0.2) 200deg);
}

.cs-inner {
  width: 46px;
  height: 46px;
  border-radius: 50%;
  background: #fff;
  display: grid;
  place-items: center;
  font-size: 22px;
}

.cs-ring.ok .cs-inner {
  color: #30d158;
}

.cs-ring.bad .cs-inner {
  color: #ff453a;
}

.cs-title {
  font-size: 15px;
  font-weight: 700;
  margin-bottom: 2px;
}

.cs-tags {
  display: flex;
  gap: 6px;
  margin-top: 7px;
  flex-wrap: wrap;
}

.mini-timeline {
  display: flex;
  flex-direction: column;
  gap: 5px;
  max-height: 150px;
  overflow-y: auto;
}

.mt-row {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 11.5px;
  padding: 4px 2px;
}

.mt-dot {
  width: 5px;
  height: 5px;
  border-radius: 50%;
  background: #0a84ff;
  flex: 0 0 5px;
}

.mt-action {
  font-weight: 650;
  color: var(--ink-2);
  flex: 0 0 auto;
}

.mt-target {
  font-size: 10.5px;
  color: #2b4a6f;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
  flex: 1;
}

.mt-time {
  font-size: 10px;
  flex: 0 0 auto;
}

.mr {
  margin-right: 5px;
}

@media (max-width: 1080px) {
  .charts-row,
  .bottom-row {
    grid-template-columns: 1fr;
  }
}
</style>
