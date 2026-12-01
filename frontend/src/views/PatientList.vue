<template>
  <div class="page">
    <el-card shadow="never">
      <div class="toolbar">
        <el-input
          v-model="query.keyword"
          placeholder="按姓名 / 诊断搜索"
          clearable
          style="width: 240px"
          :prefix-icon="Search"
          @keyup.enter="load"
          @clear="load"
        />
        <el-button type="primary" :icon="Search" @click="load">查询</el-button>
        <el-button
          v-if="canEdit"
          type="success"
          :icon="Plus"
          @click="openDialog()"
        >
          新建档案
        </el-button>
      </div>

      <el-table :data="pagedData" v-loading="loading" border stripe>
        <el-table-column prop="id" label="ID" width="70" />
        <el-table-column label="患者姓名" min-width="120">
          <template #default="{ row }">{{ patientName(row) }}</template>
        </el-table-column>
        <el-table-column prop="age" label="年龄" width="70" />
        <el-table-column label="性别" width="70">
          <template #default="{ row }">{{ genderLabel(row) }}</template>
        </el-table-column>
        <el-table-column label="手机号" width="130">
          <template #default="{ row }">{{ row.user?.phone || row.phone || '' }}</template>
        </el-table-column>
        <el-table-column prop="diagnosis" label="诊断" min-width="160" show-overflow-tooltip />
        <el-table-column label="责任治疗师" width="110">
          <template #default="{ row }">{{ therapistName(row) }}</template>
        </el-table-column>
        <el-table-column label="建档时间" width="160">
          <template #default="{ row }">{{ fmtDate(row.createdAt) }}</template>
        </el-table-column>
        <el-table-column v-if="canEdit" label="操作" width="140" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openDialog(row)">编辑</el-button>
            <el-button link type="primary" @click="viewDetail(row)">详情</el-button>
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

    <!-- 建档 / 编辑弹窗 -->
    <el-dialog
      v-model="dialogVisible"
      :title="form.id ? '编辑患者档案' : '新建患者档案'"
      width="560px"
      destroy-on-close
    >
      <el-form ref="formRef" :model="form" :rules="rules" label-width="100px">
        <el-form-item label="关联用户" prop="userId">
          <el-select v-model="form.userId" filterable placeholder="选择患者账号" style="width: 100%">
            <el-option
              v-for="u in patientUsers"
              :key="u.id"
              :label="userName(u) + ' (' + u.username + ')'"
              :value="u.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="责任治疗师" prop="therapistId">
          <el-select v-model="form.therapistId" filterable clearable placeholder="选择责任治疗师" style="width: 100%">
            <el-option
              v-for="u in therapistUsers"
              :key="u.id"
              :label="userName(u) + ' (' + u.username + ')'"
              :value="u.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="年龄" prop="age">
          <el-input-number v-model="form.age" :min="0" :max="150" style="width: 100%" />
        </el-form-item>
        <el-form-item label="临床诊断" prop="diagnosis">
          <el-input v-model="form.diagnosis" type="textarea" :rows="2" />
        </el-form-item>
        <el-form-item label="既往病史">
          <el-input v-model="form.medicalHistory" type="textarea" :rows="2" />
        </el-form-item>
        <el-form-item label="紧急联系人">
          <el-input v-model="form.emergencyContact" placeholder="如：家属 138xxxx" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="onSave">保存</el-button>
      </template>
    </el-dialog>

    <!-- 详情弹窗 -->
    <el-dialog v-model="detailVisible" title="患者档案详情" width="560px">
      <el-descriptions :column="2" border>
        <el-descriptions-item label="患者姓名">{{ patientName(current) }}</el-descriptions-item>
        <el-descriptions-item label="年龄">{{ current?.age }}</el-descriptions-item>
        <el-descriptions-item label="责任治疗师">{{ therapistName(current) }}</el-descriptions-item>
        <el-descriptions-item label="紧急联系人">{{ current?.emergencyContact }}</el-descriptions-item>
        <el-descriptions-item label="临床诊断" :span="2">{{ current?.diagnosis }}</el-descriptions-item>
        <el-descriptions-item label="既往病史" :span="2">{{ current?.medicalHistory }}</el-descriptions-item>
      </el-descriptions>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { Search, Plus } from '@element-plus/icons-vue'
import { getPatients, createPatient, updatePatient, getUserPage } from '@/api'
import { toList, patientName, userName, fmtDate } from '@/utils/format'
import { GENDER_LABELS } from '@/utils/constants'
import { useUserStore } from '@/store/user'

const store = useUserStore()
const canEdit = computed(() => store.role !== 'PATIENT')

const loading = ref(false)
const saving = ref(false)
const list = ref([])
const patientUsers = ref([])
const therapistUsers = ref([])
const query = reactive({ keyword: '' })
const page = ref(1)
const size = ref(10)

const dialogVisible = ref(false)
const detailVisible = ref(false)
const current = ref(null)
const formRef = ref(null)
const form = reactive({
  id: null,
  userId: null,
  therapistId: null,
  age: null,
  diagnosis: '',
  medicalHistory: '',
  emergencyContact: ''
})

const rules = {
  userId: [{ required: true, message: '请选择关联用户', trigger: 'change' }]
}

function genderLabel(row) {
  return GENDER_LABELS[row.user?.gender ?? row.gender] || ''
}
function therapistName(p) {
  return p.therapist?.realName || p.therapistRealName || p.therapistName || ''
}

const filteredData = computed(() => {
  const kw = query.keyword.trim().toLowerCase()
  if (!kw) return list.value
  return list.value.filter((p) => {
    const name = patientName(p)
    const diag = p.diagnosis || ''
    const phone = p.user?.phone || p.phone || ''
    return (
      name.toLowerCase().includes(kw) ||
      diag.toLowerCase().includes(kw) ||
      phone.includes(kw)
    )
  })
})

const pagedData = computed(() => {
  const start = (page.value - 1) * size.value
  return filteredData.value.slice(start, start + size.value)
})

async function load() {
  loading.value = true
  try {
    const data = await getPatients({})
    list.value = toList(data)
  } finally {
    loading.value = false
  }
}

async function loadUsers() {
  try {
    const [p, t] = await Promise.all([
      getUserPage({ role: 'PATIENT', size: 500 }),
      getUserPage({ role: 'THERAPIST', size: 500 })
    ])
    patientUsers.value = toList(p)
    therapistUsers.value = toList(t)
  } catch (e) {
    /* ignore */
  }
}

function openDialog(row) {
  loadUsers()
  if (row) {
    Object.assign(form, {
      id: row.id,
      userId: row.userId,
      therapistId: row.therapistId,
      age: row.age,
      diagnosis: row.diagnosis || '',
      medicalHistory: row.medicalHistory || '',
      emergencyContact: row.emergencyContact || ''
    })
  } else {
    Object.assign(form, {
      id: null,
      userId: null,
      therapistId: null,
      age: null,
      diagnosis: '',
      medicalHistory: '',
      emergencyContact: ''
    })
  }
  dialogVisible.value = true
}

function viewDetail(row) {
  current.value = row
  detailVisible.value = true
}

async function onSave() {
  await formRef.value.validate()
  saving.value = true
  try {
    const payload = {
      userId: form.userId,
      therapistId: form.therapistId,
      age: form.age,
      diagnosis: form.diagnosis,
      medicalHistory: form.medicalHistory,
      emergencyContact: form.emergencyContact
    }
    if (form.id) {
      await updatePatient(form.id, payload)
      ElMessage.success('档案已更新')
    } else {
      await createPatient(payload)
      ElMessage.success('建档成功')
    }
    dialogVisible.value = false
    await load()
  } catch (e) {
    /* ignore */
  } finally {
    saving.value = false
  }
}

onMounted(load)
</script>
