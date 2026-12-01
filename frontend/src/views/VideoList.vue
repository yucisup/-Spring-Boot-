<template>
  <div class="page">
    <el-card shadow="never">
      <div class="toolbar">
        <el-input
          v-model="query.keyword"
          placeholder="按标题搜索"
          clearable
          style="width: 220px"
          :prefix-icon="Search"
        />
        <el-button type="primary" :icon="Search" @click="load">查询</el-button>
        <el-button type="success" :icon="Plus" @click="uploadVisible = true">上传视频</el-button>
      </div>

      <el-table :data="pagedData" v-loading="loading" border stripe>
        <el-table-column prop="id" label="ID" width="70" />
        <el-table-column prop="title" label="标题" min-width="180" show-overflow-tooltip />
        <el-table-column label="大小" width="110">
          <template #default="{ row }">{{ formatSize(row.size) }}</template>
        </el-table-column>
        <el-table-column label="时长(秒)" width="100">
          <template #default="{ row }">{{ row.duration || 0 }}</template>
        </el-table-column>
        <el-table-column label="鉴权" width="90">
          <template #default="{ row }">
            <el-tag :type="row.authType === 'PUBLIC' ? 'success' : 'warning'">
              {{ row.authType === 'PUBLIC' ? '公开' : '私有' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="上传时间" width="160">
          <template #default="{ row }">{{ fmtDate(row.createdAt) }}</template>
        </el-table-column>
        <el-table-column label="操作" width="150" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="onPlay(row)">播放</el-button>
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

    <!-- 上传弹窗 -->
    <el-dialog v-model="uploadVisible" title="上传视频" width="480px">
      <el-form label-width="70px">
        <el-form-item label="标题" required>
          <el-input v-model="uploadForm.title" placeholder="请输入视频标题" />
        </el-form-item>
        <el-form-item label="文件">
          <el-upload
            drag
            :auto-upload="false"
            :limit="1"
            :on-change="onFileChange"
            :on-remove="() => (uploadForm.file = null)"
            accept="video/*"
          >
            <el-icon class="el-icon--upload"><UploadFilled /></el-icon>
            <div class="el-upload__text">拖拽视频到此处，或<em>点击选择</em></div>
          </el-upload>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="uploadVisible = false">取消</el-button>
        <el-button type="primary" :loading="uploading" @click="onUpload">上传</el-button>
      </template>
    </el-dialog>

    <!-- 播放弹窗 -->
    <el-dialog v-model="playVisible" :title="playTitle" width="720px" destroy-on-close>
      <video
        v-if="playUrl"
        :src="playUrl"
        controls
        autoplay
        style="width: 100%; max-height: 420px; background: #000"
      />
      <el-empty v-else description="无法获取播放地址" />
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Search, Plus, UploadFilled } from '@element-plus/icons-vue'
import {
  getVideos,
  uploadVideo,
  getVideoPlayUrl,
  deleteVideo
} from '@/api'
import { toList, fmtDate } from '@/utils/format'

const loading = ref(false)
const uploading = ref(false)
const list = ref([])
const query = reactive({ keyword: '' })
const page = ref(1)
const size = ref(10)

const uploadVisible = ref(false)
const uploadForm = reactive({ title: '', file: null })

const playVisible = ref(false)
const playUrl = ref('')
const playTitle = ref('')

function formatSize(bytes) {
  const n = Number(bytes) || 0
  if (n < 1024) return n + ' B'
  if (n < 1024 * 1024) return (n / 1024).toFixed(1) + ' KB'
  return (n / 1024 / 1024).toFixed(1) + ' MB'
}

const filteredData = computed(() => {
  const kw = query.keyword.trim().toLowerCase()
  if (!kw) return list.value
  return list.value.filter((v) => (v.title || '').toLowerCase().includes(kw))
})

const pagedData = computed(() => {
  const start = (page.value - 1) * size.value
  return filteredData.value.slice(start, start + size.value)
})

async function load() {
  loading.value = true
  try {
    list.value = toList(await getVideos({}))
  } finally {
    loading.value = false
  }
}

function onFileChange(file) {
  uploadForm.file = file.raw
}

async function onUpload() {
  if (!uploadForm.title) return ElMessage.warning('请输入视频标题')
  if (!uploadForm.file) return ElMessage.warning('请选择视频文件')
  uploading.value = true
  try {
    const fd = new FormData()
    fd.append('file', uploadForm.file)
    fd.append('title', uploadForm.title)
    await uploadVideo(fd)
    ElMessage.success('上传成功')
    uploadVisible.value = false
    uploadForm.title = ''
    uploadForm.file = null
    await load()
  } catch (e) {
    /* ignore */
  } finally {
    uploading.value = false
  }
}

async function onPlay(row) {
  try {
    const res = await getVideoPlayUrl(row.id)
    const url =
      typeof res === 'string'
        ? res
        : res?.url || res?.playUrl || res?.signedUrl || ''
    playUrl.value = url
    playTitle.value = row.title
    playVisible.value = true
  } catch (e) {
    /* ignore */
  }
}

async function onDelete(row) {
  await ElMessageBox.confirm(`确定删除视频「${row.title}」吗？`, '提示', {
    type: 'warning'
  })
  await deleteVideo(row.id)
  ElMessage.success('已删除')
  await load()
}

onMounted(load)
</script>
