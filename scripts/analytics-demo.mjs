// 埋点与用户画像演示脚本：
// 1) 学员登录并上报一批行为事件
// 2) 查看 Redis 实时特征接口
// 3) 验证 eventId 幂等
// 4) 管理员触发聚合，查看画像快照
//
// 运行前确保后端 8080、Redis 6380 已启动。
// 用法：node scripts/analytics-demo.mjs

import { createRequire } from 'node:module'

const require = createRequire(import.meta.url)
const { apiLogin } = require('../frontend/scripts/lib/auth-helper.cjs')

const BASE = process.env.API_BASE || 'http://localhost:8080/api/v1'

async function api(method, path, body, token) {
  const response = await fetch(BASE + path, {
    method,
    headers: {
      ...(body ? { 'Content-Type': 'application/json' } : {}),
      ...(token ? { Authorization: `Bearer ${token}` } : {}),
    },
    body: body ? JSON.stringify(body) : undefined,
  })
  const text = await response.text()
  let json
  try {
    json = JSON.parse(text)
  } catch {
    throw new Error(`${method} ${path} -> HTTP ${response.status}: ${text.slice(0, 300)}`)
  }
  if (!response.ok || json.code !== 0) {
    throw new Error(`${method} ${path} -> HTTP ${response.status}: ${JSON.stringify(json)}`)
  }
  return json.data
}

function section(title) {
  console.log(`\n${'='.repeat(72)}\n${title}\n${'='.repeat(72)}`)
}

function printJson(label, value) {
  console.log(`\n${label}:`)
  console.log(JSON.stringify(value, null, 2))
}

const suffix = Date.now()

// 模拟学员：收藏 3 门课、分享 1 次、点赞 1 次、停留 1 小时，覆盖 3 个科目
const events = [
  { eventId: `demo-view-politics-${suffix}`, type: 'VIEW', targetType: 'COURSE', targetId: 1, page: '/courses/1', subject: '政治' },
  { eventId: `demo-click-politics-${suffix}`, type: 'CLICK', targetType: 'COURSE', targetId: 1, page: '/courses/1', subject: '政治', metadata: { label: 'course-card' } },
  { eventId: `demo-fav-politics-${suffix}`, type: 'FAVORITE', targetType: 'COURSE', targetId: 1, page: '/courses/1', subject: '政治', metadata: { action: 'add' } },
  { eventId: `demo-fav-english-${suffix}`, type: 'FAVORITE', targetType: 'COURSE', targetId: 2, page: '/courses/2', subject: '英语一', metadata: { action: 'add' } },
  { eventId: `demo-fav-math-${suffix}`, type: 'FAVORITE', targetType: 'COURSE', targetId: 3, page: '/courses/3', subject: '数学一', metadata: { action: 'add' } },
  { eventId: `demo-share-politics-${suffix}`, type: 'SHARE', targetType: 'COURSE', targetId: 1, page: '/courses/1', subject: '政治', metadata: { channel: 'clipboard' } },
  { eventId: `demo-like-politics-${suffix}`, type: 'LIKE', targetType: 'COURSE', targetId: 1, page: '/courses/1', subject: '政治' },
  { eventId: `demo-view-english-${suffix}`, type: 'VIEW', targetType: 'COURSE', targetId: 2, page: '/courses/2', subject: '英语一' },
  { eventId: `demo-click-math-${suffix}`, type: 'CLICK', targetType: 'COURSE', targetId: 3, page: '/courses/3', subject: '数学一', metadata: { label: 'course-card' } },
  { eventId: `demo-dwell-politics-${suffix}`, type: 'DWELL', targetType: 'COURSE', targetId: 1, page: '/courses/1', subject: '政治', durationMs: 3_600_000 },
]

async function main() {
  section('1. 登录学员并上报埋点')
  const student = await apiLogin('student', 'Student@123')
  const studentId = student.me.user.id
  const studentToken = student.accessToken
  console.log('学员登录成功，userId =', studentId)

  const tracked = await api('POST', '/track/events', { events, anonymousId: 'analytics-demo' }, studentToken)
  console.log('上报结果:', tracked)
  console.log('事件类型:', events.map((event) => event.type).join(' / '))

  section('2. 实时特征（Redis，无需等待定时任务）')
  const features = await api('GET', '/profile/me/features', null, studentToken)
  printJson('RealtimeFeature', {
    counts: features.counts,
    dwellSeconds: features.dwellSeconds,
    activeDays: features.activeDays,
    activeScore: features.activeScore,
    topSubjects: features.topSubjects,
    topTargets: features.topTargets,
  })

  section('3. 验证 eventId 幂等（重复上报同一条事件）')
  const duplicate = await api('POST', '/track/events', { events: [events[0]], anonymousId: 'analytics-demo' }, studentToken)
  console.log('重复 eventId 的 accepted =', duplicate.accepted, '（应为 0）')

  section('4. 管理员触发画像聚合')
  const admin = await apiLogin('admin', 'Admin@123')
  await api('POST', '/admin/profiles/aggregate', null, admin.accessToken)
  const detail = await api('GET', `/admin/profiles/${studentId}`, null, admin.accessToken)
  printJson('UserProfile', {
    userId: detail.profile.userId,
    account: detail.profile.account,
    eventCount: detail.profile.eventCount,
    clickCount: detail.profile.clickCount,
    likeCount: detail.profile.likeCount,
    favoriteCount: detail.profile.favoriteCount,
    shareCount: detail.profile.shareCount,
    viewCount: detail.profile.viewCount,
    dwellSeconds: detail.profile.dwellSeconds,
    activeDays: detail.profile.activeDays,
    preferredSubjects: detail.profile.preferredSubjects,
    interestTags: detail.profile.interestTags,
    activeScore: detail.profile.activeScore,
  })
  printJson('画像详情中的实时特征', {
    counts: detail.realtime.counts,
    activeScore: detail.realtime.activeScore,
    topSubjects: detail.realtime.topSubjects,
  })

  section('演示完成')
  console.log('后台画像页: http://localhost:5173/admin/profiles')
  console.log('管理员账号: admin / Admin@123')
  console.log('学员账号:   student / Student@123')
  console.log('可对比：admin 是“浏览型”画像，student 本次是“收藏党/互动活跃/深度学习”画像。')
}

main().catch((error) => {
  console.error('\n演示失败:', error)
  process.exit(1)
})
