<template>
  <div class="page">
    <el-card shadow="never">
      <template #header>
        <div class="head">
          <span>创建治疗计划</span>
          <el-button link type="primary" @click="$router.back()">返回列表</el-button>
        </div>
      </template>

      <el-form ref="formRef" :model="form" :rules="rules" label-width="110px">
        <el-row :gutter="16">
          <el-col :span="8">
            <el-form-item label="患者" prop="patientId">
              <el-select v-model="form.patientId" filterable placeholder="选择患者" style="width: 100%">
                <el-option v-for="p in patients" :key="p.id" :label="patientName(p)" :value="p.id" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="治疗师">
              <el-select v-model="form.therapistId" filterable clearable placeholder="选择治疗师" style="width: 100%">
                <el-option v-for="u in therapists" :key="u.id" :label="userName(u)" :value="u.id" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="计划名称" prop="name">
              <el-input v-model="form.name" placeholder="如：张患者-下肢康复-第一阶段" />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="来源模板">
              <el-select
                v-model="form.templateId"
                filterable
                clearable
                placeholder="选择模板自动带入明细"
                style="width: 100%"
                @change="onTemplateChange"
              >
                <el-option v-for="t in templates" :key="t.id" :label="t.name" :value="t.id" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="治疗阶段">
              <el-input-number v-model="form.stage" :min="1" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="每周频次">
              <el-input-number v-model="form.frequencyPerWeek" :min="1" :max="14" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="开始日期">
              <el-date-picker v-model="form.startDate" type="date" value-format="YYYY-MM-DD" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="结束日期">
              <el-date-picker v-model="form.endDate" type="date" value-format="YYYY-MM-DD" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="备注">
              <el-input v-model="form.remark" type="textarea" :rows="2" />
            </el-form-item>
          </el-col>
        </el-row>
      </el-form>

      <el-divider content-position="left">
        计划明细
        <el-button type="primary" size="small" :icon="Plus" style="margin-left: 12px" @click="addDetail">
          添加动作
        </el-button>
      </el-divider>

      <el-empty v-if="!form.details.length" description="暂无明细，可点击「添加动作」或选择来源模板" />
      <div v-for="(d, idx) in form.details" :key="idx" class="detail-row">
        <el-select v-model="d.actionId" filterable placeholder="动作" style="width: 18%">
          <el-option v-for="a in actions" :key="a.id" :label="a.name" :value="a.id" />
        </el-select>
        <el-select v-model="d.equipmentId" filterable clearable placeholder="器械(可选)" style="width: 16%">
          <el-option v-for="e in equipment" :key="e.id" :label="e.name" :value="e.id" />
        </el-select>
        <el-input-number v-model="d.sets" :min="1" placeholder="组数" controls-position="right" style="width: 10%" />
        <el-input-number v-model="d.reps" :min="0" placeholder="次数" controls-position="right" style="width: 10%" />
        <el-input-number v-model="d.durationMin" :min="0" placeholder="时长" controls-position="right" style="width: 10%" />
        <el-input-number v-model="d.holdSeconds" :min="0" placeholder="保持秒" controls-position="right" style="width: 10%" />
        <el-input-number v-model="d.sortOrder" :min="0" placeholder="排序" controls-position="right" style="width: 10%" />
        <el-button link type="danger" @click="removeDetail(idx)">删除</el-button>
      </div>

      <div class="footer-actions">
        <el-button @click="$router.back()">取消</el-button>
        <el-button type="primary" :loading="saving" @click="onSubmit">保存计划</el-button>
      </div>
    </el-card>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { Plus } from '@element-plus/icons-vue'
import {
  getPatients,
  getUserPage,
  getTemplates,
  getTemplate,
  getActions,
  getEquipment,
  createPlan
} from '@/api'
import { toList, patientName, userName, jsonParse } from '@/utils/format'
import { useUserStore } from '@/store/user'

const router = useRouter()
const store = useUserStore()

const patients = ref([])
const therapists = ref([])
const templates = ref([])
const actions = ref([])
const equipment = ref([])
const saving = ref(false)
const formRef = ref(null)

const form = reactive({
  patientId: null,
  therapistId: null,
  templateId: null,
  name: '',
  stage: 1,
  startDate: '',
  endDate: '',
  frequencyPerWeek: 5,
  remark: '',
  details: []
})

const rules = {
  patientId: [{ required: true, message: '请选择患者', trigger: 'change' }],
  name: [{ required: true, message: '请输入计划名称', trigger: 'blur' }]
}

function addDetail() {
  form.details.push({
    actionId: null,
    equipmentId: null,
    sets: 1,
    reps: 1,
    durationMin: 0,
    holdSeconds: 0,
    sortOrder: form.details.length + 1
  })
}

function removeDetail(idx) {
  form.details.splice(idx, 1)
}

async function onTemplateChange() {
  if (!form.templateId) return
  const data = await getTemplate(form.templateId)
  const tpl = data && (data.template || data)
  const arr = jsonParse(tpl.content, [])
  if (Array.isArray(arr) && arr.length) {
    form.details = arr.map((d, i) => ({
      actionId: d.actionId ?? null,
      equipmentId: d.equipmentId ?? null,
      sets: d.sets ?? 1,
      reps: d.reps ?? 1,
      durationMin: d.durationMin ?? 0,
      holdSeconds: d.holdSeconds ?? 0,
      sortOrder: d.sortOrder ?? i + 1
    }))
    ElMessage.success('已带入模板明细')
  }
}

async function onSubmit() {
  await formRef.value.validate()
  if (!form.details.length) return ElMessage.warning('请至少添加一个计划明细')
  for (let i = 0; i < form.details.length; i++) {
    if (!form.details[i].actionId) {
      return ElMessage.warning(`请为第 ${i + 1} 个明细选择动作`)
    }
  }
  saving.value = true
  try {
    const plan = await createPlan({
      patientId: form.patientId,
      therapistId: form.therapistId || undefined,
      templateId: form.templateId || undefined,
      name: form.name,
      stage: form.stage,
      startDate: form.startDate || undefined,
      endDate: form.endDate || undefined,
      frequencyPerWeek: form.frequencyPerWeek,
      remark: form.remark,
      details: form.details
    })
    ElMessage.success('计划已创建')
    router.push(`/plans/${plan.id}`)
  } catch (e) {
    /* ignore */
  } finally {
    saving.value = false
  }
}

onMounted(async () => {
  form.therapistId = store.role === 'THERAPIST' ? store.userId : null
  try {
    const [p, t, tpl, a, e] = await Promise.all([
      getPatients({}),
      getUserPage({ role: 'THERAPIST', size: 500 }),
      getTemplates({}),
      getActions({}),
      getEquipment({})
    ])
    patients.value = toList(p)
    therapists.value = toList(t)
    templates.value = toList(tpl)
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
}
.detail-row {
  display: flex;
  gap: 8px;
  align-items: center;
  flex-wrap: wrap;
  margin-bottom: 10px;
  padding: 8px;
  border: 1px dashed #dcdfe6;
  border-radius: 6px;
}
.footer-actions {
  display: flex;
  justify-content: center;
  gap: 12px;
  margin-top: 16px;
}
</style>
