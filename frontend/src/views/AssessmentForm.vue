<template>
  <div class="page">
    <el-card shadow="never" v-loading="scaleLoading">
      <template #header>评估录入</template>

      <el-form :model="form" label-width="100px">
        <el-row :gutter="16">
          <el-col :span="8">
            <el-form-item label="患者" required>
              <el-select v-model="form.patientId" filterable placeholder="选择患者" style="width: 100%">
                <el-option
                  v-for="p in patients"
                  :key="p.id"
                  :label="patientName(p)"
                  :value="p.id"
                />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="量表" required>
              <el-select v-model="form.scaleId" filterable placeholder="选择量表" style="width: 100%" @change="onScaleChange">
                <el-option v-for="s in scales" :key="s.id" :label="s.name" :value="s.id" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="阶段">
              <el-select v-model="form.stage" style="width: 100%">
                <el-option label="初评" value="INITIAL" />
                <el-option label="复评" value="REASSESS" />
              </el-select>
            </el-form-item>
          </el-col>
        </el-row>
      </el-form>

      <el-divider content-position="left">条目评分</el-divider>
      <el-empty v-if="form.scaleId && !items.length" description="该量表暂无条目" />
      <div v-for="(item, idx) in items" :key="item.id || idx" class="item-card">
        <div class="item-title">
          <span class="idx">{{ idx + 1 }}.</span>
          <span>{{ item.itemName }}</span>
          <el-tag v-if="item.itemType === 'TEXT'" size="small" type="info">不计分</el-tag>
        </div>

        <!-- 单选计分 -->
        <el-radio-group
          v-if="item.itemType === 'SINGLE'"
          v-model="answers[item.id]"
          @change="recalc"
        >
          <el-radio v-for="(opt, oi) in optionsOf(item)" :key="oi" :value="opt.score">
            {{ opt.label }}
          </el-radio>
        </el-radio-group>

        <!-- 多选计分 -->
        <el-checkbox-group
          v-else-if="item.itemType === 'MULTI'"
          v-model="answers[item.id]"
          @change="recalc"
        >
          <el-checkbox v-for="(opt, oi) in optionsOf(item)" :key="oi" :value="opt.score">
            {{ opt.label }}
          </el-checkbox>
        </el-checkbox-group>

        <!-- 主观描述 -->
        <el-input
          v-else
          v-model="answers[item.id]"
          type="textarea"
          :rows="2"
          placeholder="请输入主观描述"
        />
      </div>

      <div class="footer-actions" v-if="items.length">
        <div class="score-box">
          试算总分：
          <span class="score">{{ totalScore }}</span>
        </div>
        <div>
          <el-button :icon="Refresh" @click="recalc">重新试算</el-button>
          <el-button type="primary" :loading="saving" @click="onSubmit">提交评估</el-button>
        </div>
      </div>
    </el-card>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { Refresh } from '@element-plus/icons-vue'
import {
  getScales,
  getScale,
  getPatients,
  calculateAssessment,
  createAssessment
} from '@/api'
import { toList, patientName, jsonParse } from '@/utils/format'
import { useUserStore } from '@/store/user'

const router = useRouter()
const store = useUserStore()

const scales = ref([])
const patients = ref([])
const items = ref([])
const scaleLoading = ref(false)
const saving = ref(false)
const answers = reactive({})
const totalScore = ref(0)

const form = reactive({
  patientId: null,
  scaleId: null,
  stage: 'INITIAL',
  note: ''
})

function optionsOf(item) {
  return jsonParse(item.options, [])
}

const answerPayload = computed(() => {
  const arr = []
  for (const item of items.value) {
    if (item.itemType === 'TEXT') continue
    const v = answers[item.id]
    if (v === null || v === undefined || v === '') continue
    const score =
      item.itemType === 'MULTI'
        ? (Array.isArray(v) ? v : []).reduce((a, b) => a + Number(b), 0)
        : Number(v)
    arr.push({ itemId: item.id, selectedScore: score })
  }
  return arr
})

async function onScaleChange() {
  items.value = []
  totalScore.value = 0
  if (!form.scaleId) return
  scaleLoading.value = true
  try {
    const data = await getScale(form.scaleId)
    const scale = data && (data.scale || data)
    const list = scale.items || []
    items.value = list
    for (const it of list) {
      if (it.itemType === 'MULTI') {
        if (!Array.isArray(answers[it.id])) answers[it.id] = []
      } else if (it.itemType === 'SINGLE') {
        if (answers[it.id] === undefined) answers[it.id] = null
      } else {
        if (answers[it.id] === undefined) answers[it.id] = ''
      }
    }
    await recalc()
  } finally {
    scaleLoading.value = false
  }
}

async function recalc() {
  if (!form.scaleId) {
    totalScore.value = 0
    return
  }
  try {
    const data = await calculateAssessment({
      scaleId: form.scaleId,
      answers: answerPayload.value
    })
    totalScore.value = data.totalScore ?? data.total_score ?? 0
  } catch (e) {
    // 试算失败不阻断录入
  }
}

async function onSubmit() {
  if (!form.patientId) return ElMessage.warning('请选择患者')
  if (!form.scaleId) return ElMessage.warning('请选择量表')
  if (!answerPayload.value.length) return ElMessage.warning('请完成条目评分')
  saving.value = true
  try {
    await createAssessment({
      patientId: form.patientId,
      scaleId: form.scaleId,
      therapistId: store.role === 'THERAPIST' ? store.userId : undefined,
      stage: form.stage,
      note: form.note,
      answers: answerPayload.value
    })
    ElMessage.success('评估已提交')
    router.push('/assessments')
  } catch (e) {
    /* ignore */
  } finally {
    saving.value = false
  }
}

onMounted(async () => {
  try {
    const [s, p] = await Promise.all([getScales({}), getPatients({})])
    scales.value = toList(s)
    patients.value = toList(p)
  } catch (e) {
    /* ignore */
  }
})
</script>

<style scoped>
.item-card {
  border: 1px solid #ebeef5;
  border-radius: 8px;
  padding: 12px 16px;
  margin-bottom: 12px;
}
.item-title {
  font-weight: 600;
  margin-bottom: 10px;
  display: flex;
  align-items: center;
  gap: 6px;
}
.idx {
  color: #409eff;
}
.footer-actions {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-top: 16px;
  padding-top: 12px;
  border-top: 1px solid #ebeef5;
}
.score-box {
  font-size: 15px;
}
.score {
  font-size: 28px;
  font-weight: 700;
  color: #409eff;
  margin-left: 8px;
}
</style>
