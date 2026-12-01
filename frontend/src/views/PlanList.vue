<template>
  <div class="page">
    <el-card shadow="never">
      <div class="toolbar">
        <el-select
          v-if="store.role !== 'PATIENT'"
          v-model="query.patientId"
          filterable
          clearable
          placeholder="按患者筛选"
          style="width: 190px"
          @change="load"
        >
          <el-option v-for="p in patients" :key="p.id" :label="patientName(p)" :value="p.id" />
        </el-select>
        <el-select
          v-model="query.status"
          clearable
          placeholder="状态"
          style="width: 130px"
          @change="load"
        >
          <el-option label="进行中" value="ACTIVE" />
          <el-option label="已完成" value="COMPLETED" />
          <el-option label="已调整" value="ADJUSTED" />
          <el-option label="已取消" value="CANCELED" />
        </el-select>
        <el-button type="primary" :icon="Search" @click="load">查询</el-button>
        <el-button
          v-if="store.role !== 'PATIENT'"
          type="success"
          :icon="Plus"
          @click="$router.push('/plans/form')"
        >
          创建计划
        </el-button>
      </div>

      <el-table :data="pagedData" v-loading="loading" border stripe>
        <el-table-column prop="id" label="ID" width="70" />
        <el-table-column prop="name" label="计划名称" min-width="180" show-overflow-tooltip />
        <el-table-column label="患者" min-width="110">
          <template #default="{ row }">{{ patientName(row) }}</template>
        </el-table-column>
        <el-table-column label="治疗师" min-width="110">
          <template #default="{ row }">{{ therapistName(row) }}</template>
        </el-table-column>
        <el-table-column prop="stage" label="阶段" width="70" />
        <el-table-column prop="frequencyPerWeek" label="次/周" width="80" />
        <el-table-column label="起止日期" min-width="180">
          <template #default="{ row }">{{ row.startDate }} ~ {{ row.endDate }}</template>
        </el-table-column>
        <el-table-column label="状态" width="90">
          <template #default="{ row }">
            <el-tag :type="PLAN_STATUS_TAG[row.status] || 'info'">
              {{ PLAN_STATUS[row.status] || row.status }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="90" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="$router.push(`/plans/${row.id}`)">
              详情
            </el-button>
          </template>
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
import { getPlans, getPatients } from '@/api'
import { toList, patientName, therapistName } from '@/utils/format'
import { PLAN_STATUS, PLAN_STATUS_TAG } from '@/utils/constants'
import { useUserStore } from '@/store/user'

const store = useUserStore()
const loading = ref(false)
const list = ref([])
const patients = ref([])
const query = reactive({ patientId: null, status: '' })
const page = ref(1)
const size = ref(10)

const filteredData = computed(() => {
  return list.value.filter((r) => {
    if (query.patientId && r.patientId !== query.patientId) return false
    if (query.status && r.status !== query.status) return false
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
    const params = {}
    if (store.role === 'PATIENT') params.patientId = store.userId
    else if (query.patientId) params.patientId = query.patientId
    list.value = toList(await getPlans(params))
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
