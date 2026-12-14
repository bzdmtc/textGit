<script setup lang="ts">
import { ref } from 'vue'
import { searchApi, type DeepPageResult } from '@/api/search'

// 默认位置取 1000 万条演示数据的中部，确保 from+size 必然超过 10000 窗口限制
const afterId = ref(4100000)
const size = ref(10)
// 默认带全文关键词：模拟“全文检索命中后，再取 410 万后的 10 条”
const keyword = ref('考研')
const loading = ref(false)
const runs = ref<DeepPageResult[]>([])

const modes = [
  { value: 'range', label: 'range（范围定位）' },
  { value: 'search_after', label: 'search_after（游标）' },
  { value: 'from', label: 'from + size（传统翻页）' },
]

function labelOf(mode: string) {
  return modes.find((item) => item.value === mode)?.label ?? mode
}

// 后端在查询异常时不会抛 HTTP 错误，而是把原因写进 note
function isFailed(run: DeepPageResult) {
  return run.note.startsWith('查询失败')
}

function setAfterId(value: number) {
  afterId.value = value
}

async function runAll() {
  loading.value = true
  runs.value = []
  try {
    // 顺序执行，避免三种查询互相争抢 ES 资源影响耗时对比
    for (const mode of modes) {
      const response = await searchApi.deepPage({
        afterId: afterId.value,
        size: size.value,
        mode: mode.value,
        q: keyword.value.trim(),
      })
      runs.value.push(response.data.data)
    }
  } finally {
    loading.value = false
  }
}
</script>

<template>
  <div class="deep-page">
    <section class="hero">
      <router-link to="/search" class="back">← 返回搜索</router-link>
      <h1>深分页实验</h1>
      <p><code>sl_demo_page_v1</code> · 1000 万条演示数据 · 全文检索 + 深分页</p>

      <div class="controls">
        <label>
          <span>全文关键词 q</span>
          <el-input
            v-model="keyword"
            clearable
            placeholder="留空只看 id 游标对比"
            style="width: 220px"
          />
        </label>
        <label>
          <span>起始位置 afterId</span>
          <el-input-number v-model="afterId" :min="0" :step="100000" controls-position="right" />
        </label>
        <label>
          <span>每页条数</span>
          <el-input-number v-model="size" :min="1" :max="100" controls-position="right" />
        </label>
        <el-button type="primary" size="large" :loading="loading" @click="runAll">
          运行三种模式对比
        </el-button>
      </div>

      <div class="presets">
        <span>快捷位置：</span>
        <button @click="setAfterId(5000)">浅页 5000</button>
        <button @click="setAfterId(4100000)">中部 410 万</button>
        <button @click="setAfterId(9990000)">近末尾 999 万</button>
      </div>
    </section>

    <div v-if="runs.length" class="compare">
      <article
        v-for="run in runs"
        :key="run.mode"
        class="mode-card"
        :class="{ failed: isFailed(run) }"
      >
        <header class="mode-head">
          <span class="mode-name">{{ labelOf(run.mode) }}</span>
          <el-tag :type="isFailed(run) ? 'danger' : 'success'" size="small" effect="light">
            {{ isFailed(run) ? '失败' : '成功' }}
          </el-tag>
        </header>

        <div class="metrics">
          <div class="took">
            <strong>{{ run.tookMs }}</strong><span>ms</span>
          </div>
          <div class="count">{{ run.items.length }} 条</div>
        </div>

        <p class="note">
          {{ run.keyword ? `全文关键词：${run.keyword} · ` : '未指定关键词（match_all）· ' }}{{ run.note }}
        </p>

        <ol v-if="run.items.length" class="items">
          <li v-for="item in run.items.slice(0, 5)" :key="item.id">
            <span class="id">#{{ item.id }}</span>
            <span class="title">{{ item.title }}</span>
          </li>
        </ol>
      </article>
    </div>

    <el-empty
      v-else
      :description="loading ? '查询中…' : '设置参数后点击「运行三种模式对比」'"
    />
  </div>
</template>

<style scoped>
.deep-page {
  max-width: 1080px;
  margin: 0 auto;
  padding: 32px 24px 48px;
}

.back {
  display: inline-block;
  margin-bottom: 12px;
  color: var(--text-secondary);
  font-size: 13px;
}

.back:hover {
  color: var(--brand);
}

.hero {
  text-align: center;
}

.hero h1 {
  margin: 0 0 8px;
  font-size: 30px;
}

.hero p {
  margin: 0 auto 22px;
  max-width: 720px;
  color: var(--text-secondary);
  line-height: 1.7;
}

.hero code {
  padding: 1px 5px;
  border-radius: 4px;
  background: var(--bg-muted, #f2f4f8);
  font-size: 12px;
}

.controls {
  display: flex;
  flex-wrap: wrap;
  gap: 14px;
  align-items: flex-end;
  justify-content: center;
}

.controls label {
  display: flex;
  flex-direction: column;
  gap: 6px;
  align-items: flex-start;
  color: var(--text-secondary);
  font-size: 13px;
}

.presets {
  margin-top: 14px;
  color: var(--text-secondary);
  font-size: 13px;
}

.presets button {
  margin-left: 6px;
  padding: 4px 12px;
  border: 1px solid var(--border-color);
  border-radius: 999px;
  background: var(--bg-card);
  color: var(--text-secondary);
  font-size: 12px;
  cursor: pointer;
}

.presets button:hover {
  border-color: var(--brand);
  color: var(--brand);
}

.compare {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 16px;
  margin-top: 28px;
}

.mode-card {
  display: flex;
  flex-direction: column;
  gap: 12px;
  padding: 18px;
  border: 1px solid var(--border-color);
  border-radius: 12px;
  background: var(--bg-card);
}

.mode-card.failed {
  border-color: #f3c9c9;
  background: #fffafa;
}

.mode-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
}

.mode-name {
  font-weight: 600;
}

.metrics {
  display: flex;
  align-items: baseline;
  gap: 12px;
}

.took strong {
  font-size: 30px;
  line-height: 1;
  color: var(--brand);
}

.mode-card.failed .took strong {
  color: #d9534f;
}

.took span {
  margin-left: 2px;
  color: var(--text-secondary);
  font-size: 13px;
}

.count {
  color: var(--text-secondary);
  font-size: 13px;
}

.note {
  margin: 0;
  max-height: 168px;
  overflow-y: auto;
  color: var(--text-secondary);
  font-size: 13px;
  line-height: 1.6;
  word-break: break-word;
}

.items {
  margin: 0;
  padding-left: 0;
  list-style: none;
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.items li {
  display: flex;
  gap: 8px;
  font-size: 13px;
  line-height: 1.5;
}

.items .id {
  flex-shrink: 0;
  color: var(--brand);
  font-variant-numeric: tabular-nums;
}

.items .title {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

@media (max-width: 900px) {
  .compare {
    grid-template-columns: 1fr;
  }

  .controls {
    flex-direction: column;
    align-items: stretch;
  }

  .controls label {
    align-items: stretch;
  }
}
</style>
