import type { Router } from 'vue-router'
import { ACCESS_TOKEN_KEY, readToken } from '@/api/http'

/**
 * 前端埋点 SDK：把用户行为变成可批量上报、可重试、可幂等的事件。
 *
 * 核心设计：
 * 1. VIEW/DWELL 由路由生命周期自动采集，停留只统计页面可见时间；
 * 2. CLICK 通过 data-track-click 点击委托采集，避免全站点击噪音；
 * 3. FAVORITE/SHARE/LIKE 由业务代码在成功后显式调用；
 * 4. 批量发送 + keepalive + eventId 幂等，保证网络重试不重复计数。
 */
export type TrackEventType = 'CLICK' | 'LIKE' | 'FAVORITE' | 'SHARE' | 'VIEW' | 'DWELL'

export interface TrackContext {
  targetType?: string
  targetId?: number
  subject?: string
}

export interface TrackPayload extends TrackContext {
  type: TrackEventType
  page?: string
  durationMs?: number
  metadata?: Record<string, unknown>
}

interface QueuedEvent extends TrackPayload {
  eventId: string
}

const MAX_BATCH = 20              // 满 20 条立即发送，减少请求次数
const FLUSH_INTERVAL_MS = 2_000   // 未满 20 条时，每 2 秒兜底发送
const ANONYMOUS_KEY = 'smart_learning_anonymous_id'
const SKIP_PATHS = ['/admin', '/login', '/403'] // 排除后台/登录页，避免管理员行为污染学员画像

const queue: QueuedEvent[] = []
let flushTimer: number | null = null
let flushing = false
let installed = false

let pagePath = ''
let pageStartedAt = 0
let pageElapsed = 0
let pageContext: TrackContext = {}

/**
 * 安装全局埋点：
 * - 路由切换自动上报 VIEW，离开页面时上报 DWELL（仅在页面可见时计时）
 * - 携带 data-track-click 的元素自动上报 CLICK
 * - 业务代码可显式调用 track('FAVORITE' | 'SHARE' | 'LIKE' ...)
 */
export function installTracking(router: Router) {
  if (installed) return
  installed = true

  // 初始导航可能已经开始但尚未 resolve：交给 afterEach 上报首屏 VIEW，避免重复计数。
  const initial = router.currentRoute.value
  if (initial.matched.length > 0) {
    startPage(initial.fullPath)
  } else {
    pagePath = initial.fullPath
    pageContext = inferContext(initial.fullPath)
  }
  // 作用：SPA 路由切换时，结束上一页的停留计时并上报新页面的 VIEW
  router.afterEach((to) => {
    endPage()
    startPage(to.fullPath)
  })

  // 作用：切后台时暂停计时并 flush；回前台时恢复计时，避免停留时长虚高
  document.addEventListener('visibilitychange', () => {
    if (document.visibilityState === 'hidden') {
      accumulate()
      void flush(true)
    } else if (!pageStartedAt) {
      pageStartedAt = Date.now()
    }
  })
  // 作用：页面关闭/刷新时上报最后一个 DWELL，并用 keepalive 保证请求发出
  window.addEventListener('pagehide', () => {
    endPage()
    void flush(true)
  })
  window.addEventListener('pageshow', (event) => {
    // 从 bfcache 恢复后重新开始计时
    if (event.persisted && document.visibilityState === 'visible' && shouldTrack(pagePath)) {
      pageStartedAt = Date.now()
    }
  })
  // 作用：点击委托，只采集带 data-track-click 的元素，例如课程卡片
  document.addEventListener(
    'click',
    (event) => {
      const target = event.target as HTMLElement | null
      const element = target?.closest<HTMLElement>('[data-track-click]')
      if (!element) return
      const targetId = Number(element.dataset.trackId)
      track({
        type: 'CLICK',
        targetType: element.dataset.trackType || undefined,
        targetId: Number.isFinite(targetId) && targetId > 0 ? targetId : undefined,
        subject: element.dataset.trackSubject || undefined,
        metadata: { label: element.dataset.trackClick || element.textContent?.trim().slice(0, 50) },
      })
    },
    true,
  )
  // 作用：兜底定时器，避免事件一直留在队列里
  window.setInterval(() => void flush(false), FLUSH_INTERVAL_MS)
}

export function track(payload: TrackPayload) {
  queue.push({
    ...payload,
    page: payload.page ?? pagePath,
    // eventId 在入队时生成；重试复用同一个 ID，后端唯一索引兜底
    eventId: uuid(),
  })
  if (queue.length >= MAX_BATCH) {
    void flush(false)
  } else {
    scheduleFlush()
  }
}

/** 详情页拿到数据后补充科目/目标，当前页尚未发送的 VIEW 会一并补全。 */
export function setTrackContext(context: TrackContext) {
  pageContext = { ...pageContext, ...context }
  for (let i = queue.length - 1; i >= 0; i--) {
    if (queue[i].type === 'VIEW' && queue[i].page === pagePath) {
      queue[i] = { ...queue[i], ...context }
      return
    }
  }
}

function startPage(fullPath: string) {
  pagePath = fullPath
  pageContext = inferContext(fullPath) // 作用：从 /courses/1 推断出 COURSE:1
  pageElapsed = 0
  if (!shouldTrack(fullPath)) {
    pageStartedAt = 0
    return
  }
  // 作用：只在页面可见时开始计时；切后台会暂停
  pageStartedAt = document.visibilityState === 'visible' ? Date.now() : 0
  // 作用：进入页面自动上报 VIEW
  track({
    type: 'VIEW',
    page: fullPath,
    ...pageContext,
    metadata: { title: document.title },
  })
}

function endPage() {
  accumulate()
  if (pageElapsed >= 1_000 && shouldTrack(pagePath)) {
    // 作用：离开页面时上报 DWELL，durationMs 是可见停留毫秒数
    track({
      type: 'DWELL',
      page: pagePath,
      ...pageContext,
      durationMs: pageElapsed,
    })
  }
  pageElapsed = 0
  pageStartedAt = 0
}

function accumulate() {
  if (pageStartedAt) {
    pageElapsed += Date.now() - pageStartedAt
    pageStartedAt = 0
  }
}

function shouldTrack(fullPath: string) {
  const path = fullPath.split('?')[0]
  return !SKIP_PATHS.some((prefix) => path === prefix || path.startsWith(`${prefix}/`))
}

function inferContext(fullPath: string): TrackContext {
  const path = fullPath.split('?')[0]
  const course = path.match(/^\/courses\/(\d+)/)
  if (course) return { targetType: 'COURSE', targetId: Number(course[1]) }
  const university = path.match(/^\/universities\/(\d+)/)
  if (university) return { targetType: 'UNIVERSITY', targetId: Number(university[1]) }
  const article = path.match(/^\/articles\/(\d+)/)
  if (article) return { targetType: 'ARTICLE', targetId: Number(article[1]) }
  return {}
}

function scheduleFlush() {
  if (flushTimer !== null) return
  flushTimer = window.setTimeout(() => {
    flushTimer = null
    void flush(false)
  }, FLUSH_INTERVAL_MS)
}

async function flush(keepalive: boolean) {
  if (flushing || queue.length === 0) return
  flushing = true
  if (flushTimer !== null) {
    window.clearTimeout(flushTimer)
    flushTimer = null
  }

  // 作用：一次最多取 20 条，避免单次请求过大
  const batch = queue.splice(0, MAX_BATCH)
  const headers: Record<string, string> = { 'Content-Type': 'application/json' }
  const token = readToken(ACCESS_TOKEN_KEY)
  if (token) headers.Authorization = `Bearer ${token}` // 带 JWT 时后端归集到当前用户

  try {
    const response = await fetch('/api/v1/track/events', {
      method: 'POST',
      headers,
      body: JSON.stringify({ events: batch, anonymousId: anonymousId() }),
      keepalive, // 页面卸载时仍能发送
    })
    if (!response.ok) {
      queue.unshift(...batch) // 作用：失败回队列，等待下次重试
    }
  } catch {
    if (!keepalive) {
      // 页面卸载时的 keepalive 请求失败不再重试，避免阻塞关闭流程。
      queue.unshift(...batch)
    }
  } finally {
    flushing = false
    if (queue.length > 0) scheduleFlush()
  }
}

function anonymousId() {
  let id = window.localStorage.getItem(ANONYMOUS_KEY)
  if (!id) {
    id = uuid()
    window.localStorage.setItem(ANONYMOUS_KEY, id)
  }
  return id
}

function uuid() {
  if (typeof crypto !== 'undefined' && 'randomUUID' in crypto) {
    return crypto.randomUUID()
  }
  return `${Date.now()}-${Math.random().toString(16).slice(2)}`
}
