<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { Search } from '@element-plus/icons-vue'
import { publicApi } from '@/api/public'
import type { Article, ArticleCategory } from '@/types'
import PageHero from '@/components/public/PageHero.vue'
import FilterPanel from '@/components/public/FilterPanel.vue'
import ArticleCard from '@/components/public/ArticleCard.vue'

const articles = ref<Article[]>([])
const categories = ref<ArticleCategory[]>([])
const total = ref(0)
const loading = ref(false)
const filters = reactive({ categoryId: undefined as number | undefined, keyword: '', page: 1, size: 9 })

async function load() {
  loading.value = true
  try {
    const response = await publicApi.articles({ ...filters })
    articles.value = response.data.data.items
    total.value = response.data.data.total
  } finally {
    loading.value = false
  }
}

function search() {
  filters.page = 1
  load()
}

function reset() {
  filters.categoryId = undefined
  filters.keyword = ''
  filters.page = 1
  load()
}

onMounted(async () => {
  const categoryResponse = await publicApi.articleCategories()
  categories.value = categoryResponse.data.data
  await load()
})
</script>

<template>
  <div class="article-list-page">
    <PageHero
      tag="考研资讯 · NEWS"
      title="政策、经验与备考方法"
      subtitle="聚焦考研资讯、复习经验与政策解读，帮你把信息差变成备考优势。"
    >
      <template #stats>
        <div class="hero-stats">
          <div class="hero-stat">
            <strong>{{ total }}</strong>
            <span>篇精选文章</span>
          </div>
          <div class="hero-stat">
            <strong>{{ categories.length }}</strong>
            <span>个内容栏目</span>
          </div>
        </div>
      </template>
    </PageHero>

    <div class="page-shell">
      <FilterPanel>
        <div class="filter-row">
          <span class="filter-label">栏目</span>
          <el-radio-group v-model="filters.categoryId" @change="search">
            <el-radio-button :value="undefined">全部</el-radio-button>
            <el-radio-button v-for="category in categories" :key="category.id" :value="category.id">
              {{ category.name }}
            </el-radio-button>
          </el-radio-group>
        </div>
        <div class="filter-row">
          <span class="filter-label">搜索</span>
          <el-input
            v-model="filters.keyword"
            placeholder="输入文章标题或关键词"
            clearable
            style="width: 280px"
            :prefix-icon="Search"
            @keyup.enter="search"
            @clear="search"
          />
          <div class="filter-actions">
            <el-button type="primary" :icon="Search" @click="search">搜索</el-button>
            <el-button @click="reset">重置</el-button>
          </div>
        </div>
      </FilterPanel>

      <div class="result-summary">
        <span>共找到 <strong>{{ total }}</strong> 篇文章</span>
        <span v-if="filters.keyword" class="active-filter">关键词：{{ filters.keyword }}</span>
      </div>

      <div v-loading="loading" class="article-grid">
        <ArticleCard v-for="article in articles" :key="article.id" :article="article" />
      </div>
      <el-empty v-if="!loading && articles.length === 0" description="暂无符合条件的文章">
        <el-button type="primary" @click="reset">清空筛选条件</el-button>
      </el-empty>

      <div v-if="total > filters.size" class="pagination">
        <el-pagination
          v-model:current-page="filters.page"
          :page-size="filters.size"
          :total="total"
          layout="prev, pager, next"
          @current-change="load"
        />
      </div>
    </div>
  </div>
</template>

<style scoped>
.article-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 18px;
  min-height: 160px;
}

.active-filter {
  color: var(--text-muted);
}

@media (max-width: 1000px) {
  .article-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}
</style>
