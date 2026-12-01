<template>
  <div class="page">
    <el-card shadow="never">
      <div class="toolbar">
        <el-select v-model="query.patientId" filterable clearable placeholder="按患者筛选" style="width: 200px" @change="load">
          <el-option v-for="p in patients" :key="p.id" :label="patientName(p)" :value="p.id" />
        </el-select>
        <el-select v-model="query.scaleId" filterable clearable placeholder="按量表筛选" style="width: 180px" @change="load">
          <el-option v-for="s in scales" :key="s.id" :label="s.name" :value="s.id" />
        </el-select>
        <el-button type="primary" :icon="Search" @click="load">查询</el-button>
        <el-button
          v-if="store.role !== 'PATIENT'"
          type="success"
          :icon="Plus"
          @click="$router.push('/assessments/form')"
        >
          评估录入
        </el-button>
      </div>

      <el-table :data="pagedData" v-loading="loading" border stripe>
        <el-table-column prop="id" label="ID" width="70" />
        <el-table-column label="患者" min-width="110">
          <template #default="{ row }">{{ patientName(row) }}</template>
        </el-table-column>
        <el-table-column label="量表" min-width="140">
          <template #default="{ row }">{{ scaleName(row.scaleId) }}</template>
        </el-table-column>
        <el-table-column prop="totalScore" label="总分" width="90" />
        <el-table-column label="阶段" width="90">
          <template #default="{ row }">
            <el-tag :type="row.stage === 'INITIAL' ? 'info' : 'warning'">
              {{ STAGE_LABELS[row.stage] || row.stage }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="note" label="备注" min-width="150" show-overflow-tooltip />
        <el-table-column label="评估时间" width="160">
          <template #default="{ row }">{{ fmtDate(row.assessDate || row.createdAt) }}</template>
        </el-table-column>
      </el-table>

      <div class="pagination-wrap">
        <el-pagination
          v-model:current-page="page"
          v-model:page-size="size"
          :total="filteredData.length"
          :page-sizes="[10, 20, 50]"
          layout="total, sizes, prev, pager, next"
        />
      </div>
    </el-card>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { Search, Plus } from '@element-plus/icons-vue'
import { getAssessments, getPatients, getScales } from '@/api'
import { toList, patientName, fmtDate } from '@/utils/format'
import { STAGE_LABELS } from '@/utils/constants'
import { useUserStore } from '@/store/user'

const store = useUserStore()
const loading = ref(false)
const list = ref([])
const patients = ref([])
const scales = ref([])
const query = reactive({ patientId: null, scaleId: null })
const page = ref(1)
const size = ref(10)

const scaleMap = computed(() => {
  const m = {}
  for (const s of scales.value) m[s.id] = s.name
  return m
})
function scaleName(id) {
  return scaleMap.value[id] || `#${id}`
}

const filteredData = computed(() => {
  return list.value.filter((r) => {
    if (query.patientId && r.patientId !== query.patientId) return false
    if (query.scaleId && r.scaleId !== query.scaleId) return false
    return true
  })
})

const pagedData = computed(() => {
  const start = (page.value - 1) * size.value
  return filteredData.value.slice(start, start + size.value)
})

async function load() {
  loading.value = true
  try {
    const data = await getAssessments({})
    list.value = toList(data)
  } finally {
    loading.value = false
  }
}

onMounted(async () => {
  load()
  try {
    const [p, s] = await Promise.all([getPatients({}), getScales({})])
    patients.value = toList(p)
    scales.value = toList(s)
  } catch (e) {
    /* ignore */
  }
})
</script>
