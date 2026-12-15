<script setup lang="ts">
import { onMounted, reactive, ref, watch } from 'vue'
import { useRoute } from 'vue-router'
import { Search } from '@element-plus/icons-vue'
import { publicApi } from '@/api/public'
import type { Course } from '@/types'
import CourseCard from '@/components/CourseCard.vue'
import PageHero from '@/components/public/PageHero.vue'
import FilterPanel from '@/components/public/FilterPanel.vue'

const route = useRoute()
const courses = ref<Course[]>([])
const total = ref(0)
const loading = ref(false)

function queryText(value: unknown) {
  return typeof value === 'string' ? value : ''
}

const filters = reactive({
  keyword: queryText(route.query.keyword),
  subject: queryText(route.query.subject),
  stage: queryText(route.query.stage),
  page: 1,
  size: 12,
})

const subjects = ['政治', '英语一', '英语二', '数学一', '数学二', '数学三', '计算机408', '管理类联考', '法硕', '教育学', '心理学', '专业课']
const stages = ['基础', '强化', '冲刺', '全程', '复试']

async function load() {
  loading.value = true
  try {
    const response = await publicApi.courses({ ...filters })
    courses.value = response.data.data.items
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
  filters.keyword = ''
  filters.subject = ''
  filters.stage = ''
  filters.page = 1
  load()
}

watch(
  () => [route.query.keyword, route.query.subject, route.query.stage],
  ([keyword, subject, stage]) => {
    filters.keyword = queryText(keyword)
    filters.subject = queryText(subject)
    filters.stage = queryText(stage)
    filters.page = 1
    load()
  },
)

onMounted(load)
</script>

<template>
  <div class="course-list-page">
    <PageHero
      tag="课程中心 · COURSES"
      title="找到适合你的备考课程"
      subtitle="覆盖公共课与热门专业课，按科目、阶段筛选，搭配章节练习与阶段测评。"
    >
      <template #stats>
        <div class="hero-stats">
          <div class="hero-stat">
            <strong>{{ total }}</strong>
            <span>门在售课程</span>
          </div>
          <div class="hero-stat">
            <strong>{{ subjects.length }}</strong>
            <span>个科目方向</span>
          </div>
          <div class="hero-stat">
            <strong>{{ stages.length }}</strong>
            <span>个备考阶段</span>
          </div>
        </div>
      </template>
    </PageHero>

    <div class="page-shell">
      <FilterPanel>
        <div class="filter-row">
          <span class="filter-label">科目</span>
          <el-radio-group v-model="filters.subject" @change="search">
            <el-radio-button value="">全部</el-radio-button>
            <el-radio-button v-for="subject in subjects" :key="subject" :value="subject">
              {{ subject }}
            </el-radio-button>
          </el-radio-group>
        </div>
        <div class="filter-row">
          <span class="filter-label">阶段</span>
          <el-radio-group v-model="filters.stage" @change="search">
            <el-radio-button value="">全部</el-radio-button>
            <el-radio-button v-for="stage in stages" :key="stage" :value="stage">
              {{ stage }}
            </el-radio-button>
          </el-radio-group>
        </div>
        <div class="filter-row">
          <span class="filter-label">搜索</span>
          <el-input
            v-model="filters.keyword"
            placeholder="输入课程名称或关键词"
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
        <span>共找到 <strong>{{ total }}</strong> 门课程</span>
        <span v-if="filters.subject || filters.stage || filters.keyword" class="active-filter">
          当前筛选：{{ [filters.subject, filters.stage, filters.keyword].filter(Boolean).join(' · ') }}
        </span>
      </div>

      <div v-loading="loading" class="course-grid">
        <CourseCard v-for="course in courses" :key="course.id" :course="course" />
      </div>
      <el-empty v-if="!loading && courses.length === 0" description="暂无符合条件的课程">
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
.course-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 18px;
  min-height: 200px;
}

.active-filter {
  color: var(--text-muted);
}

@media (max-width: 1000px) {
  .course-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}
</style>
