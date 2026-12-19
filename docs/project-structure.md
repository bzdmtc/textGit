# 项目代码地图

> 本文件随模块交付持续更新。当前覆盖 **模块 1–7**（系统底座、课程与内容、交易、秒杀、学习、题库与考试、院校与看板）与**实时聊天**、**埋点与用户画像**、**全文搜索**。

## 一、目录树


```text
smart_learning/
├── pom.xml                                # 后端依赖与构建
├── README.md                              # 启动、演示账号、接口入口
├── docker-compose.yml                     # Redis（6380）+ Kafka（KRaft 单节点）
├── docs/
│   ├── project-structure.md               # 本文件：代码地图
│   ├── permission.md                      # 禅道式权限设计
│   ├── read-write-splitting.md            # 主从读写分离设计
│   ├── seckill.md                         # 秒杀：Redis/Kafka/库存对账
│   ├── learn.md                           # 学习：进度/笔记/收藏/评价审核
│   ├── practice.md                        # 题库：判分/套卷/错题本/权限
│   ├── university-stats.md                # 院校库、数据看板、用户活跃与审计
│   ├── analytics.md                       # 埋点采集、Redis 实时特征、定时画像
│   ├── search.md                          # Elasticsearch 全文搜索、深分页、语义检索
│   ├── 实时聊天说明.md                     # WebSocket 聊天实现说明
│   └── chat-history-2026-11-25.md         # 本次项目会话记录
├── scripts/
│   ├── init-databases.sql                 # 建库、账号、权限
│   ├── sync-read-db.sql                   # 开发环境主库→从库同步
│   └── reset-practice-data.sql            # 重置练习/考试与冒烟题目试卷
├── src/main/java/com/example/smart_learning/
│   ├── SmartLearningApplication.java      # 启动类
│   ├── common/
│   │   ├── api/                           # ApiResponse、PageResult
│   │   ├── datasource/                    # 路由键、ThreadLocal、@Master/@ReadOnly、RoutingDataSource
│   │   ├── domain/                        # BaseEntity（created_at/updated_at）
│   │   ├── error/                         # ErrorCode、BusinessException、全局异常
│   │   └── web/                           # TraceIdFilter
│   ├── config/
│   │   ├── DataSourceProperties.java      # 主/从 Hikari 配置
│   │   ├── ReadWriteDataSourceConfig.java # 主从 DataSource + Flyway（仅主库）
│   │   ├── DataSourceRoutingAspect.java   # @Master/@ReadOnly 路由切面
│   │   ├── WebConfig.java                 # 权限拦截器注册
│   │   ├── OpenApiConfig.java             # Swagger Bearer 配置
│   │   └── AopConfig.java                 # AspectJ 代理
│   ├── security/
│   │   ├── SecurityConfig.java            # Security 7 Lambda DSL、CORS、放行清单
│   │   ├── JwtService.java                # access token 签发/解析
│   │   ├── JwtAuthenticationFilter.java   # Bearer 认证过滤器
│   │   ├── LoginUser.java                 # UserDetails + 权限快照
│   │   ├── UserDetailsServiceImpl.java    # 用户/权限加载（强制主库）
│   │   ├── RequiresPriv.java              # 控制器权限注解
│   │   ├── PrivilegeInterceptor.java      # 方法级权限拦截
│   │   ├── RestAuthEntryPoint.java        # 401 JSON
│   │   ├── RestAccessDeniedHandler.java   # 403 JSON
│   │   └── SecurityUtils.java             # 当前登录用户
│   ├── auth/
│   │   ├── controller/AuthController.java # 登录/注册/图形验证码/刷新/登出/me
│   │   ├── dto/                           # 登录/注册/图形验证码 DTO、Token、MeResponse
│   │   ├── entity/RefreshToken.java       # refresh token 持久化
│   │   ├── repository/RefreshTokenRepository.java
│   │   └── service/
│   │       ├── AuthService.java           # 账号密码/邮箱验证码登录、验证码注册、失败冷却、令牌轮换
│   │       ├── VerificationCodeService.java # Redis 验证码/限流/错误次数
│   │       ├── CaptchaService.java        # 图形验证码生成/一次性校验
│   │       ├── AuthThrottleService.java   # 登录/发码/注册的 IP 级限流
│   │       ├── SmsSender.java             # 短信发送抽象（手机号注册验证码）
│   │       ├── MockSmsSender.java         # 模拟短信（日志）
│   │       └── EmailCodeSender.java       # 邮件验证码（SMTP，发件人=登录账号）
│   ├── permission/
│   │   ├── controller/                    # 分组、权限字典、用户、审计接口
│   │   ├── dto/                           # Group/Priv/User/PermissionSnapshot 等
│   │   ├── entity/                        # sys_group/sys_user_group/sys_priv/sys_group_priv/sys_dept/sys_audit_log
│   │   ├── repository/                    # JPA Repository
│   │   └── service/
│   │       ├── PrivilegeRegistry.java     # 代码声明的权限点清单
│   │       ├── PrivilegeSyncService.java  # 启动同步 sys_priv，废弃标记
│   │       ├── PermissionService.java     # 分组权限并集、数据范围、Caffeine 快照
│   │       ├── GroupService.java          # 分组 CRUD + 整组授权 + 版本递增
│   │       ├── UserAdminService.java      # 用户分页/创建/编辑/分组分配
│   │       ├── PrivService.java           # 权限字典
│   │       ├── DataScopeService.java      # ALL/OWN/SELF 数据范围判断
│   │       └── AuditService.java          # 权限变更审计
│   ├── user/
│   │   ├── entity/SysUser.java            # sys_user
│   │   └── repository/SysUserRepository.java
│   ├── chat/
│   │   ├── controller/                    # 学员聊天、客服会话工作台接口
│   │   ├── dto/ChatDtos.java              # 联系人/会话/消息 DTO
│   │   ├── entity/                        # chat_conversation、chat_message
│   │   ├── repository/                    # 会话/消息 Repository
│   │   ├── service/                       # ChatService、在线状态、WS ticket
│   │   └── ws/                            # /ws/chat 握手、会话注册、消息处理
│   ├── analytics/
│   │   ├── controller/                    # 埋点上报、我的实时特征、后台画像查询/手动聚合
│   │   ├── domain/                        # 事件类型、活跃分纯函数
│   │   ├── dto/                           # Track/RealtimeFeature/UserProfile DTO
│   │   ├── entity/                        # behavior_event、user_profile
│   │   ├── repository/                    # 行为明细聚合、画像分页
│   │   └── service/                       # 埋点写入、Redis 实时特征、定时聚合、画像查询
│   ├── search/
│   │   ├── config/                        # SearchProperties、SearchConfig
│   │   ├── document/                      # Course/University/DemoPage 索引文档
│   │   ├── dto/                           # Search/Suggest/DeepPage/Rebuild DTO
│   │   ├── service/                       # 检索、联想、索引维护、深分页、语义 embedding
│   │   ├── sync/                          # Canal binlog → Kafka search-sync 消费
│   │   └── controller/                    # 公开搜索/联想、后台重建/造数
│   └── system/controller/SystemController.java # 主/从路由自检、Kafka 生产者冒烟
├── src/main/resources/
│   ├── application.yml                    # 数据源、Redis、Kafka、ES、JWT、邮件
│   ├── search/                            # course/university/demo 索引 mapping JSON
│   └── db/migration/
│       ├── V1__rbac_schema.sql            # 权限/用户/令牌表
│       ├── V2__rbac_seed.sql              # 分组、权限、演示账号
│       ├── ...                            # V3–V21 见第五节迁移对照
│       ├── V22__chat_schema.sql           # 聊天表 + 客服账号/权限
│       ├── V23__llm_setting.sql           # 智能客服模型设置
│       └── V24__analytics_schema.sql      # 行为事件、用户画像、analytics 权限
└── src/test/                              # 集成测试（随模块补充）
```

前端：

```text
frontend/
├── vite.config.ts                         # /api、/uploads 代理到 8080，/ws 代理 WebSocket
├── scripts/                               # Playwright UI 冒烟脚本
│   └── lib/auth-helper.cjs                # 冒烟登录共用逻辑（图形验证码、Redis 端口/密码读取）
├── src/
│   ├── main.ts                            # Vue/Pinia/Element Plus/路由/指令/埋点安装
│   ├── App.vue
│   ├── types.ts                           # 前后端 DTO 类型
│   ├── api/
│   │   ├── http.ts                        # Axios、Token、401 自动刷新
│   │   ├── auth.ts                        # 登录/注册/图形验证码/me
│   │   ├── permission.ts                  # 分组/权限点
│   │   ├── user.ts                        # 用户/审计
│   │   ├── chat.ts                        # 联系人/会话/消息/WS ticket
│   │   ├── analytics.ts                   # 后台画像 / 我的实时特征
│   │   ├── search.ts                      # 全文搜索/联想
│   │   └── system.ts                      # 路由自检
│   ├── components/chat/ChatWidget.vue     # 学员端在线咨询浮窗
│   ├── stores/auth.ts                     # 登录态、权限、菜单
│   ├── stores/chat.ts                     # 聊天会话、消息、在线状态、WS 重连
│   ├── directives/privilege.ts            # v-priv 按钮权限
│   ├── router/index.ts                    # 路由守卫
│   ├── utils/track.ts                     # 自动 VIEW/DWELL/CLICK，批量上报
│   ├── layouts/AdminLayout.vue            # 后台布局/动态菜单
│   ├── layouts/PublicLayout.vue           # 前台布局/顶部全局搜索
│   └── views/
│       ├── LoginView.vue                  # 登录（账号密码/邮箱验证码，均需图形验证码）/注册
│       ├── ForbiddenView.vue
│       ├── NotFoundView.vue
│       ├── public/SearchView.vue          # 全局搜索结果页
│       └── admin/
│           ├── DashboardView.vue          # 概览 + 读写路由自检
│           ├── GroupListView.vue          # 权限分组/权限树
│           ├── UserListView.vue           # 用户/分组/权限预览
│           ├── ChatConsoleView.vue        # 客服/老师会话工作台
│           ├── UserProfileListView.vue    # 用户画像列表 + 详情抽屉
│           └── AuditLogView.vue           # 审计日志
```

## 二、路径 ↔ 模块/功能对照

| 路径/文件 | 模块 | 功能 | 关联接口/表/页面 |
|---|---|---|---|
| `config/ReadWriteDataSourceConfig` | 系统底座 | 主从数据源、Flyway 仅主库 | `application.yml`、`smart_learning_read` |
| `common/datasource/RoutingDataSource` | 系统底座 | 按事务只读标记路由，从库故障回退主库 | `/api/v1/system/route-check/*` |
| `system/controller/SystemController` | 系统底座 | 读写路由自检、Kafka 生产者冒烟 | `/api/v1/system/kafka-check` |
| `security/JwtAuthenticationFilter` | 认证 | Bearer 解析、加载权限 | `Authorization` 头、`sys_user` |
| `auth/service/AuthService` | 认证 | 账号密码/邮箱验证码登录、验证码注册、失败逐级冷却、刷新轮换 | `/api/v1/auth/*`、`refresh_token` |
| `auth/service/VerificationCodeService` | 认证 | Redis 验证码、限流、错误次数 | `auth:code:*`、`auth:send:*` |
| `auth/service/CaptchaService` | 认证 | 图形验证码生成与一次性校验，登录必填、注册不需要 | `/api/v1/auth/captcha`、`auth:captcha:*` |
| `auth/service/AuthThrottleService` | 认证 | 登录/发码/注册的 IP 级限流 | `auth:throttle:*` |
| `permission/service/PrivilegeSyncService` | 权限 | 启动同步权限字典 | `sys_priv` |
| `permission/service/PermissionService` | 权限 | 多分组并集、数据范围、快照缓存 | `sys_group_priv`、`sys_user_group` |
| `permission/service/GroupService` | 权限 | 分组 CRUD、描述、组内用户列表、整组覆盖授权 | `/api/v1/admin/groups*`、`sys_group_priv` |
| `permission/service/UserAdminService` | 权限 | 用户管理、分组分配、权限预览；职位默认分组自动带出 | `/api/v1/admin/users*`、`sys_user_group`、`sys_position` |
| `permission/service/PositionService` | 权限 | 职位字典 CRUD、职位→默认分组映射、改名同步用户职位 | `/api/v1/admin/positions*`、`sys_position` |
| `permission/service/DataScopeService` | 权限 | ALL/OWN/SELF 数据范围与资源归属判断 | 后续课程/题目/文章模块 |
| `permission/service/AuditService` | 权限 | 权限变更审计 | `sys_audit_log`、`/api/v1/admin/audit-logs` |
| `security/RequiresPriv` + `PrivilegeInterceptor` | 权限 | 接口级 VIEW/ACTION 校验 | 所有 `/api/v1/admin/**` |
| `views/admin/GroupListView.vue` | 权限 | 权限分组管理页（ID/名称/描述/用户列表/操作） | `/admin/groups`、`/api/v1/admin/groups/{id}/users` |
| `views/admin/UserListView.vue` | 权限 | 用户与分组管理页；职位下拉联动默认分组、职位管理弹窗 | `/admin/users`、`/api/v1/admin/positions` |
| `views/admin/AuditLogView.vue` | 权限 | 审计日志页（类型/动作/操作人/日期检索） | `/admin/logs`、`/api/v1/admin/audit-logs` |
| `university/service/UniversityAdminService` | 院校 | 院校/专业/分数线/报录比 CRUD 与审计 | `/api/v1/admin/universities*`、`university*`、`score_line`、`admission_stat` |
| `university/service/UniversityPublicService` | 院校 | 前台院校检索、详情聚合、精选 | `/api/v1/public/universities*`、首页推荐 |
| `stats/service/StatsService` | 看板 | 成交/订单/用户/学习趋势、热销课程、订单状态 | `/api/v1/admin/stats/dashboard` |
| `views/public/UniversityListView.vue` | 院校 | 前台院校库检索 | `/universities` |
| `views/public/UniversityDetailView.vue` | 院校 | 院校详情、分数线走势图 | `/universities/:id` |
| `views/admin/UniversityListView.vue` | 院校 | 后台院校管理与招生数据抽屉 | `/admin/universities` |
| `views/admin/DashboardView.vue` | 看板 | 数据看板（KPI/趋势/热销/状态） | `/admin/dashboard` |
| `views/LoginView.vue` | 认证 | 登录（账号密码 + 邮箱验证码，均需图形验证码）/ 注册入口 | `/login` |
| `layouts/AdminLayout.vue` | 系统底座 | 后端菜单驱动的后台布局 | `/me` 返回的 `menus` |

## 三、模块 2：课程与内容代码地图

### 后端新增

```text
src/main/java/com/example/smart_learning/
├── course/
│   ├── controller/
│   │   ├── CourseAdminController.java      # 课程/章节/课时管理
│   │   └── TeacherAdminController.java     # 讲师管理
│   ├── dto/                                # Course/Chapter/Lesson/Teacher DTO
│   ├── entity/                             # course/teacher/course_teacher/chapter/lesson
│   ├── repository/                         # 课程/讲师/章节/课时 Repository
│   └── service/
│       ├── CourseAdminService.java         # 后台课程 CRUD + OWN 数据权限
│       ├── CoursePublicService.java        # 前台课程列表/详情（READ）
│       ├── TeacherAdminService.java        # 讲师管理
│       └── TeacherPublicService.java       # 前台讲师（READ）
├── content/
│   ├── controller/ContentAdminController.java # 文章/资料/Banner 后台
│   ├── dto/                                # Article/Material/Banner/Home
│   ├── entity/                             # article/article_category/material/banner
│   ├── repository/
│   └── service/
│       ├── ContentAdminService.java        # 内容 CRUD + Jsoup 清洗
│       └── ContentPublicService.java       # 前台资讯/资料/Banner
├── storage/
│   ├── FileStorageService.java             # 存储抽象
│   ├── LocalFileStorage.java               # 本地 uploads/ 实现
│   └── UploadController.java               # POST /admin/upload
└── publicapi/controller/PublicController.java # /api/v1/public/**
```

### 前端新增

```text
frontend/src/
├── layouts/PublicLayout.vue                # 前台导航/页脚
├── components/
│   ├── CourseCard.vue                      # 课程卡片
│   └── FileUploader.vue                    # 通用文件上传
├── views/public/
│   ├── HomeView.vue                        # 首页
│   ├── CourseListView.vue                  # 课程中心
│   ├── CourseDetailView.vue                # 课程详情/目录
│   ├── ArticleListView.vue                 # 资讯列表
│   ├── ArticleDetailView.vue               # 资讯详情
│   └── MaterialListView.vue                # 资料下载
├── views/admin/
│   ├── CourseListView.vue                  # 课程/章节课时管理
│   ├── TeacherListView.vue                 # 讲师管理
│   ├── ArticleListView.vue                 # 文章管理
│   ├── MaterialListView.vue                # 资料管理
│   └── BannerListView.vue                  # Banner 管理
├── api/course.ts                           # 课程/讲师接口
├── api/content.ts                          # 文章/资料/Banner 接口
├── api/public.ts                           # 前台聚合接口
└── api/upload.ts                           # 文件上传
```

### 路径 ↔ 功能对照

| 路径/文件 | 模块 | 功能 | 关联接口/表/页面 |
|---|---|---|---|
| `course/service/CourseAdminService` | 课程 | 课程 CRUD、章节课时、上下架、OWN 数据范围 | `/api/v1/admin/courses*`、`course*` 表 |
| `course/service/CoursePublicService` | 课程 | 前台课程列表/详情，只读从库 | `/api/v1/public/courses*` |
| `course/service/TeacherAdminService` | 讲师 | 讲师维护、归属校验 | `/api/v1/admin/teachers*`、`teacher` |
| `content/service/ContentAdminService` | 内容 | 文章/资料/Banner、HTML 清洗 | `/api/v1/admin/articles|materials|banners` |
| `content/service/ContentPublicService` | 内容 | 前台资讯/资料/Banner；资料读主库，后台新建即时可见 | `/api/v1/public/articles|materials|banners` |
| `storage/LocalFileStorage` | 内容 | 本地文件存储与路径校验；白名单含 pdf/zip/txt/mp4/doc/docx/ppt/pptx 等 | `/api/v1/admin/upload`、`/uploads/**` |
| `views/public/MaterialListView.vue` | 内容 | 资料下载：非文本走原生流式下载（Range），文本补 UTF-8 BOM | `/materials`、`/api/v1/public/materials` |
| `views/public/HomeView.vue` | 前台 | 首页 Banner/热门课程/名师/资讯 | `/api/v1/public/home` |
| `views/admin/CourseListView.vue` | 课程 | 课程与章节课时后台页 | `/admin/courses` |

## 四、模块 3：交易代码地图

### 后端新增

```text
src/main/java/com/example/smart_learning/
├── coupon/
│   ├── controller/
│   │   ├── CouponAdminController.java        # 后台优惠券 CRUD / 启停
│   │   └── CouponUserController.java         # 学员领券
│   ├── dto/                                  # CouponDto/CouponRequest/CouponStatusRequest/UserCouponDto
│   ├── entity/                               # Coupon、UserCoupon
│   ├── repository/                           # CouponRepository、UserCouponRepository（悲观锁）
│   └── service/
│       ├── CouponAdminService.java           # 后台建券/编辑/停用 + 审计
│       ├── CouponUserService.java            # 领券限领、我的券、锁定/核销/释放、过期展示
│       └── CouponCalculator.java             # 满减/折扣/适用科目纯计算（单测覆盖）
├── order/
│   ├── domain/                               # OrderStatus、OrderStateMachine
│   ├── entity/                               # Order、OrderItem、RefundRequest
│   ├── repository/                           # 订单/明细/退款仓储（行锁、后台检索）
│   ├── dto/                                  # 下单/预览/订单/退款/购买状态 DTO
│   ├── controller/
│   │   ├── OrderController.java              # 预览/下单/取消/申请退款
│   │   ├── MyController.java                 # 我的订单/优惠券/课程/购买状态
│   │   ├── OrderAdminController.java         # 后台订单列表/详情
│   │   └── RefundAdminController.java        # 后台退款审核
│   └── service/
│       ├── OrderService.java                 # 服务端计价、下单、取消、退款申请
│       ├── OrderAdminService.java            # 订单检索、退款通过/驳回
│       ├── OrderAssembler.java               # 批量装配明细/优惠券/退款/用户
│       ├── TradeScheduler.java               # @Scheduled 薄壳入口
│       └── TradeSweepService.java            # 独立事务：超时关单/券过期/7 天自动完成
├── payment/
│   ├── controller/PaymentController.java     # 渠道列表/模拟支付
│   ├── dto/                                  # PayRequest/ChannelDto/PaymentResultDto
│   ├── entity/PaymentRecord.java
│   ├── gateway/                              # PaymentChannel 抽象 + 支付宝/微信模拟实现
│   ├── repository/PaymentRecordRepository.java
│   └── service/PaymentService.java           # 幂等支付、流水、状态机、开通课程
└── enrollment/
    ├── entity/UserCourse.java
    ├── repository/UserCourseRepository.java
    ├── dto/MyCourseDto.java
    └── service/EnrollmentService.java        # 支付开通/退款撤销/我的课程（主库强一致）
```

### 前端新增

```text
frontend/src/
├── api/trade.ts                              # 优惠券/订单/支付/我的/后台接口
├── utils/format.ts                           # UTC 解析、状态标签、优惠券展示
├── views/public/
│   ├── CheckoutView.vue                      # 确认订单/选券/服务端计价
│   ├── PayView.vue                           # 模拟收银台/倒计时/支付结果
│   ├── UserCenterView.vue                    # 我的订单/优惠券/课程 + 退款申请
│   └── CourseDetailView.vue                  # 增加领券/购买/待支付回跳
└── views/admin/
    ├── OrderListView.vue                     # 订单列表/详情
    ├── RefundListView.vue                    # 退款审核
    └── CouponListView.vue                    # 优惠券管理
```

### 路径 ↔ 功能对照

| 路径/文件 | 模块 | 功能 | 关联接口/表/页面 |
|---|---|---|---|
| `coupon/service/CouponUserService` | 营销 | 原子领券（悲观锁 + 限领）、锁定/核销/释放 | `/api/v1/coupons/{id}/claim`、`/api/v1/my/coupons`、`coupon`、`user_coupon` |
| `coupon/service/CouponCalculator` | 营销 | 满减/折扣/适用科目/最低消费计算 | `CouponCalculatorTest` |
| `coupon/service/CouponAdminService` | 营销 | 后台建券/编辑/停用、库存守恒 | `/api/v1/admin/coupons*`、`/admin/coupons` |
| `order/service/OrderService` | 交易 | 预览计价、创建订单、取消、申请退款、购买状态 | `/api/v1/orders*`、`/api/v1/my/*`、`orders`、`order_item`、`refund_request` |
| `order/domain/OrderStateMachine` | 交易 | 订单状态流转集中校验 | `OrderStateMachineTest` |
| `order/service/OrderAdminService` | 交易 | 订单检索、退款通过/驳回、撤销课程 | `/api/v1/admin/orders`、`/api/v1/admin/refunds` |
| `order/service/OrderAssembler` | 交易 | 订单 DTO 批量装配（明细/优惠券/退款/用户） | 订单列表/详情 |
| `payment/service/PaymentService` | 支付 | 幂等支付、流水、状态机、开通课程 | `/api/v1/payments/*`、`payment_record` |
| `payment/gateway/*` | 支付 | `PaymentChannel` 抽象；后续接真实支付宝/微信 | `MockAlipayChannel`、`MockWechatChannel` |
| `enrollment/service/EnrollmentService` | 学习 | 支付开通、退款撤销、我的课程（固定主库） | `/api/v1/my/courses`、`user_course` |
| `order/service/TradeSweepService` | 交易 | 超时关单、优惠券过期、支付满 7 天自动完成 | `TradeScheduler` |
| `views/public/CheckoutView.vue` | 交易 | 确认订单、选券、金额展示 | `/checkout` |
| `views/public/PayView.vue` | 交易 | 模拟收银台、支付倒计时、支付结果 | `/pay/:orderNo` |
| `views/public/UserCenterView.vue` | 交易 | 我的订单/优惠券/课程、退款申请 | `/user?tab=orders\|coupons\|courses` |
| `views/admin/OrderListView.vue` | 交易 | 订单列表与详情 | `/admin/orders` |
| `views/admin/RefundListView.vue` | 交易 | 退款审核（通过/驳回） | `/admin/refunds` |
| `views/admin/CouponListView.vue` | 营销 | 优惠券创建/编辑/启停 | `/admin/coupons` |

### 自动化验收脚本

| 脚本 | 说明 |
|---|---|
| `scripts/reset-trade-data.sql` | 重置交易数据，恢复优惠券库存/课程人数，便于重复跑冒烟 |
| `scripts/trade-smoke.mjs` | API 全链路：登录 → 领券 → 预览/下单 → 支付 → 开通 → 退款 → 审核 → 取消 |
| `scripts/trade-scheduler-test.mjs` | 超时关单、优惠券释放与过期 |
| `frontend/scripts/trade-ui-smoke.cjs` | 浏览器 UI 全链路（Playwright/Edge），截图输出到 `frontend/screenshots/` |
| `scripts/sync-read-db.sql` | 主库备份还原到只读从库（重置数据后需重新执行） |

> 时间约定：`DATETIME(3)` 统一存 UTC，Java 使用 `LocalDateTime.now(ZoneOffset.UTC)`；不使用 `hibernate.jdbc.time_zone`，避免 `LocalDateTime` 二次时区换算导致 SQL 时间比较（订单超时、券有效期）错位。前端通过 `utils/format.ts` 转为本地时间展示。

## 四之二、模块 4：秒杀代码地图

### 后端新增

| 路径 | 说明 |
|---|---|
| `seckill/config/SeckillKafkaConfig` | `seckill-order` / `seckill-order-dlq` Topic、生产者/消费者工厂、手动 ack、重试 3 次死信 |
| `seckill/service/SeckillStockService` | Redis 库存预热、Lua 原子扣减/限购、回补、库存调整 |
| `seckill/service/SeckillPurchaseService` | 抢购接口：活动/时间/重复校验 → Lua → Kafka 入队；结果轮询 |
| `seckill/service/SeckillOrderProcessor` | 消费者单事务建单：DB 原子扣库存、`orders/order_item/seckill_record`、唯一约束幂等 |
| `seckill/service/SeckillKafkaConsumer` | `@KafkaListener` 手动 ack、失败回补 Redis、重复消息忽略 |
| `seckill/service/SeckillOrderEventListener` | 支付/取消事件：记录 CREATED→PAID / CREATED→CANCELED 并回补库存 |
| `seckill/service/SeckillActivityService` | 后台活动 CRUD、上下线、对账、抢购记录；前台列表 |
| `seckill/service/SeckillWarmupRunner` | 启动时把未结束活动的 DB 库存预热到 Redis |
| `seckill/controller/SeckillController` | `/api/v1/seckill/activities*` |
| `seckill/controller/SeckillAdminController` | `/api/v1/admin/seckill/activities*` |
| `order/event/OrderPaidEvent`、`OrderCanceledEvent` | 交易 → 秒杀解耦事件（AFTER_COMMIT + REQUIRES_NEW 处理） |
| `order/service/OrderNumbers` | 订单号生成（普通/秒杀共用） |

### 前端新增

| 文件 | 说明 |
|---|---|
| `views/public/SeckillView.vue` | 秒杀专区：倒计时、剩余名额、抢购排队与结果轮询、跳转收银台 |
| `views/admin/SeckillListView.vue` | 后台活动 CRUD、上下线、库存对账、抢购记录抽屉 |
| `api/seckill.ts`、`types.ts` | 秒杀 DTO 与接口封装 |
| `router/index.ts` | `/seckill`、`/admin/seckill`（`seckill:browse`） |

### 路径 ↔ 功能对照

| 路径 | 模块 | 功能 |
|---|---|---|
| `/seckill` | 秒杀 | 前台秒杀专区 + 排队结果轮询 |
| `/api/v1/seckill/activities` | 秒杀 | 公开列表（剩余库存取 Redis，缺失回退 DB） |
| `/api/v1/seckill/activities/{id}/claim` | 秒杀 | 登录抢购：Lua 预扣 + Kafka `seckill-order` |
| `/api/v1/seckill/activities/{id}/result` | 秒杀 | `NOT_JOINED/QUEUED/CREATED/PAID/CANCELED/FAILED` |
| `/admin/seckill` | 秒杀 | 后台活动管理、对账、记录 |
| `/api/v1/admin/seckill/activities*` | 秒杀 | CRUD/状态/对账/记录，权限 `seckill:*` |

### 自动化验收脚本

| 脚本 | 说明 |
|---|---|
| `scripts/seckill-smoke.mjs` | 建活动/预热 → 抢购 → Kafka 建单 → 支付 → PAID；取消 → CANCELED + 库存回补 |
| `scripts/seckill-concurrency.mjs` | 20 用户 × 10 并发抢 10 名额：恰好 10 单、无超卖/重复；重复 Kafka 消息不重复建单 |
| `scripts/reset-seckill-data.sql` | 清理秒杀订单/记录/临时用户并回补库存（保留 V11 演示活动） |

## 四之三、模块 5：学习代码地图

### 后端新增

| 路径 | 说明 |
|---|---|
| `learn/entity/*` | `LessonProgress`、`Note`、`CourseFavorite`、`CourseReview` |
| `learn/service/LearnAccessService` | 登录 + 已购校验、课时归属校验、课程有效课时 |
| `learn/service/LearnService` | 学习页数据、进度上报（取最大值、95% 自动完成）、课程进度重算 |
| `learn/service/NoteService` | 学员私有笔记增删改查（按课时） |
| `learn/service/FavoriteService` | 收藏/取消/状态/我的收藏（含已购与进度） |
| `learn/service/ReviewService` | 评价提交/修改（一单一评、重新待审）、公开汇总、后台审核与评分重算 |
| `learn/controller/LearnController` | `/api/v1/learn/**` |
| `learn/controller/ReviewPublicController` | `/api/v1/public/courses/{id}/reviews` |
| `learn/controller/ReviewAdminController` | `/api/v1/admin/reviews/**` |

### 前端新增

| 文件 | 说明 |
|---|---|
| `views/public/LearnView.vue` | 播放器、章节切换、断点续播、进度、笔记、收藏、评价 |
| `views/admin/ReviewListView.vue` | 评价筛选、通过、填写原因驳回 |
| `api/learn.ts`、`types.ts` | 学习/评价接口与类型 |
| `router/index.ts` | `/learn/:courseId/:lessonId?`、`/admin/reviews` |
| `views/public/CourseDetailView.vue` | 已购「去学习」、收藏按钮、评价区与评分 |
| `views/public/UserCenterView.vue` | 我的课程「继续学习」、我的收藏 |

### 路径 ↔ 功能对照

| 路径 | 模块 | 功能 |
|---|---|---|
| `/learn/:courseId/:lessonId?` | 学习 | 已购学员学习页；未购返回 30009 |
| `/api/v1/learn/courses/{id}` | 学习 | 章节/课时/进度/收藏/我的评价 |
| `/api/v1/learn/.../progress` | 学习 | 观看时长与完成状态，重算 `user_course.progress_percent` |
| `/api/v1/learn/.../notes`、`/learn/notes/{id}` | 学习 | 笔记 |
| `/api/v1/learn/favorites...` | 学习 | 收藏 |
| `/api/v1/learn/courses/{id}/reviews` | 学习 | 评价（仅已购、一单一评） |
| `/api/v1/public/courses/{id}/reviews` | 学习 | 已通过评价与平均分 |
| `/admin/reviews` | 学习 | 评价审核（`review:browse/approve`） |

### 自动化验收脚本

| 脚本 | 说明 |
|---|---|
| `scripts/learn-smoke.mjs` | 购课 → 拒绝未购 → 进度 → 笔记 → 收藏 → 评价 → 审核 → 评分 → 我的课程 |
| `frontend/scripts/learn-ui-smoke.cjs` | 浏览器：学习页播放/标记完成/笔记/收藏/评价 + 后台审核 |

## 四之四、模块 6：题库与考试代码地图

### 后端新增

| 路径 | 说明 |
|---|---|
| `question/entity/Question`、`QuestionOption` | 题目与选项 |
| `question/repository/*` | 题库检索、按科目/章节抽题、选项批量加载 |
| `question/service/QuestionAdminService` | 题目 CRUD、选项校验、启停用（被引用禁止停用）、OWN 数据范围 |
| `question/controller/QuestionAdminController` | `/api/v1/admin/questions*` |
| `exam/entity/Paper`、`PaperQuestion`、`ExamRecord`、`ExamAnswer`、`WrongQuestion` | 试卷/组卷/作答/错题 |
| `exam/repository/*` | 试卷检索、作答快照、统计、错题查询与重做抽题 |
| `exam/service/QuestionGrader` | 纯判分：答案归一并集比较、选项合法性校验（单测） |
| `exam/service/PaperAdminService` | 组卷、编辑、发布/下架、停用、总分重算 |
| `exam/service/ExamService` | 题库首页、章节练习、错题重做、限时套卷、即时判题、交卷判分、成绩报告、自动交卷 |
| `exam/service/WrongQuestionService` | 错题分页、标记掌握、移除 |
| `exam/controller/PracticeController` | `/api/v1/practice/**` |
| `exam/controller/ExamController` | `/api/v1/exams/**` |
| `exam/controller/WrongQuestionController` | `/api/v1/wrong-questions/**` |
| `exam/controller/PaperAdminController` | `/api/v1/admin/papers/**` |
| `exam/dto/*` | 练习/会话/成绩/错题/试卷/题目快照 DTO |
| `src/test/.../QuestionGraderTest` | 判分规则单元测试 |

### 前端新增

| 文件 | 说明 |
|---|---|
| `views/public/PracticeView.vue` | 题库首页：科目/章节练习、试卷中心、统计、最近记录 |
| `views/public/PracticeSessionView.vue` | 答题页：选项作答、练习即时解析、答题卡、考试倒计时/自动交卷 |
| `views/public/PracticeResultView.vue` | 成绩报告：得分环、统计、逐题回顾与解析 |
| `views/public/WrongBookView.vue` | 错题本：筛选、查看答案、标记掌握、移除、错题重做 |
| `views/admin/QuestionListView.vue` | 后台题库：筛选、题目/选项编辑器、启停用 |
| `views/admin/PaperListView.vue` | 后台试卷：组卷、逐题分值、发布/下架、停用 |
| `views/public/UserCenterView.vue` | 新增「我的错题」页签 |
| `api/practice.ts`、`types.ts` | 练习/考试/错题/题库后台接口与类型 |
| `router/index.ts` | `/practice`、`/practice/session/:recordId`、`/practice/result/:recordId`、`/wrong-book`、`/admin/questions`、`/admin/papers` |
| `layouts/PublicLayout.vue`、`AdminLayout.vue` | 前台「题库」导航、后台题库/试卷菜单与图标 |

### 路径 ↔ 功能对照

| 路径 | 模块 | 功能 |
|---|---|---|
| `/practice` | 题库 | 首页：章节练习、试卷中心、我的统计、最近记录 |
| `/practice/session/:recordId` | 题库 | 章节练习/错题重做/限时套卷答题 |
| `/practice/result/:recordId` | 题库 | 成绩报告与逐题解析 |
| `/wrong-book` | 题库 | 错题本与错题重做 |
| `/api/v1/practice/overview` | 题库 | 科目/章节统计、已发布试卷、统计、最近记录 |
| `/api/v1/practice/sessions` | 题库 | 开始章节练习 / 错题重做 |
| `/api/v1/exams*` | 题库 | 开考、会话、保存答案、交卷、成绩、记录 |
| `/api/v1/wrong-questions*` | 题库 | 错题列表、掌握状态、移除 |
| `/admin/questions` | 题库 | 题目/选项管理与启停用（`question:*`） |
| `/admin/papers` | 题库 | 组卷、发布/下架、停用（`paper:*`） |

### 自动化验收脚本

| 脚本 | 说明 |
|---|---|
| `scripts/practice-smoke.mjs` | 建题/组卷/发布 → 练习即时判题 → 错题本/重做 → 套卷判分 → 权限与数据隔离 |
| `frontend/scripts/practice-ui-smoke.cjs` | 浏览器：题库首页 → 练习 → 成绩 → 错题本 → 考试 → 后台题库/试卷 |
| `scripts/reset-practice-data.sql` | 清理练习/考试/错题与冒烟创建的题目、试卷 |

## 四之五、模块 7：院校与看板代码地图

### 后端新增

| 路径 | 说明 |
|---|---|
| `university/entity/University`、`UniversityMajor`、`ScoreLine`、`AdmissionStat` | 院校/专业/分数线/报录比 |
| `university/repository/*` | 院校检索、专业计数、按院校/专业查询 |
| `university/service/UniversityPublicService` | 前台检索/详情/精选/筛选选项（从库只读） |
| `university/service/UniversityAdminService` | 院校/专业/分数线/报录比 CRUD、嵌套归属校验、审计 |
| `university/controller/UniversityPublicController` | `/api/v1/public/universities*` |
| `university/controller/UniversityAdminController` | `/api/v1/admin/universities*` |
| `university/dto/*` | 院校/专业/分数线/报录比 DTO 与请求 |
| `stats/repository/StatsRepository` | 原生 SQL 聚合：订单/用户/选课/热销/状态 |
| `stats/service/StatsService` | 北京时间日报、趋势补零、汇总计算（主库强一致） |
| `stats/controller/StatsController` | `/api/v1/admin/stats/dashboard` |
| `permission/repository/UserActivityRepository` | 用户订单/消费/选课/刷题/错题活跃数据 |
| `content/dto/HomeDto` | 新增 `universities` 首页推荐字段 |

### 前端新增

| 文件 | 说明 |
|---|---|
| `views/public/UniversityListView.vue` | 院校库：地区/层次/类型筛选、卡片、分页 |
| `views/public/UniversityDetailView.vue` | 院校详情：专业目录、分数线走势、报录比 |
| `views/admin/UniversityListView.vue` | 后台院校管理、新增/编辑/启停用 |
| `components/UniversityDetailDrawer.vue` | 招生数据抽屉：专业/分数线/报录比维护 |
| `views/admin/DashboardView.vue` | 数据看板：KPI、成交/订单趋势、热销课程、订单状态 |
| `components/EChart.vue` | ECharts 按需加载封装（Line/Bar/Grid/Tooltip） |
| `api/university.ts`、`api/stats.ts` | 院校与看板接口 |
| `views/admin/AuditLogView.vue` | 审计多条件检索与目标类型下拉 |
| `views/admin/UserListView.vue` | 状态/职位筛选、注册/最近登录、活跃数据弹窗 |
| `router/index.ts` | `/universities`、`/universities/:id`、`/admin/universities` |

### 路径 ↔ 功能对照

| 路径 | 模块 | 功能 |
|---|---|---|
| `/universities` | 院校 | 前台院校检索（省份/层次/类型/关键词） |
| `/universities/:id` | 院校 | 详情：专业目录、分数线走势图、报录比 |
| `/api/v1/public/universities*` | 院校 | 公开列表/选项/精选/详情，仅启用院校 |
| `/admin/universities` | 院校 | 后台院校与招生数据（`university:browse`） |
| `/api/v1/admin/universities*` | 院校 | 院校/专业/分数线/报录比 CRUD（create/edit/delete） |
| `/admin/dashboard` | 看板 | 经营数据看板（`admin:access`） |
| `/api/v1/admin/stats/dashboard` | 看板 | 汇总/趋势/热销/状态，按北京时间补零，走主库 |
| `/api/v1/admin/users?status=&position=` | 用户 | 用户状态/职位筛选 |
| `/api/v1/admin/users/{id}/activity` | 用户 | 订单/消费/选课/练习/错题活跃数据 |
| `/api/v1/admin/audit-logs` | 审计 | 目标类型/动作/操作人/日期检索 |
| `/api/v1/admin/audit-logs/target-types` | 审计 | 目标类型下拉选项 |

### 自动化验收脚本

| 脚本 | 说明 |
|---|---|
| `scripts/university-smoke.mjs` | 公开检索/详情 → 后台 CRUD/重复校验 → 停用隐藏/精选 → 看板一致性 → 用户活跃 → 审计 → 权限隔离 |
| `scripts/reset-university-data.sql` | 清理 SMOKE 前缀院校及其专业/分数线/报录比与相关审计 |

## 四之六、实时聊天代码地图

### 后端新增

| 路径 | 说明 |
|---|---|
| `chat/entity/ChatConversation`、`ChatMessage` | 会话（教师/客服）与消息落库 |
| `chat/repository/*` | 会话/消息检索、未读统计 |
| `chat/service/ChatService` | 联系人、会话创建/复用、收发消息、已读、未读 |
| `chat/service/ChatPresenceService` | 在线状态（Redis 在线集合） |
| `chat/service/ChatWsTicketService` | WebSocket 一次性票据 |
| `chat/ws/ChatWebSocketConfig` | `/ws/chat` 端点与允许来源 |
| `chat/ws/ChatHandshakeInterceptor` | 握手票据/登录校验 |
| `chat/ws/ChatSessionRegistry`、`ChatWebSocketHandler` | 会话注册、消息推送 |
| `chat/controller/ChatController` | `/api/v1/chat/**`（学员/老师） |
| `chat/controller/ChatAdminController` | 客服会话工作台接口 |
| `V22__chat_schema.sql` | 聊天表、SERVICE 分组、service 账号、chat 权限点 |

### 前端新增

| 文件 | 说明 |
|---|---|
| `components/chat/ChatWidget.vue` | 学员端右下角「在线咨询」浮窗 |
| `stores/chat.ts` | 会话/消息/在线状态/WebSocket 重连 |
| `api/chat.ts` | 联系人、会话、消息、未读、WS ticket |
| `views/admin/ChatConsoleView.vue` | 客服/老师会话工作台 |
| `vite.config.ts` | `/ws` WebSocket 代理 |
| `router/index.ts`、`App.vue`、`PublicLayout.vue`、`AdminLayout.vue` | 聊天路由与入口 |

### 路径 ↔ 功能对照

| 路径 | 模块 | 功能 |
|---|---|---|
| `/admin/chats` | 聊天 | 客服/老师会话工作台（`chat:service`） |
| `/api/v1/chat/contacts` | 聊天 | 可咨询的老师/客服及在线状态 |
| `/api/v1/chat/conversations*` | 聊天 | 会话创建/列表/历史消息/已读 |
| `/api/v1/chat/messages` | 聊天 | 发送消息（HTTP 兜底） |
| `/api/v1/chat/unread-count` | 聊天 | 未读数 |
| `/api/v1/chat/ws-ticket` | 聊天 | 获取 WebSocket 一次性票据 |
| `/ws/chat` | 聊天 | WebSocket 实时收发与在线状态 |

演示账号：`service / Service@123`。

## 四之七、埋点与用户画像代码地图

### 后端新增

| 路径 | 说明 |
|---|---|
| `analytics/controller/TrackController` | `POST /api/v1/track/events` 批量埋点，匿名可上报、登录自动归集 |
| `analytics/controller/ProfileFeatureController` | 当前登录用户实时特征 |
| `analytics/controller/UserProfileAdminController` | 后台画像分页/详情、手动触发聚合 |
| `analytics/service/BehaviorTrackingService` | 事件校验、`eventId` 幂等、落库、同步 Redis |
| `analytics/service/RealtimeFeatureService` | 每日计数 Hash、科目/内容偏好 ZSet、最后活跃 |
| `analytics/service/ProfileAggregationService` | 定时聚合计数/偏好/标签/活跃分，清理过期明细 |
| `analytics/service/ProfileScheduler` | `@Scheduled` 薄壳，默认每 5 分钟触发 |
| `analytics/service/UserProfileQueryService` | 画像列表/详情/我的实时特征，固定主库 |
| `analytics/domain/BehaviorEventType` | `CLICK/LIKE/FAVORITE/SHARE/VIEW/DWELL` 与权重 |
| `analytics/domain/ProfileScoreCalculator` | 活跃分纯函数，单测覆盖 |
| `V24__analytics_schema.sql` | `behavior_event`、`user_profile`、`analytics:browse` 权限 |

### 前端新增

| 文件 | 说明 |
|---|---|
| `utils/track.ts` | 自动上报 VIEW/DWELL/CLICK；批量 20 条/2 秒 + keepalive + `eventId` 重试幂等 |
| `api/analytics.ts` | 后台画像分页/详情、我的实时特征 |
| `views/admin/UserProfileListView.vue` | 用户画像列表 + 详情抽屉（画像快照 + 实时特征） |
| `main.ts` | `installTracking(router)` 安装全局埋点 |
| `components/CourseCard.vue`、`views/public/CourseDetailView.vue`、`LearnView.vue` | 课程卡片点击、收藏、分享埋点 |

### 路径 ↔ 功能对照

| 路径 | 模块 | 功能 |
|---|---|---|
| `/api/v1/track/events` | 埋点 | 批量上报，单批 ≤100，`eventId` 去重 |
| `/api/v1/profile/me/features` | 画像 | 当前用户近 N 天实时特征 |
| `/api/v1/admin/profiles` | 画像 | 画像分页（账号/姓名/昵称检索） |
| `/api/v1/admin/profiles/{userId}` | 画像 | 画像快照 + 实时特征 |
| `/api/v1/admin/profiles/aggregate` | 画像 | 立即执行一次聚合（联调/验收） |
| `/admin/profiles` | 画像 | 用户画像页（权限 `analytics:browse`） |
| Redis `analytics:rt:*`、`analytics:interest:*`、`analytics:last:*` | 画像 | 实时计数、偏好、最后活跃 |
| `behavior_event` / `user_profile` | 画像 | 原始行为明细 / 定时聚合快照 |

定时任务：`ProfileScheduler` 默认 5 分钟一次；原始事件保留 180 天，聚合窗口 30 天，实时窗口 7 天，均可通过 `app.analytics.*` 配置。详见 [analytics.md](analytics.md)。

## 四之八、全文搜索代码地图

### 后端新增

| 路径 | 说明 |
|---|---|
| `search/config/SearchProperties` | 索引/别名、Kafka topic、embedding 配置 |
| `search/document/*` | 课程/院校/演示页 ES 文档 |
| `search/service/SearchService` | BM25 检索、高亮、错别字纠正、语义 kNN |
| `search/service/SuggestService` | 搜索联想（phrase_prefix + 拼音） |
| `search/service/SearchIndexService` | 索引/别名初始化、全量重建、单条 upsert/delete |
| `search/service/DeepPageService` | `search_after` 游标深分页实验 |
| `search/service/EmbeddingService` | bge-m3 embedding 调用，失败 30 秒熔断并降级 BM25 |
| `search/service/DemoSeedService` | 深分页演示数据造数 |
| `search/sync/*` | SearchSyncConsumer 消费 Canal 投递到 Kafka `search-sync` 的 binlog 变更，重建/删除 ES 文档 |
| `search/controller/PublicSearchController` | `/api/v1/public/search*` |
| `search/controller/SearchAdminController` | 后台重建/造数 |
| `src/main/resources/search/*.json` | 课程/院校/演示索引 mapping |

### 前端新增

| 文件 | 说明 |
|---|---|
| `views/public/SearchView.vue` | 搜索结果页、联想、分页、纠错提示 |
| `api/search.ts` | 搜索/联想接口 |
| `layouts/PublicLayout.vue` | 顶部全局搜索框，与 `/search?q=` 同步 |
| `router/index.ts` | `/search` 路由 |

### 路径 ↔ 功能对照

| 路径 | 模块 | 功能 |
|---|---|---|
| `/api/v1/public/search` | 搜索 | 课程/院校全文搜索，`degraded` 标识降级 |
| `/api/v1/public/search/suggest` | 搜索 | 搜索联想 |
| `/api/v1/public/search/demo/deep-page` | 搜索 | 深分页实验（`search_after` 游标翻页） |
| `/api/v1/admin/search/course/rebuild` | 搜索 | 重建课程索引 |
| `/api/v1/admin/search/university/rebuild` | 搜索 | 重建院校索引 |
| `/api/v1/admin/search/demo/seed` | 搜索 | 生成深分页演示数据 |
| `/search` | 搜索 | 前台搜索结果页 |

基础设施：Elasticsearch 9.5.7 + IK + 拼音插件（`docker-compose.yml` 的 `elasticsearch` 服务，9200）；索引/别名 `sl_course`、`sl_university`；增量同步经 Canal 订阅 binlog → Kafka `search-sync`；语义检索依赖本机 embedding 服务（11434）。

降级：ES 未启动时 `SearchIndexInitializer` 只告警，公开搜索接口返回 `degraded=true` 和空结果，不影响其他业务。详见 [search.md](search.md)。

## 五、数据库迁移对照

| 脚本 | 模块 | 内容 |
|---|---|---|
| `V1__rbac_schema.sql` | 权限 + 认证 | `sys_user`、`sys_group`、`sys_user_group`、`sys_priv`、`sys_group_priv`、`sys_dept`、`sys_audit_log`、`refresh_token` |
| `V2__rbac_seed.sql` | 权限 + 认证 | 4 个分组、15 个权限点、4 个演示账号、分组授权 |
| `V3__course_content_schema.sql` | 课程 + 内容 | teacher/course/course_teacher/course_chapter/course_lesson/article/article_category/material/banner |
| `V4__course_content_seed.sql` | 课程 + 内容 | 23 个新权限点、3 位讲师、4 门课程、章节课时、3 篇文章、2 份资料、2 个 Banner |
| `V5__course_content_polish.sql` | 内容 | 补充政治第二章节课时 |
| `V6__trade_schema.sql` | 交易 | `coupon`、`user_coupon`、`orders`、`order_item`、`payment_record`、`refund_request`、`user_course` 及索引/唯一约束 |
| `V7__trade_seed.sql` | 交易 | 7 个新权限点（订单/退款/优惠券）、管理员授权、3 张演示优惠券 |
| `V8__user_position.sql` | 系统底座 | `sys_user.position`（职位，独立于权限分组） |
| `V9__user_position_seed.sql` | 系统底座 | 补充演示账号职位（独立迁移，避免同批编译时列不存在） |
| `V10__seckill_schema.sql` | 秒杀 | `seckill_activity`、`seckill_record`、库存/时间/限购约束与索引 |
| `V11__seckill_seed.sql` | 秒杀 | 4 个秒杀权限点 + ADMIN 授权 + 2 个演示活动（进行中/即将开始） |
| `V12__learn_schema.sql` | 学习 | `lesson_progress`、`note`、`course_favorite`、`course_review` 及唯一约束/索引 |
| `V13__learn_priv_seed.sql` | 学习 | 2 个评价审核权限点 + ADMIN 授权 |
| `V14__practice_schema.sql` | 题库 | `question`、`question_option`、`paper`、`paper_question`、`exam_record`、`exam_answer`、`wrong_question` 及约束/索引 |
| `V15__practice_seed.sql` | 题库 | 9 个题库/试卷权限点、ADMIN/TEACHER 授权、19 道演示题、6 套试卷 |
| `V16__group_description.sql` | 权限 | `sys_group.description`（分组描述） |
| `V17__group_description_seed.sql` | 权限 | 内置分组描述（ADMIN/TEACHER/STUDENT/LIMITED） |
| `V18__position_schema.sql` | 权限 | `sys_position`（职位字典、默认分组、状态、排序） |
| `V19__position_seed.sql` | 权限 | 5 个演示职位映射到 ADMIN/TEACHER/STUDENT/LIMITED |
| `V20__university_schema.sql` | 院校 | `university`、`university_major`、`score_line`、`admission_stat` 及唯一索引/外键 |
| `V21__university_seed.sql` | 院校 | 4 个院校权限点、ADMIN 授权、10 所院校、13 个专业、2023–2025 分数线与报录比 |
| `V22__chat_schema.sql` | 实时聊天 | `chat_conversation`、`chat_message`、SERVICE 分组、`service` 演示账号、`chat` 权限点 |
| `V23__llm_setting.sql` | 智能客服 | `llm_setting`、`chat:settings` 权限点 |
| `V24__analytics_schema.sql` | 埋点画像 | `behavior_event`、`user_profile`、`analytics:browse` 权限点与 ADMIN 授权 |

## 六、后续模块规划

| 模块 | 预计新增目录/文件 | 状态 |
|---|---|---|
| 系统底座 | `security/`、`permission/`、`common/`、`config/` | 已完成 |
| 课程与内容 | `course/`、`content/`、`storage/`、前台页面 | 已完成 |
| 交易 | `order/`、`payment/`、`coupon/`、`enrollment/` | 已完成 |
| 秒杀 | `seckill/`、Kafka 生产者/消费者、Redis Lua | 已完成 |
| 学习 | `learn/`、播放器/进度/笔记/收藏/评价 | 已完成 |
| 题库考试 | `question/`、`exam/`、练习/套卷/错题本/成绩 | 已完成 |
| 院校看板 | `university/`、`stats/`、院校详情/后台管理/数据看板 | 已完成 |
| 实时聊天 | `chat/`、ChatWidget、会话工作台（自定义 WebSocket 协议，非 STOMP） | 已完成 |
| 埋点画像 | `analytics/`、`frontend/src/utils/track.ts`、后台用户画像页 | 已完成 |
| 全文搜索 | `search/`、ES/IK/拼音、`SearchView.vue` | 已完成 |
