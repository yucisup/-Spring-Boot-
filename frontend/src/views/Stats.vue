<template>
  <div class="page">
    <el-card shadow="never" class="filter-card">
      <div class="toolbar">
        <el-select v-model="query.patientId" filterable clearable placeholder="患者(可选)" style="width: 180px" @change="loadAll">
          <el-option v-for="p in patients" :key="p.id" :label="patientName(p)" :value="p.id" />
        </el-select>
        <el-select v-model="query.therapistId" filterable clearable placeholder="治疗师(可选)" style="width: 180px" @change="loadWorkload">
          <el-option v-for="u in therapists" :key="u.id" :label="userName(u)" :value="u.id" />
        </el-select>
        <el-button type="primary" :icon="Refresh" @click="loadAll">刷新</el-button>
      </div>
    </el-card>

    <el-row :gutter="16" style="margin-top: 16px">
      <el-col :xs="24" :md="12">
        <el-card shadow="never">
          <template #header>训练依从率</template>
          <ChartBox :option="complianceOption" height="320px" />
        </el-card>
      </el-col>
      <el-col :xs="24" :md="12">
        <el-card shadow="never">
          <template #header>功能改善幅度</template>
          <ChartBox :option="improvementOption" height="320px" />
        </el-card>
      </el-col>
    </el-row>

    <el-card shadow="never" style="margin-top: 16px">
      <template #header>治疗师工作量</template>
      <ChartBox :option="workloadOption" height="360px" />
    </el-card>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { Refresh } from '@element-plus/icons-vue'
import ChartBox from '@/components/ChartBox.vue'
import {
  getStatsCompliance,
  getStatsImprovement,
  getStatsTherapistWorkload,
  getPatients,
  getUserPage
} from '@/api'
import { toList, patientName, userName, pick } from '@/utils/format'

const patients = ref([])
const therapists = ref([])
const compliance = ref(null)
const improvement = ref(null)
const workload = ref([])

const query = reactive({ patientId: null, therapistId: null })

function rate(v) {
  const n = Number(v)
  if (Number.isNaN(n)) return 0
  return n <= 1 ? Math.round(n * 100) : Math.round(n)
}

// 依从率：单值 → 仪表盘；数组 → 每患者柱状图
const complianceOption = computed(() => {
  if (Array.isArray(compliance.value)) {
    const xs = compliance.value.map((c) =>
      patientName(c) || pick(c, ['name', 'patientName'], '')
    )
    const ys = compliance.value.map((c) => rate(pick(c, ['compliance', 'rate', 'value'])))
    return {
      tooltip: { trigger: 'axis' },
      grid: { left: 40, right: 20, top: 30, bottom: 40 },
      xAxis: { type: 'category', data: xs },
      yAxis: { type: 'value', max: 100, name: '%' },
      series: [{ type: 'bar', data: ys, barMaxWidth: 46, itemStyle: { color: '#409eff' } }]
    }
  }
  return {
    series: [
      {
        type: 'gauge',
        min: 0,
        max: 100,
        progress: { show: true, width: 16 },
        axisLine: { lineStyle: { width: 16 } },
        detail: { formatter: '{value}%', fontSize: 28, offsetCenter: [0, '80%'] },
        data: [{ value: rate(compliance.value), name: '依从率' }]
      }
    ]
  }
})

// 改善幅度：数组 → 按量表柱状图；单值 → 卡片数值
const improvementOption = computed(() => {
  if (Array.isArray(improvement.value)) {
    const xs = improvement.value.map((i) =>
      pick(i, ['scaleName', 'name', 'scale'], '')
    )
    const ys = improvement.value.map((i) =>
      Number(pick(i, ['improvement', 'delta', 'value']))
    )
    return {
      tooltip: { trigger: 'axis' },
      grid: { left: 40, right: 20, top: 30, bottom: 40 },
      xAxis: { type: 'category', data: xs },
      yAxis: { type: 'value', name: '分' },
      series: [
        {
          type: 'bar',
          data: ys.map((v) => ({ value: v, itemStyle: { color: v >= 0 ? '#67c23a' : '#f56c6c' } })),
          barMaxWidth: 46
        }
      ]
    }
  }
  return {
    title: { text: `${Number(improvement.value) || 0}`, subtext: '总体改善幅度(分)', left: 'center', top: 'center' },
    xAxis: { show: false },
    yAxis: { show: false },
    series: []
  }
})

// 治疗师工作量：数组 → 分组柱状图
const workloadOption = computed(() => {
  const xs = workload.value.map((w) =>
    userName(w) || pick(w, ['therapistName', 'name'], '')
  )
  return {
    tooltip: { trigger: 'axis' },
    legend: { data: ['患者数', '计划数', '复评数', '打卡数'] },
    grid: { left: 40, right: 20, top: 50, bottom: 40 },
    xAxis: { type: 'category', data: xs },
    yAxis: { type: 'value' },
    series: [
      { name: '患者数', type: 'bar', data: workload.value.map((w) => Number(pick(w, ['patientCount', 'patients']))) },
      { name: '计划数', type: 'bar', data: workload.value.map((w) => Number(pick(w, ['planCount', 'plans']))) },
      { name: '复评数', type: 'bar', data: workload.value.map((w) => Number(pick(w, ['reassessmentCount', 'reassessments']))) },
      { name: '打卡数', type: 'bar', data: workload.value.map((w) => Number(pick(w, ['checkinCount', 'checkins']))) }
    ]
  }
})

async function loadAll() {
  try {
    const params = { patientId: query.patientId || undefined }
    const [c, i] = await Promise.all([
      getStatsCompliance(params),
      getStatsImprovement(params)
    ])
    compliance.value = c
    improvement.value = i
  } catch (e) {
    /* ignore */
  }
  loadWorkload()
}

async function loadWorkload() {
  try {
    workload.value = toList(
      await getStatsTherapistWorkload({
        therapistId: query.therapistId || undefined
      })
    )
  } catch (e) {
    /* ignore */
  }
}

onMounted(async () => {
  loadAll()
  try {
    const [p, t] = await Promise.all([
      getPatients({}),
      getUserPage({ role: 'THERAPIST', size: 500 })
    ])
    patients.value = toList(p)
    therapists.value = toList(t)
  } catch (e) {
    /* ignore */
  }
})
</script>

<style scoped>
.filter-card :deep(.el-card__body) {
  padding: 12px 16px;
}
</style>
