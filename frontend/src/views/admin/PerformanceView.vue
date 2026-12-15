<script setup lang="ts">
import { computed } from 'vue'
import { performanceReport, type PerfPage } from '@/data/performanceReport'

const metricLabels: Record<keyof PerfPage['baseline'], string> = {
  performance: 'Performance 分数',
  fcp: 'FCP 首次内容绘制',
  lcp: 'LCP 最大内容绘制',
  tbt: 'TBT 总阻塞时间',
  cls: 'CLS 布局偏移',
}

function formatMetric(key: keyof PerfPage['baseline'], value: number) {
  if (key === 'performance') return `${value}`
  if (key === 'cls') return value.toFixed(3)
  return value >= 1000 ? `${(value / 1000).toFixed(1)}s` : `${Math.round(value)}ms`
}

function deltaText(page: PerfPage, key: keyof PerfPage['baseline']) {
  const before = page.baseline[key]
  const after = page.after[key]
  const diff = after - before
  if (key === 'performance') {
    if (diff > 0) return `+${diff}`
    if (diff < 0) return `${diff}`
    return '持平'
  }
  if (key === 'cls') {
    if (diff < 0) return `↓ ${Math.abs(diff).toFixed(3)}`
    if (diff > 0) return `↑ ${diff.toFixed(3)}`
    return '持平'
  }
  if (diff < 0) return `↓ ${Math.abs(Math.round(diff))}ms`
  if (diff > 0) return `↑ ${Math.round(diff)}ms`
  return '持平'
}

function deltaClass(page: PerfPage, key: keyof PerfPage['baseline']) {
  const diff = page.after[key] - page.baseline[key]
  if (key === 'performance') return diff > 0 ? 'good' : diff < 0 ? 'bad' : 'flat'
  return diff < 0 ? 'good' : diff > 0 ? 'bad' : 'flat'
}

const comparisonRows = computed(() =>
  performanceReport.pages.flatMap((page) =>
    (Object.keys(metricLabels) as (keyof PerfPage['baseline'])[]).map((key) => ({
      page: page.name,
      metric: metricLabels[key],
      before: formatMetric(key, page.baseline[key]),
      after: formatMetric(key, page.after[key]),
      delta: deltaText(page, key),
      deltaClass: deltaClass(page, key),
    })),
  ),
)
</script>

<template>
  <div class="perf-page">
    <div class="page-header">
      <div>
        <div class="page-title">页面性能看板</div>
        <div class="muted">
          Lighthouse 实测结果，对比主页与课程中心优化前后的核心指标
        </div>
      </div>
      <el-tag type="success" effect="light">{{ performanceReport.tool }}</el-tag>
    </div>

    <el-row :gutter="16" class="score-row">
      <el-col v-for="page in performanceReport.pages" :key="page.path" :span="12">
        <div class="page-card score-card">
          <div class="score-head">
            <div>
              <div class="score-title">{{ page.name }}</div>
              <div class="muted">{{ page.path }}</div>
            </div>
            <el-tag :type="page.after.performance >= page.baseline.performance ? 'success' : 'warning'" effect="plain">
              {{ page.after.performance >= page.baseline.performance ? '已优化' : '需继续优化' }}
            </el-tag>
          </div>
          <div class="score-body">
            <div class="gauge">
              <el-progress
                type="dashboard"
                :percentage="page.after.performance"
                :width="132"
                :stroke-width="12"
                color="#e60012"
              />
              <span>优化后</span>
            </div>
            <div class="score-list">
              <div class="score-item">
                <span>优化前分数</span>
                <strong>{{ page.baseline.performance }}</strong>
              </div>
              <div class="score-item">
                <span>优化后分数</span>
                <strong class="good">+{{ page.after.performance - page.baseline.performance }}</strong>
              </div>
              <div class="score-item">
                <span>LCP</span>
                <strong>{{ (page.after.lcp / 1000).toFixed(1) }}s</strong>
              </div>
              <div class="score-item">
                <span>CLS</span>
                <strong :class="page.after.cls === 0 ? 'good' : 'warn'">{{ page.after.cls.toFixed(3) }}</strong>
              </div>
            </div>
          </div>
        </div>
      </el-col>
    </el-row>

    <div class="page-card config-card">
      <div class="card-title">测试配置</div>
      <el-descriptions :column="2" border size="small">
        <el-descriptions-item label="测试工具">{{ performanceReport.tool }}</el-descriptions-item>
        <el-descriptions-item label="浏览器">{{ performanceReport.chrome }}</el-descriptions-item>
        <el-descriptions-item label="测试模式">{{ performanceReport.mode }}</el-descriptions-item>
        <el-descriptions-item label="测试日期">{{ performanceReport.testedAt }}</el-descriptions-item>
        <el-descriptions-item label="测试地址" :span="2">{{ performanceReport.target }}</el-descriptions-item>
      </el-descriptions>
    </div>

    <div class="page-card">
      <div class="card-title">核心指标对比</div>
      <el-table :data="comparisonRows" size="small" stripe>
        <el-table-column prop="page" label="页面" width="100" />
        <el-table-column prop="metric" label="指标" min-width="170" />
        <el-table-column prop="before" label="优化前" width="110" />
        <el-table-column prop="after" label="优化后" width="110" />
        <el-table-column label="变化" width="120">
          <template #default="{ row }">
            <span :class="row.deltaClass">{{ row.delta }}</span>
          </template>
        </el-table-column>
      </el-table>
      <div class="muted table-note">
        Lighthouse 分数会受网络与机器负载影响；本页记录同一台机器、同一生产构建下的同轮对比。
      </div>
    </div>

    <div class="page-card">
      <div class="card-title">做了哪些优化</div>
      <el-timeline>
        <el-timeline-item
          v-for="item in performanceReport.optimizations"
          :key="item.title"
          :timestamp="item.location"
          placement="top"
          type="primary"
        >
          <div class="optimization-title">{{ item.title }}</div>
          <div class="muted">{{ item.detail }}</div>
          <div class="result">{{ item.result }}</div>
        </el-timeline-item>
      </el-timeline>
    </div>

    <div class="page-card">
      <div class="card-title">问题与解决方案</div>
      <el-table :data="performanceReport.issues" size="small">
        <el-table-column prop="issue" label="问题" width="190" />
        <el-table-column prop="cause" label="原因" min-width="260" />
        <el-table-column prop="solution" label="解决方案" min-width="300" />
      </el-table>
    </div>

    <el-alert
      type="info"
      :closable="false"
      show-icon
      title="完整的测试步骤、代码位置和实时聊天全流程见 docs/页面性能优化与实时聊天说明.md"
    />
  </div>
</template>

<style scoped>
.perf-page {
  display: flex;
  flex-direction: column;
  gap: 16px;
}
.page-header {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  gap: 20px;
}
.page-title {
  font-size: 22px;
  font-weight: 700;
  color: #191919;
  margin-bottom: 6px;
}
.muted {
  color: #8a8f99;
  font-size: 13px;
  line-height: 1.7;
}
.page-card {
  background: #fff;
  border: 1px solid #ededed;
  border-radius: 14px;
  padding: 20px;
}
.card-title {
  font-size: 16px;
  font-weight: 600;
  color: #191919;
  margin-bottom: 16px;
}
.score-row {
  margin-bottom: 0;
}
.score-card {
  height: 100%;
}
.score-head {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  margin-bottom: 14px;
}
.score-title {
  font-size: 18px;
  font-weight: 600;
  margin-bottom: 4px;
}
.score-body {
  display: flex;
  align-items: center;
  gap: 26px;
}
.gauge {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 4px;
  color: #8a8f99;
  font-size: 12px;
}
.score-list {
  flex: 1;
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 10px 18px;
}
.score-item {
  display: flex;
  justify-content: space-between;
  gap: 10px;
  border-bottom: 1px dashed #eee;
  padding-bottom: 6px;
  font-size: 13px;
  color: #8a8f99;
}
.score-item strong {
  color: #191919;
}
.config-card {
  padding-bottom: 8px;
}
.good {
  color: #1f9d55;
  font-weight: 600;
}
.bad {
  color: #d64545;
  font-weight: 600;
}
.warn {
  color: #d98b00;
  font-weight: 600;
}
.flat {
  color: #8a8f99;
}
.table-note {
  margin-top: 10px;
  font-size: 12px;
}
.optimization-title {
  font-size: 14px;
  font-weight: 600;
  color: #191919;
  margin-bottom: 4px;
}
.result {
  margin-top: 6px;
  color: #1f9d55;
  font-size: 13px;
}
</style>
