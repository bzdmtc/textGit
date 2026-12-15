<script setup lang="ts">
import type { Article } from '@/types'
import { formatDate } from '@/utils/format'

defineProps<{ article: Article }>()
</script>

<template>
  <router-link
    :to="`/articles/${article.id}`"
    class="article-card"
    data-track-click="article-card"
    data-track-type="ARTICLE"
    :data-track-id="article.id"
  >
    <div
      class="cover"
      :style="article.coverUrl ? { backgroundImage: `url(${article.coverUrl})` } : undefined"
    >
      <span class="category">{{ article.categoryName || '考研资讯' }}</span>
    </div>
    <div class="body">
      <h3>{{ article.title }}</h3>
      <p class="summary">{{ article.summary || '点击查看全文' }}</p>
      <div class="meta">
        <span class="author">{{ article.author || '智学考研' }}</span>
        <span class="dot">·</span>
        <span>{{ formatDate(article.publishedAt) }}</span>
        <span class="views">{{ article.viewCount }} 阅读</span>
      </div>
    </div>
  </router-link>
</template>

<style scoped>
.article-card {
  display: flex;
  flex-direction: column;
  height: 100%;
  background: var(--surface);
  border-radius: var(--radius-lg);
  overflow: hidden;
  border: 1px solid var(--line);
  box-shadow: var(--shadow-xs);
  transition:
    transform 0.2s ease,
    box-shadow 0.2s ease,
    border-color 0.2s ease;
}

.article-card:hover {
  transform: translateY(-4px);
  border-color: var(--brand-line);
  box-shadow: var(--shadow-md);
}

.cover {
  position: relative;
  height: 152px;
  background: linear-gradient(135deg, var(--brand), var(--accent));
  background-size: cover;
  background-position: center;
  overflow: hidden;
  transition: transform 0.4s ease;
}

.cover::after {
  content: "";
  position: absolute;
  inset: 0;
  background: linear-gradient(180deg, rgba(15, 23, 42, 0.18), transparent 45%, rgba(15, 23, 42, 0.12));
}

.article-card:hover .cover {
  transform: scale(1.04);
}

.category {
  position: absolute;
  z-index: 1;
  left: 12px;
  top: 12px;
  padding: 3px 10px;
  border-radius: 999px;
  font-size: 12px;
  font-weight: 500;
  color: #fff;
  background: rgba(17, 24, 39, 0.42);
  backdrop-filter: blur(6px);
}

.body {
  display: flex;
  flex-direction: column;
  flex: 1;
  padding: 16px 18px 18px;
}

h3 {
  margin: 0 0 8px;
  min-height: 46px;
  font-size: 16px;
  font-weight: 600;
  line-height: 1.45;
  color: var(--text-strong);
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.summary {
  margin: 0 0 14px;
  color: var(--text-muted);
  font-size: 13px;
  line-height: 1.65;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
  min-height: 42px;
}

.meta {
  display: flex;
  align-items: center;
  gap: 6px;
  margin-top: auto;
  padding-top: 12px;
  border-top: 1px dashed var(--line);
  color: var(--text-faint);
  font-size: 12px;
}

.author {
  color: var(--text-muted);
  font-weight: 500;
}

.views {
  margin-left: auto;
  white-space: nowrap;
}
</style>
