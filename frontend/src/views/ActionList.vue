<template>
  <div class="page">
    <el-card shadow="never">
      <div class="toolbar">
        <el-input
          v-model="query.keyword"
          placeholder="按名称 / 部位搜索"
          clearable
          style="width: 220px"
          :prefix-icon="Search"
        />
        <el-button type="primary" :icon="Search" @click="load">查询</el-button>
        <el-button type="success" :icon="Plus" @click="openDialog()">新增动作</el-button>
      </div>

      <el-table :data="pagedData" v-loading="loading" border stripe>
        <el-table-column prop="id" label="ID" width="70" />
        <el-table-column prop="name" label="动作名称" min-width="140" />
        <el-table-column prop="bodyPart" label="部位" width="90" />
        <el-table-column label="难度" width="80">
          <template #default="{ row }">
            <el-rate :model-value="row.difficulty" disabled />
          </template>
        </el-table-column>
        <el-table-column prop="durationMin" label="建议时长(分)" width="110" />
        <el-table-column label="器械" width="110">
          <template #default="{ row }">{{ equipmentMap[row.equipmentId] || '—' }}</template>
        </el-table-column>
        <el-table-column prop="description" label="动作要领" min-width="180" show-overflow-tooltip />
        <el-table-column label="状态" width="80">
          <template #default="{ row }">
            <el-tag :type="row.status === 1 ? 'success' : 'info'">
              {{ row.status === 1 ? '启用' : '停用' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="150" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openDialog(row)">编辑</el-button>
            <el-button link type="danger" @click="onDelete(row)">删除</el-button>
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

    <el-dialog
      v-model="dialogVisible"
      :title="form.id ? '编辑动作' : '新增动作'"
      width="560px"
      destroy-on-close
    >
      <el-form ref="formRef" :model="form" :rules="rules" label-width="100px">
        <el-form-item label="动作名称" prop="name">
          <el-input v-model="form.name" />
        </el-form-item>
        <el-form-item label="训练部位">
          <el-input v-model="form.bodyPart" placeholder="如：肩部 / 下肢 / 平衡" />
        </el-form-item>
        <el-form-item label="难度">
          <el-rate v-model="form.difficulty" />
        </el-form-item>
        <el-form-item label="建议时长(分)">
          <el-input-number v-model="form.durationMin" :min="0" style="width: 100%" />
        </el-form-item>
        <el-form-item label="所需器械">
          <el-select v-model="form.equipmentId" clearable filterable style="width: 100%">
            <el-option v-for="e in equipment" :key="e.id" :label="e.name" :value="e.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="演示视频">
          <el-select v-model="form.videoId" clearable filterable style="width: 100%">
            <el-option v-for="v in videos" :key="v.id" :label="v.title" :value="v.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="动作要领">
          <el-input v-model="form.description" type="textarea" :rows="3" />
        </el-form-item>
        <el-form-item label="状态">
          <el-switch v-model="form.status" :active-value="1" :inactive-value="0" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="onSave">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Search, Plus } from '@element-plus/icons-vue'
import {
  getActions,
  createAction,
  updateAction,
  deleteAction,
  getEquipment,
  getVideos
} from '@/api'
import { toList } from '@/utils/format'

const loading = ref(false)
const saving = ref(false)
const list = ref([])
const equipment = ref([])
const videos = ref([])
const query = reactive({ keyword: '' })
const page = ref(1)
const size = ref(10)

const equipmentMap = computed(() => {
  const m = {}
  for (const e of equipment.value) m[e.id] = e.name
  return m
})

const dialogVisible = ref(false)
const formRef = ref(null)
const form = reactive({
  id: null,
  name: '',
  bodyPart: '',
  difficulty: 1,
  durationMin: 0,
  equipmentId: null,
  videoId: null,
  description: '',
  status: 1
})

const rules = {
  name: [{ required: true, message: '请输入动作名称', trigger: 'blur' }]
}

const filteredData = computed(() => {
  const kw = query.keyword.trim().toLowerCase()
  if (!kw) return list.value
  return list.value.filter((a) =>
    [a.name, a.bodyPart, a.description].some((v) =>
      (v || '').toLowerCase().includes(kw)
    )
  )
})

const pagedData = computed(() => {
  const start = (page.value - 1) * size.value
  return filteredData.value.slice(start, start + size.value)
})

async function load() {
  loading.value = true
  try {
    list.value = toList(await getActions({}))
  } finally {
    loading.value = false
  }
}

function openDialog(row) {
  if (row) {
    Object.assign(form, {
      id: row.id,
      name: row.name,
      bodyPart: row.bodyPart || '',
      difficulty: row.difficulty || 1,
      durationMin: row.durationMin || 0,
      equipmentId: row.equipmentId,
      videoId: row.videoId,
      description: row.description || '',
      status: row.status
    })
  } else {
    Object.assign(form, {
      id: null,
      name: '',
      bodyPart: '',
      difficulty: 1,
      durationMin: 0,
      equipmentId: null,
      videoId: null,
      description: '',
      status: 1
    })
  }
  dialogVisible.value = true
}

async function onSave() {
  await formRef.value.validate()
  saving.value = true
  try {
    const payload = {
      name: form.name,
      bodyPart: form.bodyPart,
      difficulty: form.difficulty,
      durationMin: form.durationMin,
      equipmentId: form.equipmentId,
      videoId: form.videoId,
      description: form.description,
      status: form.status
    }
    if (form.id) {
      await updateAction(form.id, payload)
      ElMessage.success('动作已更新')
    } else {
      await createAction(payload)
      ElMessage.success('动作已创建')
    }
    dialogVisible.value = false
    await load()
  } catch (e) {
    /* ignore */
  } finally {
    saving.value = false
  }
}

async function onDelete(row) {
  await ElMessageBox.confirm(`确定删除动作「${row.name}」吗？`, '提示', {
    type: 'warning'
  })
  await deleteAction(row.id)
  ElMessage.success('已删除')
  await load()
}

onMounted(async () => {
  load()
  try {
    const [e, v] = await Promise.all([getEquipment({}), getVideos({})])
    equipment.value = toList(e)
    videos.value = toList(v)
  } catch (err) {
    /* ignore */
  }
})
</script>
