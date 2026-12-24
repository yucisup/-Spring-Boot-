<template>
  <div class="page stats-page">
    <header class="stats-heading">
      <div>
        <h1>康复统计</h1>
        <p>近 30 天训练与工作量，功能评分按历史记录比较</p>
      </div>
      <el-button :icon="Refresh" @click="loadAll">刷新</el-button>
    </header>

    <div class="stats-filters">
      <label>
        <span>患者</span>
        <el-select v-model="query.patientId" aria-label="选择统计患者" filterable placeholder="选择患者" @change="loadPatientStats">
          <el-option v-for="p in patients" :key="p.id" :label="patientName(p)" :value="p.id" />
        </el-select>
      </label>
      <label>
        <span>治疗师</span>
        <el-select v-model="query.therapistId" aria-label="选择统计治疗师" filterable placeholder="选择治疗师" @change="loadWorkload">
          <el-option v-for="u in therapists" :key="u.id" :label="userName(u)" :value="u.id" />
        </el-select>
      </label>
    </div>

    <div class="stats-grid">
      <section class="stats-panel" :aria-busy="patientLoading">
        <h2>训练依从率</h2>
        <p v-if="counts.total" class="stats-caption">已完成 {{ counts.done }} 项，共 {{ counts.total }} 项排期</p>
        <p v-else class="stats-caption">按排期完成状态统计</p>
        <ChartBox v-if="counts.total" :option="complianceOption" animate-updates height="290px" />
        <div v-else class="stats-empty">{{ patientMessage || '近 30 天暂无训练排期' }}</div>
      </section>

      <section class="stats-panel" :aria-busy="patientLoading">
        <h2>功能改善幅度</h2>
        <p class="stats-caption">同一量表的最近得分减去初评得分</p>
        <ChartBox v-if="improvement.length" :option="improvementOption" animate-updates height="290px" />
        <div v-else class="stats-empty">{{ patientMessage || '暂无可比较的量表得分' }}</div>
      </section>

      <section class="stats-panel workload-panel" :aria-busy="workloadLoading">
        <h2>治疗师工作量</h2>
        <p class="stats-caption">打卡数按近 30 天统计</p>
        <ChartBox v-if="workload" :option="workloadOption" animate-updates height="255px" />
        <div v-else class="stats-empty workload-empty">{{ workloadMessage }}</div>
      </section>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { Refresh } from '@element-plus/icons-vue'
import ChartBox from '@/components/ChartBox.vue'
import { getStatsCompliance, getStatsImprovement, getStatsTherapistWorkload, getPatients, getUserPage } from '@/api'
import { toList, patientName, userName } from '@/utils/format'
import { useUserStore } from '@/store/user'

const store = useUserStore()
const patients = ref([])
const therapists = ref([])
const compliance = ref(null)
const improvement = ref([])
const workload = ref(null)
const patientLoading = ref(true)
const workloadLoading = ref(true)
const patientError = ref(false)
const workloadError = ref(false)
const query = reactive({ patientId: null, therapistId: null })
let patientRequest = 0
let workloadRequest = 0

const patientMessage = computed(() => {
  if (patientLoading.value) return '正在加载患者统计…'
  if (patientError.value) return '统计加载失败，请刷新重试'
  return query.patientId == null ? '请选择患者' : ''
})
const workloadMessage = computed(() => {
  if (workloadLoading.value) return '正在加载治疗师统计…'
  if (workloadError.value) return '工作量加载失败，请刷新重试'
  return '请选择治疗师'
})

const counts = computed(() => {
  const total = Math.max(0, Number(compliance.value?.total) || 0)
  const done = Math.min(total, Math.max(0, Number(compliance.value?.done) || 0))
  return { done, total }
})
const animation = {
  animation: !window.matchMedia('(prefers-reduced-motion: reduce)').matches,
  animationDuration: 760,
  animationDurationUpdate: 520,
  animationEasing: 'cubicOut',
  animationEasingUpdate: 'cubicOut'
}
const completionColors = ['#546fc5', '#91cc75']
const axisLabel = { color: '#56666a' }
const splitLine = { lineStyle: { color: '#edf0f1' } }

const complianceOption = computed(() => {
  const { done, total } = counts.value
  return {
    ...animation,
    color: completionColors,
    aria: { enabled: true },
    tooltip: { trigger: 'item', formatter: '{b}<br/>{c} 项（{d}%）', confine: true },
    legend: { bottom: 3, selectedMode: false, itemWidth: 15, itemHeight: 9, textStyle: axisLabel },
    series: [{
      id: 'compliance',
      name: '训练依从率',
      type: 'pie',
      radius: ['42%', '69%'],
      center: ['50%', '46%'],
      minShowLabelAngle: 5,
      animationType: 'expansion',
      animationTypeUpdate: 'transition',
      itemStyle: { borderColor: '#fff', borderWidth: 3 },
      label: { formatter: '{b}\n{d}%', color: '#394b4e', edgeDistance: 8 },
      labelLine: { length: 12, length2: 9 },
      emphasis: { scaleSize: 5 },
      data: [
        { name: '未完成', value: total - done },
        { name: '已完成', value: done }
      ]
    }]
  }
})

const improvementOption = computed(() => ({
  ...animation,
  aria: { enabled: true },
  tooltip: { trigger: 'axis', confine: true, valueFormatter: (value) => value + ' 分' },
  grid: { left: 12, right: 14, top: 26, bottom: 18, containLabel: true },
  xAxis: {
    type: 'category',
    data: improvement.value.map((row) => row.scaleName),
    axisLabel: { ...axisLabel, width: 95, overflow: 'truncate', hideOverlap: true },
    axisTick: { show: false }
  },
  yAxis: { type: 'value', name: '分', axisLabel, splitLine },
  series: [{
    id: 'improvement',
    name: '分数变化',
    type: 'bar',
    barMaxWidth: 42,
    data: improvement.value.map((row) => ({
      name: row.scaleName,
      value: Number(row.improvement),
      itemStyle: { color: Number(row.improvement) >= 0 ? '#68a77d' : '#cb756e' }
    }))
  }]
}))

const workloadMetrics = [
  { label: '患者数', key: 'patientCount', color: '#546fc5' },
  { label: '计划数', key: 'planCount', color: '#68a77d' },
  { label: '复评数', key: 'reassessCount', color: '#8c77b5' },
  { label: '打卡数', key: 'checkInCount', color: '#ca9854' }
]
const workloadOption = computed(() => ({
  ...animation,
  aria: { enabled: true },
  tooltip: { trigger: 'axis', confine: true, axisPointer: { type: 'shadow' } },
  grid: { left: 12, right: 14, top: 26, bottom: 12, containLabel: true },
  xAxis: { type: 'category', data: workloadMetrics.map(({ label }) => label), axisLabel, axisTick: { show: false } },
  yAxis: { type: 'value', minInterval: 1, axisLabel, splitLine },
  series: [{
    id: 'workload',
    name: '工作量',
    type: 'bar',
    barMaxWidth: 54,
    data: workloadMetrics.map(({ key, label, color }) => ({
      name: label,
      value: Number(workload.value?.[key] ?? 0),
      itemStyle: { color }
    }))
  }]
}))

function recentDates() {
  const end = new Date()
  const start = new Date(end)
  start.setDate(end.getDate() - 29)
  const format = (d) => [d.getFullYear(), String(d.getMonth() + 1).padStart(2, '0'), String(d.getDate()).padStart(2, '0')].join('-')
  return { start: format(start), end: format(end) }
}

async function loadPatientStats() {
  const request = ++patientRequest
  patientError.value = false
  patientLoading.value = query.patientId != null
  if (!patientLoading.value) {
    compliance.value = null
    improvement.value = []
    return
  }
  const patientId = query.patientId
  const [training, scores] = await Promise.allSettled([
    getStatsCompliance({ patientId, ...recentDates() }),
    getStatsImprovement({ patientId })
  ])
  if (request !== patientRequest) return
  compliance.value = training.status === 'fulfilled' ? training.value : null
  improvement.value = scores.status === 'fulfilled'
    ? toList(scores.value).filter((row) => row.improvement != null && Number.isFinite(Number(row.improvement)))
    : []
  patientError.value = training.status === 'rejected' || scores.status === 'rejected'
  patientLoading.value = false
}

async function loadWorkload() {
  const request = ++workloadRequest
  workloadError.value = false
  workloadLoading.value = query.therapistId != null
  if (!workloadLoading.value) {
    workload.value = null
    return
  }
  try {
    const data = await getStatsTherapistWorkload({ therapistId: query.therapistId, ...recentDates() })
    if (request === workloadRequest) workload.value = data
  } catch {
    if (request === workloadRequest) {
      workload.value = null
      workloadError.value = true
    }
  } finally {
    if (request === workloadRequest) workloadLoading.value = false
  }
}

async function loadAll() {
  if (query.patientId == null || query.therapistId == null) {
    const [p, t] = await Promise.allSettled([getPatients({}), getUserPage({ role: 'THERAPIST', size: 500 })])
    if (p.status === 'fulfilled') {
      patients.value = toList(p.value)
      query.patientId ??= patients.value[0]?.id ?? null
    }
    if (t.status === 'fulfilled') {
      therapists.value = toList(t.value)
      query.therapistId ??= therapists.value.find((user) => user.id === store.userId)?.id ?? therapists.value[0]?.id ?? null
    }
  }
  await Promise.all([loadPatientStats(), loadWorkload()])
}

onMounted(loadAll)
</script>

<style scoped>
.stats-page { display: grid; gap: 14px; padding: 0; }
.stats-heading, .stats-filters { display: flex; align-items: center; gap: 12px; flex-wrap: wrap; }
.stats-heading { justify-content: space-between; }
.stats-heading h1 { margin: 0; font-size: 24px; font-weight: 650; }
.stats-heading p, .stats-caption { margin: 5px 0 0; color: var(--rehab-muted); font-size: 12px; }
.stats-filters label { display: flex; align-items: center; gap: 8px; font-size: 13px; }
.stats-filters .el-select { width: 185px; }
.stats-grid { display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 14px; }
.stats-panel { min-width: 0; padding: 14px 16px 9px; border: 1px solid var(--rehab-line); background: #fff; }
.stats-panel h2 { margin: 0; font-size: 15px; font-weight: 650; }
.workload-panel { grid-column: 1 / -1; }
.stats-empty { display: grid; place-items: center; height: 290px; color: var(--rehab-muted); font-size: 13px; }
.workload-empty { height: 255px; }
@media (max-width: 850px) { .stats-grid { grid-template-columns: 1fr; } }
</style>
