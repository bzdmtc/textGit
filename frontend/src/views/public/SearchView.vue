<script setup lang="ts">
import { onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { searchApi, type SearchItem, type SearchResult, type SuggestItem } from '@/api/search'
import PageHero from '@/components/public/PageHero.vue'
//搜索页：联想下拉、类型 tab、语义开关、纠错提示、结果高亮渲染
const route = useRoute()
const router = useRouter()

const keyword = ref(typeof route.query.q === 'string' ? route.query.q : '')
const type = ref(typeof route.query.type === 'string' ? route.query.type : 'all')
const loading = ref(false)
const semantic = ref(false)
const items = ref<SearchItem[]>([])
const total = ref(0)
const took = ref(0)
const degraded = ref(false)
const corrected = ref<SearchResult['corrected']>(null)
const page = ref(1)
const size = 10

const tabs = [
  { value: 'all', label: '全部' },
  { value: 'course', label: '课程' },
  { value: 'university', label: '院校' },
]

function money(value: number | null) {
  return value == null ? '' : `¥${Number(value).toFixed(2)}`
}

async function load() {
  const q = keyword.value.trim()
  if (!q) {
    items.value = []
    total.value = 0
    corrected.value = null
    return
  }
  loading.value = true
  try {
    const response = await searchApi.search({
      q,
      type: type.value,
      page: page.value,
      size,
      semantic: semantic.value,
    })
    const data = response.data.data
    items.value = data.items
    total.value = data.total
    took.value = data.took
    degraded.value = data.degraded
    corrected.value = data.corrected
  } finally {
    loading.value = false
  }
}

function submit() {
  page.value = 1
  const q = keyword.value.trim()
  const currentQ = typeof route.query.q === 'string' ? route.query.q : ''
  const currentType = typeof route.query.type === 'string' ? route.query.type : 'all'
  if (q === currentQ && type.value === currentType) {
    load()
    return
  }
  router.replace({ path: '/search', query: { q, type: type.value } })
}

// 顶部导航搜索框会直接改写 query，这里同步状态并重新搜索
watch(
  () => [route.query.q, route.query.type],
  () => {
    keyword.value = typeof route.query.q === 'string' ? route.query.q : ''
    type.value = typeof route.query.type === 'string' ? route.query.type : 'all'
    page.value = 1
    load()
  },
)

function changeType(value: string) {
  type.value = value
  submit()
}

function openItem(item: SearchItem) {
  if (item.type === 'course') {
    router.push(`/courses/${item.id}`)
  } else {
    router.push(`/universities/${item.id}`)
  }
}

async function fetchSuggestions(query: string, callback: (items: Array<{ value: string }>) => void) {
  if (!query.trim()) {
    callback([])
    return
  }
  try {
    const response = await searchApi.suggest({ q: query.trim(), type: type.value, size: 8 })
    callback((response.data.data as SuggestItem[]).map((item) => ({ value: item.text })))
  } catch {
    callback([])
  }
}

function handleSelect(item: { value: string }) {
  keyword.value = item.value
  submit()
}

function useCorrection() {
  if (!corrected.value) return
  keyword.value = corrected.value.corrected
  submit()
}

onMounted(() => {
  if (keyword.value) {
    load()
  }
})
</script>

<template>
  <div class="search-page">
    <PageHero tag="全站搜索 · SEARCH" title="搜索课程与院校" subtitle="支持中文分词、拼音联想、错字纠错与语义搜索" center>
      <div class="search-box">
        <el-autocomplete
          v-model="keyword"
          :fetch-suggestions="fetchSuggestions"
          :debounce="250"
          :trigger-on-focus="false"
          placeholder="试试：考研英语、数学一、北京大学"
          clearable
          value-key="value"
          class="search-input"
          @select="handleSelect"
          @keyup.enter="submit"
        />
        <el-button class="search-btn" size="large" @click="submit">搜索</el-button>
      </div>
      <div class="search-tabs">
        <button
          v-for="tab in tabs"
          :key="tab.value"
          :class="{ active: type === tab.value }"
          @click="changeType(tab.value)"
        >
          {{ tab.label }}
        </button>
        <label class="semantic-switch">
          <el-switch v-model="semantic" size="small" @change="submit" />
          语义搜索
        </label>
      </div>
    </PageHero>

    <div class="page-shell">
      <div class="search-panel">
        <div class="search-meta">
          <span v-if="total > 0">找到 <strong>{{ total }}</strong> 条结果，耗时 {{ took }}ms</span>
          <span v-else-if="keyword.trim() && !loading">没有找到相关结果</span>
          <span v-else-if="!keyword.trim()">输入关键词，开始搜索课程与院校</span>
          <span v-if="degraded" class="degraded">搜索服务暂不可用，请稍后再试</span>
        </div>

        <div v-if="corrected" class="correction">
          您是不是想找：<button @click="useCorrection">{{ corrected.corrected }}</button>
        </div>

        <div v-loading="loading" class="result-list">
          <article
            v-for="item in items"
            :key="`${item.type}-${item.id}`"
            class="result-card"
            @click="openItem(item)"
          >
            <div v-if="item.coverUrl" class="cover">
              <img :src="item.coverUrl" :alt="item.title" />
            </div>
            <div class="content">
              <div class="title-row">
                <span class="type-tag">{{ item.type === 'course' ? '课程' : '院校' }}</span>
                <h2 v-html="item.titleHtml"></h2>
              </div>
              <p class="summary" v-html="item.summaryHtml"></p>
              <div class="extra">
                <template v-if="item.type === 'course'">
                  <span v-if="item.extra.subject" class="extra-tag">{{ item.extra.subject }}</span>
                  <span v-if="item.extra.stage" class="extra-tag">{{ item.extra.stage }}</span>
                  <span v-if="item.price != null" class="price">{{ money(item.price) }}</span>
                  <span v-if="item.extra.rating">评分 {{ item.extra.rating }}</span>
                  <span v-if="item.extra.studentCount">{{ item.extra.studentCount }} 人学习</span>
                </template>
                <template v-else>
                  <span v-if="item.extra.province" class="extra-tag">{{ item.extra.province }}</span>
                  <span v-if="item.extra.level" class="extra-tag">{{ item.extra.level }}</span>
                  <span v-if="item.extra.schoolType">{{ item.extra.schoolType }}</span>
                  <span v-if="item.extra.majorCount != null">{{ item.extra.majorCount }} 个专业</span>
                </template>
              </div>
            </div>
          </article>
        </div>

        <el-empty v-if="!loading && !items.length && keyword.trim()" description="换个关键词试试">
          <el-button type="primary" plain @click="router.push('/courses')">浏览全部课程</el-button>
        </el-empty>

        <div v-if="total > size" class="pagination">
          <el-pagination
            v-model:current-page="page"
            :page-size="size"
            :total="total"
            layout="prev, pager, next"
            @current-change="load"
          />
        </div>
      </div>
    </div>
  </div>
</template>

<style scoped>
.search-page {
  min-height: 70vh;
}

.deep-link {
  margin-left: 10px;
  color: var(--brand);
  font-size: 13px;
}

.search-box {
  display: flex;
  gap: 12px;
  justify-content: center;
  margin-top: 22px;
  width: 100%;
}

.search-input {
  width: min(560px, 66vw);
}

.search-input :deep(.el-input__wrapper) {
  border-radius: 999px;
  padding: 4px 18px;
  box-shadow: 0 10px 26px rgba(15, 23, 42, 0.14);
}

.search-btn {
  --el-button-bg-color: #fff;
  --el-button-border-color: #fff;
  --el-button-text-color: var(--brand);
  --el-button-hover-bg-color: #fff5f5;
  --el-button-hover-border-color: #fff5f5;
  --el-button-hover-text-color: var(--brand-hover);
  --el-button-active-bg-color: #ffe9ea;
  --el-button-active-border-color: #ffe9ea;
  border-radius: 999px;
  padding: 0 28px;
  font-weight: 600;
}

.search-tabs {
  display: flex;
  justify-content: center;
  align-items: center;
  gap: 8px;
  margin-top: 18px;
  flex-wrap: wrap;
}

.search-tabs button {
  border: 1px solid rgba(255, 255, 255, 0.32);
  background: rgba(255, 255, 255, 0.12);
  color: #fff;
  border-radius: 999px;
  padding: 6px 18px;
  cursor: pointer;
  font-size: 13px;
  transition:
    background-color 0.18s ease,
    color 0.18s ease;
}

.search-tabs button:hover {
  background: rgba(255, 255, 255, 0.22);
}

.search-tabs button.active {
  background: #fff;
  border-color: #fff;
  color: var(--brand);
  font-weight: 600;
}

.semantic-switch {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  margin-left: 12px;
  color: rgba(255, 255, 255, 0.88);
  font-size: 13px;
  cursor: pointer;
}

.search-panel {
  background: var(--surface);
  border: 1px solid var(--line);
  border-radius: var(--radius-lg);
  padding: 22px 24px;
  box-shadow: var(--shadow-md);
  min-height: 220px;
}

.search-meta {
  display: flex;
  align-items: center;
  gap: 12px;
  min-height: 24px;
  margin-bottom: 14px;
  color: var(--text-muted);
  font-size: 13px;
}

.search-meta strong {
  color: var(--brand);
}

.degraded {
  color: #e6a23c;
}

.correction {
  margin: 0 0 14px;
  padding: 10px 14px;
  border-radius: var(--radius-sm);
  background: var(--brand-soft);
  color: var(--text-muted);
  font-size: 13px;
}

.correction button {
  border: none;
  background: none;
  color: var(--brand);
  cursor: pointer;
  font-size: inherit;
  font-weight: 600;
  padding: 0;
}

.result-list {
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.result-card {
  display: flex;
  gap: 16px;
  padding: 16px;
  background: var(--surface);
  border: 1px solid var(--line);
  border-radius: var(--radius-md);
  cursor: pointer;
  transition:
    box-shadow 0.2s ease,
    transform 0.2s ease,
    border-color 0.2s ease;
}

.result-card:hover {
  border-color: var(--brand-line);
  box-shadow: var(--shadow-sm);
  transform: translateY(-2px);
}

.cover {
  width: 150px;
  height: 94px;
  border-radius: 10px;
  overflow: hidden;
  flex-shrink: 0;
  background: #f2f4f8;
}

.cover img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.content {
  min-width: 0;
  flex: 1;
}

.title-row {
  display: flex;
  align-items: center;
  gap: 8px;
}

.type-tag {
  flex-shrink: 0;
  font-size: 12px;
  color: var(--brand);
  background: var(--brand-soft);
  border-radius: 6px;
  padding: 2px 8px;
  font-weight: 500;
}

.title-row h2 {
  margin: 0;
  font-size: 17px;
  line-height: 1.4;
  color: var(--text-strong);
}

.summary {
  margin: 8px 0;
  color: var(--text-muted);
  font-size: 13px;
  line-height: 1.65;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.extra {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 8px 12px;
  color: var(--text-faint);
  font-size: 12px;
}

.extra-tag {
  padding: 1px 8px;
  border-radius: 6px;
  background: #f1f5f9;
  color: #475569;
}

.extra .price {
  color: var(--brand);
  font-weight: 600;
  font-size: 13px;
}

:deep(.hl) {
  color: var(--brand);
  font-style: normal;
  font-weight: 600;
}

.pagination {
  margin-top: 24px;
}
</style>
