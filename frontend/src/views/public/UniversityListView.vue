<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { Search } from '@element-plus/icons-vue'
import { publicUniversityApi } from '@/api/university'
import type { University, UniversityOptions } from '@/types'
import PageHero from '@/components/public/PageHero.vue'
import FilterPanel from '@/components/public/FilterPanel.vue'
import UniversityCard from '@/components/public/UniversityCard.vue'

const universities = ref<University[]>([])
const options = ref<UniversityOptions>({ provinces: [], levels: [], types: [] })
const total = ref(0)
const loading = ref(false)

const filters = reactive({
  keyword: '',
  province: '',
  level: '',
  type: '',
  page: 1,
  size: 12,
})

async function load() {
  loading.value = true
  try {
    const response = await publicUniversityApi.page({
      keyword: filters.keyword || undefined,
      province: filters.province || undefined,
      level: filters.level || undefined,
      type: filters.type || undefined,
      page: filters.page,
      size: filters.size,
    })
    universities.value = response.data.data.items
    total.value = response.data.data.total
  } finally {
    loading.value = false
  }
}

async function loadOptions() {
  const response = await publicUniversityApi.options()
  options.value = response.data.data
}

function search() {
  filters.page = 1
  load()
}

function reset() {
  filters.keyword = ''
  filters.province = ''
  filters.level = ''
  filters.type = ''
  filters.page = 1
  load()
}

onMounted(() => {
  loadOptions()
  load()
})
</script>

<template>
  <div class="university-list-page">
    <PageHero
      tag="院校库 · UNIVERSITIES"
      title="择校有据，心中有数"
      subtitle="按地区、层次与类型筛选院校，查看专业目录、历年复试分数线与报录比。"
    >
      <template #stats>
        <div class="hero-stats">
          <div class="hero-stat">
            <strong>{{ total }}</strong>
            <span>所收录院校</span>
          </div>
          <div class="hero-stat">
            <strong>{{ options.provinces.length }}</strong>
            <span>个覆盖地区</span>
          </div>
          <div class="hero-stat">
            <strong>{{ options.levels.length }}</strong>
            <span>个院校层次</span>
          </div>
        </div>
      </template>
    </PageHero>

    <div class="page-shell">
      <FilterPanel>
        <div class="filter-row">
          <span class="filter-label">地区</span>
          <el-select v-model="filters.province" placeholder="全部省份" clearable style="width: 150px" @change="search">
            <el-option v-for="province in options.provinces" :key="province" :label="province" :value="province" />
          </el-select>
          <span class="filter-label">层次</span>
          <el-select v-model="filters.level" placeholder="全部层次" clearable style="width: 130px" @change="search">
            <el-option v-for="level in options.levels" :key="level" :label="level" :value="level" />
          </el-select>
          <span class="filter-label">类型</span>
          <el-select v-model="filters.type" placeholder="全部类型" clearable style="width: 130px" @change="search">
            <el-option v-for="type in options.types" :key="type" :label="type" :value="type" />
          </el-select>
        </div>
        <div class="filter-row">
          <span class="filter-label">搜索</span>
          <el-input
            v-model="filters.keyword"
            placeholder="输入院校名称，如：北京大学"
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
        <span>共找到 <strong>{{ total }}</strong> 所院校</span>
        <span v-if="filters.province || filters.level || filters.type || filters.keyword" class="active-filter">
          当前筛选：{{ [filters.province, filters.level, filters.type, filters.keyword].filter(Boolean).join(' · ') }}
        </span>
      </div>

      <div v-loading="loading" class="university-grid">
        <UniversityCard v-for="university in universities" :key="university.id" :university="university" />
      </div>

      <el-empty v-if="!loading && universities.length === 0" description="暂无符合条件的院校">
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
.university-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 18px;
  min-height: 220px;
}

.active-filter {
  color: var(--text-muted);
}

@media (max-width: 1000px) {
  .university-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}
</style>
