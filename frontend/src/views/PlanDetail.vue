<template>
  <div class="page" v-loading="loading">
    <el-card shadow="never">
      <template #header>
        <div class="head">
          <span>计划详情 #{{ plan.id }}</span>
          <div>
            <el-button @click="$router.back()">返回</el-button>
            <el-button v-if="canEdit" type="primary" :icon="Document" @click="openEditPlan">
              编辑计划
            </el-button>
            <el-button v-if="canEdit" type="warning" :icon="EditPen" @click="statusVisible = true">
              状态变更
            </el-button>
            <el-button v-if="canEdit" type="primary" :icon="Calendar" @click="scheduleVisible = true">
              生成排期
            </el-button>
            <el-button v-if="canEdit" type="success" :icon="RefreshRight" @click="adjustVisible = true">
              计划调整
            </el-button>
          </div>
        </div>
      </template>

      <el-descriptions :column="3" border>
        <el-descriptions-item label="计划名称" :span="2">{{ plan.name }}</el-descriptions-item>
        <el-descriptions-item label="状态">
          <el-tag :type="PLAN_STATUS_TAG[plan.status] || 'info'">
            {{ PLAN_STATUS[plan.status] || plan.status }}
          </el-tag>
        </el-descriptions-item>
        <el-descriptions-item label="患者">{{ patientName(plan) }}</el-descriptions-item>
        <el-descriptions-item label="治疗师">{{ therapistName(plan) }}</el-descriptions-item>
        <el-descriptions-item label="治疗阶段">第 {{ plan.stage }} 阶段</el-descriptions-item>
        <el-descriptions-item label="开始日期">{{ plan.startDate }}</el-descriptions-item>
        <el-descriptions-item label="结束日期">{{ plan.endDate }}</el-descriptions-item>
        <el-descriptions-item label="每周频次">{{ plan.frequencyPerWeek }} 次</el-descriptions-item>
        <el-descriptions-item label="备注" :span="3">{{ plan.remark }}</el-descriptions-item>
      </el-descriptions>

      <PlanGoals v-if="plan.id" :plan-id="planId" :stage="plan.stage || 1" :editable="canEdit" />

      <el-divider content-position="left">
        计划明细
        <el-tag v-if="selfCount" type="warning" size="small" style="margin-left: 8px">
          患者自助 {{ selfCount }} 项
        </el-tag>
        <el-button
          v-if="canEdit"
          type="primary"
          size="small"
          :icon="Plus"
          style="margin-left: 12px"
          @click="openAddDetail"
        >
          添加跟练动作
        </el-button>
      </el-divider>
      <el-table :data="details" border stripe>
        <el-table-column type="index" label="#" width="50" />
        <el-table-column label="动作" min-width="140">
          <template #default="{ row }">{{ actionName(row) }}</template>
        </el-table-column>
        <el-table-column label="来源" width="110">
          <template #default="{ row }">
            <el-tag :type="isSelf(row) ? 'warning' : 'info'" size="small">
              {{ isSelf(row) ? '患者自选' : '治疗师制定' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="器械" width="120">
          <template #default="{ row }">{{ equipmentName(row) || '—' }}</template>
        </el-table-column>
        <el-table-column prop="sets" label="组数" width="70" />
        <el-table-column prop="reps" label="次数" width="70" />
        <el-table-column prop="durationMin" label="时长(分)" width="90" />
        <el-table-column prop="holdSeconds" label="保持(秒)" width="90" />
        <el-table-column prop="sortOrder" label="排序" width="70" />
        <el-table-column prop="remark" label="备注" min-width="120" show-overflow-tooltip />
        <el-table-column v-if="canEdit" label="操作" width="130" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openEditDetail(row)">编辑</el-button>
            <el-button link type="danger" @click="onDeleteDetail(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <el-card shadow="never" style="margin-top: 16px" v-if="adjustments.length">
      <template #header>调整记录</template>
      <el-table :data="adjustments" border stripe>
        <el-table-column prop="reason" label="调整原因" min-width="200" show-overflow-tooltip />
        <el-table-column label="调整内容" min-width="200">
          <template #default="{ row }">{{ formatContent(row.adjustContent) }}</template>
        </el-table-column>
        <el-table-column label="调整时间" width="160">
          <template #default="{ row }">{{ fmtDate(row.adjustDate) }}</template>
        </el-table-column>
      </el-table>
    </el-card>

    <!-- 编辑计划（名称/阶段/频次/起止日期/备注） -->
    <el-dialog v-model="planVisible" title="编辑治疗计划" width="560px" @closed="planFormRef && planFormRef.clearValidate()">
      <el-form ref="planFormRef" :model="planForm" :rules="planRules" label-width="100px">
        <el-form-item label="计划名称" prop="name">
          <el-input v-model="planForm.name" placeholder="如：张患者-下肢康复-第二阶段" />
        </el-form-item>
        <el-row :gutter="12">
          <el-col :span="12">
            <el-form-item label="治疗阶段">
              <el-input-number v-model="planForm.stage" :min="1" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="每周频次">
              <el-input-number v-model="planForm.frequencyPerWeek" :min="1" :max="14" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="开始日期">
              <el-date-picker v-model="planForm.startDate" type="date" value-format="YYYY-MM-DD" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="结束日期">
              <el-date-picker v-model="planForm.endDate" type="date" value-format="YYYY-MM-DD" style="width: 100%" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-form-item label="备注">
          <el-input v-model="planForm.remark" type="textarea" :rows="3" maxlength="500" show-word-limit />
        </el-form-item>
      </el-form>
      <el-alert
        type="info"
        :closable="false"
        show-icon
        title="修改频次或起止日期后，如需重排训练任务，请点击「生成排期」按新日期重新生成。"
      />
      <template #footer>
        <el-button @click="planVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="onSavePlan">保存</el-button>
      </template>
    </el-dialog>

    <!-- 生成排期 -->
    <el-dialog v-model="scheduleVisible" title="生成训练排期" width="440px">
      <el-form label-width="90px">
        <el-form-item label="开始日期">
          <el-date-picker v-model="scheduleForm.startDate" type="date" value-format="YYYY-MM-DD" style="width: 100%" />
        </el-form-item>
        <el-form-item label="结束日期">
          <el-date-picker v-model="scheduleForm.endDate" type="date" value-format="YYYY-MM-DD" style="width: 100%" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="scheduleVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="onGenerate">生成</el-button>
      </template>
    </el-dialog>

    <!-- 状态变更 -->
    <el-dialog v-model="statusVisible" title="变更计划状态" width="400px">
      <el-select v-model="statusForm.status" style="width: 100%">
        <el-option label="进行中" value="ACTIVE" />
        <el-option label="已完成" value="COMPLETED" />
        <el-option label="已调整" value="ADJUSTED" />
        <el-option label="已取消" value="CANCELED" />
      </el-select>
      <template #footer>
        <el-button @click="statusVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="onChangeStatus">确定</el-button>
      </template>
    </el-dialog>

    <!-- 计划调整 -->
    <el-dialog v-model="adjustVisible" title="计划调整" width="520px">
      <el-form label-width="90px">
        <el-form-item label="调整原因">
          <el-input v-model="adjustForm.reason" type="textarea" :rows="3" />
        </el-form-item>
        <el-form-item label="调整内容">
          <el-input v-model="adjustForm.adjustContent" type="textarea" :rows="5" placeholder="调整内容 JSON，如：[{&quot;actionId&quot;:2,&quot;sets&quot;:3,&quot;reps&quot;:12}]" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="adjustVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="onAdjust">提交调整</el-button>
      </template>
    </el-dialog>

    <!-- 跟练动作 新增 / 编辑 -->
    <el-dialog
      v-model="detailVisible"
      :title="detailEditingId ? '编辑跟练动作' : '添加跟练动作'"
      width="560px"
      @closed="resetDetailForm"
    >
      <el-form ref="detailFormRef" :model="detailForm" :rules="detailRules" label-width="100px">
        <el-form-item label="训练动作" prop="actionId">
          <el-select v-model="detailForm.actionId" filterable placeholder="选择动作库中的动作" style="width: 100%">
            <el-option v-for="a in actions" :key="a.id" :label="a.name" :value="a.id">
              <span>{{ a.name }}</span>
              <span class="opt-meta">{{ a.bodyPart || '' }}{{ a.difficulty ? ' · 难度' + a.difficulty : '' }}</span>
            </el-option>
          </el-select>
        </el-form-item>
        <el-form-item label="器械">
          <el-select v-model="detailForm.equipmentId" filterable clearable placeholder="可选" style="width: 100%">
            <el-option v-for="e in equipment" :key="e.id" :label="e.name" :value="e.id" />
          </el-select>
        </el-form-item>
        <el-row :gutter="12">
          <el-col :span="12">
            <el-form-item label="组数">
              <el-input-number v-model="detailForm.sets" :min="1" :max="20" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="每组次数">
              <el-input-number v-model="detailForm.reps" :min="0" :max="200" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="时长(分)">
              <el-input-number v-model="detailForm.durationMin" :min="0" :max="180" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="保持(秒)">
              <el-input-number v-model="detailForm.holdSeconds" :min="0" :max="600" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="排序">
              <el-input-number v-model="detailForm.sortOrder" :min="0" style="width: 100%" placeholder="默认追加末尾" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-form-item label="备注">
          <el-input v-model="detailForm.remark" type="textarea" :rows="2" maxlength="200" show-word-limit />
        </el-form-item>
        <el-form-item v-if="!detailEditingId" label="同步排期">
          <el-checkbox v-model="detailForm.syncSchedule">为该动作自动补齐剩余训练日的排期</el-checkbox>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="detailVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="onSaveDetail">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { EditPen, Calendar, RefreshRight, Plus, Document } from '@element-plus/icons-vue'
import {
  getPlan,
  updatePlan,
  getActions,
  getEquipment,
  generateSchedule,
  updatePlanStatus,
  createAdjustment,
  getAdjustments,
  addPlanDetail,
  updatePlanDetail,
  deletePlanDetail
} from '@/api'
import { toList, patientName, therapistName, fmtDate, jsonParse } from '@/utils/format'
import { PLAN_STATUS, PLAN_STATUS_TAG } from '@/utils/constants'
import { useUserStore } from '@/store/user'
import PlanGoals from '@/components/PlanGoals.vue'

const route = useRoute()
const store = useUserStore()
const planId = Number(route.params.id)
const canEdit = computed(() => store.role !== 'PATIENT')
const selfCount = computed(() => details.value.filter((d) => isSelf(d)).length)

const loading = ref(false)
const saving = ref(false)
const plan = ref({})
const details = ref([])
const actions = ref([])
const equipment = ref([])
const adjustments = ref([])

const scheduleVisible = ref(false)
const statusVisible = ref(false)
const adjustVisible = ref(false)
const planVisible = ref(false)
const detailVisible = ref(false)
const detailEditingId = ref(null)
const detailFormRef = ref(null)
const planFormRef = ref(null)

const planForm = reactive({
  name: '',
  stage: 1,
  frequencyPerWeek: 5,
  startDate: '',
  endDate: '',
  remark: ''
})
const planRules = {
  name: [{ required: true, message: '请输入计划名称', trigger: 'blur' }]
}

const scheduleForm = reactive({ startDate: '', endDate: '' })
const statusForm = reactive({ status: 'ACTIVE' })
const adjustForm = reactive({ reason: '', adjustContent: '' })

function emptyDetailForm() {
  return {
    actionId: null,
    equipmentId: null,
    sets: 3,
    reps: 10,
    durationMin: 0,
    holdSeconds: 0,
    sortOrder: undefined,
    remark: '',
    syncSchedule: true
  }
}
const detailForm = reactive(emptyDetailForm())
const detailRules = {
  actionId: [{ required: true, message: '请选择训练动作', trigger: 'change' }]
}

const actionMap = computed(() => {
  const m = {}
  for (const a of actions.value) m[a.id] = a.name
  return m
})
const equipmentMap = computed(() => {
  const m = {}
  for (const e of equipment.value) m[e.id] = e.name
  return m
})

function actionName(d) {
  return d.action?.name || d.actionName || actionMap.value[d.actionId] || `#${d.actionId}`
}
function equipmentName(d) {
  return d.equipment?.name || d.equipmentName || equipmentMap.value[d.equipmentId] || ''
}
function isSelf(d) {
  return d.source === 'PATIENT'
}
function formatContent(c) {
  const arr = jsonParse(c, null)
  return Array.isArray(arr) ? JSON.stringify(arr) : (c || '')
}

async function load() {
  loading.value = true
  try {
    const data = await getPlan(planId)
    plan.value = data && (data.plan || data)
    details.value = plan.value.details || plan.value.planDetails || []
  } finally {
    loading.value = false
  }
}

function openEditPlan() {
  Object.assign(planForm, {
    name: plan.value.name || '',
    stage: plan.value.stage ?? 1,
    frequencyPerWeek: plan.value.frequencyPerWeek ?? 5,
    startDate: plan.value.startDate || '',
    endDate: plan.value.endDate || '',
    remark: plan.value.remark || ''
  })
  planVisible.value = true
}

async function onSavePlan() {
  await planFormRef.value.validate()
  if (planForm.startDate && planForm.endDate && planForm.startDate > planForm.endDate) {
    return ElMessage.warning('结束日期不能早于开始日期')
  }
  saving.value = true
  try {
    await updatePlan(planId, {
      name: planForm.name,
      stage: planForm.stage,
      frequencyPerWeek: planForm.frequencyPerWeek,
      startDate: planForm.startDate || undefined,
      endDate: planForm.endDate || undefined,
      remark: planForm.remark
    })
    ElMessage.success('计划已更新')
    planVisible.value = false
    await load()
    await loadAdjustments()
  } catch (e) {
    /* ignore */
  } finally {
    saving.value = false
  }
}

function openAddDetail() {
  Object.assign(detailForm, emptyDetailForm())
  detailEditingId.value = null
  detailVisible.value = true
}

function openEditDetail(row) {
  detailEditingId.value = row.id
  Object.assign(detailForm, {
    actionId: row.actionId ?? null,
    equipmentId: row.equipmentId ?? null,
    sets: row.sets ?? 1,
    reps: row.reps ?? 1,
    durationMin: row.durationMin ?? 0,
    holdSeconds: row.holdSeconds ?? 0,
    sortOrder: row.sortOrder,
    remark: row.remark || '',
    syncSchedule: false
  })
  detailVisible.value = true
}

function resetDetailForm() {
  detailEditingId.value = null
  Object.assign(detailForm, emptyDetailForm())
}

async function onSaveDetail() {
  await detailFormRef.value.validate()
  saving.value = true
  try {
    const payload = {
      actionId: detailForm.actionId,
      equipmentId: detailForm.equipmentId || undefined,
      sets: detailForm.sets,
      reps: detailForm.reps,
      durationMin: detailForm.durationMin,
      holdSeconds: detailForm.holdSeconds,
      sortOrder: detailForm.sortOrder,
      remark: detailForm.remark,
      syncSchedule: detailForm.syncSchedule
    }
    if (detailEditingId.value) {
      await updatePlanDetail(planId, detailEditingId.value, payload)
      ElMessage.success('跟练动作已更新')
    } else {
      await addPlanDetail(planId, payload)
      ElMessage.success('跟练动作已添加')
    }
    detailVisible.value = false
    await load()
    await loadAdjustments()
  } catch (e) {
    /* ignore */
  } finally {
    saving.value = false
  }
}

async function onDeleteDetail(row) {
  try {
    await ElMessageBox.confirm(
      `确认删除跟练动作「${actionName(row)}」？该动作未完成的排期会同步清理。`,
      '删除确认',
      { type: 'warning', confirmButtonText: '删除', cancelButtonText: '取消' }
    )
  } catch (e) {
    return
  }
  saving.value = true
  try {
    await deletePlanDetail(planId, row.id)
    ElMessage.success('跟练动作已删除')
    await load()
    await loadAdjustments()
  } catch (e) {
    /* ignore */
  } finally {
    saving.value = false
  }
}

async function onGenerate() {
  if (!scheduleForm.startDate || !scheduleForm.endDate) {
    return ElMessage.warning('请选择排期起止日期')
  }
  saving.value = true
  try {
    await generateSchedule(planId, { ...scheduleForm })
    ElMessage.success('排期生成成功')
    scheduleVisible.value = false
  } catch (e) {
    /* ignore */
  } finally {
    saving.value = false
  }
}

async function onChangeStatus() {
  saving.value = true
  try {
    await updatePlanStatus(planId, { status: statusForm.status })
    ElMessage.success('状态已更新')
    statusVisible.value = false
    await load()
  } catch (e) {
    /* ignore */
  } finally {
    saving.value = false
  }
}

async function onAdjust() {
  if (!adjustForm.reason) return ElMessage.warning('请填写调整原因')
  saving.value = true
  try {
    await createAdjustment({
      planId,
      patientId: plan.value.patientId,
      therapistId: store.role === 'THERAPIST' ? store.userId : plan.value.therapistId,
      reason: adjustForm.reason,
      adjustContent: adjustForm.adjustContent || '{}'
    })
    ElMessage.success('调整已提交')
    adjustVisible.value = false
    adjustForm.reason = ''
    adjustForm.adjustContent = ''
    await loadAdjustments()
    await load()
  } catch (e) {
    /* ignore */
  } finally {
    saving.value = false
  }
}

async function loadAdjustments() {
  try {
    adjustments.value = toList(await getAdjustments({ planId }))
  } catch (e) {
    /* ignore */
  }
}

onMounted(async () => {
  await load()
  loadAdjustments()
  try {
    const [a, e] = await Promise.all([getActions({}), getEquipment({})])
    actions.value = toList(a)
    equipment.value = toList(e)
  } catch (err) {
    /* ignore */
  }
})
</script>

<style scoped>
.head {
  display: flex;
  justify-content: space-between;
  align-items: center;
  flex-wrap: wrap;
  gap: 8px;
}
.opt-meta {
  float: right;
  color: #909399;
  font-size: 12px;
}
</style>
