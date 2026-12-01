<template>
  <div class="page">
    <el-row :gutter="16">
      <el-col v-for="c in cards" :key="c.label" :xs="12" :sm="12" :md="6">
        <el-card shadow="hover">
          <div class="stat">
            <div class="stat-icon" :style="{ background: c.color }">
              <el-icon :size="26" color="#fff"><component :is="c.icon" /></el-icon>
            </div>
            <div class="stat-info">
              <div class="stat-value">{{ c.value }}</div>
              <div class="stat-label">{{ c.label }}</div>
            </div>
          </div>
        </el-card>
      </el-col>
    </el-row>

    <el-row :gutter="16" style="margin-top: 16px">
      <el-col :xs="24" :md="12">
        <el-card shadow="never">
          <template #header>疼痛评分趋势</template>
          <ChartBox :option="painOption" height="320px" />
        </el-card>
      </el-col>
      <el-col :xs="24" :md="12">
        <el-card shadow="never">
          <template #header>训练依从率</template>
          <ChartBox :option="complianceOption" height="320px" />
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import ChartBox from '@/components/ChartBox.vue'
import {
  getStatsOverview,
  getStatsPainTrend,
  getStatsCompliance
} from '@/api'
import { pick, fmtDate, toList } from '@/utils/format'

const overview = ref({})
const painList = ref([])
const compliance = ref(0)

const cards = computed(() => [
  {
    label: '患者数',
    value: pick(overview.value, ['patientCount', 'patientTotal', 'patients']),
    icon: 'User',
    color: '#409eff'
  },
  {
    label: '治疗师数',
    value: pick(overview.value, ['therapistCount', 'therapistTotal', 'therapists']),
    icon: 'Avatar',
    color: '#67c23a'
  },
  {
    label: '本周打卡',
    value: pick(overview.value, ['weekCheckinCount', 'weekCheckInCount', 'checkinCount', 'weekCheckins']),
    icon: 'Calendar',
    color: '#e6a23c'
  },
  {
    label: '待处理预警',
    value: pick(overview.value, ['pendingAlertCount', 'pendingAlerts', 'alertCount', 'alerts']),
    icon: 'Warning',
    color: '#f56c6c'
  }
])

const painOption = computed(() => {
  const xs = painList.value.map((p) => fmtDate(p.feedbackTime || p.createdAt).slice(5, 16))
  const ys = painList.value.map((p) => p.painLevel ?? p.pain_level ?? 0)
  return {
    tooltip: { trigger: 'axis' },
    grid: { left: 40, right: 20, top: 30, bottom: 40 },
    xAxis: { type: 'category', data: xs, boundaryGap: false },
    yAxis: { type: 'value', min: 0, max: 10, name: 'VAS' },
    series: [
      {
        name: '疼痛评分',
        type: 'line',
        smooth: true,
        data: ys,
        areaStyle: { opacity: 0.15 },
        itemStyle: { color: '#f56c6c' }
      }
    ]
  }
})

const complianceOption = computed(() => {
  const val = Number(compliance.value) || 0
  return {
    series: [
      {
        type: 'gauge',
        min: 0,
        max: 100,
        progress: { show: true, width: 16 },
        axisLine: { lineStyle: { width: 16 } },
        axisLabel: { formatter: '{value}%' },
        detail: { formatter: '{value}%', fontSize: 28, offsetCenter: [0, '80%'] },
        data: [{ value: Math.min(100, Math.max(0, val)), name: '依从率' }]
      }
    ]
  }
})

onMounted(async () => {
  try {
    const [ov, pain, comp] = await Promise.all([
      getStatsOverview(),
      getStatsPainTrend({}),
      getStatsCompliance({})
    ])
    overview.value = ov || {}
    painList.value = toList(pain)
    // 依从率可能返回 0-1 小数，也可能直接返回百分比
    const raw = Number(comp)
    compliance.value = raw <= 1 ? raw * 100 : raw
  } catch (e) {
    // 已统一提示
  }
})
</script>

<style scoped>
.stat {
  display: flex;
  align-items: center;
  gap: 16px;
}
.stat-icon {
  width: 56px;
  height: 56px;
  border-radius: 10px;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}
.stat-value {
  font-size: 26px;
  font-weight: 700;
  color: #1f2d3d;
}
.stat-label {
  font-size: 13px;
  color: #909399;
}
</style>
