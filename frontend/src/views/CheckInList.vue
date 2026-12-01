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
          style="width: 180px"
          @change="load"
        >
          <el-option v-for="p in patients" :key="p.id" :label="patientName(p)" :value="p.id" />
        </el-select>
        <el-select
          v-model="query.actionId"
          filterable
          clearable
          placeholder="按动作筛选"
          style="width: 160px"
          @change="load"
        >
          <el-option v-for="a in actions" :key="a.id" :label="a.name" :value="a.id" />
        </el-select>
        <el-date-picker
          v-model="dateRange"
          type="daterange"
          value-format="YYYY-MM-DD"
          range-separator="~"
          start-placeholder="开始日期"
          end-placeholder="结束日期"
          style="width: 260px"
          @change="load"
        />
        <el-button type="primary" :icon="Search" @click="load">查询</el-button>
        <el-button v-if="store.role !== 'PATIENT'" type="success" :icon="Plus" @click="openDialog">
          打卡录入
        </el-button>
      </div>

      <el-table :data="pagedData" v-loading="loading" border stripe>
        <el-table-column prop="id" label="ID" width="70" />
        <el-table-column label="患者" min-width="110">
          <template #default="{ row }">{{ patientName(row) }}</template>
        </el-table-column>
        <el-table-column label="动作" min-width="130">
          <template #default="{ row }">{{ actionName(row.actionId) }}</template>
        </el-table-column>
        <el-table-column label="打卡时间" width="160">
          <template #default="{ row }">{{ fmtDate(row.checkInTime || row.createdAt) }}</template>
        </el-table-column>
        <el-table-column prop="durationMin" label="时长(分)" width="90" />
        <el-table-column label="完成度" width="90">
          <template #default="{ row }">
            <el-progress :percentage="row.completion || 0" :stroke-width="8" />
          </template>
        </el-table-column>
        <el-table-column label="疼痛" width="90">
          <template #default="{ row }">
            <el-tag v-if="row.painLevel > 0" type="danger">{{ row.painLevel }}</el-tag>
            <span v-else>无</span>
          </template>
        </el-table-column>
        <el-table-column prop="painLocation" label="疼痛部位" width="100" />
        <el-table-column prop="painType" label="疼痛类型" width="100" />
        <el-table-column prop="note" label="备注" min-width="140" show-overflow-tooltip />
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

    <el-dialog v-model="dialogVisible" title="打卡录入" width="520px" destroy-on-close>
      <el-form ref="formRef" :model="form" :rules="rules" label-width="100px">
        <el-form-item label="患者" prop="patientId">
          <el-select v-model="form.patientId" filterable style="width: 100%">
            <el-option v-for="p in patients" :key="p.id" :label="patientName(p)" :value="p.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="动作" prop="actionId">
          <el-select v-model="form.actionId" filterable style="width: 100%">
            <el-option v-for="a in actions" :key="a.id" :label="a.name" :value="a.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="训练时长(分)">
          <el-input-number v-model="form.durationMin" :min="0" style="width: 100%" />
        </el-form-item>
        <el-form-item label="完成度">
          <el-slider v-model="form.completion" :min="0" :max="100" />
        </el-form-item>
        <el-form-item label="疼痛评分">
          <el-rate v-model="form.painLevel" :max="10" />
          <span style="margin-left: 8px; color: #909399">{{ form.painLevel }} 分</span>
        </el-form-item>
        <el-form-item label="疼痛部位">
          <el-input v-model="form.painLocation" />
        </el-form-item>
        <el-form-item label="疼痛类型">
          <el-select v-model="form.painType" clearable style="width: 100%">
            <el-option label="酸痛" value="酸痛" />
            <el-option label="刺痛" value="刺痛" />
            <el-option label="牵拉痛" value="牵拉痛" />
            <el-option label="无" value="无" />
          </el-select>
        </el-form-item>
        <el-form-item label="备注">
          <el-input v-model="form.note" type="textarea" :rows="2" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="onSave">提交</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { Search, Plus } from '@element-plus/icons-vue'
import { getCheckins, createCheckin, getPatients, getActions } from '@/api'
import { toList, patientName, fmtDate } from '@/utils/format'
import { useUserStore } from '@/store/user'

const store = useUserStore()
const loading = ref(false)
const saving = ref(false)
const list = ref([])
const patients = ref([])
const actions = ref([])
const dateRange = ref([])
const query = reactive({ patientId: null, actionId: null })
const page = ref(1)
const size = ref(10)

const actionMap = computed(() => {
  const m = {}
  for (const a of actions.value) m[a.id] = a.name
  return m
})
function actionName(id) {
  return actionMap.value[id] || `#${id}`
}

const filteredData = computed(() => {
  return list.value.filter((r) => {
    if (query.patientId && r.patientId !== query.patientId) return false
    if (query.actionId && r.actionId !== query.actionId) return false
    if (dateRange.value && dateRange.value.length === 2) {
      const d = fmtDate(r.checkInTime || r.createdAt).slice(0, 10)
      if (d < dateRange.value[0] || d > dateRange.value[1]) return false
    }
    return true
  })
})

const pagedData = computed(() => {
  const start = (page.value - 1) * size.value
  return filteredData.value.slice(start, start + size.value)
})

const dialogVisible = ref(false)
const formRef = ref(null)
const form = reactive({
  patientId: null,
  actionId: null,
  durationMin: 0,
  completion: 100,
  painLevel: 0,
  painLocation: '',
  painType: '',
  note: ''
})

const rules = {
  patientId: [{ required: true, message: '请选择患者', trigger: 'change' }],
  actionId: [{ required: true, message: '请选择动作', trigger: 'change' }]
}

async function load() {
  loading.value = true
  try {
    const params = {}
    if (query.patientId) params.patientId = query.patientId
    if (query.actionId) params.actionId = query.actionId
    list.value = toList(await getCheckins(params))
  } finally {
    loading.value = false
  }
}

function openDialog() {
  Object.assign(form, {
    patientId: null,
    actionId: null,
    durationMin: 0,
    completion: 100,
    painLevel: 0,
    painLocation: '',
    painType: '',
    note: ''
  })
  dialogVisible.value = true
}

async function onSave() {
  await formRef.value.validate()
  saving.value = true
  try {
    await createCheckin({
      patientId: form.patientId,
      actionId: form.actionId,
      durationMin: form.durationMin,
      completion: form.completion,
      painLevel: form.painLevel,
      painLocation: form.painLocation,
      painType: form.painType,
      note: form.note
    })
    ElMessage.success('打卡已提交')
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
    const [p, a] = await Promise.all([getPatients({}), getActions({})])
    patients.value = toList(p)
    actions.value = toList(a)
  } catch (e) {
    /* ignore */
  }
})
</script>
