<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { analyticsApi } from '@/api/analytics'
import { formatDateTime } from '@/utils/format'
import type { AnalyticsProfile, AnalyticsProfileDetail } from '@/types'

const profiles = ref<AnalyticsProfile[]>([])
const total = ref(0)
const loading = ref(false)
const filters = reactive({
  keyword: '',
  page: 1,
  size: 15,
})

const drawer = ref(false)
const detailLoading = ref(false)
const detail = ref<AnalyticsProfileDetail | null>(null)
const aggregating = ref(false)

// 加载画像列表
async function load() {
  loading.value = true
  try {
    const response = await analyticsApi.profiles({
      keyword: filters.keyword || undefined,
      page: filters.page,
      size: filters.size,
    })
    profiles.value = response.data.data.items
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
  search()
}

// 立即聚合一次，并刷新列表（演示/联调用）
async function aggregateNow() {
  aggregating.value = true
  try {
    await analyticsApi.aggregate()
    ElMessage.success('画像已重新聚合')
    await load()
  } finally {
    aggregating.value = false
  }
}

// 打开详情抽屉，加载画像快照 + Redis 实时特征
async function openDetail(row: AnalyticsProfile) {
  drawer.value = true
  detail.value = null
  detailLoading.value = true
  try {
    const response = await analyticsApi.profile(row.userId)
    detail.value = response.data.data
  } finally {
    detailLoading.value = false
  }
}

function displayName(row?: AnalyticsProfile | null) {
  if (!row) return '-'
  return row.nickname || row.realname || row.account || `用户 #${row.userId}`
}

// 秒转小时/分钟，方便阅读
function formatDwell(seconds?: number | null) {
  const value = Number(seconds || 0)
  if (value <= 0) return '0 分钟'
  const hours = Math.floor(value / 3600)
  const minutes = Math.round((value % 3600) / 60)
  return hours > 0 ? `${hours} 小时 ${minutes} 分钟` : `${minutes} 分钟`
}

// 从实时特征中取某类事件次数
function countOf(type: string) {
  return detail.value?.realtime.counts[type] ?? 0
}

// 按活跃分显示不同颜色
function scoreType(score: number) {
  if (score >= 50) return 'danger'
  if (score >= 20) return 'warning'
  return 'info'
}

onMounted(load)
</script>

<template>
  <div>
    <div class="page-header">
      <div>
        <div class="page-title">用户画像</div>
        <div class="muted">
          基于点击、浏览、收藏、分享、停留时长等埋点计算；列表为定时聚合快照，详情包含 Redis 实时特征
        </div>
      </div>
    </div>

    <div class="page-card">
      <div class="toolbar">
        <el-input
          v-model="filters.keyword"
          placeholder="账号 / 姓名 / 昵称"
          clearable
          style="width: 240px"
          @keyup.enter="search"
          @clear="search"
        />
        <el-button type="primary" @click="search">查询</el-button>
        <el-button @click="reset">重置</el-button>
        <el-button type="success" :loading="aggregating" @click="aggregateNow">立即聚合</el-button>
      </div>

      <el-table v-loading="loading" :data="profiles" stripe>
        <el-table-column label="用户" min-width="170">
          <template #default="{ row }">
            <div>{{ displayName(row) }}</div>
            <div class="muted">{{ row.account || `#${row.userId}` }}</div>
          </template>
        </el-table-column>
        <el-table-column label="行为" width="150">
          <template #default="{ row }">
            <div>总计 {{ row.eventCount }}</div>
            <div class="muted">点击 {{ row.clickCount }} · 浏览 {{ row.viewCount }}</div>
          </template>
        </el-table-column>
        <el-table-column label="互动" width="160">
          <template #default="{ row }">
            <div>收藏 {{ row.favoriteCount }} · 点赞 {{ row.likeCount }}</div>
            <div class="muted">分享 {{ row.shareCount }}</div>
          </template>
        </el-table-column>
        <el-table-column label="停留时长" width="130">
          <template #default="{ row }">{{ formatDwell(row.dwellSeconds) }}</template>
        </el-table-column>
        <el-table-column prop="activeDays" label="活跃天数" width="100" />
        <el-table-column label="偏好科目" min-width="160">
          <template #default="{ row }">
            <el-tag v-for="subject in row.preferredSubjects" :key="subject" size="small" effect="plain" class="tag-gap">
              {{ subject }}
            </el-tag>
            <span v-if="!row.preferredSubjects?.length" class="muted">-</span>
          </template>
        </el-table-column>
        <el-table-column label="活跃分" width="100">
          <template #default="{ row }">
            <el-tag :type="scoreType(row.activeScore)" effect="plain">{{ row.activeScore }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="最后活跃" width="170">
          <template #default="{ row }">{{ formatDateTime(row.lastActiveAt) }}</template>
        </el-table-column>
        <el-table-column label="操作" width="90" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openDetail(row)">详情</el-button>
          </template>
        </el-table-column>
      </el-table>

      <div class="pagination-row">
        <el-pagination
          v-model:current-page="filters.page"
          v-model:page-size="filters.size"
          :total="total"
          :page-sizes="[10, 15, 30, 50]"
          layout="total, sizes, prev, pager, next"
          @current-change="load"
          @size-change="search"
        />
      </div>
    </div>

    <el-drawer v-model="drawer" size="56%" :title="detail ? `${displayName(detail.profile)} · 用户画像` : '用户画像'">
      <div v-loading="detailLoading">
        <template v-if="detail">
          <el-descriptions :column="3" border>
            <el-descriptions-item label="用户 ID">{{ detail.profile.userId }}</el-descriptions-item>
            <el-descriptions-item label="账号">{{ detail.profile.account || '-' }}</el-descriptions-item>
            <el-descriptions-item label="活跃分">
              <el-tag :type="scoreType(detail.profile.activeScore)" effect="plain">
                {{ detail.profile.activeScore }}
              </el-tag>
            </el-descriptions-item>
            <el-descriptions-item label="行为总计">{{ detail.profile.eventCount }}</el-descriptions-item>
            <el-descriptions-item label="活跃天数">{{ detail.profile.activeDays }}</el-descriptions-item>
            <el-descriptions-item label="停留时长">{{ formatDwell(detail.profile.dwellSeconds) }}</el-descriptions-item>
            <el-descriptions-item label="最后活跃">{{ formatDateTime(detail.profile.lastActiveAt) }}</el-descriptions-item>
            <el-descriptions-item label="聚合时间" :span="2">{{ formatDateTime(detail.profile.computedAt) }}</el-descriptions-item>
          </el-descriptions>

          <div class="section-title">画像标签</div>
          <div class="tag-list">
            <el-tag v-for="tag in detail.profile.interestTags" :key="tag" effect="plain">{{ tag }}</el-tag>
            <span v-if="!detail.profile.interestTags?.length" class="muted">暂无标签，继续积累行为后生成</span>
          </div>

          <div class="section-title">内容偏好</div>
          <el-table :data="detail.profile.targetAffinity" size="small" stripe>
            <el-table-column prop="targetType" label="类型" width="140" />
            <el-table-column prop="targetId" label="目标 ID" width="120" />
            <el-table-column prop="score" label="累计权重" />
          </el-table>

          <div class="section-title">
            实时特征（近 {{ detail.realtime.windowDays }} 天）
            <span class="muted">直接读 Redis，无需等待定时任务</span>
          </div>
          <el-descriptions :column="3" border>
            <el-descriptions-item label="点击">{{ countOf('CLICK') }}</el-descriptions-item>
            <el-descriptions-item label="浏览">{{ countOf('VIEW') }}</el-descriptions-item>
            <el-descriptions-item label="点赞">{{ countOf('LIKE') }}</el-descriptions-item>
            <el-descriptions-item label="收藏">{{ countOf('FAVORITE') }}</el-descriptions-item>
            <el-descriptions-item label="分享">{{ countOf('SHARE') }}</el-descriptions-item>
            <el-descriptions-item label="活跃天数">{{ detail.realtime.activeDays }}</el-descriptions-item>
            <el-descriptions-item label="窗口停留">{{ formatDwell(detail.realtime.dwellSeconds) }}</el-descriptions-item>
            <el-descriptions-item label="窗口活跃分">{{ detail.realtime.activeScore }}</el-descriptions-item>
            <el-descriptions-item label="最后活跃">{{ formatDateTime(detail.realtime.lastActiveAt) }}</el-descriptions-item>
          </el-descriptions>

          <div class="section-title">实时偏好</div>
          <div class="tag-list">
            <el-tag v-for="subject in detail.realtime.topSubjects" :key="subject" type="success" effect="plain">
              {{ subject }}
            </el-tag>
            <span v-if="!detail.realtime.topSubjects?.length" class="muted">窗口内暂无科目偏好</span>
          </div>
          <el-table :data="detail.realtime.topTargets" size="small" stripe>
            <el-table-column prop="targetType" label="类型" width="140" />
            <el-table-column prop="targetId" label="目标 ID" width="120" />
            <el-table-column prop="score" label="实时权重" />
          </el-table>
        </template>
      </div>
    </el-drawer>
  </div>
</template>

<style scoped>
.tag-gap {
  margin-right: 6px;
  margin-bottom: 4px;
}

.section-title {
  display: flex;
  align-items: center;
  gap: 10px;
  margin: 22px 0 12px;
  font-size: 14px;
  font-weight: 600;
  color: var(--text-strong);
}

.tag-list {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  min-height: 24px;
}
</style>
