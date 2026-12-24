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
        <el-button type="primary" :icon="Search" @click="load">查询</el-button>
        <el-button type="success" :icon="Plus" @click="openDialog">提交复评</el-button>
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
        <el-table-column label="改善幅度" width="110">
          <template #default="{ row }">
            <el-tag v-if="improvement(row) === null" type="info">—</el-tag>
            <el-tag v-else :type="improvement(row) >= 0 ? 'success' : 'danger'">
              {{ improvement(row) >= 0 ? '+' : '' }}{{ improvement(row) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="conclusion" label="结论" min-width="140" show-overflow-tooltip />
        <el-table-column label="复评时间" width="160">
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

    <el-dialog v-model="dialogVisible" title="提交复评" width="720px" destroy-on-close>
      <el-form :model="form" label-width="90px">
        <el-row :gutter="12">
          <el-col :span="8">
            <el-form-item label="患者" required>
              <el-select v-model="form.patientId" filterable style="width: 100%" @change="onPatientChange">
                <el-option v-for="p in patients" :key="p.id" :label="patientName(p)" :value="p.id" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="计划">
              <el-select v-model="form.planId" filterable clearable style="width: 100%">
                <el-option v-for="pl in plans" :key="pl.id" :label="pl.name" :value="pl.id" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="量表" required>
              <el-select v-model="form.scaleId" filterable style="width: 100%" @change="onScaleChange">
                <el-option v-for="s in scales" :key="s.id" :label="s.name" :value="s.id" />
              </el-select>
            </el-form-item>
          </el-col>
        </el-row>
      </el-form>

      <template v-if="form.planId">
        <el-divider content-position="left">阶段目标</el-divider>
        <p v-if="goalLoading" class="goal-message">正在读取目标…</p>
        <p v-else-if="goalError" class="goal-message">目标加载失败，请重新选择计划</p>
        <p v-else-if="!pendingGoals.length" class="goal-message">当前计划暂无待复评目标</p>
        <div v-for="goal in pendingGoals" :key="goal.id" class="review-goal">
          <div>
            <small>第 {{ goal.stage }} 阶段 · {{ goal.targetDate }}</small>
            <div>{{ goal.description }}</div>
          </div>
          <el-select v-model="goalResults[goal.id]" :aria-label="`评定目标：${goal.description}`" placeholder="本次不评定" clearable>
            <el-option label="已达成" value="ACHIEVED" />
            <el-option label="未达成" value="NOT_ACHIEVED" />
          </el-select>
        </div>
      </template>

      <el-divider content-position="left">条目评分</el-divider>
      <div v-for="(item, idx) in items" :key="item.id || idx" class="item-card">
        <div class="item-title">{{ idx + 1 }}. {{ item.itemName }}</div>
        <el-radio-group
          v-if="item.itemType !== 'TEXT'"
          v-model="answers[item.id]"
        >
          <el-radio v-for="(opt, oi) in optionsOf(item)" :key="oi" :value="opt.score">
            {{ opt.label }}
          </el-radio>
        </el-radio-group>
        <el-input v-else v-model="answers[item.id]" type="textarea" :rows="2" />
      </div>

      <el-form-item label="结论" style="margin-top: 12px">
        <el-select v-model="form.conclusion" clearable style="width: 100%">
          <el-option label="进展" value="进展" />
          <el-option label="维持" value="维持" />
          <el-option label="退步" value="退步" />
        </el-select>
      </el-form-item>

      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" :disabled="goalLoading" @click="onSubmit">提交复评</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref, watch } from 'vue'
import { ElMessage } from 'element-plus'
import { Search, Plus } from '@element-plus/icons-vue'
import {
  getReassessments,
  createReassessment,
  getPatients,
  getPlans,
  getPlanGoals,
  getScales,
  getScale
} from '@/api'
import { toList, patientName, fmtDate, jsonParse } from '@/utils/format'
import { useUserStore } from '@/store/user'

const store = useUserStore()
const loading = ref(false)
const saving = ref(false)
const list = ref([])
const patients = ref([])
const plans = ref([])
const scales = ref([])
const items = ref([])
const pendingGoals = ref([])
const goalResults = ref({})
const goalLoading = ref(false)
const goalError = ref(false)
const answers = reactive({})
const query = reactive({ patientId: null })
const page = ref(1)
const size = ref(10)

const dialogVisible = ref(false)
const form = reactive({
  patientId: null,
  planId: null,
  scaleId: null,
  conclusion: ''
})

watch(() => form.planId, async (id, _, onCleanup) => {
  let current = true
  onCleanup(() => { current = false })
  pendingGoals.value = []
  goalResults.value = {}
  goalError.value = false
  goalLoading.value = Boolean(id)
  if (!id) return
  try {
    const goals = await getPlanGoals(id)
    if (current) pendingGoals.value = goals.filter((goal) => goal.status === 'PENDING')
  } catch {
    if (current) goalError.value = true
  } finally {
    if (current) goalLoading.value = false
  }
})

const scaleMap = computed(() => {
  const m = {}
  for (const s of scales.value) m[s.id] = s.name
  return m
})
function scaleName(id) {
  return scaleMap.value[id] || `#${id}`
}

function improvement(row) {
  if (row.improvement !== undefined && row.improvement !== null) return Number(row.improvement)
  if (row.delta !== undefined && row.delta !== null) return Number(row.delta)
  if (row.previousScore !== undefined && row.previousScore !== null) {
    return Number(row.totalScore) - Number(row.previousScore)
  }
  return null
}

const filteredData = computed(() => {
  if (!query.patientId) return list.value
  return list.value.filter((r) => r.patientId === query.patientId)
})

const pagedData = computed(() => {
  const start = (page.value - 1) * size.value
  return filteredData.value.slice(start, start + size.value)
})

function optionsOf(item) {
  return jsonParse(item.options, [])
}

async function load() {
  loading.value = true
  try {
    const params = {}
    if (query.patientId) params.patientId = query.patientId
    list.value = toList(await getReassessments(params))
  } finally {
    loading.value = false
  }
}

async function onPatientChange() {
  form.planId = null
  form.scaleId = null
  items.value = []
  plans.value = []
  const id = form.patientId
  if (!id) return
  try {
    const rows = toList(await getPlans({ patientId: id }))
    if (form.patientId === id) plans.value = rows
  } catch (e) {
    /* ignore */
  }
}

async function onScaleChange() {
  items.value = []
  if (!form.scaleId) return
  const data = await getScale(form.scaleId)
  const scale = data && (data.scale || data)
  items.value = scale.items || []
  for (const it of items.value) {
    if (it.itemType !== 'TEXT') answers[it.id] = null
    else answers[it.id] = ''
  }
}

function openDialog() {
  Object.assign(form, { patientId: null, planId: null, scaleId: null, conclusion: '' })
  items.value = []
  plans.value = []
  for (const k in answers) delete answers[k]
  dialogVisible.value = true
}

async function onSubmit() {
  if (saving.value || goalLoading.value) return
  if (!form.patientId) return ElMessage.warning('请选择患者')
  if (!form.scaleId) return ElMessage.warning('请选择量表')
  const ans = []
  for (const it of items.value) {
    if (it.itemType === 'TEXT') continue
    const v = answers[it.id]
    if (v === null || v === undefined || v === '') continue
    ans.push({ itemId: it.id, selectedScore: Number(v) })
  }
  if (!ans.length) return ElMessage.warning('请完成条目评分')
  const goalReviews = pendingGoals.value
    .filter((goal) => goalResults.value[goal.id])
    .map((goal) => ({ goalId: goal.id, status: goalResults.value[goal.id] }))
  saving.value = true
  try {
    const res = await createReassessment({
      patientId: form.patientId,
      planId: form.planId || undefined,
      scaleId: form.scaleId,
      therapistId: store.role === 'THERAPIST' ? store.userId : undefined,
      answers: ans,
      conclusion: form.conclusion,
      goalReviews
    })
    const imp = improvement(res)
    ElMessage.success(
      imp === null ? '复评已提交' : `复评已提交，改善幅度 ${imp >= 0 ? '+' : ''}${imp}`
    )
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
    const [p, s] = await Promise.all([getPatients({}), getScales({})])
    patients.value = toList(p)
    scales.value = toList(s)
  } catch (e) {
    /* ignore */
  }
})
</script>

<style scoped>
.goal-message, .review-goal small { color: var(--rehab-muted); }
.goal-message { margin: 8px 0 14px; font-size: 13px; }
.review-goal {
  display: grid;
  grid-template-columns: minmax(0, 1fr) 138px;
  align-items: center;
  gap: 12px;
  padding: 9px 0;
  border-bottom: 1px solid var(--rehab-line);
}
.review-goal small { display: block; margin-bottom: 3px; }
.item-card {
  border: 1px solid #ebeef5;
  border-radius: 6px;
  padding: 8px 12px;
  margin-bottom: 8px;
}
.item-title {
  font-weight: 600;
  margin-bottom: 6px;
}
</style>
