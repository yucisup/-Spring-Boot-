<template>
  <div class="page">
    <el-card shadow="never">
      <div class="toolbar">
        <el-select
          v-model="query.planId"
          filterable
          clearable
          placeholder="按计划筛选"
          style="width: 240px"
          @change="load"
        >
          <el-option v-for="pl in plans" :key="pl.id" :label="pl.name" :value="pl.id" />
        </el-select>
        <el-button type="primary" :icon="Search" @click="load">查询</el-button>
        <el-button type="success" :icon="Plus" @click="openDialog">新增调整</el-button>
      </div>

      <el-table :data="pagedData" v-loading="loading" border stripe>
        <el-table-column prop="id" label="ID" width="70" />
        <el-table-column label="计划" min-width="180" show-overflow-tooltip>
          <template #default="{ row }">{{ planName(row.planId) }}</template>
        </el-table-column>
        <el-table-column label="患者" min-width="110">
          <template #default="{ row }">{{ patientName(row) }}</template>
        </el-table-column>
        <el-table-column label="治疗师" min-width="110">
          <template #default="{ row }">{{ therapistName(row) }}</template>
        </el-table-column>
        <el-table-column prop="reason" label="调整原因" min-width="180" show-overflow-tooltip />
        <el-table-column label="调整内容" min-width="180" show-overflow-tooltip>
          <template #default="{ row }">{{ formatContent(row.adjustContent) }}</template>
        </el-table-column>
        <el-table-column label="调整时间" width="160">
          <template #default="{ row }">{{ fmtDate(row.adjustDate || row.createdAt) }}</template>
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

    <el-dialog v-model="dialogVisible" title="新增计划调整" width="520px" destroy-on-close>
      <el-form ref="formRef" :model="form" :rules="rules" label-width="90px">
        <el-form-item label="计划" prop="planId">
          <el-select v-model="form.planId" filterable style="width: 100%" @change="onPlanChange">
            <el-option v-for="pl in plans" :key="pl.id" :label="pl.name" :value="pl.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="调整原因" prop="reason">
          <el-input v-model="form.reason" type="textarea" :rows="3" />
        </el-form-item>
        <el-form-item label="调整内容">
          <el-input
            v-model="form.adjustContent"
            type="textarea"
            :rows="5"
            placeholder='JSON，如：[{"actionId":2,"sets":3,"reps":12}]'
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="onSubmit">提交</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { Search, Plus } from '@element-plus/icons-vue'
import { getAdjustments, createAdjustment, getPlans } from '@/api'
import { toList, patientName, therapistName, fmtDate, jsonParse } from '@/utils/format'
import { useUserStore } from '@/store/user'

const store = useUserStore()
const loading = ref(false)
const saving = ref(false)
const list = ref([])
const plans = ref([])
const query = reactive({ planId: null })
const page = ref(1)
const size = ref(10)

const planMap = computed(() => {
  const m = {}
  for (const pl of plans.value) m[pl.id] = pl.name
  return m
})
function planName(id) {
  return planMap.value[id] || `#${id}`
}
function formatContent(c) {
  const arr = jsonParse(c, null)
  return Array.isArray(arr) ? JSON.stringify(arr) : c || ''
}

const filteredData = computed(() => {
  if (!query.planId) return list.value
  return list.value.filter((r) => r.planId === query.planId)
})

const pagedData = computed(() => {
  const start = (page.value - 1) * size.value
  return filteredData.value.slice(start, start + size.value)
})

const dialogVisible = ref(false)
const formRef = ref(null)
const form = reactive({ planId: null, patientId: null, reason: '', adjustContent: '' })

const rules = {
  planId: [{ required: true, message: '请选择计划', trigger: 'change' }],
  reason: [{ required: true, message: '请填写调整原因', trigger: 'blur' }]
}

async function load() {
  loading.value = true
  try {
    const params = {}
    if (query.planId) params.planId = query.planId
    list.value = toList(await getAdjustments(params))
  } finally {
    loading.value = false
  }
}

function openDialog() {
  Object.assign(form, { planId: null, patientId: null, reason: '', adjustContent: '' })
  dialogVisible.value = true
}

function onPlanChange() {
  const pl = plans.value.find((p) => p.id === form.planId)
  form.patientId = pl?.patientId || null
}

async function onSubmit() {
  await formRef.value.validate()
  saving.value = true
  try {
    await createAdjustment({
      planId: form.planId,
      patientId: form.patientId,
      therapistId: store.role === 'THERAPIST' ? store.userId : undefined,
      reason: form.reason,
      adjustContent: form.adjustContent || '{}'
    })
    ElMessage.success('调整已提交')
    dialogVisible.value = false
    await load()
  } catch (e) {
    /* ignore */
  } finally {
    saving.value = false
  }
}

onMounted(async () => {
  load()
  try {
    plans.value = toList(await getPlans({}))
  } catch (e) {
    /* ignore */
  }
})
</script>
