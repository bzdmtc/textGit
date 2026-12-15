# 埋点采集与用户画像 答辩材料

> 对应代码：`src/main/java/com/example/smart_learning/analytics/`、`frontend/src/utils/track.ts`、`frontend/src/views/admin/UserProfileListView.vue`
> 对应文档：`docs/analytics.md`

## 一、答辩主线（一句话）

> 在智学考研平台中，自建了一套「前端埋点采集 → 原始事件落库 → Redis 实时特征 → 定时聚合用户画像 → 后台可视化」的闭环，用于支撑课程推荐、活跃度分析和运营决策。

---

## 二、PPT 结构建议（12 页）

### 第 1 页：标题

- 题目：智学考研平台埋点采集与用户画像模块设计与实现
- 关键词：埋点、实时特征、用户画像、Redis、定时任务

### 第 2 页：背景与问题

- 平台已有课程、题库、院校、交易等业务，但不知道用户真正喜欢什么。
- 需要回答三个问题：
  1. 用户看了什么、点了什么、停留多久？
  2. 用户当前对哪些科目/内容感兴趣？
  3. 哪些用户活跃、哪些可能流失？
- 现成方案（GA、第三方埋点）数据不在自己手里，难与站内 `userId`、课程、订单打通。

### 第 3 页：目标与范围

- 采集行为：点击、浏览、收藏、分享、点赞、停留时长。
- 输出能力：
  - 原始事件可追溯
  - 近 N 天实时特征可查
  - 定时生成用户画像快照
  - 后台可按用户查看画像
- 非目标（答辩时主动说明边界）：
  - 不做推荐算法本身，只提供画像数据基础
  - 不做第三方广告归因
  - 暂不做匿名用户跨端身份合并

### 第 4 页：总体架构

```text
浏览器
  │  track.ts：VIEW / DWELL / CLICK / FAVORITE / SHARE ...
  │  批量上报（20 条或 2 秒）
  ▼
POST /api/v1/track/events
  │  BehaviorTrackingService
  ├──► behavior_event（MySQL/SQL Server 原始明细）
  └──► Redis 实时特征
         analytics:rt:{userId}:{yyyyMMdd}
         analytics:interest:{userId}
         analytics:last:{userId}

ProfileScheduler（@Scheduled 每 5 分钟）
  └──► ProfileAggregationService（独立事务 @Master）
         ├── 汇总 behavior_event
         ├── 计算偏好/标签/活跃分
         └── upsert user_profile

后台 /admin/profiles
  └── 画像列表 + 详情（快照 + Redis 实时特征）
```

### 第 5 页：数据模型

**behavior_event（原始明细）**

| 字段 | 作用 |
|---|---|
| `event_id` | 前端生成，唯一索引，重试幂等 |
| `user_id` / `anonymous_id` | 登录用户 / 匿名标识 |
| `event_type` | CLICK/LIKE/FAVORITE/SHARE/VIEW/DWELL |
| `target_type` / `target_id` | 目标对象，如 COURSE:1 |
| `page_path` / `subject` | 来源页面、课程科目 |
| `duration_ms` | DWELL 停留毫秒 |
| `metadata` | 扩展 JSON |
| `occurred_at` | 服务端接收时间（UTC） |

**user_profile（画像快照）**

- 行为计数：`event_count / click_count / like_count / favorite_count / share_count / view_count`
- 活跃度：`dwell_seconds / active_days / last_active_at / active_score`
- 画像内容：`preferred_subjects / interest_tags / target_affinity`
- `computed_at`：最近聚合时间

设计理由：

- 明细与画像分离：画像查询不扫描明细表。
- 画像可重建：规则或权重调整后可从明细重算。
- 原始事件可审计：便于排查统计口径。

### 第 6 页：采集层设计

**前端自动采集**

- 路由进入 → `VIEW`
- 路由离开 / 页面隐藏 → `DWELL`，只统计页面可见时长
- 带 `data-track-click` 的元素 → `CLICK`
- 收藏、分享成功 → 显式调用 `track('FAVORITE' / 'SHARE')`
- 排除 `/admin`、`/login`，避免管理员浏览污染学员画像

**批量与可靠性**

- 每 2 秒或每 20 条批量上报
- 页面卸载使用 `fetch(..., { keepalive: true })`
- 失败事件回队列
- 客户端 `eventId` + 数据库唯一索引，保证重试不重复计数

**服务端**

- `POST /api/v1/track/events` 匿名可上报
- 携带 JWT 时自动归集到当前用户
- 单批最多 100 条，字段长度校验
- 落库成功后同步更新 Redis

### 第 7 页：实时特征

Redis Key：

| Key | 内容 | TTL |
|---|---|---|
| `analytics:rt:{userId}:{yyyyMMdd}` | 每日各事件计数 + `DWELL_MS` | 32 天 |
| `analytics:interest:{userId}` | 科目/内容偏好 ZSet | 60 天 |
| `analytics:last:{userId}` | 最后活跃时间 | 60 天 |

接口：`GET /api/v1/profile/me/features`

返回：

- 各事件计数
- 停留秒数
- 活跃天数
- 活跃分
- Top 科目 / Top 内容
- 最后活跃时间

设计理由：

- 行为发生后立即更新，无需等待定时任务。
- Redis 只保存近期窗口，内存可控。
- Redis 故障只影响实时接口，不影响事件落库。

### 第 8 页：定时画像聚合

**为什么用 `@Scheduled`**

- 项目已有定时任务约定：薄壳入口 + 独立 `@Master @Transactional` Bean。
- 避免调度线程直接调用同类事务方法绕过 Spring 代理，导致数据源路由错误。

**执行流程**

1. 取最近 30 天有行为的用户。
2. 汇总累计计数、停留秒数、活跃天数、最后活跃时间。
3. 取窗口内 Top 5 科目、Top 10 内容。
4. 从近 7 天数据库明细计算活跃分。
5. 生成规则标签。
6. upsert `user_profile`。
7. 清理 180 天前的原始事件。

**活跃分公式**

```text
CLICK×1 + LIKE×3 + FAVORITE×5 + SHARE×4 + VIEW×0.5
+ min(停留分钟 × 0.2, 30)
```

- 收藏、分享权重高于浏览，体现主动兴趣。
- 停留贡献封顶 30 分，防止挂机刷分。
- 用数据库近 7 天明细计算，不依赖 Redis，保证画像稳定。

**规则标签**

| 条件 | 标签 |
|---|---|
| 停留 ≥ 1 小时 | 深度学习 |
| 收藏 ≥ 3 | 收藏党 |
| 点赞+收藏+分享 ≥ 5 | 互动活跃 |
| 活跃 ≥ 7 天 | 高活跃 |
| 浏览+点击 ≥ 20 且停留 < 10 分钟 | 浏览型 |
| 活跃 ≤ 1 天且事件 ≤ 5 | 新用户 |

### 第 9 页：后台与权限

- 页面：`/admin/profiles`
- 权限：`analytics:browse`，与菜单、接口共用
- 列表：用户、行为总量、互动、停留、活跃天数、偏好科目、活跃分
- 详情：画像快照 + 标签 + 内容偏好 + Redis 实时特征
- 辅助接口：`POST /api/v1/admin/profiles/aggregate` 手动触发聚合，便于联调和验收

### 第 10 页：关键设计决策

| 问题 | 方案 |
|---|---|
| 如何防重复计数 | 客户端 `eventId` + 唯一索引 + 批内去重 |
| Redis 挂了怎么办 | 实时更新只告警；事件仍落库；活跃分从数据库算 |
| 为什么不用 Kafka 接收埋点 | 当前规模下同步落库更简单；高并发时可替换为 Kafka 削峰 |
| 为什么画像有 5 分钟延迟 | 画像是派生数据，允许最终一致；实时特征接口补足即时性 |
| 为什么查询固定主库 | 避免从库延迟导致刚聚合的画像查不到 |
| 原始事件为什么保留 | 可重算、可审计、便于后续特征工程；180 天后清理 |

### 第 11 页：验证结果

- 后端编译、前端构建、活跃分单测通过。
- 实测：学员上报 6 条事件
  - `accepted=6`
  - 实时计数各 1，停留 60 秒，活跃分 13.7
  - Top 科目「政治」，Top 内容 `COURSE:1`
  - 重复 `eventId` 再上报 `accepted=0`
- 手动聚合后画像：
  - `event_count=6`
  - `active_score=13.7`
  - 偏好科目/标签正确
- 后台详情同时返回画像快照与实时特征。

### 第 12 页：不足与展望

- 标签和权重是规则驱动，后续可引入聚类/机器学习。
- 当前定时聚合是单实例模式，多实例部署需加分布式锁或迁移 XXL-Job。
- 埋点同步落库，峰值流量下可改为 Kafka 异步。
- 匿名用户暂未做登录后的身份合并。
- 缺少隐私授权、撤回、删除等完整治理流程。
- 尚未用 A/B 实验评估画像对推荐效果的实际提升。

---

## 三、演示流程（答辩现场建议 3–5 分钟）

1. **登录学员账号**，进入课程列表/课程详情。
2. 点击课程卡片、收藏、分享，停留几秒后切换到另一个页面。
3. 打开浏览器 Network，展示 `/api/v1/track/events` 批量上报。
4. 调用或展示 `GET /api/v1/profile/me/features`，说明实时特征已经更新。
5. 管理员调用 `POST /api/v1/admin/profiles/aggregate` 或等待定时任务。
6. 打开 `/admin/profiles`，展示画像列表、标签、活跃分、详情实时特征。
7. 展示数据库：
   - `behavior_event` 原始事件
   - `user_profile` 聚合快照
8. 可选：重复上报同一个 `eventId`，展示 `accepted=0`；停掉 Redis 再上报，展示仍然成功。

演示前检查：

- 后端 8080、前端 5173、Redis 6380 已启动。
- 数据库迁移 V24 已执行。
- 管理员账号具备 `analytics:browse`。
- 如果是全新数据库，先产生一些行为再聚合。

---

## 四、常见答辩问题与回答

### Q1：为什么不用 Google Analytics / 神策 / 友盟？

- 数据主权：用户、课程、订单数据在自己的数据库里，便于和站内 `userId` 打通。
- 定制性：需要按课程科目、目标 ID 计算站内画像，第三方工具难以直接产出。
- 教学项目：自建完整链路更能体现架构设计能力。
- 代价：需要自己维护采集、存储、聚合和治理。

### Q2：为什么原始事件和画像要分开存？

- 原始事件可重算、可审计，规则调整后能重跑。
- 画像查询频率高，直接扫明细成本高。
- 画像表是宽表/快照，后台列表和详情查询更快。
- 两者职责不同：明细回答“发生了什么”，画像回答“这个人是什么样”。

### Q3：实时特征和定时画像为什么都要有？

- 实时特征解决“刚发生的行为立刻可见”，适合推荐、客服、运营实时看板。
- 定时画像解决“稳定、可解释、可重建的用户标签”，适合列表分析和离线运营。
- 本质是速度层（Redis）+ 批处理层（定时任务）的组合。

### Q4：如何保证不重复计数？

- 前端为每条事件生成 UUID `eventId`。
- 服务端先做批内去重，再查数据库唯一索引。
- 网络重试、批量重发都不会重复落库。
- 实测重复上报返回 `accepted=0`。

### Q5：Redis 挂了会不会丢数据？

- 不会丢原始事件：事件先落数据库，Redis 更新异常只记录告警。
- 实时特征接口会暂时返回空窗口。
- 定时画像从数据库计算，不依赖 Redis，画像仍能生成。
- 这是有意的降级设计：缓存可以丢，事实数据不能丢。

### Q6：为什么活跃分不直接从 Redis 算？

- Redis 是缓存，可能重启、过期、被清理。
- 画像需要可重建、可解释，应该以数据库事实为准。
- 实时接口用 Redis 是为了低延迟，画像快照用数据库是为了稳定。
- 两者口径一致，但数据来源不同。

### Q7：停留时长怎么保证准确？

- 只在页面可见时计时。
- 切后台、页面隐藏时暂停。
- 路由离开、`pagehide` 时上报 `DWELL`。
- 前端只上报时长，服务端记录接收时间，避免客户端伪造事件时间。
- 时长上限由前端自然行为和活跃分封顶共同约束。

### Q8：匿名用户怎么处理？

- 匿名事件用 `anonymousId` 保存明细。
- 没有 `user_id` 的事件不进入用户画像。
- 后续可做登录后的匿名 ID 合并（identity stitching）。
- 当前优先保证登录用户画像的准确性。

### Q9：定时任务为什么不用 Quartz / XXL-Job？

- 当前是单实例教学项目，`@Scheduled` 足够。
- 项目已有统一约定：薄壳 + 独立事务 Bean。
- 多实例部署时会出现重复聚合，需要分布式锁或调度中心；这是已知的演进方向。
- 画像 upsert 是幂等的，重复执行不会产生重复行，但会浪费计算。

### Q10：数据量大了怎么办？

- 原始事件按时间索引，聚合按用户窗口扫描。
- 180 天保留策略控制表大小。
- 高并发时可将埋点入口改为 Kafka 异步落库。
- 画像聚合可改为增量水位或按用户分片。
- 可进一步按日期分区、冷热分离。

### Q11：怎么证明画像有效？

- 当前完成了正确性验证：实时计数、聚合计数、活跃分、标签一致。
- 业务效果需要后续实验：例如用画像科目做推荐，对比点击率/转化率。
- 可补充指标：画像覆盖率、事件到特征延迟、画像更新延迟、推荐 CTR。

### Q12：隐私和安全怎么考虑？

- 埋点只记录行为，不采集密码等敏感信息。
- 登录态通过 JWT 识别用户。
- 后台画像页面需要 `analytics:browse` 权限。
- 原始事件有保留期限。
- 后续可增加用户授权、脱敏、删除/导出机制。

### Q13：为什么没有点赞按钮？

- 协议、落库、Redis 权重、聚合都已支持 `LIKE`。
- 当前产品没有点赞功能，所以前端暂不产生 LIKE 事件。
- 点赞功能上线后只需调用 `track('LIKE', ...)`，不需要改后端。

### Q14：5 分钟延迟能接受吗？

- 画像是运营分析型数据，不是强实时交易数据。
- 需要即时性的场景走 `/profile/me/features` 实时接口。
- 5 分钟是默认配置，可通过 `app.analytics.scheduler-fixed-delay-ms` 调整。
- 如果要求秒级画像，可以改为事件驱动 + 流计算，但复杂度和成本更高。

---

## 五、代码讲解顺序（如果老师要求看代码）

1. `frontend/src/utils/track.ts`
   - 路由 VIEW/DWELL、点击委托、批量队列、keepalive、幂等 ID。
2. `analytics/controller/TrackController.java`
   - 上报入口、匿名/登录兼容。
3. `analytics/service/BehaviorTrackingService.java`
   - 校验、去重、落库、同步 Redis。
4. `analytics/service/RealtimeFeatureService.java`
   - Redis Key 设计、实时特征聚合、降级。
5. `analytics/service/ProfileScheduler.java`
   - `@Scheduled` 薄壳。
6. `analytics/service/ProfileAggregationService.java`
   - 聚合流程、活跃分、标签、清理。
7. `analytics/service/UserProfileQueryService.java`
   - 画像查询、固定主库。
8. `frontend/src/views/admin/UserProfileListView.vue`
   - 后台画像列表与详情。

---

## 六、答辩时建议强调的三个亮点

1. **闭环完整**：不是只写一个上报接口，而是从采集、存储、实时特征、离线画像到后台展示全链路打通。
2. **工程可靠性**：幂等、降级、主库一致性、批量上报、可见时长统计，都是真实工程问题，不是 demo 级拼接。
3. **可扩展性**：事件类型枚举、JSON metadata、配置化窗口/权重、可重建画像，为后续推荐和机器学习留了扩展点。

---

## 七、一页纸速记

- 6 种事件：CLICK / LIKE / FAVORITE / SHARE / VIEW / DWELL
- 2 张表：behavior_event（明细）、user_profile（快照）
- 3 个 Redis Key：rt（每日计数）、interest（偏好）、last（最后活跃）
- 1 个定时任务：Spring @Scheduled，每 5 分钟
- 1 个实时接口：/api/v1/profile/me/features
- 1 个后台页：/admin/profiles
- 核心公式：点击×1 + 点赞×3 + 收藏×5 + 分享×4 + 浏览×0.5 + 停留（封顶 30）
- 关键保障：eventId 幂等、Redis 降级、主库查询、180 天保留

---

## 八、实时推荐与数据大屏补充（答辩新增）

### 1. 实时推荐落点

- 接口：`GET /api/v1/profile/me/recommendations`
- 代码：`analytics/service/RecommendationService.java`、`frontend/src/views/public/HomeView.vue`
- 策略优先级：Redis 实时特征（REALTIME）→ 画像快照（PROFILE）→ 热门兜底（POPULAR）
- 过滤：已购课程不推荐；排序：近期关注课程 > 偏好科目（按排名加权）> 热度/评分
- 页面：学员登录后首页出现「为你推荐」+ 实时兴趣标签，带推荐理由和「刷新推荐」按钮
- 可演示的实时性：点击/收藏某科目课程 → 首页刷新推荐，推荐科目随之变化

### 2. ECharts 与投屏

| 评分点 | 项目做法 |
|---|---|
| 投屏适配错乱 | 容器 `width: 100%`，`ResizeObserver` 监听尺寸自动 `resize()`；看板支持 Fullscreen API 全屏投屏，全屏放大字号和图表高度 |
| 内存泄漏 | `onBeforeUnmount` 中断观察器并 `chart.dispose()`；按需引入 ECharts 组件 |
| 动画重播 | `EChart.vue` 首次渲染保留动画，后续数据刷新默认关闭动画（`animateUpdate=false`），避免定时刷新整图重播 |
| 假连接 | 看板使用普通 HTTP 请求，不存在伪造 WebSocket 升级的假连接；若改为 SSE/WS 需校验握手状态与业务首包 |
| 断流静默定格 | 手动刷新 + 60 秒静默轮询；页面隐藏暂停、恢复可见补刷；请求失败保留上次数据并显示告警横幅、最近更新时间和「立即重试」按钮 |

### 3. 可能追问

- **为什么用轮询而不是 WebSocket？** 经营看板秒级实时性要求低，HTTP 轮询简单可靠、无长连接维护成本；若秒级要求再上 SSE/WebSocket，并配心跳、指数退避重连和过期标识。
- **全屏投屏怎么适配不同分辨率？** 根节点进入全屏后 CSS 自适应宽度 + ECharts ResizeObserver 自动 resize。
- **推荐算实时吗？** 特征来自 Redis 实时写入，接口查询直接读 Redis 窗口，行为发生后立即可见；画像聚合只是兜底与离线分析。
