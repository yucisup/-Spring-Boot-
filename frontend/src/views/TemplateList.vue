<template>
  <div class="page">
    <el-card shadow="never">
      <div class="toolbar">
        <el-input
          v-model="query.keyword"
          placeholder="按名称 / 分类搜索"
          clearable
          style="width: 220px"
          :prefix-icon="Search"
        />
        <el-button type="primary" :icon="Search" @click="load">查询</el-button>
        <el-button type="success" :icon="Plus" @click="openDialog()">新增模板</el-button>
      </div>

      <el-table :data="pagedData" v-loading="loading" border stripe>
        <el-table-column prop="id" label="ID" width="70" />
        <el-table-column prop="name" label="模板名称" min-width="160" />
        <el-table-column prop="category" label="适用病种/部位" width="140" />
        <el-table-column prop="description" label="说明" min-width="180" show-overflow-tooltip />
        <el-table-column label="动作数" width="90">
          <template #default="{ row }">{{ contentCount(row) }}</template>
        </el-table-column>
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
      :title="form.id ? '编辑模板' : '新增模板'"
      width="640px"
      destroy-on-close
    >
      <el-form ref="formRef" :model="form" :rules="rules" label-width="100px">
        <el-form-item label="模板名称" prop="name">
          <el-input v-model="form.name" />
        </el-form-item>
        <el-form-item label="适用病种">
          <el-input v-model="form.category" placeholder="如：脑卒中 / 运动损伤" />
        </el-form-item>
        <el-form-item label="说明">
          <el-input v-model="form.description" type="textarea" :rows="2" />
        </el-form-item>
        <el-form-item label="动作明细" prop="content">
          <el-input
            v-model="form.content"
            type="textarea"
            :rows="8"
            placeholder='JSON 数组，如：[{"actionId":1,"sets":3,"reps":10,"durationMin":0,"holdSeconds":5}]'
          />
          <div class="tip">
            content 为动作明细 JSON 数组，字段：actionId、sets、reps、durationMin、holdSeconds。
          </div>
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
import { getTemplates, createTemplate, updateTemplate, deleteTemplate } from '@/api'
import { toList, jsonParse } from '@/utils/format'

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
  category: '',
  description: '',
  content: '[]'
})

const rules = {
  name: [{ required: true, message: '请输入模板名称', trigger: 'blur' }],
  content: [
    { required: true, message: '请输入动作明细 JSON', trigger: 'blur' },
    {
      validator: (rule, value, cb) => {
        const arr = jsonParse(value, null)
        if (arr === null || !Array.isArray(arr)) cb(new Error('content 必须为合法的 JSON 数组'))
        else cb()
      },
      trigger: 'blur'
    }
  ]
}

function contentCount(row) {
  return jsonParse(row.content, []).length
}

const filteredData = computed(() => {
  const kw = query.keyword.trim().toLowerCase()
  if (!kw) return list.value
  return list.value.filter((t) =>
    [t.name, t.category, t.description].some((v) =>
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
    list.value = toList(await getTemplates({}))
  } finally {
    loading.value = false
  }
}

function openDialog(row) {
  if (row) {
    Object.assign(form, {
      id: row.id,
      name: row.name,
      category: row.category || '',
      description: row.description || '',
      content: typeof row.content === 'string' ? row.content : JSON.stringify(row.content, null, 2)
    })
  } else {
    Object.assign(form, {
      id: null,
      name: '',
      category: '',
      description: '',
      content: '[]'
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
      category: form.category,
      description: form.description,
      content: JSON.stringify(jsonParse(form.content, []))
    }
    if (form.id) {
      await updateTemplate(form.id, payload)
      ElMessage.success('模板已更新')
    } else {
      await createTemplate(payload)
      ElMessage.success('模板已创建')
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
  await ElMessageBox.confirm(`确定删除模板「${row.name}」吗？`, '提示', {
    type: 'warning'
  })
  await deleteTemplate(row.id)
  ElMessage.success('已删除')
  await load()
}

onMounted(load)
</script>

<style scoped>
.tip {
  font-size: 12px;
  color: #909399;
  line-height: 1.5;
}
</style>
