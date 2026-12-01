<template>
  <div class="page">
    <el-row :gutter="16">
      <el-col :span="24">
        <el-card shadow="never">
          <template #header>疼痛评分趋势</template>
          <ChartBox :option="trendOption" height="340px" />
        </el-card>
      </el-col>
    </el-row>

    <el-card shadow="never" style="margin-top: 16px">
      <div class="toolbar">
        <el-select
          v-if="store.role !== 'PATIENT'"
          v-model="query.patientId"
          filterable
          clearable
          placeholder="按患者筛选"
          style="width: 200px"
          @change="load"
        >
          <el-option v-for="p in patients" :key="p.id" :label="patientName(p)" :value="p.id" />
        </el-select>
        <el-button type="primary" :icon="Search" @click="load">查询</el-button>
      </div>

      <el-table :data="pagedData" v-loading="loading" border stripe>
        <el-table-column prop="id" label="ID" width="70" />
        <el-table-column label="患者" min-width="120">
          <template #default="{ row }">{{ patientName(row) }}</template>
        </el-table-column>
        <el-table-column label="疼痛评分" width="100">
          <template #default="{ row }">
            <el-tag :type="row.painLevel >= 4 ? 'danger' : 'warning'">{{ row.painLevel }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="painLocation" label="疼痛部位" width="110" />
        <el-table-column prop="painType" label="疼痛类型" width="110" />
        <el-table-column prop="note" label="备注" min-width="160" show-overflow-tooltip />
        <el-table-column label="反馈时间" width="160">
          <template #default="{ row }">{{ fmtDate(row.feedbackTime || row.createdAt) }}</template>
        </el-table-column>
      </el-table>

      <div class="pagination-wrap">
        <el-pagination
          v-model:current-page="page"
          v-model:page-size="size"
          :total="list.length"
          :page-sizes="[10, 20, 50]"
          layout="total, sizes, prev, pager, next"
        />
      </div>
    </el-card>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { Search } from '@element-plus/icons-vue'
import ChartBox from '@/components/ChartBox.vue'
import { getPainFeedback, getStatsPainTrend, getPatients } from '@/api'
import { toList, patientName, fmtDate, pick } from '@/utils/format'
import { useUserStore } from '@/store/user'

const store = useUserStore()
const loading = ref(false)
const list = ref([])
const patients = ref([])
const trend = ref([])
const query = reactive({ patientId: null })
const page = ref(1)
const size = ref(10)

const pagedData = computed(() => {
  const start = (page.value - 1) * size.value
  return list.value.slice(start, start + size.value)
})

const trendOption = computed(() => {
  const xs = trend.value.map((t) =>
    fmtDate(pick(t, ['feedbackTime', 'time', 'date', 'createdAt'], '')).slice(5, 16)
  )
  const ys = trend.value.map((t) =>
    Number(pick(t, ['painLevel', 'score', 'value'], 0))
  )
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
        itemStyle: { color: '#f56c6c' },
        markLine: {
          data: [{ yAxis: 4, name: '预警阈值' }],
          lineStyle: { color: '#e6a23c', type: 'dashed' }
        }
      }
    ]
  }
})

async function load() {
  loading.value = true
  try {
    const params = {}
    if (query.patientId) params.patientId = query.patientId
    list.value = toList(await getPainFeedback(params))
    trend.value = toList(await getStatsPainTrend(params))
  } finally {
    loading.value = false
  }
}

onMounted(async () => {
  load()
  if (store.role !== 'PATIENT') {
    try {
      patients.value = toList(await getPatients({}))
    } catch (e) {
      /* ignore */
    }
  }
})
</script>
