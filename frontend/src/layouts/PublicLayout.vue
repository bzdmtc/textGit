<script setup lang="ts">
import { computed, defineAsyncComponent, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { Search } from '@element-plus/icons-vue'
import { useAuthStore } from '@/stores/auth'
import { searchApi, type SuggestItem } from '@/api/search'
const ChatWidget = defineAsyncComponent(() => import('@/components/chat/ChatWidget.vue'))

const route = useRoute()
const router = useRouter()
const store = useAuthStore()

// 顶部全局搜索框：与搜索结果页保持同步
const keyword = ref(typeof route.query.q === 'string' ? route.query.q : '')

watch(
  () => route.query.q,
  (value) => {
    keyword.value = typeof value === 'string' ? value : ''
  },
)

async function fetchSuggestions(query: string, callback: (items: Array<{ value: string }>) => void) {
  if (!query.trim()) {
    callback([])
    return
  }
  try {
    const response = await searchApi.suggest({ q: query.trim(), size: 6 })
    callback((response.data.data as SuggestItem[]).map((item) => ({ value: item.text })))
  } catch {
    callback([])
  }
}

function submitSearch() {
  const q = keyword.value.trim()
  if (!q) return
  router.push({ path: '/search', query: { q } })
}

function handleSelect(item: { value: string }) {
  keyword.value = item.value
  submitSearch()
}

const hasAdminMenu = computed(() => store.menus.some((menu) => menu.path.startsWith('/admin')))

const navs = [
  { path: '/', label: '首页' },
  { path: '/courses', label: '课程中心' },
  { path: '/universities', label: '院校库' },
  { path: '/practice', label: '题库' },
  { path: '/seckill', label: '秒杀专区' },
  { path: '/articles', label: '考研资讯' },
  { path: '/materials', label: '资料下载' },
]

function isActive(path: string) {
  return path === '/' ? route.path === '/' : route.path.startsWith(path)
}

async function logout() {
  await store.logout()
  await router.replace('/')
}
</script>

<template>
  <div class="public-shell">
    <header class="public-header">
      <div class="header-inner">
        <router-link to="/" class="public-brand">
          <span class="brand-mark">智</span>
          <span>
            <strong>智学考研</strong>
            <small>SMART LEARNING</small>
          </span>
        </router-link>
        <nav class="public-nav">
          <router-link
            v-for="nav in navs"
            :key="nav.path"
            :to="nav.path"
            :class="{ active: isActive(nav.path) }"
          >
            {{ nav.label }}
          </router-link>
        </nav>
        <div class="header-search">
          <el-autocomplete
            v-model="keyword"
            :fetch-suggestions="fetchSuggestions"
            :debounce="250"
            :trigger-on-focus="false"
            placeholder="搜索感兴趣的课程、院校"
            clearable
            value-key="value"
            @select="handleSelect"
            @keyup.enter="submitSearch"
          >
            <template #prefix>
              <el-icon class="search-trigger" title="搜索" @click="submitSearch"><Search /></el-icon>
            </template>
          </el-autocomplete>
        </div>
        <div class="header-actions">
          <template v-if="store.isLoggedIn">
            <router-link to="/user?tab=orders" class="admin-link">我的中心</router-link>
            <router-link
              v-if="hasAdminMenu"
              :to="store.adminHomePath"
              class="admin-link"
            >后台管理</router-link>
            <el-button text @click="logout">退出</el-button>
          </template>
          <template v-else>
            <router-link to="/login" class="login-link">登录 / 注册</router-link>
          </template>
        </div>
      </div>
    </header>

    <main class="public-main">
      <router-view />
    </main>

    <footer class="public-footer">
      <div class="footer-inner">
        <div class="footer-brand">
          <strong>智学考研</strong>
          <p>课程 · 题库 · 院校 · 资料，一站式考研备考平台</p>
        </div>
        <div class="footer-col">
          <h4>学习服务</h4>
          <nav class="footer-links">
            <router-link to="/courses">课程中心</router-link>
            <router-link to="/practice">题库练习</router-link>
            <router-link to="/wrong-book">错题本</router-link>
            <router-link to="/seckill">秒杀专区</router-link>
          </nav>
        </div>
        <div class="footer-col">
          <h4>择校与资讯</h4>
          <nav class="footer-links">
            <router-link to="/universities">院校库</router-link>
            <router-link to="/articles">考研资讯</router-link>
            <router-link to="/materials">资料下载</router-link>
            <router-link to="/search">站内搜索</router-link>
          </nav>
        </div>
        <div class="footer-meta">
          <span>Spring Boot 4.2 · Vue 3</span>
          <span>© 2026 智学考研 · 陪你走到上岸</span>
        </div>
      </div>
    </footer>

    <ChatWidget />
  </div>
</template>

<style scoped>
.public-shell {
  min-height: 100%;
  display: flex;
  flex-direction: column;
  background: var(--bg-page);
}

.public-header {
  position: sticky;
  top: 0;
  z-index: 20;
  background: rgba(255, 255, 255, 0.92);
  backdrop-filter: saturate(180%) blur(14px);
  border-bottom: 1px solid var(--line);
}

.header-inner {
  max-width: 1180px;
  margin: 0 auto;
  height: 68px;
  padding: 0 24px;
  display: flex;
  align-items: center;
  gap: 18px;
}

.public-brand {
  display: flex;
  align-items: center;
  gap: 10px;
  color: var(--text-strong);
}

.brand-mark {
  width: 38px;
  height: 38px;
  border-radius: 11px;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #fff;
  font-size: 19px;
  font-weight: 700;
  background: linear-gradient(135deg, var(--brand), var(--accent));
  box-shadow: 0 6px 14px rgba(230, 0, 18, 0.22);
}

.public-brand strong {
  display: block;
  font-size: 18px;
  font-weight: 700;
  line-height: 1.25;
  letter-spacing: 1px;
}

.public-brand small {
  display: block;
  font-size: 9.5px;
  line-height: 1.3;
  color: var(--text-faint);
  letter-spacing: 2.2px;
}

.public-nav {
  display: flex;
  gap: 2px;
  flex: 1;
}

.public-nav a {
  padding: 8px 11px;
  border-radius: 8px;
  color: #4b5563;
  font-size: 14px;
  white-space: nowrap;
  transition:
    color 0.18s ease,
    background-color 0.18s ease;
}

.public-nav a:hover {
  color: var(--brand);
  background: var(--brand-soft);
}

.public-nav a.active {
  color: var(--brand);
  background: var(--brand-soft);
  font-weight: 600;
}

.header-search {
  flex: 0 1 240px;
  min-width: 150px;
}

.header-search :deep(.el-input__wrapper) {
  border-radius: 999px;
  background: #f3f4f6;
  box-shadow: none;
  padding: 1px 14px;
  transition:
    background-color 0.18s ease,
    box-shadow 0.18s ease;
}

.header-search :deep(.el-input__wrapper:hover) {
  background: #eef0f3;
}

.header-search :deep(.el-input__wrapper.is-focus) {
  background: #fff;
  box-shadow: 0 0 0 1px var(--brand) inset;
}

.header-search :deep(.el-input__inner) {
  font-size: 13px;
}

.header-search :deep(.el-input__prefix) {
  color: var(--text-faint);
}

.header-search :deep(.search-trigger) {
  cursor: pointer;
  transition: color 0.18s ease;
}

.header-search :deep(.search-trigger:hover) {
  color: var(--brand);
}

.header-actions {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-shrink: 0;
}

.admin-link {
  padding: 6px 12px;
  border-radius: 8px;
  color: var(--brand);
  font-weight: 600;
  font-size: 13px;
  transition: background-color 0.18s ease;
}

.admin-link:hover {
  background: var(--brand-soft);
}

.login-link {
  padding: 8px 18px;
  border-radius: 999px;
  background: var(--brand);
  color: #fff;
  font-size: 13px;
  font-weight: 600;
  box-shadow: 0 6px 14px rgba(230, 0, 18, 0.18);
  transition: background-color 0.18s ease;
}

.login-link:hover {
  background: var(--brand-hover);
}

.header-actions :deep(.el-button.is-text) {
  color: var(--text-muted);
  font-size: 13px;
}

.header-actions :deep(.el-button.is-text:hover) {
  color: var(--brand);
  background: var(--brand-soft);
}

.public-main {
  flex: 1;
  width: 100%;
}

.public-footer {
  margin-top: 56px;
  color: #cbd5e1;
  background: #0f172a;
  border-top: 3px solid var(--brand);
}

.footer-inner {
  max-width: 1180px;
  margin: 0 auto;
  padding: 38px 24px;
  display: grid;
  grid-template-columns: 1.5fr 1fr 1fr 1.2fr;
  align-items: flex-start;
  gap: 32px;
}

.footer-brand strong {
  color: #fff;
  font-size: 18px;
  letter-spacing: 0.5px;
}

.footer-brand p {
  margin: 8px 0 0;
  font-size: 13px;
  color: #94a3b8;
  line-height: 1.7;
}

.footer-col h4 {
  margin: 2px 0 12px;
  font-size: 13px;
  font-weight: 600;
  color: #e2e8f0;
  letter-spacing: 0.5px;
}

.footer-links {
  display: flex;
  flex-direction: column;
  gap: 9px;
  font-size: 13px;
}

.footer-links a {
  color: #94a3b8;
  transition: color 0.18s ease;
}

.footer-links a:hover {
  color: #fff;
}

.footer-meta {
  display: flex;
  flex-direction: column;
  gap: 6px;
  padding-top: 2px;
  font-size: 12px;
  color: #7b8aa3;
  text-align: right;
}

@media (max-width: 1400px) {
  .header-search {
    flex-basis: 200px;
  }

  .public-nav a {
    padding: 8px 9px;
  }
}

@media (max-width: 1240px) {
  .header-inner {
    gap: 12px;
  }

  .header-search {
    flex-basis: 165px;
    min-width: 130px;
  }

  .public-nav a {
    padding: 8px 8px;
  }
}
</style>
