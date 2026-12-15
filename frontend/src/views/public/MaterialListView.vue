<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { Document, Download, Search } from '@element-plus/icons-vue'
import { publicApi } from '@/api/public'
import type { Material } from '@/types'
import PageHero from '@/components/public/PageHero.vue'
import FilterPanel from '@/components/public/FilterPanel.vue'
import { downloadWithResume } from '@/utils/resumableDownload'

const TEXT_EXTENSIONS = new Set(['txt', 'csv', 'md'])

const materials = ref<Material[]>([])
const subject = ref('')
const keyword = ref('')
const loading = ref(false)
const downloadingId = ref<number | null>(null)
const downloadProgress = ref(0)
const subjects = ['政治', '英语', '数学', '管综', '法硕', '专业课']

const filteredMaterials = computed(() => {
  const q = keyword.value.trim().toLowerCase()
  if (!q) return materials.value
  return materials.value.filter((item) => item.title.toLowerCase().includes(q))
})

async function load() {
  loading.value = true
  try {
    const response = await publicApi.materials(subject.value || undefined)
    materials.value = response.data.data
  } finally {
    loading.value = false
  }
}

function reset() {
  subject.value = ''
  keyword.value = ''
  load()
}

function sizeText(size: number) {
  if (!size) return '-'
  if (size > 1024 * 1024) return `${(size / 1024 / 1024).toFixed(1)} MB`
  if (size > 1024) return `${(size / 1024).toFixed(0)} KB`
  return `${size} B`
}

function extensionOf(url: string) {
  const clean = url.split(/[?#]/)[0]
  const dot = clean.lastIndexOf('.')
  return dot >= 0 ? clean.slice(dot + 1).toLowerCase() : ''
}

function safeFileName(name: string) {
  return name.replace(/[\\/:*?"<>|]/g, '_').trim() || '资料'
}

function triggerNativeDownload(material: Material, extension: string) {
  const link = document.createElement('a')
  link.href = material.fileUrl
  link.download = extension ? `${safeFileName(material.title)}.${extension}` : safeFileName(material.title)
  link.target = '_blank'
  link.rel = 'noopener'
  document.body.appendChild(link)
  link.click()
  link.remove()
}

async function download(material: Material) {
  if (downloadingId.value === material.id) return
  const extension = extensionOf(material.fileUrl)

  // 非文本文件走 Range 分片下载；失败/刷新后从 IndexedDB 继续。
  if (!TEXT_EXTENSIONS.has(extension)) {
    downloadingId.value = material.id
    downloadProgress.value = 0
    try {
      const handled = await downloadWithResume({
        url: material.fileUrl,
        fileName: `${safeFileName(material.title)}.${extension}`,
        fileKey: `material:${material.id}:${material.fileUrl}`,
        expectedSize: material.fileSize,
        onProgress: (progress) => { downloadProgress.value = progress.percent },
      })
      if (!handled) {
        triggerNativeDownload(material, extension)
        return
      }
    } catch {
      ElMessage.warning(`下载中断，已保存断点（${downloadProgress.value}%），再次点击可继续`)
    } finally {
      downloadingId.value = null
    }
    return
  }

  try {
    const response = await fetch(material.fileUrl)
    if (!response.ok) throw new Error(`HTTP ${response.status}`)
    const bytes = new Uint8Array(await response.arrayBuffer())
    // 文本文件补 UTF-8 BOM，避免 Windows 记事本按 GBK 打开显示乱码
    const hasBom = bytes.length >= 3 && bytes[0] === 0xef && bytes[1] === 0xbb && bytes[2] === 0xbf
    const blob = new Blob(hasBom ? [bytes] : [new Uint8Array([0xef, 0xbb, 0xbf]), bytes], {
      type: 'text/plain;charset=utf-8',
    })

    const objectUrl = URL.createObjectURL(blob)
    const link = document.createElement('a')
    link.href = objectUrl
    link.download = `${safeFileName(material.title)}.${extension}`
    document.body.appendChild(link)
    link.click()
    link.remove()
    URL.revokeObjectURL(objectUrl)
  } catch {
    ElMessage.warning('文件读取失败，已改为浏览器直接下载')
    triggerNativeDownload(material, extension)
  }
}

onMounted(load)
</script>

<template>
  <div class="material-list-page">
    <PageHero
      tag="资料下载 · MATERIALS"
      title="备考资料，一键领取"
      subtitle="公式手册、高频词汇、答题模板与核心考点，整理好直接下载。"
    >
      <template #stats>
        <div class="hero-stats">
          <div class="hero-stat">
            <strong>{{ materials.length }}</strong>
            <span>份可下载资料</span>
          </div>
          <div class="hero-stat">
            <strong>{{ subjects.length }}</strong>
            <span>个资料分类</span>
          </div>
        </div>
      </template>
    </PageHero>

    <div class="page-shell">
      <FilterPanel>
        <div class="filter-row">
          <span class="filter-label">科目</span>
          <el-radio-group v-model="subject" @change="load">
            <el-radio-button value="">全部</el-radio-button>
            <el-radio-button v-for="item in subjects" :key="item" :value="item">{{ item }}</el-radio-button>
          </el-radio-group>
        </div>
        <div class="filter-row">
          <span class="filter-label">搜索</span>
          <el-input
            v-model="keyword"
            placeholder="输入资料名称"
            clearable
            style="width: 280px"
            :prefix-icon="Search"
          />
          <div class="filter-actions">
            <el-button @click="reset">重置</el-button>
          </div>
        </div>
      </FilterPanel>

      <div class="result-summary">
        <span>共找到 <strong>{{ filteredMaterials.length }}</strong> 份资料</span>
      </div>

      <div v-loading="loading" class="material-list">
        <div v-for="material in filteredMaterials" :key="material.id" class="material-card">
          <div class="icon">
            <el-icon><Document /></el-icon>
            <span>{{ extensionOf(material.fileUrl).toUpperCase() || '资料' }}</span>
          </div>
          <div class="body">
            <h3>{{ material.title }}</h3>
            <div class="meta">
              <span class="subject-tag">{{ material.subject || '综合' }}</span>
              <span>{{ sizeText(material.fileSize) }}</span>
              <span>{{ material.downloadCount }} 次下载</span>
            </div>
          </div>
          <el-button
            type="primary"
            :icon="Download"
            :loading="downloadingId === material.id"
            @click="download(material)"
          >
            {{ downloadingId === material.id ? `下载中 ${downloadProgress}%` : '下载' }}
          </el-button>
        </div>
      </div>
      <el-empty v-if="!loading && filteredMaterials.length === 0" description="暂无符合条件的资料">
        <el-button type="primary" @click="reset">清空筛选条件</el-button>
      </el-empty>
    </div>
  </div>
</template>

<style scoped>
.material-list {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 16px;
  min-height: 180px;
}

.material-card {
  display: flex;
  align-items: center;
  gap: 16px;
  padding: 18px 20px;
  background: var(--surface);
  border: 1px solid var(--line);
  border-radius: var(--radius-lg);
  box-shadow: var(--shadow-xs);
  transition:
    transform 0.2s ease,
    box-shadow 0.2s ease,
    border-color 0.2s ease;
}

.material-card:hover {
  transform: translateY(-3px);
  border-color: var(--brand-line);
  box-shadow: var(--shadow-md);
}

.icon {
  width: 54px;
  height: 58px;
  border-radius: 12px;
  background: var(--brand-soft);
  color: var(--brand);
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 2px;
  flex-shrink: 0;
}

.icon .el-icon {
  font-size: 24px;
}

.icon span {
  font-size: 10px;
  font-weight: 700;
  letter-spacing: 0.5px;
}

.body {
  flex: 1;
  min-width: 0;
}

.body h3 {
  margin: 0 0 8px;
  font-size: 16px;
  font-weight: 600;
  color: var(--text-strong);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.meta {
  display: flex;
  align-items: center;
  gap: 12px;
  color: var(--text-faint);
  font-size: 12px;
}

.subject-tag {
  padding: 1px 8px;
  border-radius: 6px;
  color: var(--brand);
  background: var(--brand-soft);
  font-weight: 500;
}

@media (max-width: 1000px) {
  .material-list {
    grid-template-columns: 1fr;
  }
}
</style>
