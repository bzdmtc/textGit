# 智学考研项目代码目录树

> 说明：
> 1. 前两部分是你负责的答辩模块（RBAC 权限控制 + 数据大屏与实时推荐）的完整代码目录与注释。
> 2. 第三部分是整个项目的核心目录总览（省略 `node_modules`、`target`、`dist`、`screenshots`、上传产物等生成目录）。
> 3. 路径相对于项目根目录 `D:\smart_learning\smart_learning`。

---

## 一、RBAC 权限控制 代码目录树

```text
smart_learning/
├── src/main/java/com/example/smart_learning/
│   ├── auth/                                   # 登录认证模块
│   │   ├── controller/
│   │   │   └── AuthController.java             # 登录/验证码/邮箱登录/发码/注册/刷新/登出/me 接口 + IP 限流
│   │   ├── dto/
│   │   │   ├── CaptchaResponse.java            # 图形验证码响应（id + base64 图片）
│   │   │   ├── CodeSentResponse.java           # 验证码发送结果
│   │   │   ├── EmailCodeRequest.java           # 邮箱验证码请求
│   │   │   ├── EmailLoginRequest.java          # 邮箱验证码登录请求
│   │   │   ├── LoginRequest.java               # 账号密码登录请求（含验证码字段）
│   │   │   ├── MeResponse.java                 # 当前用户信息 + 权限 + 菜单 + 数据范围
│   │   │   ├── RefreshRequest.java             # 刷新令牌请求
│   │   │   ├── RegisterRequest.java            # 注册请求
│   │   │   ├── SmsCodeRequest.java             # 短信验证码请求
│   │   │   ├── TokenResponse.java              # access/refresh token 响应
│   │   │   └── UserProfile.java                # 用户基础资料 DTO
│   │   ├── entity/
│   │   │   └── RefreshToken.java               # 刷新令牌实体（只存 SHA-256 哈希/过期/撤销/轮换时间）
│   │   ├── repository/
│   │   │   └── RefreshTokenRepository.java     # 刷新令牌查询、按用户吊销
│   │   └── service/
│   │       ├── AuthService.java                # 登录/注册/刷新/登出核心逻辑（BCrypt、失败冷却、Token 签发）
│   │       ├── AuthThrottleService.java        # IP 级固定窗口限流（Redis）
│   │       ├── CaptchaService.java             # 图形验证码生成与一次性校验（Redis）
│   │       ├── EmailCodeSender.java            # 邮箱验证码发送
│   │       ├── MockSmsSender.java              # 模拟短信发送器（开发环境）
│   │       ├── SmsSender.java                  # 短信发送接口
│   │       └── VerificationCodeService.java    # 短信/邮箱验证码存储与校验（Redis）
│   │
│   ├── security/                               # Spring Security + JWT + 接口鉴权
│   │   ├── SecurityConfig.java                 # 过滤链、白名单、无状态、401/403、BCrypt、CORS
│   │   ├── JwtService.java                     # Access Token 签发与解析（HMAC、sub/account/pv/type/jti）
│   │   ├── JwtAuthenticationFilter.java        # Bearer 解析 → 加载用户 → 写入 SecurityContext
│   │   ├── LoginUser.java                      # UserDetails 实现，权限转 GrantedAuthority
│   │   ├── UserDetailsServiceImpl.java         # 按账号/ID/手机/邮箱加载用户并组装权限快照
│   │   ├── RequiresPriv.java                   # 自定义权限注解 @RequiresPriv(module, method)
│   │   ├── PrivilegeInterceptor.java           # 拦截 @RequiresPriv 做接口权限校验
│   │   ├── SecurityUtils.java                  # 获取当前登录用户/用户 ID
│   │   ├── RestAuthEntryPoint.java             # 未认证统一返回 401 JSON
│   │   └── RestAccessDeniedHandler.java        # 无权限统一返回 403 JSON
│   │
│   ├── permission/                             # RBAC 权限管理（用户-分组-权限点、数据范围、审计）
│   │   ├── controller/
│   │   │   ├── GroupAdminController.java       # 权限分组增删改查/分配权限/组内用户
│   │   │   ├── PrivAdminController.java        # 权限点列表/树
│   │   │   ├── UserAdminController.java        # 用户管理（新增/编辑/状态/分组/权限视图/活跃）
│   │   │   ├── PositionAdminController.java    # 职位字典（绑定默认分组）
│   │   │   └── AuditAdminController.java       # 审计日志查询/目标类型
│   │   ├── dto/
│   │   │   ├── GroupDto.java                   # 分组 DTO
│   │   │   ├── GroupPrivRequest.java           # 分组授权请求
│   │   │   ├── GroupRequest.java               # 分组新增/编辑请求
│   │   │   ├── GroupUserDto.java               # 组内用户 DTO
│   │   │   ├── MenuItem.java                   # 动态菜单项
│   │   │   ├── PermissionSnapshot.java         # 权限快照（rights/menus/groupCodes/dataScope/limited/privVersion）
│   │   │   ├── PositionDto.java                # 职位 DTO
│   │   │   ├── PositionRequest.java            # 职位新增/编辑请求
│   │   │   ├── PositionStatusRequest.java      # 职位状态请求
│   │   │   ├── PrivDto.java                    # 权限点 DTO
│   │   │   ├── UserActivityDto.java            # 用户活跃数据 DTO
│   │   │   ├── UserCreateRequest.java          # 新增用户请求
│   │   │   ├── UserDto.java                    # 用户 DTO
│   │   │   ├── UserGroupRequest.java           # 用户分组分配请求
│   │   │   ├── UserPermissionView.java         # 用户有效权限视图
│   │   │   ├── UserStatusRequest.java          # 用户状态请求
│   │   │   └── UserUpdateRequest.java          # 编辑用户请求
│   │   ├── entity/
│   │   │   ├── SysGroup.java                   # 权限分组（角色）实体
│   │   │   ├── SysGroupPriv.java               # 分组-权限关系
│   │   │   ├── SysPriv.java                    # 权限点字典（module+method）
│   │   │   ├── SysUserGroup.java               # 用户-分组关系
│   │   │   ├── SysPosition.java                # 职位字典（绑定默认分组）
│   │   │   ├── SysDept.java                    # 部门（预留）
│   │   │   └── SysAuditLog.java                # 审计日志实体
│   │   ├── repository/
│   │   │   ├── SysGroupRepository.java
│   │   │   ├── SysGroupPrivRepository.java
│   │   │   ├── SysPrivRepository.java
│   │   │   ├── SysUserGroupRepository.java
│   │   │   ├── SysPositionRepository.java
│   │   │   ├── SysAuditLogRepository.java
│   │   │   └── UserActivityRepository.java     # 用户活跃数据聚合查询
│   │   └── service/
│   │       ├── PermissionService.java          # 权限并集/菜单/数据范围/版本号 Caffeine 缓存
│   │       ├── GroupService.java               # 分组 CRUD/授权/停用/缓存失效/审计
│   │       ├── UserAdminService.java           # 用户 CRUD/分组/职位默认分组/审计
│   │       ├── PositionService.java            # 职位字典维护
│   │       ├── PrivService.java                # 权限点查询
│   │       ├── PrivilegeRegistry.java          # 代码声明所有权限点（启动同步来源）
│   │       ├── PrivilegeSyncService.java       # 启动同步权限点到 sys_priv
│   │       ├── DataScopeService.java           # 数据范围 ALL/OWN/SELF 校验
│   │       └── AuditService.java               # 审计日志写入与查询
│   │
│   ├── user/                                   # 用户实体与仓库（被认证/RBAC 复用）
│   │   ├── entity/SysUser.java                 # 用户实体（priv_version、status、position 等）
│   │   └── repository/SysUserRepository.java   # 用户查询、priv_version 递增
│   │
│   ├── config/
│   │   └── WebConfig.java                      # 注册 PrivilegeInterceptor 到 /api/**、/uploads 静态映射
│   │
│   └── common/
│       ├── api/ApiResponse.java                # 统一响应包装
│       └── error/GlobalExceptionHandler.java   # 业务异常/参数校验/403/401/500 统一处理
│
├── src/main/resources/
│   ├── application.yml                         # JWT access/refresh TTL、数据源等配置
│   └── db/migration/
│       ├── V1__rbac_schema.sql                 # sys_user/sys_group/sys_priv/关系表/审计表/refresh_token
│       ├── V2__rbac_seed.sql                   # 内置分组、权限点、演示账号
│       ├── V8__user_position.sql               # sys_user.position
│       ├── V9__user_position_seed.sql          # 用户职位种子
│       ├── V16__group_description.sql          # sys_group.description
│       ├── V17__group_description_seed.sql     # 分组描述种子
│       ├── V18__position_schema.sql            # sys_position 职位字典
│       └── V19__position_seed.sql              # 内置职位与默认分组
│
├── src/test/java/com/example/smart_learning/
│   ├── security/JwtServiceTest.java            # JWT 签发/解析/过期/篡改单测
│   └── permission/PermissionServiceTest.java   # 多分组并集、最高数据范围、空权限单测
│
├── frontend/src/
│   ├── api/
│   │   ├── auth.ts                             # 登录/注册/验证码/刷新/登出/me 接口封装
│   │   ├── http.ts                             # Bearer 注入 + 401 单飞刷新重试 + Token 存取
│   │   ├── permission.ts                       # 分组/权限点/用户管理 API
│   │   └── user.ts / system.ts                 # 用户/系统相关 API
│   ├── stores/auth.ts                          # 登录态、rights、menus、hasPriv、adminHomePath
│   ├── directives/privilege.ts                 # v-priv 按钮权限指令
│   ├── router/index.ts                         # 路由守卫（requiresAuth、meta.priv、/403）
│   ├── layouts/AdminLayout.vue                 # 后台框架：动态菜单渲染、退出登录
│   └── views/
│       ├── LoginView.vue                       # 登录/注册页（账号密码、邮箱验证码、图形验证码）
│       ├── ForbiddenView.vue                   # 403 页面
│       └── admin/
│           ├── GroupListView.vue               # 权限分组管理页（增删改、分配权限、组内用户）
│           ├── UserListView.vue                # 用户管理页（职位/分组、状态、活跃数据）
│           └── AuditLogView.vue                # 审计日志页
│
└── docs/
    ├── permission.md                           # RBAC 设计说明
    ├── rbac-defense.md                         # RBAC 答辩材料（含 Q&A、演示流程）
    └── rbac-speech.md                          # RBAC 答辩演讲稿
```

---

## 二、数据大屏与实时推荐 代码目录树

```text
smart_learning/
├── src/main/java/com/example/smart_learning/
│   ├── analytics/                              # 埋点采集、实时特征、画像、推荐
│   │   ├── controller/
│   │   │   ├── TrackController.java            # POST /api/v1/track/events 埋点批量上报
│   │   │   ├── ProfileFeatureController.java   # GET /profile/me/features 实时特征 + /me/recommendations 实时推荐
│   │   │   └── UserProfileAdminController.java # 后台画像分页/详情/手动聚合
│   │   ├── domain/
│   │   │   ├── BehaviorEventType.java          # 事件类型枚举与活跃分权重
│   │   │   └── ProfileScoreCalculator.java     # 活跃分纯函数（停留封顶 30）
│   │   ├── dto/
│   │   │   ├── TrackBatchRequest.java          # 批量上报请求（≤100 条）
│   │   │   ├── TrackEventRequest.java          # 单条事件请求
│   │   │   ├── TrackResponse.java              # 去重后实际入库条数
│   │   │   ├── RealtimeFeatureDto.java         # 实时特征响应（计数/停留/活跃分/Top 科目与内容）
│   │   │   ├── AffinityDto.java                # 内容偏好（targetType/targetId/score）
│   │   │   ├── RecommendationDto.java          # 推荐结果（strategy/偏好科目/推荐项）
│   │   │   ├── RecommendedCourseDto.java       # 推荐课程 + 推荐理由 + 命中科目
│   │   │   ├── UserProfileDto.java             # 画像列表 DTO
│   │   │   └── UserProfileDetailDto.java       # 画像详情（快照 + 实时特征）
│   │   ├── entity/
│   │   │   ├── BehaviorEvent.java              # behavior_event 原始事件实体
│   │   │   └── UserProfile.java                # user_profile 画像快照实体
│   │   ├── repository/
│   │   │   ├── BehaviorEventRepository.java    # 去重判断、按类型/科目/内容聚合、清理过期事件
│   │   │   └── UserProfileRepository.java      # 画像分页/按用户查询
│   │   └── service/
│   │       ├── BehaviorTrackingService.java    # 校验、两层去重、主库批量落库、调用实时特征
│   │       ├── RealtimeFeatureService.java     # Redis 三组 Key 写入/读取/降级（rt、interest、last）
│   │       ├── ProfileScheduler.java           # @Scheduled 薄壳（默认 5 分钟）
│   │       ├── ProfileAggregationService.java  # 独立 @Master @Transactional 聚合画像、算分、打标签、清理
│   │       ├── UserProfileQueryService.java    # 画像分页/详情/我的实时特征（固定主库）
│   │       └── RecommendationService.java      # 基于实时特征/画像/热门的课程推荐（排除已购）
│   │
│   └── stats/                                  # 数据大屏后端统计
│       ├── controller/
│       │   └── StatsController.java            # GET /api/v1/admin/stats/dashboard?days=7|14|30
│       ├── dto/
│       │   ├── DashboardDto.java               # 看板整体响应
│       │   ├── SummaryDto.java                 # 今日/累计经营指标
│       │   ├── TrendPointDto.java              # 每日趋势点
│       │   ├── HotCourseDto.java               # 热销课程 TOP6
│       │   └── NamedCountDto.java              # 订单状态分布
│       ├── repository/
│       │   └── StatsRepository.java            # 订单/用户/选课/退款统计 SQL
│       └── service/
│           └── StatsService.java               # 北京时间自然日切分、UTC 转换、@Master 查询
│
├── src/main/resources/db/migration/
│   └── V24__analytics_schema.sql               # behavior_event、user_profile 表/索引 + analytics:browse 权限与菜单
│
├── src/test/java/com/example/smart_learning/analytics/
│   ├── ProfileScoreCalculatorTest.java         # 活跃分权重/停留封顶单测
│   └── RecommendationServiceTest.java          # 实时推荐排序、过滤已购、热门兜底单测
│
├── frontend/src/
│   ├── utils/
│   │   ├── track.ts                            # 前端埋点 SDK：VIEW/DWELL/CLICK、批量队列、keepalive、eventId
│   │   └── format.ts                           # 金额/时间/状态格式化
│   ├── api/
│   │   ├── analytics.ts                        # 画像/实时特征/实时推荐接口封装
│   │   └── stats.ts                            # 看板数据接口封装
│   ├── components/
│   │   ├── EChart.vue                          # ECharts 按需引入、ResizeObserver、dispose、防动画重播
│   │   ├── CourseCard.vue                      # 课程卡片（埋点属性 + 推荐理由）
│   │   └── public/                             # 前台通用组件（PageHero/FilterPanel/SectionHeading/卡片等）
│   ├── types.ts                                # RealtimeFeature/AnalyticsProfile/RecommendationResult 等类型
│   └── views/
│       ├── admin/
│       │   ├── DashboardView.vue               # 数据看板：指标卡 + 4 张 ECharts 图 + 全屏投屏/自动刷新/断流提示
│       │   └── UserProfileListView.vue         # 后台用户画像页（列表 + 详情抽屉 + 立即聚合）
│       └── public/
│           ├── HomeView.vue                    # 首页（登录后的「为你推荐」+ 实时兴趣标签）
│           ├── CourseDetailView.vue            # 课程详情（补全埋点上下文、收藏/分享上报）
│           └── LearnView.vue                   # 学习页（收藏成功上报）
│
├── scripts/
│   └── analytics-demo.mjs                      # 埋点/实时特征/手动聚合演示脚本
│
└── docs/
    ├── analytics.md                            # 埋点采集与用户画像设计文档（含实时推荐、大屏增强）
    ├── analytics-defense.md                    # 埋点/画像/推荐/大屏答辩材料与 Q&A
    ├── analytics-speech.md                     # 埋点与用户画像答辩演讲稿
    └── analytics-code-walkthrough.md           # 埋点模块代码走查
```

---

## 三、整个项目核心目录总览（精简）

```text
smart_learning/
├── pom.xml                                     # Maven 后端依赖与构建
├── mvnw / mvnw.cmd                             # Maven Wrapper
├── docker-compose.yml                          # Redis / Kafka / Elasticsearch 中间件
├── docker/                                     # 中间件镜像构建文件
├── application-local.yml(.example)             # 本地私有配置（数据库/Redis/JWT/邮箱/AI Key）
├── README.md                                   # 项目说明与启动/演示文档
│
├── src/
│   ├── main/
│   │   ├── java/com/example/smart_learning/
│   │   │   ├── SmartLearningApplication.java   # 启动类
│   │   │   ├── common/                         # 统一响应、异常、主从数据源路由、TraceId
│   │   │   ├── config/                         # WebMvc、数据源、AOP、OpenAPI 配置
│   │   │   ├── security/                       # 认证与接口鉴权（JWT/Security/RequiresPriv）
│   │   │   ├── auth/                           # 登录、验证码、注册、刷新令牌
│   │   │   ├── permission/                     # RBAC 分组/权限点/用户/职位/审计、数据范围
│   │   │   ├── user/                           # 用户实体与仓库
│   │   │   ├── course/                         # 课程、章节、课时、讲师
│   │   │   ├── content/                        # 文章、资料、Banner
│   │   │   ├── coupon/                         # 优惠券
│   │   │   ├── order/                          # 订单
│   │   │   ├── payment/                        # 模拟支付渠道与流水
│   │   │   ├── enrollment/                     # 选课/学习权限
│   │   │   ├── seckill/                        # 秒杀（Redis Lua + Kafka）
│   │   │   ├── learn/                          # 学习进度、笔记、收藏、评价
│   │   │   ├── question/                       # 题库
│   │   │   ├── exam/                           # 试卷、考试、错题本
│   │   │   ├── university/                     # 院校、专业、分数线、报录比
│   │   │   ├── stats/                          # 数据看板统计
│   │   │   ├── analytics/                      # 埋点、实时特征、画像、实时推荐
│   │   │   ├── search/                         # ES 全文搜索与语义检索
│   │   │   ├── chat/                           # 实时聊天、智能客服、WebSocket
│   │   │   ├── storage/                        # 本地文件上传与访问
│   │   │   ├── publicapi/                      # 前台公开接口汇总
│   │   │   └── system/                         # 系统路由检查等接口
│   │   └── resources/
│   │       ├── application.yml                 # 应用配置
│   │       ├── db/migration/V1~V24*.sql        # Flyway 建表与种子数据迁移
│   │       └── search/                         # ES 索引定义 JSON
│   └── test/java/com/example/smart_learning/   # 单元测试（JWT、权限、评分、判题、订单状态机等）
│
├── frontend/
│   ├── package.json / vite.config.ts / tsconfig*.json
│   ├── public/                                 # favicon、图标、seed 图片/资料
│   ├── scripts/                                # UI 冒烟与截图脚本
│   └── src/
│       ├── main.ts / App.vue / style.css / types.ts
│       ├── api/                                # 各业务模块接口封装
│       ├── assets/                             # 静态资源
│       ├── components/                         # 通用组件（EChart、CourseCard、public/*、chat/*）
│       ├── directives/                         # v-priv 权限指令
│       ├── layouts/                            # PublicLayout、AdminLayout
│       ├── router/                             # 路由与守卫
│       ├── stores/                             # Pinia（auth、chat）
│       ├── utils/                              # 格式化、埋点 SDK
│       └── views/
│           ├── LoginView.vue / ForbiddenView.vue / NotFoundView.vue
│           ├── public/                         # 前台页面（首页、课程、院校、题库、资讯、资料、秒杀、个人中心等）
│           └── admin/                          # 后台页面（看板、分组、用户、课程、订单、题库、院校、画像等）
│
├── scripts/                                    # 冒烟测试、数据补充、从库同步、埋点演示脚本
├── docs/                                       # 设计文档、答辩材料与演讲稿
└── uploads/                                    # 本地上传文件目录
```
