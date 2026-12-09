<script setup lang="ts">
import { onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { searchApi, type SearchItem, type SearchResult, type SuggestItem } from '@/api/search'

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
    <section class="search-hero">
      <h1>搜索课程与院校</h1>
      <p>
        支持中文分词、拼音联想与关键词高亮
        <router-link to="/search/deep-page" class="deep-link">深分页实验 →</router-link>
      </p>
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
        <el-button type="primary" size="large" @click="submit">搜索</el-button>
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
    </section>

    <div class="search-meta">
      <span v-if="total > 0">找到 {{ total }} 条结果，耗时 {{ took }}ms</span>
      <span v-else-if="keyword.trim() && !loading">没有找到相关结果</span>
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
          <img :src="item.coverUrl" :alt="item.title" loading="lazy" decoding="async" />
        </div>
        <div class="content">
          <div class="title-row">
            <span class="type-tag">{{ item.type === 'course' ? '课程' : '院校' }}</span>
            <h2 v-html="item.titleHtml"></h2>
          </div>
          <p class="summary" v-html="item.summaryHtml"></p>
          <div class="extra">
            <template v-if="item.type === 'course'">
              <span v-if="item.extra.subject">{{ item.extra.subject }}</span>
              <span v-if="item.extra.stage">{{ item.extra.stage }}</span>
              <span v-if="item.price != null" class="price">{{ money(item.price) }}</span>
              <span v-if="item.extra.rating">评分 {{ item.extra.rating }}</span>
              <span v-if="item.extra.studentCount">{{ item.extra.studentCount }} 人学习</span>
            </template>
            <template v-else>
              <span v-if="item.extra.province">{{ item.extra.province }}</span>
              <span v-if="item.extra.level">{{ item.extra.level }}</span>
              <span v-if="item.extra.schoolType">{{ item.extra.schoolType }}</span>
              <span v-if="item.extra.majorCount != null">{{ item.extra.majorCount }} 个专业</span>
            </template>
          </div>
        </div>
      </article>
    </div>

    <el-empty v-if="!loading && !items.length && keyword.trim()" description="换个关键词试试" />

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
</template>

<style scoped>
.search-page {
  max-width: 980px;
  margin: 0 auto;
  padding: 36px 24px 0;
}

.search-hero {
  text-align: center;
}

.search-hero h1 {
  margin: 0 0 8px;
  font-size: 32px;
}

.search-hero p {
  margin: 0 0 24px;
  color: var(--text-secondary);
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
}

.search-input {
  width: min(560px, 70vw);
}

.search-tabs {
  display: flex;
  justify-content: center;
  gap: 8px;
  margin-top: 18px;
}

.search-tabs button {
  border: 1px solid var(--border-color);
  background: var(--bg-card);
  color: var(--text-secondary);
  border-radius: 999px;
  padding: 6px 18px;
  cursor: pointer;
}

.search-tabs button.active {
  background: var(--brand);
  border-color: var(--brand);
  color: #fff;
}

.semantic-switch {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  margin-left: 12px;
  color: var(--text-secondary);
  font-size: 13px;
  cursor: pointer;
}

.search-meta {
  min-height: 28px;
  margin: 22px 0 6px;
  color: var(--text-secondary);
  font-size: 13px;
}

.degraded {
  color: #e6a23c;
  margin-left: 12px;
}

.correction {
  margin: 8px 0 14px;
  color: var(--text-secondary);
}

.correction button {
  border: none;
  background: none;
  color: var(--brand);
  cursor: pointer;
  font-size: inherit;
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
  padding: 18px;
  background: var(--bg-card);
  border: 1px solid var(--border-color);
  border-radius: 12px;
  cursor: pointer;
  transition: box-shadow 0.2s, transform 0.2s;
}

.result-card:hover {
  box-shadow: 0 8px 24px rgba(0, 0, 0, 0.08);
  transform: translateY(-1px);
}

.cover {
  width: 160px;
  height: 100px;
  border-radius: 8px;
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
  border: 1px solid currentColor;
  border-radius: 4px;
  padding: 1px 6px;
}

.title-row h2 {
  margin: 0;
  font-size: 18px;
  line-height: 1.4;
}

.summary {
  margin: 8px 0;
  color: var(--text-secondary);
  font-size: 14px;
  line-height: 1.6;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.extra {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
  color: var(--text-secondary);
  font-size: 13px;
}

.extra .price {
  color: #f56c6c;
  font-weight: 600;
}

:deep(.hl) {
  color: #f56c6c;
  font-style: normal;
  font-weight: 600;
}

.pagination {
  display: flex;
  justify-content: center;
  margin: 28px 0 40px;
}
</style>
