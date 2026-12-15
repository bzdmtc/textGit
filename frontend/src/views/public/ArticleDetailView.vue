<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { useRoute } from 'vue-router'
import { publicApi } from '@/api/public'
import type { Article } from '@/types'
import { formatDateTime } from '@/utils/format'
import PageHero from '@/components/public/PageHero.vue'

const route = useRoute()
const article = ref<Article | null>(null)
const related = ref<Article[]>([])
const loading = ref(false)

onMounted(async () => {
  loading.value = true
  try {
    const response = await publicApi.articleDetail(Number(route.params.id))
    article.value = response.data.data
    const current = article.value
    if (current?.categoryId) {
      try {
        const listResponse = await publicApi.articles({ categoryId: current.categoryId, page: 1, size: 6 })
        related.value = listResponse.data.data.items
          .filter((item) => item.id !== current.id)
          .slice(0, 4)
      } catch {
        related.value = []
      }
    }
  } finally {
    loading.value = false
  }
})
</script>

<template>
  <div v-loading="loading" class="article-page">
    <template v-if="article">
      <PageHero
        :tag="article.categoryName || '考研资讯'"
        :title="article.title"
        :subtitle="article.summary || undefined"
        compact
      >
        <div class="article-meta">
          <span class="meta-pill">{{ article.author || '智学考研' }}</span>
          <span v-if="article.publishedAt">{{ formatDateTime(article.publishedAt) }}</span>
          <span>{{ article.viewCount }} 阅读</span>
        </div>
      </PageHero>

      <div class="page-shell">
        <div class="article-layout">
          <article class="article-panel">
            <div class="crumbs">
              <router-link to="/">首页</router-link>
              <span>/</span>
              <router-link to="/articles">考研资讯</router-link>
              <span>/</span>
              <span class="current">{{ article.categoryName || '正文' }}</span>
            </div>
            <div
              v-if="article.coverUrl"
              class="cover"
              :style="{ backgroundImage: `url(${article.coverUrl})` }"
            ></div>
            <div class="content" v-html="article.contentHtml || `<p>${article.summary || ''}</p>`"></div>
            <div class="article-foot">
              <router-link to="/articles" class="back-link">← 返回考研资讯</router-link>
            </div>
          </article>

          <aside class="side">
            <div class="side-card">
              <h3>相关阅读</h3>
              <div v-if="related.length" class="related-list">
                <router-link
                  v-for="item in related"
                  :key="item.id"
                  :to="`/articles/${item.id}`"
                  class="related-item"
                >
                  <span class="related-cat">{{ item.categoryName || '考研资讯' }}</span>
                  <strong>{{ item.title }}</strong>
                  <span class="related-meta">{{ item.viewCount }} 阅读</span>
                </router-link>
              </div>
              <el-empty v-else description="暂无相关文章" :image-size="60" />
            </div>

            <div class="side-card side-cta">
              <strong>边学边练，巩固效率更高</strong>
              <p>配套章节练习与模拟套卷，学完立即检验掌握情况。</p>
              <router-link to="/practice" class="side-cta-link">去题库练一练 →</router-link>
            </div>
          </aside>
        </div>
      </div>
    </template>

    <div v-else-if="!loading" class="page-shell page-shell--flat">
      <el-empty description="文章不存在">
        <el-button type="primary" @click="$router.push('/articles')">返回资讯列表</el-button>
      </el-empty>
    </div>
  </div>
</template>

<style scoped>
.article-page {
  min-height: 70vh;
}

.article-meta {
  display: flex;
  align-items: center;
  gap: 14px;
  margin-top: 16px;
  font-size: 13px;
  color: rgba(255, 255, 255, 0.86);
}

.meta-pill {
  padding: 2px 10px;
  border-radius: 999px;
  background: rgba(255, 255, 255, 0.18);
  border: 1px solid rgba(255, 255, 255, 0.16);
}

.article-layout {
  display: grid;
  grid-template-columns: minmax(0, 1fr) 300px;
  gap: 24px;
  align-items: start;
}

.article-panel {
  background: var(--surface);
  border: 1px solid var(--line);
  border-radius: var(--radius-lg);
  padding: 28px 36px 32px;
  box-shadow: var(--shadow-md);
}

.crumbs {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 12px;
  color: var(--text-faint);
  margin-bottom: 20px;
}

.crumbs a:hover {
  color: var(--brand);
}

.crumbs .current {
  color: var(--text-muted);
}

.cover {
  height: 260px;
  border-radius: var(--radius-md);
  background: linear-gradient(135deg, var(--brand), var(--accent));
  background-size: cover;
  background-position: center;
  margin-bottom: 24px;
}

.content {
  color: #374151;
  line-height: 2;
  font-size: 15px;
}

.content :deep(h2) {
  margin: 26px 0 12px;
  padding-left: 12px;
  border-left: 4px solid var(--brand);
  font-size: 19px;
  line-height: 1.5;
  color: var(--text-strong);
}

.content :deep(p) {
  margin: 0 0 16px;
}

.content :deep(ul),
.content :deep(ol) {
  margin: 0 0 16px;
  padding-left: 22px;
}

.content :deep(li) {
  margin-bottom: 6px;
}

.content :deep(strong) {
  color: var(--text-strong);
}

.article-foot {
  margin-top: 28px;
  padding-top: 18px;
  border-top: 1px dashed var(--line);
}

.back-link {
  color: var(--brand);
  font-size: 13px;
  font-weight: 600;
}

.side {
  display: flex;
  flex-direction: column;
  gap: 18px;
}

.side-card {
  background: var(--surface);
  border: 1px solid var(--line);
  border-radius: var(--radius-lg);
  padding: 18px 20px;
  box-shadow: var(--shadow-xs);
}

.side-card h3 {
  display: flex;
  align-items: center;
  gap: 8px;
  margin: 0 0 14px;
  font-size: 16px;
  color: var(--text-strong);
}

.side-card h3::before {
  content: "";
  width: 4px;
  height: 16px;
  border-radius: 999px;
  background: linear-gradient(180deg, var(--brand), var(--accent));
}

.related-list {
  display: flex;
  flex-direction: column;
}

.related-item {
  display: flex;
  flex-direction: column;
  gap: 6px;
  padding: 12px 0;
  border-top: 1px dashed var(--line);
}

.related-item:first-child {
  border-top: none;
  padding-top: 0;
}

.related-cat {
  align-self: flex-start;
  padding: 1px 8px;
  border-radius: 6px;
  font-size: 11px;
  color: var(--brand);
  background: var(--brand-soft);
}

.related-item strong {
  font-size: 14px;
  font-weight: 600;
  line-height: 1.5;
  color: var(--text-strong);
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
  transition: color 0.18s ease;
}

.related-item:hover strong {
  color: var(--brand);
}

.related-meta {
  font-size: 12px;
  color: var(--text-faint);
}

.side-cta {
  color: #fff;
  background: linear-gradient(135deg, #7f1220, #d90012 60%, #f26a1b);
  border: none;
}

.side-cta strong {
  display: block;
  font-size: 15px;
  margin-bottom: 6px;
}

.side-cta p {
  margin: 0 0 12px;
  font-size: 12px;
  line-height: 1.65;
  color: rgba(255, 255, 255, 0.82);
}

.side-cta-link {
  display: inline-block;
  padding: 5px 12px;
  border-radius: 999px;
  background: rgba(255, 255, 255, 0.18);
  border: 1px solid rgba(255, 255, 255, 0.3);
  font-size: 12px;
  font-weight: 600;
  color: #fff;
}

@media (max-width: 1000px) {
  .article-layout {
    grid-template-columns: 1fr;
  }
}
</style>
