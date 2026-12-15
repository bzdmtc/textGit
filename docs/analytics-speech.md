# 埋点与用户画像 答辩演讲稿

> 预计 9–11 分钟。  
> 【】内是动作提示，不用念出来。  
> 如果时间紧：第二部分只讲校验、去重、落库三件事；第五部分只讲公式和封顶。

---

## 开场（约 40 秒）

各位老师好，我汇报的部分是智学考研平台的埋点采集与用户画像模块。

这个模块要解决的问题是：平台已经积累了课程、题库、院校、订单这些业务数据，但我们并不清楚用户真正看了什么、喜欢什么、停留了多久。比如一个学员反复看数学课、收藏课程、分享给同学，另一个学员只是快速浏览，这两种人应该被区分开。

所以我的目标不是简单记日志，而是把用户行为从产生、上报、存储、实时计算、定时聚合，一直到后台展示，做成一条完整链路。下面我按代码链路分六个部分汇报。

---

## 一、前端采集：track.ts（约 1.5 分钟）

【切到 `frontend/src/utils/track.ts`】

第一部分是采集层，代码在 `frontend/src/utils/track.ts`。

采集分三种方式。

第一种是自动采集。路由切换时，`installTracking` 通过 `router.afterEach`，在进入页面时上报 VIEW，在离开页面时上报 DWELL。停留时长只在页面可见时计时，切到后台会暂停，页面关闭时用 keepalive 发送。

第二种是点击采集。我在 document 上做了一层点击委托，只采集带 `data-track-click` 属性的元素。比如课程卡片，带上课程 ID 和科目，点击就自动上报 CLICK，不会把全站所有点击都记下来。

第三种是业务显式上报。收藏成功、分享成功之后，业务代码主动调用 `track('FAVORITE')` 或 `track('SHARE')`。这样能保证“点了但没成功”的行为不会被误算成兴趣。

采集之后不是每一条都发请求，而是先进入队列：满 20 条立即发送，否则每 2 秒批量发送。页面卸载时用 `fetch` 的 `keepalive`，发送失败的事件会回到队列重试。

幂等是在入队时保证的：每条事件生成一个客户端 UUID 作为 `eventId`，重试时复用同一个 ID。后端再用数据库唯一索引兜底，所以网络重试不会重复计数。

另外我排除了 `/admin` 和 `/login`，避免管理员浏览污染学员画像。

---

## 二、上报与落库：TrackController + BehaviorTrackingService（约 2 分钟）

【切到 `TrackController.java` 和 `BehaviorTrackingService.java`】

第二部分是服务端接收和落库。

入口是 `TrackController` 的 `POST /api/v1/track/events`。Controller 本身很薄，只做参数校验和响应包装。安全配置里放行了 `/api/v1/track/**`，所以匿名页面也能上报；如果请求带了 JWT，`BehaviorTrackingService` 会通过 `SecurityUtils.currentUserId()` 拿到当前用户，把事件归集到 `userId`。

核心逻辑在 `BehaviorTrackingService`。

第一，校验事件类型。`BehaviorEventType` 是一个白名单枚举，只允许 CLICK、LIKE、FAVORITE、SHARE、VIEW、DWELL，非法类型直接拒绝，防止脏数据进入画像。

第二，去重。服务端先做批内去重，再查数据库的 `event_id` 是否存在，两层都通过才会插入。

第三，组装实体。事件时间用服务端的 `LocalDateTime.now(ZoneOffset.UTC)`，不用前端时间，避免伪造；只有 DWELL 保留 `durationMs`，其他事件忽略时长；metadata 统一序列化成 JSON。

第四，批量落库。整个方法加了 `@Transactional`，`saveAll` 要么全成功要么全失败；类上加了 `@Master`，保证埋点写主库，不受主从延迟影响。

落库成功后，同步调用 `RealtimeFeatureService.record`，更新 Redis 实时特征。

---

## 三、实时特征：Redis 三个 Key（约 2 分钟）

【切到 `RealtimeFeatureService.java`】

第三部分是 Redis 实时特征。

我设计了三个 Key。

第一个是 `analytics:rt:{userId}:{yyyyMMdd}`，Hash 结构，每天一个。字段是事件类型，值是次数；DWELL 还会额外累计一个 `DWELL_MS` 字段。TTL 是 32 天。

第二个是 `analytics:interest:{userId}`，ZSet 结构，保存科目和内容偏好，成员形如 `SUBJECT:政治` 或 `TARGET:COURSE:1`，按事件类型加权累加，TTL 是 60 天。

第三个是 `analytics:last:{userId}`，保存最后活跃时间。

写入时，事件落库后立刻对这些 Key 做 HINCRBY、ZINCRBY。读取时，`snapshot` 方法汇总最近 N 天的每日 Hash，再取偏好 ZSet 的 Top 科目和 Top 内容，最后算出活跃分返回。

这里的关键设计是降级：所有 Redis 操作都包在 try/catch 里，Redis 不可用时只打一条 warn 日志，埋点仍然成功落库；实时特征接口返回空窗口，但不会让主链路失败。也就是说，缓存可以丢，事实数据不能丢。

---

## 四、定时聚合：Scheduler + AggregationService（约 2 分钟）

【切到 `ProfileScheduler.java` 和 `ProfileAggregationService.java`】

第四部分是离线画像。

实时特征解决“刚发生的行为立刻可见”，但稳定的画像需要定时聚合，所以用 Spring 的 `@Scheduled`。

入口是 `ProfileScheduler`，默认每 5 分钟触发一次，间隔可以通过 `app.analytics.scheduler-fixed-delay-ms` 配置。它本身只负责触发，真正的聚合逻辑放在独立的 `ProfileAggregationService`，这样 `@Master` 和 `@Transactional` 才能经过 Spring 代理生效，避免调度线程直接调用同类事务方法导致数据源路由错误。这也是项目里交易定时任务一直沿用的模式。

聚合流程是：

第一步，找出最近 30 天有行为的用户。  
第二步，对每个用户汇总全量计数、停留秒数、活跃天数、最后活跃时间。  
第三步，取 30 天窗口内的 Top 5 科目和 Top 10 内容。  
第四步，用最近 7 天的数据库明细计算活跃分。  
第五步，生成规则标签，upsert 到 `user_profile`。  
第六步，清理 180 天前的原始事件。

这里我特意让活跃分从数据库算，而不是从 Redis 算。因为 Redis 可能重启、过期、被清理，而画像需要可重建、可解释；实时接口用 Redis 是为了低延迟，画像快照用数据库是为了稳定。

---

## 五、活跃分与标签：ProfileScoreCalculator（约 1.5 分钟）

【切到 `ProfileScoreCalculator.java`】

第五部分是活跃分公式。

公式是：

```text
点击×1 + 点赞×3 + 收藏×5 + 分享×4 + 浏览×0.5
+ min(停留分钟×0.2, 30)
```

为什么这样设计：收藏和分享是主动行为，权重要高于浏览；停留时长单独折算，每分钟 0.2 分，但封顶 30 分，防止用户挂机刷分。这个计算放在 `ProfileScoreCalculator` 里，是一个纯函数，方便单元测试和调参。

举个例子：演示用的学员有 2 次点击、1 次点赞、3 次收藏、1 次分享、2 次浏览、1 小时停留，算出来是 37 分。

标签也是规则驱动的：停留超过 1 小时是“深度学习”，收藏 3 次以上是“收藏党”，点赞加收藏加分享超过 5 次是“互动活跃”，活跃 7 天以上是“高活跃”，浏览点击多但停留短是“浏览型”，事件很少的是“新用户”。这些标签可解释、可调整，后续也可以替换成聚类或机器学习。

---

## 六、查询与后台展示：UserProfileQueryService + 页面（约 1.5 分钟）

【切到 `UserProfileQueryService.java`，再切到后台 `/admin/profiles` 页面】

最后是查询和展示。

`UserProfileQueryService` 提供三个能力：后台分页、画像详情、当前用户实时特征。类上加了 `@Master`，保证刚聚合的画像立刻能查到，避免从库延迟。分页时先查画像，再批量查用户信息，避免 N+1 查询。

后台接口是 `UserProfileAdminController`，列表、详情、手动聚合都需要 `analytics:browse` 权限。前端在 `/admin/profiles` 页面展示：列表有行为总量、收藏、分享、停留、活跃天数、偏好科目、活跃分；详情抽屉展示画像标签、内容偏好，以及 Redis 实时特征。

我还加了一个“立即聚合”按钮，演示时不用等 5 分钟，点一下就能刷新画像。

从演示结果可以看到：`admin` 是浏览型画像，`student` 是收藏党、互动活跃、深度学习画像，两者的行为模式和标签明显不同。这说明这套埋点和画像确实能把不同用户区分开。

---

## 结尾（约 30 秒）

总结一下：这个模块完成了从采集、上报、落库、实时特征、定时聚合到后台展示的完整闭环，重点解决了幂等、降级、主库一致性和画像可重建这几个工程问题。

我的汇报到这里，请各位老师批评指正，谢谢。

---

## 附：时间紧时的删减建议

- 第一部分保留：三种采集方式 + 批量 + eventId 幂等。
- 第二部分保留：白名单校验 + 两层去重 + `@Master/@Transactional`。
- 第三部分保留：三个 Key + Redis 降级。
- 第四部分保留：5 分钟定时 + 30/7/180 三个窗口 + 活跃分从 DB 算。
- 第五部分保留：公式 + 封顶 30。
- 第六部分保留：`analytics:browse` + 后台两个画像对比。
