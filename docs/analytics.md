# 埋点采集与用户画像

> 覆盖：前端自动埋点、事件落库、Redis 实时特征、`@Scheduled` 定时聚合、后台用户画像页。

## 一、整体链路

```text
浏览器                        后端                                    存储
──────────────────────────────────────────────────────────────────────────────
track.ts 批量上报  ──POST──▶  TrackController
                               └─ BehaviorTrackingService
                                   ├─ behavior_event（原始明细，主库）
                                   └─ RealtimeFeatureService
                                        └─ Redis（近 N 天实时计数/偏好）

ProfileScheduler（@Scheduled 每 5 分钟）
  └─ ProfileAggregationService（独立事务 @Master）
       ├─ 汇总 behavior_event
       ├─ 计算标签 / 偏好 / 活跃分
       └─ upsert user_profile（画像快照）
```

设计取舍：

- **原始事件与画像分离**：明细表只追加，画像表保存快照，后台查询不扫描明细。
- **实时特征写 Redis**：埋点写入时同步更新，画像聚合不必等定时任务；Redis 故障只告警，不阻断落库。
- **定时任务沿用项目既有模式**：`@Scheduled` 薄壳入口 + 独立 `@Master @Transactional` Bean，避免调度线程绕过代理导致数据源路由错误（与 `TradeScheduler` 一致）。
- **时间统一 UTC**：`occurred_at` 使用服务端接收时间，前端无法伪造；展示由前端转本地时间。

## 二、事件协议

`POST /api/v1/track/events`（匿名可访问；携带有效 JWT 时自动归集到当前用户）

```json
{
  "anonymousId": "浏览器本地生成的匿名 ID",
  "events": [
    {
      "eventId": "客户端 UUID，用于重试去重",
      "type": "CLICK",
      "targetType": "COURSE",
      "targetId": 12,
      "page": "/courses/12",
      "subject": "政治",
      "durationMs": null,
      "metadata": { "label": "course-card" }
    }
  ]
}
```

| 字段 | 说明 |
|---|---|
| `type` | `CLICK` / `LIKE` / `FAVORITE` / `SHARE` / `VIEW` / `DWELL` |
| `targetType` | `COURSE` / `ARTICLE` / `MATERIAL` / `UNIVERSITY` / 页面自定义 |
| `targetId` | 目标主键；页面级事件可空 |
| `subject` | 课程科目；用于科目偏好聚合 |
| `durationMs` | 仅 `DWELL` 使用，停留毫秒数 |
| `metadata` | 任意 JSON，便于后续扩展（如分享渠道、来源页） |

- 单次最多 100 条；同一 `eventId` 只会落库一次（唯一索引 + 服务端去重）。
- 登录用户的画像按 `userId` 聚合；匿名事件保留明细但不生成画像。

## 三、前端埋点

入口：`frontend/src/utils/track.ts`，在 `main.ts` 中 `installTracking(router)` 一次性安装。

自动采集：

- **VIEW**：路由进入即上报（排除 `/admin`、`/login`、`/403`）。
- **DWELL**：路由离开 / 页面隐藏 / `pagehide` 时上报可见时长，切后台自动暂停计时。
- **CLICK**：元素带 `data-track-click` 即自动上报，例如课程卡片：

```html
<router-link
  data-track-click="course-card"
  data-track-type="COURSE"
  :data-track-id="course.id"
  :data-track-subject="course.subject"
/>
```

显式上报（业务动作成功后再调用）：

```ts
import { track } from '@/utils/track'

track({ type: 'FAVORITE', targetType: 'COURSE', targetId, subject })
track({ type: 'SHARE', targetType: 'COURSE', targetId, subject, metadata: { channel: 'clipboard' } })

// 点赞功能上线后直接接入：
track({ type: 'LIKE', targetType: 'COURSE', targetId, subject })
```

批量策略：每 20 条或每 2 秒 flush 一次；页面卸载使用 `fetch(..., { keepalive: true })`；失败事件回队列重试，依靠 `eventId` 幂等。

## 四、实时特征（Redis）

| Key | 类型 | 内容 | TTL |
|---|---|---|---|
| `analytics:rt:{userId}:{yyyyMMdd}` | Hash | `CLICK/LIKE/FAVORITE/SHARE/VIEW/DWELL` 计数 + `DWELL_MS` | 32 天 |
| `analytics:interest:{userId}` | ZSet | `SUBJECT:政治`、`TARGET:COURSE:12` 权重 | 60 天 |
| `analytics:last:{userId}` | String | 最后活跃时间（UTC ISO） | 60 天 |

实时特征接口：

- `GET /api/v1/profile/me/features`（当前登录用户，近 `realtime-window-days` 天）
- 后台画像详情也会附带同一份实时特征。

## 五、画像聚合规则

定时任务默认每 5 分钟执行（`ProfileScheduler`）：

1. 找出聚合窗口（默认 30 天）内有行为的用户；
2. 汇总全量累计计数：`event_count`、各事件类型计数、停留秒数、活跃天数、最后活跃时间；
3. 取窗口内 **Top 5 科目** 和 **Top 10 内容**（`targetType + targetId`）；
4. 生成标签：
   - 科目作为兴趣标签；
   - 停留 ≥ 1 小时 → `深度学习`；
   - 收藏 ≥ 3 → `收藏党`；
   - 点赞 + 收藏 + 分享 ≥ 5 → `互动活跃`；
   - 活跃 ≥ 7 天 → `高活跃`；
   - 浏览 + 点击 ≥ 20 且停留 < 10 分钟 → `浏览型`；
   - 活跃 ≤ 1 天且事件 ≤ 5 → `新用户`；
5. 写入 `user_profile` 快照；
6. 清理超过 `event-retention-days`（默认 180 天）的原始事件。

> 注意：清理后画像会按剩余明细重新聚合，因此 `event_count` 等“累计”字段的实际口径是**保留窗口内累计**（默认近 180 天）。如需真正终身累计，应把保留天数调大或在清理前把增量并入画像表。

活跃分（近 N 天，默认 7 天，由数据库明细计算，不依赖 Redis）：

```text
CLICK×1 + LIKE×3 + FAVORITE×5 + SHARE×4 + VIEW×0.5 + min(停留分钟×0.2, 30)
```

纯函数位于 `ProfileScoreCalculator`，有单测覆盖。

## 六、后台接口与页面

| 接口 | 权限 | 说明 |
|---|---|---|
| `GET /api/v1/admin/profiles` | `analytics:browse` | 分页查询画像，支持账号/姓名/昵称关键词 |
| `GET /api/v1/admin/profiles/{userId}` | `analytics:browse` | 画像快照 + 实时特征 |
| `POST /api/v1/admin/profiles/aggregate` | `analytics:browse` | 立即执行一次聚合（联调/验收） |

后台页面：`/admin/profiles`（图标 `DataAnalysis`），列表展示行为、互动、停留、偏好科目、活跃分；详情抽屉展示画像标签、内容偏好和实时特征。

## 七、配置项

```yaml
app:
  analytics:
    scheduler-enabled: true
    scheduler-fixed-delay-ms: 300000      # 5 分钟
    scheduler-initial-delay-ms: 60000
    aggregation-window-days: 30           # 偏好/内容聚合窗口
    realtime-window-days: 7               # 实时特征/活跃分窗口
    event-retention-days: 180             # 原始事件保留天数
```

均可用同名大写环境变量覆盖，例如 `ANALYTICS_SCHEDULER_ENABLED=false`（测试时关闭定时任务）。

## 八、验收步骤

1. 启动后端，Flyway 执行 `V24__analytics_schema.sql`，`PrivilegeSyncService` 同步 `analytics:browse` 并挂到 ADMIN 分组。
2. 登录学员账号，浏览课程、点击课程卡片、收藏/分享课程，停留几秒后切换页面。
3. 检查实时特征：`GET /api/v1/profile/me/features` 应返回点击/浏览/收藏/分享计数和停留秒数。
4. 检查原始事件：

```sql
SELECT TOP 20 event_type, target_type, target_id, subject, duration_ms, occurred_at
FROM behavior_event
ORDER BY id DESC;
```

5. 调用 `POST /api/v1/admin/profiles/aggregate`（ADMIN 账号）或等待定时任务。
6. 检查画像：

```sql
SELECT user_id, event_count, click_count, favorite_count, share_count,
       dwell_seconds, active_days, preferred_subjects, interest_tags, active_score
FROM user_profile
ORDER BY active_score DESC;
```

7. 打开 `/admin/profiles` 查看列表与详情。

## 九、代码地图

| 路径 | 说明 |
|---|---|
| `analytics/controller/TrackController` | 埋点上报入口 |
| `analytics/controller/ProfileFeatureController` | 当前用户实时特征 |
| `analytics/controller/UserProfileAdminController` | 后台画像查询/手动聚合 |
| `analytics/service/BehaviorTrackingService` | 事件校验、去重、落库、写 Redis |
| `analytics/service/RealtimeFeatureService` | Redis 实时特征读写 |
| `analytics/service/ProfileAggregationService` | 定时聚合与画像快照 |
| `analytics/service/ProfileScheduler` | `@Scheduled` 薄壳 |
| `analytics/service/UserProfileQueryService` | 画像列表/详情 |
| `analytics/domain/ProfileScoreCalculator` | 活跃分纯函数 |
| `frontend/src/utils/track.ts` | 前端埋点 SDK |
| `frontend/src/views/admin/UserProfileListView.vue` | 后台画像页 |

## 十、改动清单与作用

### 10.1 数据库改动

| 文件 | 作用 |
|---|---|
| `V24__analytics_schema.sql` | 新增 `behavior_event` 原始事件表、`user_profile` 画像快照表；创建去重/查询索引；写入 `analytics:browse` 权限并授权 ADMIN |

`behavior_event`：

- `event_id` 唯一索引：前端重试时保证同一事件只落库一次。
- `(user_id, occurred_at)`：按用户聚合画像。
- `(event_type, occurred_at)`：按事件类型统计。
- `occurred_at` 单独索引：定时清理过期明细。
- `metadata` 用 `NVARCHAR(MAX)`，方便后续扩展而不改表。

`user_profile`：

- `user_id` 唯一约束：一个用户一条画像。
- 计数字段：`event_count / click_count / like_count / favorite_count / share_count / view_count`。
- `dwell_seconds`、`active_days`、`last_active_at`：活跃度画像。
- `preferred_subjects`、`interest_tags`、`target_affinity`：JSON 列，避免频繁关联查询。
- `active_score`、`computed_at`：活跃分与最近聚合时间。

### 10.2 后端新增文件

| 文件 | 作用 |
|---|---|
| `analytics/entity/BehaviorEvent` | 映射 `behavior_event`，保存单条埋点明细 |
| `analytics/entity/UserProfile` | 映射 `user_profile`，保存聚合后的画像快照 |
| `analytics/domain/BehaviorEventType` | 定义 6 种合法事件及权重；非法类型直接拒绝，防止脏数据进入画像 |
| `analytics/domain/ProfileScoreCalculator` | 活跃分纯函数；停留分封顶 30，避免挂机刷分；有单测 |
| `analytics/dto/TrackEventRequest` | 单条事件入参校验（类型、长度、停留非负） |
| `analytics/dto/TrackBatchRequest` | 批量入参，单批最多 100 条 |
| `analytics/dto/TrackResponse` | 返回本次实际接收条数 |
| `analytics/dto/RealtimeFeatureDto` | 实时特征返回结构 |
| `analytics/dto/UserProfileDto` | 后台画像列表/详情结构 |
| `analytics/dto/UserProfileDetailDto` | 画像快照 + 实时特征组合 |
| `analytics/dto/AffinityDto` | 内容偏好（类型、ID、权重） |
| `analytics/repository/BehaviorEventRepository` | 去重判断、按类型/科目/目标聚合、活跃天数、最后活跃、过期清理 |
| `analytics/repository/UserProfileRepository` | 按用户查画像、后台关键词分页 |
| `analytics/service/BehaviorTrackingService` | 埋点核心：取当前用户、校验、批量去重、落库、同步 Redis |
| `analytics/service/RealtimeFeatureService` | Redis 实时特征读写；Redis 故障时只告警，不阻断落库 |
| `analytics/service/ProfileAggregationService` | 定时聚合：累计计数、偏好、标签、活跃分，并清理过期事件 |
| `analytics/service/ProfileScheduler` | `@Scheduled` 薄壳，只负责触发，事务逻辑在聚合 Service |
| `analytics/service/UserProfileQueryService` | 画像分页/详情/我的实时特征；固定主库保证刚聚合的数据可见 |
| `analytics/controller/TrackController` | `POST /api/v1/track/events` |
| `analytics/controller/ProfileFeatureController` | `GET /api/v1/profile/me/features` |
| `analytics/controller/UserProfileAdminController` | 后台画像分页/详情/手动聚合 |
| `src/test/.../ProfileScoreCalculatorTest` | 活跃分权重、停留封顶单测 |

### 10.3 后端修改文件

| 文件 | 改动 | 作用 |
|---|---|---|
| `security/SecurityConfig` | 放行 `/api/v1/track/**` | 前台匿名页面也能上报；携带 JWT 时仍会自动归集到用户 |
| `permission/service/PrivilegeRegistry` | 新增 `ANALYTICS_BROWSE` | 生成 `analytics:browse` 权限和 `/admin/profiles` 菜单 |
| `application.yml` | 新增 `app.analytics.*` | 定时任务开关/间隔、聚合窗口、实时窗口、事件保留天数均可配置 |

### 10.4 前端新增文件

| 文件 | 作用 |
|---|---|
| `utils/track.ts` | 全局埋点 SDK：VIEW/DWELL 自动采集、`data-track-click` 点击采集、批量队列、keepalive、失败回队列 |
| `api/analytics.ts` | 后台画像分页/详情、我的实时特征接口封装 |
| `views/admin/UserProfileListView.vue` | 后台用户画像页：列表、筛选、分页、详情抽屉 |

`track.ts` 的关键行为：

- 每 2 秒或每 20 条 flush 一次，避免每次点击都发请求。
- 页面卸载/切后台使用 `fetch(..., { keepalive: true })`。
- 事件带客户端 `eventId`，网络重试由后端唯一索引兜底。
- DWELL 只在页面可见时计时，切后台暂停，避免停留时长虚高。
- `/admin`、`/login`、`/403` 不采集，避免管理员浏览污染学员画像。

### 10.5 前端修改文件

| 文件 | 改动 | 作用 |
|---|---|---|
| `main.ts` | `installTracking(router)` | 应用启动即安装埋点，路由切换自动上报 VIEW/DWELL |
| `components/CourseCard.vue` | 增加 `data-track-click` 等属性 | 课程卡片点击自动上报 `CLICK`，携带课程 ID/科目 |
| `views/public/CourseDetailView.vue` | 补充页面上下文；收藏、分享上报 | 课程详情拿到数据后补全科目；收藏成功上报 `FAVORITE`；新增分享按钮并上报 `SHARE` |
| `views/public/LearnView.vue` | 收藏成功上报 | 学习页收藏同样计入画像 |
| `types.ts` | 新增 `RealtimeFeature`、`AnalyticsProfile` 等类型 | 前后端 DTO 对齐 |
| `router/index.ts` | 新增 `/admin/profiles` 路由 | 权限 `analytics:browse` 控制访问 |
| `layouts/AdminLayout.vue` | 注册 `DataAnalysis` 图标 | 后台菜单展示用户画像入口 |

### 10.6 设计要点与作用

1. **明细与画像分离**：`behavior_event` 只追加，`user_profile` 保存快照。后台查画像不扫描明细，定时聚合也不会阻塞前台请求。
2. **实时与离线结合**：埋点写入时同步更新 Redis，`/profile/me/features` 立即可读；定时任务再从数据库生成稳定快照。Redis 故障只影响实时接口，不影响事件落库和画像聚合。
3. **活跃分不依赖 Redis**：定时聚合用数据库近 7 天明细计算活跃分，避免 Redis 重启/故障导致画像分数归零。
4. **幂等**：`eventId` 前端生成 + 数据库唯一索引 + 服务端批内去重，网络重试不会重复计数。
5. **数据源路由**：埋点写入、聚合、画像查询都用 `@Master`，避免从库延迟导致“刚产生的事件查不到/画像不更新”。
6. **定时任务模式**：沿用项目约定，`@Scheduled` 薄壳调用独立 `@Master @Transactional` Bean，确保代理事务和数据源路由生效。
7. **保留窗口**：默认明细保留 180 天、偏好窗口 30 天、实时窗口 7 天；清理后重新聚合时“累计”字段会按剩余明细计算。
8. **权限与菜单**：`analytics:browse` 同时作为接口权限和后台菜单权限，ADMIN 分组由 V24 自动授权。

### 10.7 对既有业务的影响

- 只新增了安全放行路径（仅 `/api/v1/track/**`）、权限点、配置项和前端埋点调用。
- 没有修改订单、支付、课程、学习等既有业务逻辑。
- 埋点请求失败不会影响页面业务操作：前端失败回队列，后端 Redis 异常只告警。
- 分享按钮是本次唯一新增的前台交互；收藏、点击等只是原有行为上增加上报。

## 十一、实时推荐（前台「为你推荐」）

在实时特征基础上新增课程推荐接口，打通“行为采集 → 实时特征 → 推荐展示”闭环：

- 接口：`GET /api/v1/profile/me/recommendations?limit=4`（需登录，`ProfileFeatureController`）
- 服务：`analytics/service/RecommendationService.java`
- 返回：`analytics/dto/RecommendationDto.java`（`items`、`strategy`、`preferredSubjects`、`recentlyViewedCourseIds`）
- 前端：`frontend/src/views/public/HomeView.vue`（登录后展示「为你推荐」区块）、`CourseCard.vue` 支持 `reason` 推荐理由

推荐策略（规则可解释，全部读主库）：

1. 首选 Redis 实时特征 `topSubjects` / `topTargets`（`strategy=REALTIME`）
2. Redis 不可用或窗口内无行为时，回退到定时聚合画像 `preferred_subjects` / `target_affinity`（`strategy=PROFILE`）
3. 都没有时按热度/评分兜底（`strategy=POPULAR`）
4. 已购课程（`user_course.status = ACTIVE`）不推荐
5. 打分：近期关注的课程（命中 `topTargets` 中 `COURSE` 权重）优先 > 偏好科目（按 Top 排名加权）> 学习人数/评分
6. 推荐理由：`最近关注过 · 科目` / `根据你对「科目」的兴趣推荐` / `热门精选`

演示：学员登录 → 浏览/点击/收藏某科目课程 → 返回首页点「刷新推荐」→ 实时兴趣标签和推荐课程随行为变化。

## 十二、数据大屏增强（投屏 / 刷新 / 断流提示）

- `frontend/src/components/EChart.vue`
  - `ResizeObserver` 自动 `resize()`，适配侧栏折叠、窗口缩放与全屏投屏
  - 卸载时 `disconnect + dispose`，避免实例泄漏
  - 首次渲染后更新默认关闭动画（`animateUpdate=false`），避免定时刷新/投屏时整张图反复重播
- `frontend/src/views/admin/DashboardView.vue`
  - 「全屏投屏」按钮：对看板根节点调用 Fullscreen API，全屏下放大指标字号与图表高度，退出全屏自动恢复
  - 「刷新」按钮 + 每 60 秒静默自动刷新（页面隐藏时暂停，重新可见且数据超过 15 秒立即补刷）
  - 显示最近更新时间与状态圆点；请求失败保留上次数据，弹出告警横幅并提供「立即重试」，避免断流后静默定格
