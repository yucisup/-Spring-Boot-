<template>
  <div class="page">
    <el-card shadow="never" v-loading="loading">
      <template #header>
        <div class="head">
          <span>{{ isEdit ? '编辑量表' : '新增量表' }}</span>
          <el-button link type="primary" @click="$router.back()">返回列表</el-button>
        </div>
      </template>

      <el-form ref="formRef" :model="form" :rules="rules" label-width="100px">
        <el-row :gutter="16">
          <el-col :span="8">
            <el-form-item label="编码" prop="code">
              <el-input v-model="form.code" placeholder="如 BARTHEL" />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="名称" prop="name">
              <el-input v-model="form.name" />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="分类">
              <el-input v-model="form.category" placeholder="ADL/运动功能/疼痛/平衡/肌力" />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="满分" prop="maxScore">
              <el-input-number v-model="form.maxScore" :min="0" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="状态">
              <el-switch v-model="form.status" :active-value="1" :inactive-value="0" />
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="说明">
              <el-input v-model="form.description" type="textarea" :rows="2" />
            </el-form-item>
          </el-col>
        </el-row>
      </el-form>

      <el-divider content-position="left">
        量表条目
        <el-button
          type="primary"
          size="small"
          :icon="Plus"
          style="margin-left: 12px"
          @click="addItem"
        >
          添加条目
        </el-button>
      </el-divider>

      <div v-for="(item, idx) in form.items" :key="idx" class="item-box">
        <div class="item-head">
          <span class="item-index">条目 {{ idx + 1 }}</span>
          <el-button link type="danger" @click="removeItem(idx)">删除条目</el-button>
        </div>
        <el-row :gutter="12">
          <el-col :span="8">
            <el-form-item label="条目名称">
              <el-input v-model="item.itemName" placeholder="如：进食" />
            </el-form-item>
          </el-col>
          <el-col :span="5">
            <el-form-item label="类型">
              <el-select v-model="item.itemType" style="width: 100%">
                <el-option label="单选计分" value="SINGLE" />
                <el-option label="多选计分" value="MULTI" />
                <el-option label="主观描述" value="TEXT" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="4">
            <el-form-item label="权重">
              <el-input-number v-model="item.scoreWeight" :min="0" :step="0.5" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="3">
            <el-form-item label="排序">
              <el-input-number v-model="item.sortOrder" :min="0" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="4">
            <el-form-item label="必填">
              <el-switch v-model="item.required" :active-value="1" :inactive-value="0" />
            </el-form-item>
          </el-col>
        </el-row>

        <div v-if="item.itemType !== 'TEXT'" class="options-box">
          <div class="options-head">
            <span>选项（label / score）</span>
            <el-button size="small" type="primary" link :icon="Plus" @click="addOption(idx)">
              添加选项
            </el-button>
          </div>
          <div v-for="(opt, oi) in item.options" :key="oi" class="option-row">
            <el-input
              v-model="opt.label"
              placeholder="选项描述"
              style="width: 60%"
            />
            <el-input-number
              v-model="opt.score"
              :min="0"
              placeholder="分值"
              style="width: 20%"
            />
            <el-button link type="danger" @click="removeOption(idx, oi)">删除</el-button>
          </div>
        </div>
        <div v-else class="text-tip">该条目为主观描述，不计分。</div>
      </div>

      <div class="footer-actions">
        <el-button @click="$router.back()">取消</el-button>
        <el-button type="primary" :loading="saving" @click="onSave">保存量表</el-button>
      </div>
    </el-card>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { Plus } from '@element-plus/icons-vue'
import { getScale, createScale, updateScale } from '@/api'
import { jsonParse } from '@/utils/format'

const route = useRoute()
const router = useRouter()
const scaleId = route.params.id ? Number(route.params.id) : null
const isEdit = computed(() => !!scaleId)

const loading = ref(false)
const saving = ref(false)
const formRef = ref(null)

const form = reactive({
  code: '',
  name: '',
  category: '',
  description: '',
  maxScore: 100,
  status: 1,
  items: []
})

const rules = {
  code: [{ required: true, message: '请输入编码', trigger: 'blur' }],
  name: [{ required: true, message: '请输入名称', trigger: 'blur' }],
  maxScore: [{ required: true, message: '请输入满分', trigger: 'change' }]
}

function newItem() {
  return {
    id: null,
    itemName: '',
    itemType: 'SINGLE',
    scoreWeight: 1,
    sortOrder: 0,
    required: 1,
    options: []
  }
}

function addItem() {
  form.items.push(newItem())
}

function removeItem(idx) {
  form.items.splice(idx, 1)
}

function addOption(idx) {
  form.items[idx].options.push({ label: '', score: 0 })
}

function removeOption(idx, oi) {
  form.items[idx].options.splice(oi, 1)
}

async function load() {
  if (!scaleId) {
    form.items = [newItem()]
    return
  }
  loading.value = true
  try {
    const data = await getScale(scaleId)
    const scale = data && (data.scale || data)
    Object.assign(form, {
      code: scale.code,
      name: scale.name,
      category: scale.category || '',
      description: scale.description || '',
      maxScore: scale.maxScore,
      status: scale.status
    })
    const items = scale.items || []
    form.items = items.map((it) => ({
      id: it.id,
      itemName: it.itemName,
      itemType: it.itemType || 'SINGLE',
      scoreWeight: Number(it.scoreWeight ?? 1),
      sortOrder: it.sortOrder ?? 0,
      required: it.required ?? 1,
      options: jsonParse(it.options, []).map((o) => ({
        label: o.label,
        score: o.score
      }))
    }))
  } finally {
    loading.value = false
  }
}

async function onSave() {
  await formRef.value.validate()
  if (!form.items.length) {
    ElMessage.warning('请至少添加一个条目')
    return
  }
  for (let i = 0; i < form.items.length; i++) {
    const it = form.items[i]
    if (!it.itemName) {
      ElMessage.warning(`请填写第 ${i + 1} 个条目的名称`)
      return
    }
  }
  saving.value = true
  try {
    const payload = {
      code: form.code,
      name: form.name,
      category: form.category,
      description: form.description,
      maxScore: form.maxScore,
      status: form.status,
      items: form.items.map((it, idx) => ({
        id: it.id || undefined,
        itemName: it.itemName,
        itemType: it.itemType,
        scoreWeight: it.scoreWeight,
        sortOrder: it.sortOrder ?? idx + 1,
        required: it.required,
        options: JSON.stringify(it.options || [])
      }))
    }
    if (scaleId) {
      await updateScale(scaleId, payload)
      ElMessage.success('量表已更新')
    } else {
      await createScale(payload)
      ElMessage.success('量表已创建')
    }
    router.push('/scales')
  } catch (e) {
    /* ignore */
  } finally {
    saving.value = false
  }
}

onMounted(load)
</script>

<style scoped>
.head {
  display: flex;
  justify-content: space-between;
  align-items: center;
}
.item-box {
  border: 1px solid #ebeef5;
  border-radius: 8px;
  padding: 12px;
  margin-bottom: 12px;
  background: #fafafa;
}
.item-head {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 8px;
}
.item-index {
  font-weight: 600;
  color: #409eff;
}
.options-box {
  background: #fff;
  border: 1px dashed #dcdfe6;
  border-radius: 6px;
  padding: 8px 12px;
}
.options-head {
  display: flex;
  justify-content: space-between;
  align-items: center;
  font-size: 13px;
  color: #606266;
  margin-bottom: 6px;
}
.option-row {
  display: flex;
  gap: 8px;
  align-items: center;
  margin-bottom: 6px;
}
.text-tip {
  color: #909399;
  font-size: 13px;
  padding: 4px 0;
}
.footer-actions {
  display: flex;
  justify-content: center;
  gap: 12px;
  margin-top: 16px;
}
</style>
