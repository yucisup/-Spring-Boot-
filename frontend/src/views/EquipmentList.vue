<template>
  <div class="page">
    <el-card shadow="never">
      <div class="toolbar">
        <el-input
          v-model="query.keyword"
          placeholder="按名称 / 类型搜索"
          clearable
          style="width: 220px"
          :prefix-icon="Search"
        />
        <el-button type="primary" :icon="Search" @click="load">查询</el-button>
        <el-button type="success" :icon="Plus" @click="openDialog()">新增器械</el-button>
      </div>

      <el-table :data="pagedData" v-loading="loading" border stripe>
        <el-table-column prop="id" label="ID" width="70" />
        <el-table-column prop="name" label="器械名称" min-width="140" />
        <el-table-column prop="type" label="类型" width="120" />
        <el-table-column prop="description" label="说明" min-width="220" show-overflow-tooltip />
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
      :title="form.id ? '编辑器械' : '新增器械'"
      width="480px"
      destroy-on-close
    >
      <el-form ref="formRef" :model="form" :rules="rules" label-width="90px">
        <el-form-item label="器械名称" prop="name">
          <el-input v-model="form.name" />
        </el-form-item>
        <el-form-item label="类型">
          <el-input v-model="form.type" placeholder="如：阻力带 / 自由重量 / 平衡训练" />
        </el-form-item>
        <el-form-item label="说明">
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
  getEquipment,
  createEquipment,
  updateEquipment,
  deleteEquipment
} from '@/api'
import { toList } from '@/utils/format'

const loading = ref(false)
const saving = ref(false)
const list = ref([])
const query = reactive({ keyword: '' })
const page = ref(1)
const size = ref(10)

const dialogVisible = ref(false)
const formRef = ref(null)
const form = reactive({
  id: null,
  name: '',
  type: '',
  description: '',
  status: 1
})

const rules = {
  name: [{ required: true, message: '请输入器械名称', trigger: 'blur' }]
}

const filteredData = computed(() => {
  const kw = query.keyword.trim().toLowerCase()
  if (!kw) return list.value
  return list.value.filter((e) =>
    [e.name, e.type, e.description].some((v) =>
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
    list.value = toList(await getEquipment({}))
  } finally {
    loading.value = false
  }
}

function openDialog(row) {
  if (row) {
    Object.assign(form, {
      id: row.id,
      name: row.name,
      type: row.type || '',
      description: row.description || '',
      status: row.status
    })
  } else {
    Object.assign(form, {
      id: null,
      name: '',
      type: '',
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
      type: form.type,
      description: form.description,
      status: form.status
    }
    if (form.id) {
      await updateEquipment(form.id, payload)
      ElMessage.success('器械已更新')
    } else {
      await createEquipment(payload)
      ElMessage.success('器械已创建')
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
  await ElMessageBox.confirm(`确定删除器械「${row.name}」吗？`, '提示', {
    type: 'warning'
  })
  await deleteEquipment(row.id)
  ElMessage.success('已删除')
  await load()
}

onMounted(load)
</script>
