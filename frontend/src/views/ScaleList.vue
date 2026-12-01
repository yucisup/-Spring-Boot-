<template>
  <div class="page">
    <el-card shadow="never">
      <div class="toolbar">
        <el-input
          v-model="query.keyword"
          placeholder="按编码 / 名称 / 分类搜索"
          clearable
          style="width: 240px"
          :prefix-icon="Search"
        />
        <el-button type="primary" :icon="Search" @click="load">查询</el-button>
        <el-button v-if="isAdmin" type="success" :icon="Plus" @click="goEdit()">
          新增量表
        </el-button>
      </div>

      <el-table :data="pagedData" v-loading="loading" border stripe>
        <el-table-column prop="id" label="ID" width="70" />
        <el-table-column prop="code" label="编码" width="110" />
        <el-table-column prop="name" label="名称" min-width="140" />
        <el-table-column prop="category" label="分类" width="110" />
        <el-table-column prop="maxScore" label="满分" width="80" />
        <el-table-column prop="description" label="说明" min-width="180" show-overflow-tooltip />
        <el-table-column label="状态" width="80">
          <template #default="{ row }">
            <el-tag :type="row.status === 1 ? 'success' : 'info'">
              {{ row.status === 1 ? '启用' : '停用' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column v-if="isAdmin" label="操作" width="150" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="goEdit(row.id)">编辑</el-button>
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
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Search, Plus } from '@element-plus/icons-vue'
import { getScales, deleteScale } from '@/api'
import { toList } from '@/utils/format'
import { useUserStore } from '@/store/user'

const router = useRouter()
const store = useUserStore()
const isAdmin = computed(() => store.role === 'ADMIN')

const loading = ref(false)
const list = ref([])
const query = reactive({ keyword: '' })
const page = ref(1)
const size = ref(10)

const filteredData = computed(() => {
  const kw = query.keyword.trim().toLowerCase()
  if (!kw) return list.value
  return list.value.filter((s) =>
    [s.code, s.name, s.category, s.description].some((v) =>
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
    list.value = toList(await getScales({}))
  } finally {
    loading.value = false
  }
}

function goEdit(id) {
  router.push(id ? `/scales/edit/${id}` : '/scales/edit')
}

async function onDelete(row) {
  await ElMessageBox.confirm(`确定删除量表「${row.name}」吗？`, '提示', {
    type: 'warning'
  })
  await deleteScale(row.id)
  ElMessage.success('已删除')
  await load()
}

onMounted(load)
</script>
