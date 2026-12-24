<template>
  <div class="dashboard">
    <header class="page-heading">
      <div>
        <h1>{{ isStaff ? '康复工作台' : '我的康复' }}</h1>
        <span class="date-display">{{ today }}</span>
      </div>
      <div class="heading-actions">
        <el-button tag="router-link" :to="isStaff ? '/alerts' : '/consultation'">
          {{ isStaff ? '查看预警' : '在线咨询' }}
        </el-button>
        <el-button type="primary" tag="router-link" :to="isStaff ? '/plans/form' : '/plans'">
          {{ isStaff ? '新建计划' : '查看治疗计划' }}
        </el-button>
      </div>
    </header>

    <section v-if="isStaff" class="metrics" aria-label="业务概览" :aria-busy="overviewLoading">
      <article v-for="card in cards" :key="card.label" class="metric">
        <div class="metric-details">
          <p>{{ card.label }}</p>
          <strong>{{ card.value }}</strong>
        </div>
        <router-link v-if="card.to" :to="card.to" class="metric-link" :aria-label="card.label">
          <el-icon><ArrowRight /></el-icon>
        </router-link>
      </article>
    </section>

    <section v-if="isStaff" class="panel plan-panel" aria-labelledby="recent-plans-title">
      <header class="panel-heading">
        <h2 id="recent-plans-title">最近建立的计划</h2>
        <router-link to="/plans" class="all-plans">全部计划 <el-icon><ArrowRight /></el-icon></router-link>
      </header>
      <el-table v-loading="plansLoading" :data="recentPlans" :empty-text="plansError ? '计划加载失败' : '暂无治疗计划'">
        <el-table-column label="计划名称" min-width="155">
          <template #default="{ row }"><router-link :to="`/plans/${row.id}`">{{ row.name }}</router-link></template>
        </el-table-column>
        <el-table-column label="患者" min-width="110">
          <template #default="{ row }">{{ patientName(row) }}</template>
        </el-table-column>
        <el-table-column label="阶段" width="95">
          <template #default="{ row }">第 {{ row.stage }} 阶段</template>
        </el-table-column>
        <el-table-column label="开始日期" prop="startDate" width="112" />
        <el-table-column label="状态" width="82">
          <template #default="{ row }">
            <el-tag :type="PLAN_STATUS_TAG[row.status]" effect="plain" size="small">{{ PLAN_STATUS[row.status] }}</el-tag>
          </template>
        </el-table-column>
      </el-table>
    </section>

    <section class="tracking" aria-labelledby="tracking-title">
      <header class="tracking-heading">
        <h2 id="tracking-title">{{ isStaff ? '患者训练跟踪' : '训练进度' }}</h2>
        <label v-if="isStaff" class="patient-filter">
          <span>患者</span>
          <el-select
            v-model="patientId"
            aria-label="选择患者"
            filterable
            clearable
            :loading="profilesLoading"
            placeholder="选择患者"
            @change="loadCharts"
          >
            <el-option v-for="p in patients" :key="p.id" :label="patientName(p)" :value="p.id" />
          </el-select>
        </label>
      </header>

      <div class="tracking-grid" :aria-busy="profilesLoading || chartsLoading">
        <article class="panel">
          <header class="panel-heading">
            <div>
              <h3>疼痛评分趋势</h3>
              <p>最近 30 条疼痛反馈</p>
            </div>
            <span class="panel-chip">VAS 0–10</span>
          </header>
          <div v-if="painState" class="panel-empty"><el-icon :size="25"><DataLine /></el-icon>{{ painState }}</div>
          <ChartBox v-else :option="painOption" height="180px" />
        </article>

        <article class="panel">
          <header class="panel-heading">
            <div>
              <h3>训练依从率</h3>
              <p>已完成训练占应完成训练的比例</p>
            </div>
            <span class="panel-chip">近 30 天</span>
          </header>
          <div v-if="complianceState" class="panel-empty">
            <el-icon :size="25"><CircleCheck /></el-icon>{{ complianceState }}
          </div>
          <div v-else class="compliance-body">
            <strong class="progress-rate">{{ complianceRate }}<small>%</small></strong>
            <progress :value="complianceRate" max="100" aria-label="训练依从率百分比" />
            <dl class="compliance-counts">
              <div><dt><span class="count-dot done"></span>已完成</dt><dd>{{ compliance.done }} 次</dd></div>
              <div><dt><span class="count-dot"></span>应完成</dt><dd>{{ compliance.total }} 次</dd></div>
            </dl>
          </div>
        </article>
      </div>
    </section>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import ChartBox from '@/components/ChartBox.vue'
import { getStatsOverview, getStatsPainTrend, getStatsCompliance, getPatients, getPlans } from '@/api'
import { pick, fmtDate, toList, patientName } from '@/utils/format'
import { useUserStore } from '@/store/user'
import { PLAN_STATUS, PLAN_STATUS_TAG } from '@/utils/constants'

const store = useUserStore()
const isStaff = computed(() => ['ADMIN', 'THERAPIST'].includes(store.role))
const now = new Date()
const today = new Intl.DateTimeFormat('zh-CN', {
  year: 'numeric', month: 'long', day: 'numeric', weekday: 'long'
}).format(now)

const overview = ref({})
const overviewLoading = ref(false)
const painList = ref(null)
const compliance = ref(null)
const patients = ref([])
const patientId = ref(null)
const profilesLoading = ref(true)
const profilesFailed = ref(false)
const chartsLoading = ref(false)
const recentPlans = ref([])
const plansLoading = ref(false)
const plansError = ref(false)
let chartRequest = 0

const cards = computed(() => [
  {
    label: '患者档案',
    value: pick(overview.value, ['patientCount', 'patientTotal', 'patients'], '—'),
    to: '/patients'
  },
  {
    label: '治疗师',
    value: pick(overview.value, ['therapistCount', 'therapistTotal', 'therapists'], '—'),
  },
  {
    label: '近一周打卡',
    value: pick(overview.value, ['weekCheckinCount', 'weekCheckInCount', 'checkinCount', 'weekCheckins'], '—'),
    to: '/checkins'
  },
  {
    label: '待处理预警',
    value: pick(overview.value, ['pendingAlertCount', 'pendingAlerts', 'alertCount', 'alerts'], '—'),
    to: '/alerts'
  }
])

const trackingState = computed(() => {
  if (profilesLoading.value || chartsLoading.value) return '正在加载训练数据…'
  if (profilesFailed.value) return '患者档案加载失败'
  if (!patients.value.length) return isStaff.value ? '暂无可查看的患者档案' : '暂无个人档案，请联系治疗师建档'
  if (patientId.value == null) return '请选择患者'
  return ''
})

const painState = computed(() => trackingState.value ||
  (painList.value == null ? '疼痛反馈加载失败' : painList.value.length ? '' : '暂无疼痛反馈'))
const complianceState = computed(() => trackingState.value ||
  (compliance.value == null ? '训练数据加载失败' : compliance.value.total ? '' : '近 30 天暂无应完成的训练'))
const complianceRate = computed(() => Math.min(100, Math.max(0, Number(compliance.value?.rate) || 0)))

const painOption = computed(() => {
  const points = (painList.value || []).map((item) => ({
    time: fmtDate(item.feedbackTime || item.createdAt),
    score: item.painLevel ?? item.pain_level ?? null
  }))
  return {
    color: ['#176b56'],
    tooltip: { trigger: 'axis', confine: true },
    grid: { left: 7, right: 14, top: 16, bottom: 8, containLabel: true },
    xAxis: {
      type: 'category',
      data: points.map(({ time }) => time),
      axisLabel: { color: '#5c716c', hideOverlap: true, formatter: (time) => time.slice(5, 10) },
      axisLine: { lineStyle: { color: '#dce7e3' } },
      axisTick: { show: false }
    },
    yAxis: {
      type: 'value', min: 0, max: 10, interval: 2,
      axisLabel: { color: '#5c716c' },
      splitLine: { lineStyle: { color: '#e7efeb', type: 'dashed' } }
    },
    series: [{
      name: '疼痛评分',
      type: 'line',
      data: points.map(({ score }) => score),
      symbolSize: 7,
      showSymbol: points.length <= 12,
      lineStyle: { width: 3 },
      areaStyle: { color: '#d9efe4', opacity: 0.66 }
    }]
  }
})

function dateParam(date) {
  const month = String(date.getMonth() + 1).padStart(2, '0')
  const day = String(date.getDate()).padStart(2, '0')
  return [date.getFullYear(), month, day].join('-')
}

async function loadOverview() {
  overviewLoading.value = true
  try {
    overview.value = (await getStatsOverview()) || {}
  } catch {
    // 统一提示请求失败，概览保留占位值。
  } finally {
    overviewLoading.value = false
  }
}

async function loadRecentPlans() {
  plansLoading.value = true
  try {
    recentPlans.value = toList(await getPlans({})).slice(0, 4)
  } catch {
    plansError.value = true
  } finally {
    plansLoading.value = false
  }
}

async function loadPatients() {
  try {
    const list = toList(await getPatients({}))
    patients.value = isStaff.value
      ? list
      : list.filter((patient) => String(patient.userId) === String(store.userId))
    patientId.value = patients.value[0]?.id ?? null
  } catch {
    profilesFailed.value = true
  } finally {
    profilesLoading.value = false
  }
}

async function loadCharts() {
  const request = ++chartRequest
  const id = patientId.value
  painList.value = null
  compliance.value = null
  chartsLoading.value = id != null
  if (id == null) return

  const end = new Date()
  const start = new Date(end)
  start.setDate(end.getDate() - 29)
  const [pain, progress] = await Promise.allSettled([
    getStatsPainTrend({ patientId: id }),
    getStatsCompliance({ patientId: id, start: dateParam(start), end: dateParam(end) })
  ])
  if (request !== chartRequest) return

  if (pain.status === 'fulfilled') painList.value = toList(pain.value).slice(-30)
  if (progress.status === 'fulfilled') compliance.value = progress.value
  chartsLoading.value = false
}

onMounted(async () => {
  if (isStaff.value) {
    loadOverview()
    loadRecentPlans()
  }
  await loadPatients()
  loadCharts()
})
</script>

<style scoped>
.dashboard { display: grid; gap: 16px; }
.page-heading, .tracking-heading, .panel-heading {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 12px;
}
h1, h2, h3, p, dl, dd { margin: 0; }
h1 { font-size: 24px; font-weight: 650; line-height: 1.3; }
h2, .panel-heading h3 { font-size: 15px; font-weight: 650; }
.date-display, .panel-heading p {
  display: block;
  margin-top: 5px;
  color: var(--rehab-muted);
  font-size: 12px;
}
.heading-actions { display: flex; gap: 8px; flex-wrap: wrap; }
.heading-actions .el-button + .el-button { margin-left: 0; }
.heading-actions a { text-decoration: none; }
.metrics {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  border: 1px solid var(--rehab-line);
  background: #fff;
}
.metric {
  display: flex;
  align-items: center;
  justify-content: space-between;
  min-width: 0;
  padding: 11px 14px;
  gap: 6px;
}
.metric + .metric { border-left: 1px solid var(--rehab-line); }
.metric p { color: var(--rehab-muted); font-size: 12px; }
.metric strong {
  display: block;
  margin-top: 3px;
  font-size: 23px;
  font-variant-numeric: tabular-nums;
  line-height: 1.15;
}
.metric-link {
  display: grid;
  place-items: center;
  width: 26px;
  height: 26px;
  flex-shrink: 0;
  border-radius: 3px;
  color: var(--rehab-muted);
}
.metric-link:hover { background: var(--rehab-tint); color: var(--rehab-green); }
.panel {
  min-width: 0;
  padding: 13px 15px;
  border: 1px solid var(--rehab-line);
  background: #fff;
}
.plan-panel .panel-heading { margin-bottom: 8px; }
.plan-panel :deep(.el-table th.el-table__cell) { background: #f5f7f7; }
.plan-panel a {
  color: var(--rehab-green);
  text-decoration: none;
}
.plan-panel a:hover { text-decoration: underline; }
.all-plans {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  font-size: 12px;
}
.tracking { display: grid; gap: 9px; }
.patient-filter {
  display: flex;
  align-items: center;
  gap: 8px;
  color: var(--rehab-muted);
  font-size: 13px;
}
.patient-filter .el-select { width: 150px; }
.tracking-grid {
  display: grid;
  grid-template-columns: minmax(0, 1.5fr) minmax(0, 1fr);
  gap: 12px;
}
.panel-heading { align-items: flex-start; }
.panel-chip {
  color: var(--rehab-muted);
  font-size: 11px;
  white-space: nowrap;
}
.panel-empty {
  display: flex;
  flex-direction: column;
  justify-content: center;
  align-items: center;
  gap: 8px;
  min-height: 180px;
  text-align: center;
  color: var(--rehab-muted);
  font-size: 13px;
}
.compliance-body {
  min-height: 180px;
  display: flex;
  flex-direction: column;
  justify-content: center;
  gap: 13px;
}
.progress-rate { font-size: 28px; line-height: 1; font-variant-numeric: tabular-nums; }
.progress-rate small { margin-left: 2px; font-size: 15px; }
.compliance-body progress {
  width: 100%;
  height: 8px;
  appearance: none;
  border: 0;
  border-radius: 3px;
  background: #edf0ef;
  accent-color: var(--rehab-green);
}
.compliance-body progress::-webkit-progress-bar { background: #edf0ef; border-radius: 3px; }
.compliance-body progress::-webkit-progress-value { background: var(--rehab-green); border-radius: 3px; }
.compliance-counts { display: flex; flex-wrap: wrap; gap: 10px 18px; font-size: 12px; }
.compliance-counts div, .compliance-counts dt { display: flex; align-items: center; gap: 6px; }
.compliance-counts dt { color: var(--rehab-muted); }
.compliance-counts dd { font-weight: 650; }
.count-dot { width: 7px; height: 7px; border-radius: 50%; background: #c9d1ce; }
.count-dot.done { background: var(--rehab-green); }
@media (max-width: 940px) {
  .tracking-grid { grid-template-columns: 1fr; }
}
@media (max-width: 650px) {
  .page-heading, .tracking-heading { flex-wrap: wrap; }
  .metrics { grid-template-columns: repeat(2, minmax(0, 1fr)); }
  .metric:nth-child(odd) { border-left: 0; }
  .metric:nth-child(n+3) { border-top: 1px solid var(--rehab-line); }
}
</style>
