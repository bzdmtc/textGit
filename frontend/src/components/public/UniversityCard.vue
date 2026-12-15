<script setup lang="ts">
import type { University } from '@/types'

defineProps<{ university: University }>()
</script>

<template>
  <router-link
    :to="`/universities/${university.id}`"
    class="university-card"
    data-track-click="university-card"
    data-track-type="UNIVERSITY"
    :data-track-id="university.id"
  >
    <div class="card-top">
      <div class="logo">
        <img v-if="university.logoUrl" :src="university.logoUrl" :alt="university.name" />
        <span v-else>{{ university.name.slice(0, 1) }}</span>
      </div>
      <div class="card-title">
        <div class="title-row">
          <h3>{{ university.name }}</h3>
          <span v-if="university.featured" class="featured-tag">精选</span>
        </div>
        <p>{{ university.city && university.city !== university.province ? `${university.province} · ${university.city}` : university.province }}</p>
      </div>
      <span class="major-count"><strong>{{ university.majorCount }}</strong> 个专业</span>
    </div>

    <div class="tags">
      <span v-if="university.level" class="badge" :class="university.level === '985' ? 'badge-danger' : 'badge-warn'">
        {{ university.level }}
      </span>
      <span v-if="university.type" class="badge badge-info">{{ university.type }}</span>
    </div>

    <p class="intro">{{ university.introduction || '暂无院校简介' }}</p>

    <div class="card-footer">
      <span>查看专业与分数线</span>
      <span class="arrow">→</span>
    </div>
  </router-link>
</template>

<style scoped>
.university-card {
  display: flex;
  flex-direction: column;
  gap: 12px;
  height: 100%;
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

.university-card:hover {
  transform: translateY(-4px);
  border-color: var(--brand-line);
  box-shadow: var(--shadow-md);
}

.card-top {
  display: flex;
  align-items: center;
  gap: 12px;
}

.logo {
  width: 48px;
  height: 48px;
  border-radius: 13px;
  background: linear-gradient(135deg, var(--brand), var(--accent));
  color: #fff;
  font-size: 21px;
  font-weight: 700;
  display: flex;
  align-items: center;
  justify-content: center;
  overflow: hidden;
  flex-shrink: 0;
  box-shadow: 0 6px 14px rgba(230, 0, 18, 0.18);
}

.logo img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.card-title {
  min-width: 0;
  flex: 1;
}

.title-row {
  display: flex;
  align-items: center;
  gap: 8px;
}

.card-title h3 {
  margin: 0;
  font-size: 17px;
  font-weight: 600;
  color: var(--text-strong);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.featured-tag {
  flex-shrink: 0;
  padding: 1px 7px;
  border-radius: 999px;
  font-size: 11px;
  color: var(--brand);
  background: var(--brand-soft);
  border: 1px solid var(--brand-line);
}

.card-title p {
  margin: 4px 0 0;
  color: var(--text-muted);
  font-size: 12px;
}

.major-count {
  flex-shrink: 0;
  color: var(--text-faint);
  font-size: 12px;
}

.major-count strong {
  color: var(--brand);
  font-size: 15px;
  font-variant-numeric: tabular-nums;
}

.tags {
  display: flex;
  align-items: center;
  gap: 8px;
}

.badge {
  padding: 2px 9px;
  border-radius: 6px;
  font-size: 12px;
  font-weight: 500;
}

.badge-danger {
  color: var(--brand);
  background: var(--brand-soft);
}

.badge-warn {
  color: #b45309;
  background: #fff7ed;
}

.badge-info {
  color: #475569;
  background: #f1f5f9;
}

.intro {
  margin: 0;
  color: var(--text-muted);
  font-size: 13px;
  line-height: 1.7;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
  min-height: 44px;
}

.card-footer {
  margin-top: auto;
  padding-top: 12px;
  border-top: 1px dashed var(--line);
  display: flex;
  align-items: center;
  justify-content: space-between;
  color: var(--brand);
  font-size: 13px;
  font-weight: 600;
}

.arrow {
  transition: transform 0.18s ease;
}

.university-card:hover .arrow {
  transform: translateX(4px);
}
</style>
