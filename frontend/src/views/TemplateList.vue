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
      width="760px"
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
        <el-form-item label="动作明细">
          <div class="detail-editor">
            <div class="detail-toolbar">
              <el-button type="primary" size="small" :icon="Plus" @click="addDetail">添加动作</el-button>
              <span class="tip">从动作库选择动作，设置组数/次数/时长/保持秒；顺序即训练顺序。</span>
            </div>
            <el-empty
              v-if="!form.details.length"
              description="暂无动作，点击「添加动作」开始"
              :image-size="60"
            />
            <div v-for="(d, idx) in form.details" :key="idx" class="detail-row">
              <el-select
                v-model="d.actionId"
                filterable
                placeholder="选择动作"
                style="width: 30%"
              >
                <el-option v-for="a in actions" :key="a.id" :label="a.name" :value="a.id" />
              </el-select>
              <el-input-number v-model="d.sets" :min="1" placeholder="组数" controls-position="right" style="width: 13%" />
              <el-input-number v-model="d.reps" :min="0" placeholder="次数" controls-position="right" style="width: 13%" />
              <el-input-number v-model="d.durationMin" :min="0" placeholder="时长(分)" controls-position="right" style="width: 13%" />
              <el-input-number v-model="d.holdSeconds" :min="0" placeholder="保持(秒)" controls-position="right" style="width: 13%" />
              <el-button link type="danger" @click="removeDetail(idx)">删除</el-button>
            </div>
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
import {
  getTemplates,
  createTemplate,
  updateTemplate,
  deleteTemplate,
  getActions
} from '@/api'
import { toList, jsonParse } from '@/utils/format'

const loading = ref(false)
const saving = ref(false)
const list = ref([])
const actions = ref([])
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
  details: []
})

const rules = {
  name: [{ required: true, message: '请输入模板名称', trigger: 'blur' }]
}

function contentCount(row) {
  return jsonParse(row.content, []).length
}

function addDetail() {
  form.details.push({
    actionId: null,
    sets: 1,
    reps: 1,
    durationMin: 0,
    holdSeconds: 0
  })
}

function removeDetail(idx) {
  form.details.splice(idx, 1)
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
    const arr = jsonParse(row.content, [])
    form.id = row.id
    form.name = row.name
    form.category = row.category || ''
    form.description = row.description || ''
    form.details = (Array.isArray(arr) ? arr : []).map((d) => ({
      actionId: d.actionId ?? null,
      sets: d.sets ?? 1,
      reps: d.reps ?? 1,
      durationMin: d.durationMin ?? 0,
      holdSeconds: d.holdSeconds ?? 0
    }))
  } else {
    form.id = null
    form.name = ''
    form.category = ''
    form.description = ''
    form.details = []
  }
  dialogVisible.value = true
}

async function onSave() {
  await formRef.value.validate()
  if (!form.details.length) {
    ElMessage.warning('请至少添加一个动作明细')
    return
  }
  for (let i = 0; i < form.details.length; i++) {
    const d = form.details[i]
    if (!d.actionId) {
      ElMessage.warning(`请为第 ${i + 1} 个动作选择具体动作`)
      return
    }
  }
  saving.value = true
  try {
    const payload = {
      name: form.name,
      category: form.category,
      description: form.description,
      content: JSON.stringify(
        form.details.map((d) => ({
          actionId: d.actionId,
          sets: d.sets,
          reps: d.reps,
          durationMin: d.durationMin,
          holdSeconds: d.holdSeconds
        }))
      )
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

onMounted(async () => {
  load()
  try {
    actions.value = toList(await getActions({}))
  } catch (e) {
    /* ignore */
  }
})
</script>

<style scoped>
.tip {
  font-size: 12px;
  color: #909399;
  line-height: 1.5;
}
.detail-editor {
  width: 100%;
}
.detail-toolbar {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 10px;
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
</style>
