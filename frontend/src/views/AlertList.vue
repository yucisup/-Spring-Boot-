<template>
  <div class="page">
    <el-card shadow="never">
      <div class="toolbar">
        <el-select
          v-model="query.patientId"
          filterable
          clearable
          placeholder="按患者筛选"
          style="width: 200px"
          @change="load"
        >
          <el-option v-for="p in patients" :key="p.id" :label="patientName(p)" :value="p.id" />
        </el-select>
        <el-select
          v-model="query.isRead"
          clearable
          placeholder="阅读状态"
          style="width: 130px"
          @change="load"
        >
          <el-option label="未读" :value="0" />
          <el-option label="已读" :value="1" />
        </el-select>
        <el-button type="primary" :icon="Search" @click="load">查询</el-button>
      </div>

      <el-table :data="pagedData" v-loading="loading" border stripe>
        <el-table-column prop="id" label="ID" width="70" />
        <el-table-column label="患者" min-width="120">
          <template #default="{ row }">{{ patientName(row) }}</template>
        </el-table-column>
        <el-table-column label="类型" width="110">
          <template #default="{ row }">
            <el-tag>{{ ALERT_TYPE[row.alertType] || row.alertType }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="级别" width="80">
          <template #default="{ row }">
            <el-tag :type="ALERT_LEVEL_TAG[row.level] || 'info'">
              {{ ALERT_LEVEL[row.level] || row.level }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="content" label="内容" min-width="260" show-overflow-tooltip />
        <el-table-column label="状态" width="80">
          <template #default="{ row }">
            <el-tag :type="row.isRead ? 'info' : 'danger'">
              {{ row.isRead ? '已读' : '未读' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="时间" width="160">
          <template #default="{ row }">{{ fmtDate(row.createdAt) }}</template>
        </el-table-column>
        <el-table-column label="操作" width="100" fixed="right">
          <template #default="{ row }">
            <el-button v-if="!row.isRead" link type="primary" @click="onRead(row)">
              标记已读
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
import { ElMessage } from 'element-plus'
import { Search } from '@element-plus/icons-vue'
import { getAlerts, markAlertRead, getPatients } from '@/api'
import { toList, patientName, fmtDate } from '@/utils/format'
import { ALERT_TYPE, ALERT_LEVEL, ALERT_LEVEL_TAG } from '@/utils/constants'

const loading = ref(false)
const list = ref([])
const patients = ref([])
const query = reactive({ patientId: null, isRead: null })
const page = ref(1)
const size = ref(10)

const filteredData = computed(() => {
  return list.value.filter((r) => {
    if (query.patientId && r.patientId !== query.patientId) return false
    if (query.isRead !== null && query.isRead !== undefined && query.isRead !== '') {
      if (r.isRead !== query.isRead && r.isRead !== Number(query.isRead)) return false
    }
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
    if (query.patientId) params.patientId = query.patientId
    if (query.isRead !== null && query.isRead !== undefined && query.isRead !== '') {
      params.isRead = query.isRead
    }
    list.value = toList(await getAlerts(params))
  } finally {
    loading.value = false
  }
}

async function onRead(row) {
  await markAlertRead(row.id)
  ElMessage.success('已标记为已读')
  await load()
}

onMounted(async () => {
  load()
  try {
    patients.value = toList(await getPatients({}))
  } catch (e) {
    /* ignore */
  }
})
</script>
