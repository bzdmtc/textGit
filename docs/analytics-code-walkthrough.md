# 埋点与用户画像：代码讲解（带作用标注）

> 本文按「采集 → 上报 → 落库 → 实时特征 → 定时聚合 → 查询展示」的顺序整理核心代码，并标注每段代码的作用，适合答辩时对着讲。
>
> 完整文件路径见每节标题；这里保留关键代码，省略的只是 import、getter/setter 等样板代码。

## 0. 代码地图

| 层次 | 文件 | 作用 |
|---|---|---|
| 数据库 | `db/migration/V24__analytics_schema.sql` | 建 `behavior_event`、`user_profile`、权限点 |
| 实体 | `analytics/entity/BehaviorEvent.java` | 原始事件 ORM |
| 实体 | `analytics/entity/UserProfile.java` | 画像快照 ORM |
| 前端采集 | `frontend/src/utils/track.ts` | 自动/手动埋点、批量上报、幂等 ID |
| 上报入口 | `analytics/controller/TrackController.java` | `POST /api/v1/track/events` |
| 写入服务 | `analytics/service/BehaviorTrackingService.java` | 校验、去重、落库、写 Redis |
| 实时特征 | `analytics/service/RealtimeFeatureService.java` | Redis 实时特征读写、降级 |
| 定时入口 | `analytics/service/ProfileScheduler.java` | `@Scheduled` 薄壳 |
| 聚合服务 | `analytics/service/ProfileAggregationService.java` | 汇总画像、标签、活跃分、清理 |
| 评分 | `analytics/domain/ProfileScoreCalculator.java` | 活跃分纯函数 |
| 查询 | `analytics/service/UserProfileQueryService.java` | 画像分页/详情/我的实时特征 |
| 后台接口 | `analytics/controller/UserProfileAdminController.java` | 画像列表/详情/手动聚合 |
| 后台页面 | `frontend/src/views/admin/UserProfileListView.vue` | 画像列表 + 详情抽屉 |

---

## 1. 数据库

### 1.1 原始事件表 `behavior_event`

文件：`src/main/resources/db/migration/V24__analytics_schema.sql`

```sql
CREATE TABLE behavior_event (
    id              BIGINT IDENTITY(1,1) NOT NULL CONSTRAINT pk_behavior_event PRIMARY KEY,
    event_id        NVARCHAR(64)   NOT NULL,   -- 前端生成，重试幂等
    user_id         BIGINT         NULL,       -- 登录用户；匿名时为空
    anonymous_id    NVARCHAR(64)   NULL,       -- 匿名设备/会话 ID
    event_type      NVARCHAR(16)   NOT NULL,   -- CLICK/LIKE/FAVORITE/SHARE/VIEW/DWELL
    target_type     NVARCHAR(32)   NULL,       -- COURSE/ARTICLE/UNIVERSITY...
    target_id       BIGINT         NULL,       -- 目标主键
    page_path       NVARCHAR(300)  NULL,       -- 来源页面
    subject         NVARCHAR(32)   NULL,       -- 课程科目，用于偏好聚合
    duration_ms     INT            NULL,       -- DWELL 停留毫秒
    metadata        NVARCHAR(MAX)  NULL,       -- 扩展 JSON
    occurred_at     DATETIME2(3)   NOT NULL,   -- 服务端接收时间（UTC）
    created_at      DATETIME2(3)   NOT NULL DEFAULT SYSUTCDATETIME(),
    updated_at      DATETIME2(3)   NOT NULL DEFAULT SYSUTCDATETIME(),
    CONSTRAINT fk_behavior_event_user FOREIGN KEY (user_id) REFERENCES sys_user(id)
);

-- 作用：同一 eventId 只落库一次，网络重试不重复计数
CREATE UNIQUE INDEX ux_behavior_event_event_id ON behavior_event(event_id);

-- 作用：按用户 + 时间聚合画像
CREATE INDEX ix_behavior_event_user_time ON behavior_event(user_id, occurred_at DESC);

-- 作用：按事件类型统计
CREATE INDEX ix_behavior_event_type_time ON behavior_event(event_type, occurred_at);

-- 作用：按时间清理过期明细
CREATE INDEX ix_behavior_event_time ON behavior_event(occurred_at);
```

### 1.2 画像快照表 `user_profile`

```sql
CREATE TABLE user_profile (
    id                  BIGINT IDENTITY(1,1) NOT NULL CONSTRAINT pk_user_profile PRIMARY KEY,
    user_id             BIGINT        NOT NULL,
    event_count         BIGINT        NOT NULL DEFAULT 0,
    click_count         BIGINT        NOT NULL DEFAULT 0,
    like_count          BIGINT        NOT NULL DEFAULT 0,
    favorite_count      BIGINT        NOT NULL DEFAULT 0,
    share_count         BIGINT        NOT NULL DEFAULT 0,
    view_count          BIGINT        NOT NULL DEFAULT 0,
    dwell_seconds       BIGINT        NOT NULL DEFAULT 0,
    active_days         INT           NOT NULL DEFAULT 0,
    preferred_subjects  NVARCHAR(500) NULL,   -- JSON 数组：偏好科目
    interest_tags       NVARCHAR(1000) NULL,  -- JSON 数组：画像标签
    target_affinity     NVARCHAR(MAX) NULL,   -- JSON 数组：内容偏好
    active_score        DECIMAL(8,2)  NOT NULL DEFAULT 0,
    last_active_at      DATETIME2(3)  NULL,
    computed_at         DATETIME2(3)  NULL,
    created_at          DATETIME2(3)  NOT NULL DEFAULT SYSUTCDATETIME(),
    updated_at          DATETIME2(3)  NOT NULL DEFAULT SYSUTCDATETIME(),
    CONSTRAINT uq_user_profile_user UNIQUE (user_id),
    CONSTRAINT fk_user_profile_user FOREIGN KEY (user_id) REFERENCES sys_user(id)
);

-- 作用：后台按活跃分排序
CREATE INDEX ix_user_profile_score ON user_profile(active_score DESC);
```

**答辩要点：**

- 明细表回答“发生了什么”，画像表回答“这个人是什么样”。
- 明细可重算、可审计；画像查询不用扫描明细。
- `event_id` 唯一索引是幂等的最后一道保险。

---

## 2. 实体映射

### 2.1 `BehaviorEvent.java`

文件：`src/main/java/com/example/smart_learning/analytics/entity/BehaviorEvent.java`

```java
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "behavior_event")
public class BehaviorEvent extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "event_id", nullable = false, length = 64)
    private String eventId;          // 前端 UUID，用于幂等

    @Column(name = "user_id")
    private Long userId;             // 登录用户

    @Column(name = "anonymous_id", length = 64)
    private String anonymousId;      // 匿名标识

    @Column(name = "event_type", nullable = false, length = 16)
    private String eventType;        // 事件类型

    @Column(name = "target_type", length = 32)
    private String targetType;       // 目标类型，如 COURSE

    @Column(name = "target_id")
    private Long targetId;           // 目标 ID

    @Column(name = "page_path", length = 300)
    private String pagePath;         // 来源页面

    @Column(length = 32)
    private String subject;          // 科目

    @Column(name = "duration_ms")
    private Integer durationMs;      // 停留时长

    @Column(columnDefinition = "NVARCHAR(MAX)")
    private String metadata;         // 扩展 JSON

    @Column(name = "occurred_at", nullable = false)
    private LocalDateTime occurredAt; // 服务端接收时间
}
```

### 2.2 `UserProfile.java`

文件：`src/main/java/com/example/smart_learning/analytics/entity/UserProfile.java`

```java
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "user_profile")
public class UserProfile extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false, unique = true)
    private Long userId;             // 一个用户一条画像

    @Column(name = "event_count", nullable = false)
    private Long eventCount = 0L;    // 行为总数

    @Column(name = "click_count", nullable = false)
    private Long clickCount = 0L;

    @Column(name = "like_count", nullable = false)
    private Long likeCount = 0L;

    @Column(name = "favorite_count", nullable = false)
    private Long favoriteCount = 0L;

    @Column(name = "share_count", nullable = false)
    private Long shareCount = 0L;

    @Column(name = "view_count", nullable = false)
    private Long viewCount = 0L;

    @Column(name = "dwell_seconds", nullable = false)
    private Long dwellSeconds = 0L;

    @Column(name = "active_days", nullable = false)
    private Integer activeDays = 0;

    @Column(name = "preferred_subjects", length = 500)
    private String preferredSubjects; // 偏好科目 JSON

    @Column(name = "interest_tags", length = 1000)
    private String interestTags;      // 画像标签 JSON

    @Column(name = "target_affinity", columnDefinition = "NVARCHAR(MAX)")
    private String targetAffinity;    // 内容偏好 JSON

    @Column(name = "active_score", nullable = false, precision = 8, scale = 2)
    private BigDecimal activeScore = BigDecimal.ZERO;

    @Column(name = "last_active_at")
    private LocalDateTime lastActiveAt;

    @Column(name = "computed_at")
    private LocalDateTime computedAt;
}
```

---

## 3. 前端采集层

文件：`frontend/src/utils/track.ts`

### 3.1 安装全局埋点

```ts
/**
 * 安装全局埋点：
 * - 路由切换自动上报 VIEW
 * - 离开页面上报 DWELL（只统计页面可见时间）
 * - data-track-click 元素自动上报 CLICK
 * - 业务代码可显式 track('FAVORITE' | 'SHARE' | 'LIKE')
 */
export function installTracking(router: Router) {
  if (installed) return
  installed = true

  // 初始导航可能尚未 resolve：交给 afterEach 上报首屏 VIEW，避免重复
  const initial = router.currentRoute.value
  if (initial.matched.length > 0) {
    startPage(initial.fullPath)
  } else {
    pagePath = initial.fullPath
    pageContext = inferContext(initial.fullPath)
  }
  router.afterEach((to) => {
    endPage()
    startPage(to.fullPath)
  })

  // 切后台：暂停计时并 flush；回前台：恢复计时
  document.addEventListener('visibilitychange', () => {
    if (document.visibilityState === 'hidden') {
      accumulate()
      void flush(true)
    } else if (!pageStartedAt) {
      pageStartedAt = Date.now()
    }
  })

  // 页面关闭/刷新：上报 DWELL，keepalive 发送
  window.addEventListener('pagehide', () => {
    endPage()
    void flush(true)
  })

  // 从 bfcache 恢复后重新计时
  window.addEventListener('pageshow', (event) => {
    if (event.persisted && document.visibilityState === 'visible' && shouldTrack(pagePath)) {
      pageStartedAt = Date.now()
    }
  })

  // 点击委托：只采集带 data-track-click 的元素
  document.addEventListener('click', (event) => {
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
  }, true)

  // 定时 flush，避免事件一直留在队列
  window.setInterval(() => void flush(false), FLUSH_INTERVAL_MS)
}
```

### 3.2 业务事件入队

```ts
export function track(payload: TrackPayload) {
  queue.push({
    ...payload,
    page: payload.page ?? pagePath,
    eventId: uuid(),              // 每条事件生成客户端 UUID
  })
  if (queue.length >= MAX_BATCH) {
    void flush(false)             // 满 20 条立即发送
  } else {
    scheduleFlush()               // 否则 2 秒后发送
  }
}
```

**作用：**

- 业务代码只需要关心“发生了什么”，不用关心网络。
- `eventId` 在入队时生成，后续重试复用，保证幂等。
- 批量减少请求数量。

### 3.3 页面生命周期与停留时长

```ts
function startPage(fullPath: string) {
  pagePath = fullPath
  pageContext = inferContext(fullPath)
  pageElapsed = 0
  if (!shouldTrack(fullPath)) {   // /admin、/login 不采集
    pageStartedAt = 0
    return
  }
  pageStartedAt = document.visibilityState === 'visible' ? Date.now() : 0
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
    track({
      type: 'DWELL',
      page: pagePath,
      ...pageContext,
      durationMs: pageElapsed,     // 停留毫秒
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
```

**作用：**

- `VIEW` 在路由进入时采集。
- `DWELL` 在路由离开/页面关闭时采集。
- 只统计页面可见时间，切后台自动暂停。
- 路由路径匹配 `COURSE/UNIVERSITY/ARTICLE` 时自动带上目标 ID。

### 3.4 批量发送、keepalive 与失败重试

```ts
async function flush(keepalive: boolean) {
  if (flushing || queue.length === 0) return
  flushing = true

  const batch = queue.splice(0, MAX_BATCH)
  const headers: Record<string, string> = { 'Content-Type': 'application/json' }
  const token = readToken(ACCESS_TOKEN_KEY)
  if (token) headers.Authorization = `Bearer ${token}`

  try {
    const response = await fetch('/api/v1/track/events', {
      method: 'POST',
      headers,
      body: JSON.stringify({ events: batch, anonymousId: anonymousId() }),
      keepalive,                  // 页面卸载时仍然发送
    })
    if (!response.ok) {
      queue.unshift(...batch)     // 失败回队列
    }
  } catch {
    if (!keepalive) {
      queue.unshift(...batch)
    }
  } finally {
    flushing = false
    if (queue.length > 0) scheduleFlush()
  }
}
```

**作用：**

- 每 2 秒或每 20 条发送一次。
- 页面卸载使用 `keepalive`。
- 失败事件回到队列，依赖后端 `eventId` 去重。

### 3.5 既有业务代码的接入点

`frontend/src/main.ts`：

```ts
import { installTracking } from './utils/track'

app.use(router)
installTracking(router)
```

`frontend/src/components/CourseCard.vue`：

```html
<router-link
  :to="`/courses/${course.id}`"
  class="course-card"
  data-track-click="course-card"
  data-track-type="COURSE"
  :data-track-id="course.id"
  :data-track-subject="course.subject"
>
```

**作用：** 课程卡片点击自动上报 `CLICK`，并带上课程 ID 和科目。

`frontend/src/views/public/CourseDetailView.vue`：

```ts
// 详情加载后补全当前页上下文
setTrackContext({
  targetType: 'COURSE',
  targetId: Number(route.params.id),
  subject: detail.value.course.subject,
})

// 收藏成功
track({
  type: 'FAVORITE',
  targetType: 'COURSE',
  targetId: Number(route.params.id),
  subject: detail.value?.course.subject,
  metadata: { action: 'add' },
})

// 分享成功
track({
  type: 'SHARE',
  targetType: 'COURSE',
  targetId: course.id,
  subject: course.subject,
  metadata: { channel: nativeShare ? 'native' : 'clipboard' },
})
```

`frontend/src/views/public/LearnView.vue`：

```ts
track({
  type: 'FAVORITE',
  targetType: 'COURSE',
  targetId: courseId.value,
  subject: course.value.subject,
  metadata: { action: 'add', source: 'learn' },
})
```

**作用：** 收藏、分享只在业务成功之后上报，避免“点了但没成功”也被计入兴趣。

---

## 4. 上报接口与落库

### 4.1 Controller

文件：`src/main/java/com/example/smart_learning/analytics/controller/TrackController.java`

```java
@RestController
@RequestMapping("/api/v1/track")
public class TrackController {

    private final BehaviorTrackingService trackingService;

    public TrackController(BehaviorTrackingService trackingService) {
        this.trackingService = trackingService;
    }

    @PostMapping("/events")
    public ApiResponse<TrackResponse> events(@Valid @RequestBody TrackBatchRequest request) {
        return ApiResponse.success(trackingService.track(request));
    }
}
```

**作用：**

- 只做参数接收和响应包装。
- 匿名可访问；是否归集到用户由 Service 从 JWT 中取。

安全放行（`security/SecurityConfig.java`）：

```java
.requestMatchers(
        "/api/v1/auth/login",
        // ...
        "/api/v1/public/**",
        "/api/v1/track/**",      // 埋点上报允许匿名
        // ...
).permitAll()
```

### 4.2 写入服务

文件：`src/main/java/com/example/smart_learning/analytics/service/BehaviorTrackingService.java`

```java
@Service
@Master   // 写主库，避免主从延迟
public class BehaviorTrackingService {

    @Transactional
    public TrackResponse track(TrackBatchRequest request) {
        Long userId = SecurityUtils.currentUserId(); // 从 JWT 取当前用户
        String anonymousId = truncate(request.anonymousId(), 64);
        if (anonymousId == null) {
            anonymousId = "anon-" + UUID.randomUUID();
        }

        LocalDateTime now = LocalDateTime.now(ZoneOffset.UTC);
        List<BehaviorEvent> entities = new ArrayList<>();
        Set<String> batchEventIds = new HashSet<>();

        for (TrackEventRequest item : request.events()) {
            BehaviorEventType type = BehaviorEventType.parse(item.type()); // 校验类型

            String eventId = truncate(item.eventId(), 64);
            if (eventId == null || eventId.isBlank()) {
                eventId = UUID.randomUUID().toString();
            }

            // 批内去重 + 数据库去重
            if (!batchEventIds.add(eventId) || eventRepository.existsByEventId(eventId)) {
                continue;
            }

            BehaviorEvent event = new BehaviorEvent();
            event.setEventId(eventId);
            event.setUserId(userId);
            event.setAnonymousId(anonymousId);
            event.setEventType(type.name());
            event.setTargetType(upper(truncate(item.targetType(), 32)));
            event.setTargetId(item.targetId());
            event.setPagePath(truncate(item.page(), 300));
            event.setSubject(truncate(item.subject(), 32));
            event.setDurationMs(type == BehaviorEventType.DWELL
                    ? Math.max(0, item.durationMs() == null ? 0 : item.durationMs())
                    : null);
            event.setMetadata(serializeMetadata(item.metadata()));
            event.setOccurredAt(now); // 服务端时间，前端无法伪造
            entities.add(event);
        }

        if (!entities.isEmpty()) {
            eventRepository.saveAll(entities);
            realtimeFeatureService.record(userId, entities); // 同步更新 Redis
        }
        return new TrackResponse(entities.size());
    }
}
```

**作用：**

- `@Master`：写主库。
- `@Transactional`：批量落库要么全成功，要么全失败。
- 批内 `HashSet` + `existsByEventId`：两层去重。
- 只对 `DWELL` 保留 `durationMs`，其他事件忽略时长。
- 落库后调用 Redis 实时特征更新。

### 4.3 事件类型枚举

文件：`src/main/java/com/example/smart_learning/analytics/domain/BehaviorEventType.java`

```java
public enum BehaviorEventType {

    CLICK(1.0),
    LIKE(3.0),
    FAVORITE(5.0),
    SHARE(4.0),
    VIEW(0.5),
    DWELL(0.0);

    private final double weight;

    /** 活跃分权重：收藏 > 分享 > 点赞 > 点击 > 浏览 */
    public double weight() {
        return weight;
    }

    public static BehaviorEventType parse(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "事件类型不能为空");
        }
        try {
            return BehaviorEventType.valueOf(raw.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "不支持的事件类型: " + raw);
        }
    }
}
```

**作用：**

- 只允许白名单事件类型，防止脏数据污染画像。
- 权重集中定义，调参只改一处。

---

## 5. Redis 实时特征

文件：`src/main/java/com/example/smart_learning/analytics/service/RealtimeFeatureService.java`

### 5.1 Key 设计

```java
private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("yyyyMMdd");
private static final String DAY_KEY = "analytics:rt:%d:%s";        // 每日行为计数
private static final String INTEREST_KEY = "analytics:interest:%d"; // 科目/内容偏好
private static final String LAST_KEY = "analytics:last:%d";         // 最后活跃
private static final String DWELL_MS_FIELD = "DWELL_MS";
private static final String SUBJECT_PREFIX = "SUBJECT:";
private static final String TARGET_PREFIX = "TARGET:";

private static final Duration DAY_TTL = Duration.ofDays(32);
private static final Duration INTEREST_TTL = Duration.ofDays(60);
```

### 5.2 写入实时特征

```java
public void record(Long userId, List<BehaviorEvent> events) {
    if (userId == null || events == null || events.isEmpty()) {
        return; // 匿名事件不写实时特征
    }
    try {
        LocalDateTime lastActive = null;
        for (BehaviorEvent event : events) {
            // 1) 每日计数 Hash：field=事件类型，value=次数
            String dayKey = DAY_KEY.formatted(userId, event.getOccurredAt().format(DAY));
            redis.opsForHash().increment(dayKey, event.getEventType(), 1);

            // 2) 停留时长单独累计
            if ("DWELL".equals(event.getEventType()) && event.getDurationMs() != null) {
                redis.opsForHash().increment(dayKey, DWELL_MS_FIELD, event.getDurationMs());
            }
            redis.expire(dayKey, DAY_TTL);

            // 3) 科目/内容偏好 ZSet，权重按事件类型
            String interestKey = INTEREST_KEY.formatted(userId);
            double weight = interestWeight(event.getEventType());
            boolean touchedInterest = false;
            if (event.getSubject() != null && !event.getSubject().isBlank()) {
                redis.opsForZSet().incrementScore(interestKey,
                        SUBJECT_PREFIX + event.getSubject(), weight);
                touchedInterest = true;
            }
            if (event.getTargetType() != null && event.getTargetId() != null) {
                redis.opsForZSet().incrementScore(interestKey,
                        TARGET_PREFIX + event.getTargetType() + ":" + event.getTargetId(), weight);
                touchedInterest = true;
            }
            if (touchedInterest) {
                redis.expire(interestKey, INTEREST_TTL);
            }

            // 4) 最后活跃时间
            if (lastActive == null || event.getOccurredAt().isAfter(lastActive)) {
                lastActive = event.getOccurredAt();
            }
        }
        if (lastActive != null) {
            redis.opsForValue().set(LAST_KEY.formatted(userId), lastActive.toString(), INTEREST_TTL);
        }
    } catch (RuntimeException ex) {
        // 关键：Redis 故障只告警，不阻断埋点落库
        log.warn("Realtime feature update skipped for user {}: {}", userId, ex.getMessage());
    }
}
```

### 5.3 读取实时特征

```java
public RealtimeFeatureDto snapshot(Long userId, int windowDays) {
    int days = Math.max(1, Math.min(windowDays, 30));
    Map<String, Long> counts = new LinkedHashMap<>();
    for (BehaviorEventType type : BehaviorEventType.values()) {
        counts.put(type.name(), 0L);
    }
    long dwellMs = 0L;
    int activeDays = 0;
    LocalDateTime lastActive = null;

    try {
        LocalDate today = LocalDate.now(ZoneOffset.UTC);
        // 汇总最近 N 天的每日 Hash
        for (int i = 0; i < days; i++) {
            String key = DAY_KEY.formatted(userId, today.minusDays(i).format(DAY));
            Map<Object, Object> entries = redis.opsForHash().entries(key);
            if (entries.isEmpty()) continue;
            activeDays++;
            for (Map.Entry<Object, Object> entry : entries.entrySet()) {
                String field = String.valueOf(entry.getKey());
                long value = parseLong(entry.getValue());
                if (DWELL_MS_FIELD.equals(field)) {
                    dwellMs += value;
                } else if (counts.containsKey(field)) {
                    counts.merge(field, value, Long::sum);
                }
            }
        }

        // 读取偏好 ZSet
        Set<ZSetOperations.TypedTuple<String>> tuples = redis.opsForZSet()
                .reverseRangeWithScores(INTEREST_KEY.formatted(userId), 0, 39);
        List<AffinityDto> targets = new ArrayList<>();
        List<SubjectScore> subjects = new ArrayList<>();
        // ... 解析 SUBJECT: / TARGET: 前缀 ...

        // 活跃分复用纯函数
        return new RealtimeFeatureDto(
                userId,
                days,
                counts,
                dwellMs / 1000,
                activeDays,
                ProfileScoreCalculator.score(counts, dwellMs / 1000),
                topSubjects,
                targets,
                lastActive);
    } catch (RuntimeException ex) {
        // Redis 不可用：返回空窗口，不影响接口可用性
        return new RealtimeFeatureDto(userId, days, counts, 0L, 0, 0.0, List.of(), List.of(), null);
    }
}
```

**答辩要点：**

- 实时层是“速度层”，行为发生即可查。
- Redis 只保存窗口内数据，有 TTL，内存可控。
- 所有 Redis 操作都包了异常处理，缓存故障不拖垮主链路。

---

## 6. 定时聚合画像

### 6.1 定时任务薄壳

文件：`src/main/java/com/example/smart_learning/analytics/service/ProfileScheduler.java`

```java
@Component
@ConditionalOnProperty(name = "app.analytics.scheduler-enabled", havingValue = "true", matchIfMissing = true)
public class ProfileScheduler {

    private final ProfileAggregationService aggregationService;

    public ProfileScheduler(ProfileAggregationService aggregationService) {
        this.aggregationService = aggregationService;
    }

    @Scheduled(
            fixedDelayString = "${app.analytics.scheduler-fixed-delay-ms:300000}",
            initialDelayString = "${app.analytics.scheduler-initial-delay-ms:60000}"
    )
    public void run() {
        aggregationService.aggregate(); // 只触发，事务在独立 Bean
    }
}
```

**作用：**

- `@Scheduled` 只负责触发，默认 5 分钟。
- 独立 Bean 调用保证 `@Master` / `@Transactional` 经过 Spring 代理。
- 可通过配置关闭定时任务，便于测试。

### 6.2 聚合主流程

文件：`src/main/java/com/example/smart_learning/analytics/service/ProfileAggregationService.java`

```java
@Service
@Master
public class ProfileAggregationService {

    @Transactional
    public void aggregate() {
        LocalDateTime now = LocalDateTime.now(ZoneOffset.UTC);
        LocalDateTime since = now.minusDays(aggregationWindowDays);

        // 1) 找出窗口内有行为的用户
        List<Long> userIds = eventRepository.findActiveUserIds(since);

        // 2) 逐个用户重算画像
        for (Long userId : userIds) {
            updateProfile(userId, now, since);
        }

        // 3) 清理过期明细
        int purged = eventRepository.deleteOlderThan(now.minusDays(eventRetentionDays));
    }

    private void updateProfile(Long userId, LocalDateTime now, LocalDateTime since) {
        // 累计计数
        Map<String, Long> counts = initCounts();
        for (Object[] row : eventRepository.countByType(userId)) {
            counts.put(String.valueOf(row[0]), asLong(row[1]));
        }

        long dwellSeconds = asLong(eventRepository.sumDwellMs(userId)) / 1000;
        int activeDays = asInt(eventRepository.countActiveDays(userId));
        LocalDateTime lastActive = eventRepository.lastActiveAt(userId);

        // 偏好科目 / 内容
        List<String> subjects = topSubjects(userId, since);
        List<AffinityDto> affinity = topTargets(userId, since);

        // 活跃分：用近 7 天数据库明细计算，不依赖 Redis
        Map<String, Long> recentCounts = initCounts();
        LocalDateTime recentSince = now.minusDays(realtimeWindowDays);
        for (Object[] row : eventRepository.countByTypeSince(userId, recentSince)) {
            recentCounts.put(String.valueOf(row[0]), asLong(row[1]));
        }
        long recentDwellSeconds = asLong(eventRepository.sumDwellMsSince(userId, recentSince)) / 1000;
        double activeScore = ProfileScoreCalculator.score(recentCounts, recentDwellSeconds);

        // upsert 画像
        UserProfile profile = profileRepository.findByUserId(userId).orElseGet(UserProfile::new);
        profile.setUserId(userId);
        profile.setEventCount(counts.values().stream().mapToLong(Long::longValue).sum());
        profile.setClickCount(counts.getOrDefault("CLICK", 0L));
        profile.setLikeCount(counts.getOrDefault("LIKE", 0L));
        profile.setFavoriteCount(counts.getOrDefault("FAVORITE", 0L));
        profile.setShareCount(counts.getOrDefault("SHARE", 0L));
        profile.setViewCount(counts.getOrDefault("VIEW", 0L));
        profile.setDwellSeconds(dwellSeconds);
        profile.setActiveDays(activeDays);
        profile.setPreferredSubjects(toJson(subjects));
        profile.setTargetAffinity(toJson(affinity));
        profile.setInterestTags(toJson(buildTags(subjects, counts, dwellSeconds, activeDays)));
        profile.setActiveScore(BigDecimal.valueOf(activeScore));
        profile.setLastActiveAt(lastActive);
        profile.setComputedAt(now);
        profileRepository.save(profile);
    }
}
```

### 6.3 规则标签

```java
private List<String> buildTags(List<String> subjects, Map<String, Long> counts,
                               long dwellSeconds, int activeDays) {
    List<String> tags = new ArrayList<>(subjects);

    long interactions = counts.getOrDefault("LIKE", 0L)
            + counts.getOrDefault("FAVORITE", 0L)
            + counts.getOrDefault("SHARE", 0L);
    long eventCount = counts.values().stream().mapToLong(Long::longValue).sum();

    if (dwellSeconds >= 3600) tags.add("深度学习");
    if (counts.getOrDefault("FAVORITE", 0L) >= 3) tags.add("收藏党");
    if (interactions >= 5) tags.add("互动活跃");
    if (activeDays >= 7) tags.add("高活跃");
    if (counts.getOrDefault("VIEW", 0L) + counts.getOrDefault("CLICK", 0L) >= 20
            && dwellSeconds < 600) tags.add("浏览型");
    if (activeDays <= 1 && eventCount <= 5) tags.add("新用户");

    return tags.stream().distinct().limit(10).toList();
}
```

### 6.4 活跃分纯函数

文件：`src/main/java/com/example/smart_learning/analytics/domain/ProfileScoreCalculator.java`

```java
public final class ProfileScoreCalculator {

    private static final double DWELL_POINTS_PER_MINUTE = 0.2;
    private static final double DWELL_POINTS_CAP = 30.0;

    public static double score(Map<String, Long> counts, long dwellSeconds) {
        double total = 0.0;
        for (BehaviorEventType type : BehaviorEventType.values()) {
            total += counts.getOrDefault(type.name(), 0L) * type.weight();
        }
        total += dwellPoints(dwellSeconds);
        return round(total);
    }

    private static double dwellPoints(long dwellSeconds) {
        if (dwellSeconds <= 0) return 0.0;
        return Math.min(dwellSeconds / 60.0 * DWELL_POINTS_PER_MINUTE, DWELL_POINTS_CAP);
    }
}
```

**答辩要点：**

- 收藏权重最高，体现主动兴趣。
- 停留贡献封顶 30 分，防止挂机。
- 纯函数便于单测和调参。

### 6.5 聚合查询 SQL（Repository）

文件：`analytics/repository/BehaviorEventRepository.java`

```java
public interface BehaviorEventRepository extends JpaRepository<BehaviorEvent, Long> {

    boolean existsByEventId(String eventId); // 幂等判断

    // 按事件类型统计
    @Query("select e.eventType, count(e) from BehaviorEvent e " +
            "where e.userId = :userId group by e.eventType")
    List<Object[]> countByType(@Param("userId") Long userId);

    // 近 N 天按事件类型统计（活跃分）
    @Query("select e.eventType, count(e) from BehaviorEvent e " +
            "where e.userId = :userId and e.occurredAt >= :since group by e.eventType")
    List<Object[]> countByTypeSince(@Param("userId") Long userId,
                                    @Param("since") LocalDateTime since);

    // 累计停留
    @Query("select coalesce(sum(e.durationMs), 0) from BehaviorEvent e " +
            "where e.userId = :userId and e.eventType = 'DWELL'")
    Long sumDwellMs(@Param("userId") Long userId);

    // 近 N 天停留
    @Query("select coalesce(sum(e.durationMs), 0) from BehaviorEvent e " +
            "where e.userId = :userId and e.eventType = 'DWELL' and e.occurredAt >= :since")
    Long sumDwellMsSince(@Param("userId") Long userId,
                         @Param("since") LocalDateTime since);

    // 活跃天数：按 UTC 日期去重
    @Query(value = "select count(distinct cast(occurred_at as date)) from behavior_event " +
            "where user_id = :userId", nativeQuery = true)
    Long countActiveDays(@Param("userId") Long userId);

    // 最后活跃
    @Query("select max(e.occurredAt) from BehaviorEvent e where e.userId = :userId")
    LocalDateTime lastActiveAt(@Param("userId") Long userId);

    // 偏好科目
    @Query("select e.subject, count(e) from BehaviorEvent e " +
            "where e.userId = :userId and e.occurredAt >= :since and e.subject is not null " +
            "group by e.subject")
    List<Object[]> countBySubjectSince(@Param("userId") Long userId,
                                       @Param("since") LocalDateTime since);

    // 内容偏好
    @Query("select e.targetType, e.targetId, count(e) from BehaviorEvent e " +
            "where e.userId = :userId and e.occurredAt >= :since " +
            "and e.targetType is not null and e.targetId is not null " +
            "group by e.targetType, e.targetId")
    List<Object[]> countByTargetSince(@Param("userId") Long userId,
                                      @Param("since") LocalDateTime since);

    // 窗口内有行为的用户
    @Query("select distinct e.userId from BehaviorEvent e " +
            "where e.userId is not null and e.occurredAt >= :since")
    List<Long> findActiveUserIds(@Param("since") LocalDateTime since);

    // 过期清理
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("delete from BehaviorEvent e where e.occurredAt < :before")
    int deleteOlderThan(@Param("before") LocalDateTime before);
}
```

---

## 7. 查询与后台展示

### 7.1 查询服务

文件：`src/main/java/com/example/smart_learning/analytics/service/UserProfileQueryService.java`

```java
@Service
@Master // 固定主库，保证刚聚合的画像立即可见
public class UserProfileQueryService {

    @Transactional(readOnly = true)
    public PageResult<UserProfileDto> page(String keyword, int page, int size) {
        Page<UserProfile> result = profileRepository.search(
                trimToNull(keyword), PageRequest.of(page - 1, size));

        // 批量查用户信息，避免 N+1
        Map<Long, SysUser> users = userRepository.findAllById(userIds).stream()
                .collect(Collectors.toMap(SysUser::getId, Function.identity()));

        return PageResult.of(items, result.getTotalElements(), page, size);
    }

    @Transactional(readOnly = true)
    public UserProfileDetailDto detail(Long userId) {
        UserProfile profile = profileRepository.findByUserId(userId)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND, "用户画像尚未生成"));
        SysUser user = userRepository.findById(userId).orElse(null);
        RealtimeFeatureDto realtime = realtimeFeatureService.snapshot(userId, realtimeWindowDays);
        return new UserProfileDetailDto(toDto(profile, user), realtime); // 快照 + 实时
    }

    @Transactional(readOnly = true)
    public RealtimeFeatureDto myFeatures() {
        Long userId = SecurityUtils.currentUserId();
        if (userId == null) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED, "未登录或登录已过期");
        }
        return realtimeFeatureService.snapshot(userId, realtimeWindowDays);
    }
}
```

### 7.2 后台接口

文件：`src/main/java/com/example/smart_learning/analytics/controller/UserProfileAdminController.java`

```java
@RestController
@RequestMapping("/api/v1/admin/profiles")
public class UserProfileAdminController {

    @GetMapping
    @RequiresPriv(module = "analytics", method = "browse")
    public ApiResponse<PageResult<UserProfileDto>> page(
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size) {
        return ApiResponse.success(queryService.page(keyword, page, size));
    }

    @GetMapping("/{userId}")
    @RequiresPriv(module = "analytics", method = "browse")
    public ApiResponse<UserProfileDetailDto> detail(@PathVariable Long userId) {
        return ApiResponse.success(queryService.detail(userId));
    }

    @PostMapping("/aggregate")
    @RequiresPriv(module = "analytics", method = "browse")
    public ApiResponse<Void> aggregate() {
        aggregationService.aggregate(); // 联调/演示用
        return ApiResponse.success();
    }
}
```

### 7.3 前端接口封装

文件：`frontend/src/api/analytics.ts`

```ts
export const analyticsApi = {
  profiles(params: { keyword?: string; page?: number; size?: number }) {
    return http.get<ApiResponse<PageResult<AnalyticsProfile>>>('/admin/profiles', { params })
  },
  profile(userId: number) {
    return http.get<ApiResponse<AnalyticsProfileDetail>>(`/admin/profiles/${userId}`)
  },
  aggregate() {
    return http.post<ApiResponse<void>>('/admin/profiles/aggregate')
  },
  myFeatures() {
    return http.get<ApiResponse<RealtimeFeature>>('/profile/me/features')
  },
}
```

### 7.4 后台页面关键逻辑

文件：`frontend/src/views/admin/UserProfileListView.vue`

```ts
async function load() {
  const response = await analyticsApi.profiles({
    keyword: filters.keyword || undefined,
    page: filters.page,
    size: filters.size,
  })
  profiles.value = response.data.data.items
  total.value = response.data.data.total
}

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

async function openDetail(row: AnalyticsProfile) {
  drawer.value = true
  const response = await analyticsApi.profile(row.userId)
  detail.value = response.data.data // 画像快照 + 实时特征
}
```

模板中关键展示项：

```html
<!-- 列表：行为、互动、停留、科目、活跃分 -->
<el-tag v-for="subject in row.preferredSubjects" :key="subject" size="small" effect="plain">
  {{ subject }}
</el-tag>
<el-tag :type="scoreType(row.activeScore)" effect="plain">{{ row.activeScore }}</el-tag>

<!-- 详情：画像标签 + 实时特征 -->
<el-tag v-for="tag in detail.profile.interestTags" :key="tag" effect="plain">{{ tag }}</el-tag>
<el-descriptions-item label="点击">{{ countOf('CLICK') }}</el-descriptions-item>
<el-descriptions-item label="收藏">{{ countOf('FAVORITE') }}</el-descriptions-item>
```

---

## 8. 权限与配置

### 8.1 权限点

文件：`permission/service/PrivilegeRegistry.java`

```java
// 作用：生成 analytics:browse 权限和 /admin/profiles 菜单
ANALYTICS_BROWSE("analytics", "browse", "用户画像", "VIEW", "/admin/profiles", "DataAnalysis", 390),
```

`V24__analytics_schema.sql` 中给 ADMIN 分组授权：

```sql
IF NOT EXISTS (SELECT 1 FROM sys_priv WHERE module = 'analytics' AND method = 'browse')
    INSERT INTO sys_priv (module, method, name, type, menu_path, icon, sort, status)
    VALUES ('analytics', 'browse', N'用户画像', 'VIEW', '/admin/profiles', 'DataAnalysis', 390, 'ACTIVE');

INSERT INTO sys_group_priv (group_id, priv_id)
SELECT g.id, p.id
FROM sys_group g CROSS JOIN sys_priv p
WHERE g.code = 'ADMIN' AND p.module = 'analytics' AND p.method = 'browse'
  AND NOT EXISTS (SELECT 1 FROM sys_group_priv x WHERE x.group_id = g.id AND x.priv_id = p.id);
```

### 8.2 配置项

文件：`src/main/resources/application.yml`

```yaml
app:
  analytics:
    scheduler-enabled: ${ANALYTICS_SCHEDULER_ENABLED:true}
    scheduler-fixed-delay-ms: ${ANALYTICS_SCHEDULER_FIXED_DELAY_MS:300000} # 5 分钟
    scheduler-initial-delay-ms: ${ANALYTICS_SCHEDULER_INITIAL_DELAY_MS:60000}
    aggregation-window-days: ${ANALYTICS_AGGREGATION_WINDOW_DAYS:30}       # 偏好聚合窗口
    realtime-window-days: ${ANALYTICS_REALTIME_WINDOW_DAYS:7}              # 实时特征窗口
    event-retention-days: ${ANALYTICS_EVENT_RETENTION_DAYS:180}            # 明细保留天数
```

---

## 9. 答辩时如何串起来讲

1. **先讲采集**：`track.ts` 自动采集 VIEW/DWELL/CLICK，业务代码显式上报收藏/分享。
2. **再讲上报**：`TrackController` + `BehaviorTrackingService`，匿名可用、登录归集、批量去重。
3. **再讲存储**：`behavior_event` 存事实，Redis 存实时特征。
4. **再讲实时**：`RealtimeFeatureService` 的 3 个 Key 和降级策略。
5. **再讲离线**：`ProfileScheduler` 定时触发，`ProfileAggregationService` 汇总画像、标签、活跃分。
6. **最后讲展示**：`UserProfileQueryService` 查询快照 + 实时特征，后台页面通过 `analytics:browse` 权限访问。
7. **强调可靠性**：`eventId` 幂等、Redis 降级、主库查询、180 天保留。

---

## 10. 一句话总结每个文件

| 文件 | 一句话作用 |
|---|---|
| `track.ts` | 把页面行为变成批量、幂等的事件 |
| `TrackController` | 接收埋点请求 |
| `BehaviorTrackingService` | 校验、去重、落库、写 Redis |
| `RealtimeFeatureService` | 用 Redis 算近 N 天实时特征 |
| `ProfileScheduler` | 每 5 分钟触发聚合 |
| `ProfileAggregationService` | 把明细汇总成画像快照 |
| `ProfileScoreCalculator` | 计算可解释的活跃分 |
| `UserProfileQueryService` | 查画像，固定主库 |
| `UserProfileAdminController` | 后台画像接口 |
| `UserProfileListView.vue` | 画像列表、详情、立即聚合按钮 |
