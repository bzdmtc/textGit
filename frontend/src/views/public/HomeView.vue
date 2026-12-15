<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { Download, Reading, School, VideoPlay } from '@element-plus/icons-vue'
import { publicApi } from '@/api/public'
import { analyticsApi } from '@/api/analytics'
import { useAuthStore } from '@/stores/auth'
import type { HomeData, RecommendedCourseItem } from '@/types'
import CourseCard from '@/components/CourseCard.vue'
import ArticleCard from '@/components/public/ArticleCard.vue'
import UniversityCard from '@/components/public/UniversityCard.vue'
import SectionHeading from '@/components/public/SectionHeading.vue'

const router = useRouter()
const store = useAuthStore()
const data = ref<HomeData>({
  banners: [],
  hotCourses: [],
  teachers: [],
  latestArticles: [],
  universities: [],
})
const loading = ref(false)

const recommendations = ref<RecommendedCourseItem[]>([])
const recommendStrategy = ref('')
const preferredSubjects = ref<string[]>([])
const recommendLoading = ref(false)

const recommendSubtitle = computed(() => {
  if (recommendStrategy.value === 'REALTIME') {
    return '根据你近 7 天的浏览、点击、收藏等实时行为生成'
  }
  if (recommendStrategy.value === 'PROFILE') {
    return '根据你的用户画像生成'
  }
  return '根据热度与评分精选'
})

async function load() {
  loading.value = true
  try {
    const response = await publicApi.home()
    data.value = response.data.data
  } finally {
    loading.value = false
  }
}

async function loadRecommendations() {
  if (!store.isLoggedIn) {
    recommendations.value = []
    return
  }
  recommendLoading.value = true
  try {
    const response = await analyticsApi.recommendations(4)
    const result = response.data.data
    recommendations.value = result.items || []
    recommendStrategy.value = result.strategy
    preferredSubjects.value = result.preferredSubjects || []
  } catch {
    recommendations.value = []
  } finally {
    recommendLoading.value = false
  }
}

function go(url?: string) {
  if (url) router.push(url)
}

const features = [
  { icon: VideoPlay, title: '名师主讲', desc: '阶段清晰 · 讲练结合', path: '/courses' },
  { icon: Reading, title: '智能题库', desc: '章节练习 · 模拟考试', path: '/practice' },
  { icon: School, title: '院校数据', desc: '专业目录 · 复试线', path: '/universities' },
  { icon: Download, title: '资料下载', desc: '公式手册 · 高频词汇', path: '/materials' },
]

const quickSubjects = ['政治', '英语一', '英语二', '数学一', '数学二', '数学三', '计算机408', '管理类联考', '法硕', '教育学', '心理学']

onMounted(() => {
  load()
  loadRecommendations()
})
</script>

<template>
  <div v-loading="loading" class="home-page">
    <section class="hero">
      <el-carousel height="360px" :interval="5000" arrow="hover">
        <el-carousel-item v-for="banner in data.banners" :key="banner.id">
          <div
            class="banner"
            :style="{ backgroundImage: `url(${banner.imageUrl})` }"
            @click="banner.linkUrl && router.push(banner.linkUrl)"
          >
            <div class="banner-content">
              <div class="banner-kicker">智学考研 · 2028 备考季</div>
              <h1>{{ banner.title }}</h1>
              <p>基础、强化、冲刺阶段课程，配套题库与院校数据。</p>
              <div class="banner-actions">
                <el-button type="primary" size="large" round @click.stop="go(banner.linkUrl || '/courses')">
                  查看课程
                </el-button>
                <el-button size="large" round class="banner-ghost" @click.stop="router.push('/practice')">
                  免费试练
                </el-button>
              </div>
            </div>
          </div>
        </el-carousel-item>
        <el-carousel-item v-if="data.banners.length === 0">
          <div class="banner banner-fallback">
            <div class="banner-content">
              <div class="banner-kicker">智学考研 · 2028 备考季</div>
              <h1>一站式考研备考平台</h1>
              <p>课程、题库、院校、资料，陪你走到上岸。</p>
              <div class="banner-actions">
                <el-button type="primary" size="large" round @click.stop="router.push('/courses')">
                  查看课程
                </el-button>
                <el-button size="large" round class="banner-ghost" @click.stop="router.push('/practice')">
                  免费试练
                </el-button>
              </div>
            </div>
          </div>
        </el-carousel-item>
      </el-carousel>
    </section>

    <section class="search-band">
      <div class="quick-card">
        <div class="feature-row">
          <router-link v-for="item in features" :key="item.path" :to="item.path" class="feature-item">
            <span class="feature-icon">
              <el-icon><component :is="item.icon" /></el-icon>
            </span>
            <span class="feature-text">
              <strong>{{ item.title }}</strong>
              <small>{{ item.desc }}</small>
            </span>
          </router-link>
        </div>
      </div>
    </section>

    <section v-if="store.isLoggedIn && (recommendLoading || recommendations.length > 0)" class="section">
      <SectionHeading title="为你推荐" :subtitle="recommendSubtitle">
        <button class="refresh-link" :disabled="recommendLoading" @click="loadRecommendations">
          {{ recommendLoading ? '计算中…' : '刷新推荐' }}
        </button>
        <router-link to="/courses" class="more-link">全部课程 →</router-link>
      </SectionHeading>

      <div v-if="preferredSubjects.length" class="pref-strip">
        <span class="pref-label">实时兴趣</span>
        <router-link
          v-for="subject in preferredSubjects"
          :key="subject"
          :to="{ path: '/courses', query: { subject } }"
          class="pref-chip"
        >
          {{ subject }}
        </router-link>
        <span class="pref-hint">实时特征来自 Redis，刷新页面即可看到最新偏好</span>
      </div>

      <div v-loading="recommendLoading" class="course-grid">
        <CourseCard
          v-for="item in recommendations"
          :key="item.course.id"
          :course="item.course"
          :reason="item.reason"
        />
      </div>
    </section>

    <section class="section">
      <SectionHeading title="热门课程" subtitle="名师主讲，阶段清晰，配套练习">
        <router-link to="/courses" class="more-link">全部课程 →</router-link>
      </SectionHeading>

      <div class="subject-strip">
        <span class="subject-strip-label">按科目选课</span>
        <router-link
          v-for="subject in quickSubjects"
          :key="subject"
          :to="{ path: '/courses', query: { subject } }"
          class="subject-chip"
        >
          {{ subject }}
        </router-link>
      </div>

      <div class="course-grid">
        <CourseCard v-for="course in data.hotCourses" :key="course.id" :course="course" />
      </div>
      <el-empty v-if="!loading && data.hotCourses.length === 0" description="暂无课程" />
    </section>

    <section class="section">
      <SectionHeading title="名师团队" subtitle="多年考研教学经验，讲练结合" />
      <div class="teacher-grid">
        <div v-for="teacher in data.teachers.slice(0, 6)" :key="teacher.id" class="teacher-card">
          <div
            class="teacher-avatar"
            :style="teacher.avatar ? { backgroundImage: `url(${teacher.avatar})` } : undefined"
          ></div>
          <div class="teacher-info">
            <div class="teacher-head">
              <h3>{{ teacher.name }}</h3>
              <span class="teacher-subject">{{ teacher.subject }}</span>
            </div>
            <p class="teacher-title">{{ teacher.title }}</p>
            <p class="teacher-intro">{{ teacher.introduction || '考研辅导经验丰富，注重讲练结合。' }}</p>
          </div>
        </div>
      </div>
      <el-empty v-if="!loading && data.teachers.length === 0" description="暂无讲师" />
    </section>

    <section v-if="data.universities.length > 0" class="section">
      <SectionHeading title="院校推荐" subtitle="专业目录、历年复试线与报录比一站查询">
        <router-link to="/universities" class="more-link">全部院校 →</router-link>
      </SectionHeading>
      <div class="university-grid">
        <UniversityCard v-for="university in data.universities" :key="university.id" :university="university" />
      </div>
    </section>

    <section class="section">
      <SectionHeading title="考研资讯" subtitle="政策、经验与复习方法">
        <router-link to="/articles" class="more-link">更多资讯 →</router-link>
      </SectionHeading>
      <div class="article-grid">
        <ArticleCard v-for="article in data.latestArticles" :key="article.id" :article="article" />
      </div>
      <el-empty v-if="!loading && data.latestArticles.length === 0" description="暂无资讯" />
    </section>

    <section class="section">
      <div class="cta-band">
        <div class="cta-text">
          <span class="cta-kicker">2028 备考季</span>
          <h2>把上岸计划，落到每一天</h2>
          <p>课程、题库、院校数据与备考资料一站式配齐，现在就开始你的备考节奏。</p>
        </div>
        <div class="cta-actions">
          <el-button type="primary" size="large" round @click="router.push('/courses')">浏览全部课程</el-button>
          <el-button size="large" round class="cta-ghost" @click="router.push('/practice')">免费刷题</el-button>
        </div>
      </div>
    </section>
  </div>
</template>

<style scoped>
.hero {
  max-width: 1180px;
  margin: 24px auto 0;
  padding: 0 24px;
}

.banner {
  position: relative;
  height: 100%;
  border-radius: 20px;
  background-size: cover;
  background-position: center;
  display: flex;
  align-items: center;
  cursor: pointer;
  overflow: hidden;
  box-shadow: var(--shadow-sm);
}

.banner::after {
  content: "";
  position: absolute;
  inset: 0;
  background: linear-gradient(90deg, rgba(15, 23, 42, 0.55) 0%, rgba(15, 23, 42, 0.22) 48%, rgba(15, 23, 42, 0) 80%);
  pointer-events: none;
}

.banner-fallback {
  background: linear-gradient(120deg, #7f1220 0%, #c80014 48%, #ef5a1a 100%);
}

.banner-content {
  position: relative;
  z-index: 1;
  padding: 0 64px;
  color: #fff;
  max-width: 620px;
}

.banner-kicker {
  display: inline-block;
  padding: 4px 12px;
  border-radius: 999px;
  background: rgba(255, 255, 255, 0.16);
  border: 1px solid rgba(255, 255, 255, 0.16);
  font-size: 12px;
  letter-spacing: 2px;
  margin-bottom: 14px;
  backdrop-filter: blur(4px);
}

.banner-content h1 {
  font-size: 42px;
  margin: 0 0 12px;
  letter-spacing: 1px;
  text-shadow: 0 2px 12px rgba(0, 0, 0, 0.18);
}

.banner-content p {
  font-size: 16px;
  opacity: 0.92;
  margin: 0 0 24px;
}

.banner-actions {
  display: flex;
  align-items: center;
  gap: 12px;
}

.hero :deep(.el-carousel__indicators--horizontal) {
  bottom: 16px;
}

.hero :deep(.el-carousel__indicator .el-carousel__button) {
  width: 26px;
  height: 3px;
  border-radius: 999px;
  background: rgba(255, 255, 255, 0.5);
  opacity: 1;
  transition:
    width 0.25s ease,
    background-color 0.25s ease;
}

.hero :deep(.el-carousel__indicator.is-active .el-carousel__button) {
  width: 36px;
  background: #fff;
}

.banner-content :deep(.el-button--primary) {
  box-shadow: 0 10px 22px rgba(230, 0, 18, 0.3);
}

.banner-ghost,
.cta-ghost {
  --el-button-bg-color: transparent;
  --el-button-border-color: rgba(255, 255, 255, 0.5);
  --el-button-text-color: #fff;
  --el-button-hover-bg-color: rgba(255, 255, 255, 0.16);
  --el-button-hover-border-color: rgba(255, 255, 255, 0.85);
  --el-button-hover-text-color: #fff;
  --el-button-active-bg-color: rgba(255, 255, 255, 0.22);
  --el-button-active-border-color: #fff;
  backdrop-filter: blur(4px);
}

.search-band {
  max-width: 1180px;
  margin: 24px auto 0;
  padding: 0 24px;
}

.quick-card {
  background: var(--surface);
  border: 1px solid var(--line);
  border-radius: var(--radius-lg);
  box-shadow: var(--shadow-sm);
  overflow: hidden;
}

.feature-row {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  background: linear-gradient(180deg, #fff, #fbfcfe);
}

.feature-item {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 16px 22px;
  border-left: 1px solid var(--line);
  transition: background-color 0.18s ease;
}

.feature-item:first-child {
  border-left: none;
}

.feature-item:hover {
  background: var(--brand-soft);
}

.feature-icon {
  width: 42px;
  height: 42px;
  border-radius: 12px;
  display: flex;
  align-items: center;
  justify-content: center;
  background: linear-gradient(135deg, #fff1f2, #ffe8d9);
  color: var(--brand);
  font-size: 20px;
  flex-shrink: 0;
  transition:
    background-color 0.18s ease,
    color 0.18s ease;
}

.feature-item:hover .feature-icon {
  background: linear-gradient(135deg, var(--brand), var(--accent));
  color: #fff;
}

.feature-text {
  display: flex;
  flex-direction: column;
  line-height: 1.35;
  min-width: 0;
}

.feature-text strong {
  font-size: 14px;
  font-weight: 600;
  color: var(--text-strong);
}

.feature-text small {
  margin-top: 2px;
  font-size: 12px;
  color: var(--text-faint);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.section {
  max-width: 1180px;
  margin: 44px auto 0;
  padding: 0 24px;
}

.more-link {
  padding: 6px 12px;
  border-radius: 999px;
  color: var(--brand);
  font-size: 13px;
  font-weight: 600;
  white-space: nowrap;
  transition: background-color 0.18s ease;
}

.more-link:hover {
  background: var(--brand-soft);
}

.refresh-link {
  padding: 5px 12px;
  border-radius: 999px;
  border: 1px solid var(--brand-line);
  background: var(--surface);
  color: var(--brand);
  font-size: 12px;
  font-weight: 600;
  cursor: pointer;
  transition:
    background-color 0.18s ease,
    opacity 0.18s ease;
}

.refresh-link:hover:not(:disabled) {
  background: var(--brand-soft);
}

.refresh-link:disabled {
  opacity: 0.6;
  cursor: default;
}

.pref-strip {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;
  margin-bottom: 18px;
}

.pref-label {
  color: var(--text-muted);
  font-size: 13px;
  font-weight: 600;
}

.pref-chip {
  padding: 4px 12px;
  border-radius: 999px;
  background: var(--brand-soft);
  border: 1px solid var(--brand-line);
  color: var(--brand);
  font-size: 12px;
  font-weight: 500;
  transition: background-color 0.18s ease;
}

.pref-chip:hover {
  background: #fce6e8;
}

.pref-hint {
  margin-left: 4px;
  color: var(--text-faint);
  font-size: 12px;
}

.subject-strip {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;
  margin-bottom: 18px;
}

.subject-strip-label {
  margin-right: 4px;
  color: var(--text-muted);
  font-size: 13px;
  font-weight: 600;
}

.subject-chip {
  padding: 5px 14px;
  border-radius: 999px;
  background: var(--surface);
  border: 1px solid var(--line);
  color: #475569;
  font-size: 13px;
  transition:
    color 0.18s ease,
    border-color 0.18s ease,
    background-color 0.18s ease;
}

.subject-chip:hover {
  color: var(--brand);
  border-color: var(--brand-line);
  background: var(--brand-soft);
}

.course-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 18px;
}

.teacher-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 18px;
}

.teacher-card {
  display: flex;
  gap: 16px;
  padding: 20px;
  border-radius: var(--radius-lg);
  background: var(--surface);
  border: 1px solid var(--line);
  box-shadow: var(--shadow-xs);
  transition:
    transform 0.2s ease,
    border-color 0.2s ease,
    box-shadow 0.2s ease;
}

.teacher-card:hover {
  transform: translateY(-4px);
  border-color: var(--brand-line);
  box-shadow: var(--shadow-md);
}

.teacher-avatar {
  width: 72px;
  height: 72px;
  border-radius: 50%;
  flex-shrink: 0;
  background: linear-gradient(135deg, var(--brand), var(--accent));
  background-size: cover;
  background-position: center;
  box-shadow: 0 8px 18px rgba(15, 23, 42, 0.12);
}

.teacher-info {
  min-width: 0;
}

.teacher-head {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;
}

.teacher-head h3 {
  margin: 0;
  font-size: 17px;
  color: var(--text-strong);
}

.teacher-subject {
  padding: 2px 9px;
  border-radius: 999px;
  font-size: 12px;
  color: var(--brand);
  background: var(--brand-soft);
}

.teacher-title {
  margin: 4px 0 8px;
  color: var(--text-muted);
  font-size: 13px;
}

.teacher-intro {
  margin: 0;
  color: var(--text-faint);
  font-size: 12px;
  line-height: 1.65;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.university-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 18px;
}

.article-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 18px;
}

.cta-band {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 32px;
  padding: 36px 44px;
  border-radius: 20px;
  color: #fff;
  background:
    radial-gradient(circle at 85% 20%, rgba(255, 255, 255, 0.2), transparent 40%),
    linear-gradient(120deg, #7f1220 0%, #c80014 52%, #ef5a1a 100%);
  box-shadow: var(--shadow-md);
  overflow: hidden;
}

.cta-kicker {
  display: inline-block;
  margin-bottom: 10px;
  padding: 3px 10px;
  border-radius: 999px;
  background: rgba(255, 255, 255, 0.16);
  font-size: 12px;
  letter-spacing: 2px;
}

.cta-text h2 {
  margin: 0 0 8px;
  font-size: 26px;
  letter-spacing: 0.5px;
}

.cta-text p {
  margin: 0;
  color: rgba(255, 255, 255, 0.85);
  font-size: 14px;
}

.cta-actions {
  display: flex;
  gap: 12px;
  flex-shrink: 0;
}

.cta-actions :deep(.el-button--primary) {
  background: #fff;
  border-color: #fff;
  color: var(--brand);
  box-shadow: 0 10px 22px rgba(15, 23, 42, 0.18);
}

.cta-actions :deep(.el-button--primary:hover) {
  background: #fff5f5;
  border-color: #fff5f5;
  color: var(--brand-hover);
}

@media (max-width: 1080px) {
  .course-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }

  .teacher-grid,
  .article-grid,
  .university-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }

  .feature-row {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }

  .feature-item {
    border-top: 1px solid var(--line);
  }

  .feature-item:nth-child(-n + 2) {
    border-top: none;
  }

  .feature-item:nth-child(odd) {
    border-left: none;
  }

  .cta-band {
    flex-direction: column;
    align-items: flex-start;
  }
}
</style>
