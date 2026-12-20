# 智学考研 · 基础版

仿新东方考研的全栈项目。当前已交付 **模块 1–7**（系统底座、课程与内容、交易、秒杀、学习、题库与考试、院校与看板）与**实时聊天**，后续按「打磨交付」推进。

## 当前已实现

- 前后端分离工程骨架（Spring Boot 4.2 + Vue 3 + TypeScript）
- MySQL 8 主从双数据源读写分离（主库 `smart_learning`；本机演示默认读库同库，可配置独立只读库 `smart_learning_read`）
- 禅道式权限分组：用户、分组、权限点、分组授权、用户分组、审计日志全部落库；分组列表按「ID/分组名称/分组描述/用户列表/操作」展示，可查看组内用户
- 用户职位（`position`）：职位字典绑定默认权限分组；新增/编辑用户选择职位后自动带出对应分组，可手动调整，最终权限仍由分组并集决定
- 账号密码 + 邮箱验证码两种登录；手机号/邮箱验证码注册（可设密码，注册后自动登录）
- 登录防护：账号密码/邮箱登录均需图形验证码（注册不需要）；同一账号连续失败逐级冷却（第 3 次起 10s / 20s / 40s，最长 60s），不锁定账号；登录/发码/注册均有 IP 级限流
- JWT access token + 数据库持久化 refresh token（轮换、吊销）
- 权限驱动菜单、路由守卫、按钮权限指令
- **课程与内容模块**：
  - 后台课程 CRUD、章节课时管理、上下架；讲师、文章、资料、Banner 管理
  - 前台首页、课程中心、课程详情、考研资讯、资料下载
  - 讲师数据范围 OWN：只能看到和修改自己的课程/文章/资料
  - 本地文件上传（封面、头像、资料）与 `/uploads/**` 访问
  - 文章 HTML 服务端 Jsoup 清洗
- **交易模块**：
  - 优惠券：满减/折扣券、原子领券（并发限领）、有效期与适用科目、下单锁定、支付核销、取消/超时释放、过期流转
  - 下单：服务端重新计价、课程快照、待支付订单 30 分钟有效、同课程待支付订单去重
  - 模拟支付：`PaymentChannel` 抽象 + 支付宝/微信模拟渠道、支付流水、`order_no + transaction_no` 幂等
  - 选课开通：支付成功幂等写入 `user_course` 并累加学习人数；退款通过后撤销权限并回写
  - 售后退款：学员申请 → 管理员审核（通过/驳回）、退款流水、订单状态机集中校验
  - 个人中心：我的订单、我的优惠券、我的课程；后台：订单管理、退款审核、优惠券管理
  - 定时任务：超时关单、优惠券过期、支付满 7 天自动完成
- **秒杀模块**：
  - 后台活动管理：选课程、秒杀价、总名额、活动时段、上下线、抢购记录、库存对账
  - Redis 库存预热 + Lua 原子扣减（时间校验/库存/限购一次完成），活动列表展示实时剩余名额
  - Kafka `seckill-order` 异步建单（key=活动 ID 有序、手动 ack、重试 3 次进死信队列），前端轮询排队结果
  - 秒杀订单 15 分钟支付窗口；超时/取消回补 DB 与 Redis 库存；`seckill_record` 唯一约束防重复下单
- **学习模块**：
  - 学习页视频播放、章节切换、断点续播，每 10 秒/暂停/切课时上报进度
  - 视频观看达 95% 或手动标记完成；课程进度按已完成课时重算
  - 课时笔记增删改、课程收藏与我的收藏、课程评价（一单一评）
  - 评价后台审核：通过后展示在课程详情并重算课程平均评分
- **题库与考试模块**：
  - 后台题库：单选/多选/判断题与选项维护、难度、解析、启停用（被试卷引用的题目禁止停用）
  - 后台试卷：从题库组卷、逐题分值、发布/下架、时长与说明；讲师仅能维护自有题目与试卷
  - 章节练习：按科目/章节抽题，作答即时判题并展示正确答案与解析；错题自动进入错题本
  - 限时套卷：开考固化题目快照、倒计时自动交卷、服务端统一判分、成绩报告与逐题回顾
  - 错题本：按科目/掌握状态筛选、查看答案、标记掌握、移除、未掌握错题重做（答对自动掌握）
- **院校与看板模块**：
  - 院校库：按省份/层次/类型/关键词检索；院校详情含专业目录、历年复试分数线走势、报录比
  - 后台院校管理：院校/专业/分数线/报录比维护，嵌套归属校验，全部写审计
  - 数据看板：今日/累计成交额、订单、新增用户、学习人次、客单价、待处理退款；成交与订单趋势、热销课程 TOP 6、订单状态分布
  - 看板按北京时间自然日统计、查询走主库，与订单/用户数据强一致
  - 用户管理完善：状态/职位筛选、注册与最近登录、活跃数据（订单/消费/选课/刷题/错题）
  - 审计日志完善：目标类型、动作关键词、操作人、日期范围检索
- **埋点与用户画像**：
  - 前端自动埋点：路由 VIEW、可见停留 DWELL、点击 CLICK；收藏/分享等业务动作显式上报，批量 + keepalive + 幂等
  - 原始事件落 `behavior_event`，同时写 Redis 实时特征（近 N 天计数、科目/内容偏好、最后活跃）
  - `@Scheduled` 定时聚合用户画像：累计行为、活跃天数、偏好科目、内容偏好、画像标签、活跃分，落 `user_profile`
  - 后台用户画像页：列表 + 详情（画像快照 + Redis 实时特征），支持手动触发聚合
  - 详见 [docs/analytics.md](docs/analytics.md)
- 后台页面：数据看板、权限分组、用户管理、审计日志、课程/讲师/文章/资料/Banner、订单、退款、优惠券、秒杀、评价审核、题库、试卷、院校库、用户画像
- Flyway 迁移与种子数据（V1–V25）

## 技术栈

- 后端：Spring Boot 4.2.0、Java 17、Spring Security 7、Spring Data JPA、Flyway、MySQL 8（mysql-connector-j）
- 前端：Vue 3、Vite、TypeScript、Element Plus、Pinia、Vue Router、Axios
- 中间件：Redis（验证码/限流/秒杀库存）、Kafka（秒杀异步建单与死信队列、搜索同步）、Elasticsearch 9.5.7（课程/院校搜索、IK 中文分词、拼音检索、语义搜索）、Canal 1.1.8（订阅 MySQL binlog 增量同步 ES）

> 时间约定：数据库 `DATETIME(3)` 统一存 UTC，Java 使用 `LocalDateTime.now(ZoneOffset.UTC)`；不使用 `hibernate.jdbc.time_zone`，避免 `LocalDateTime` 被二次时区换算导致 SQL 时间比较错位。前端展示时统一转为本地时间。

## 环境要求

- JDK 17
- Node.js 22+
- MySQL 8.0+（本机实例 `localhost:3306`，字符集 `utf8mb4`；ES 同步需要开启 binlog：`log_bin=ON`、`binlog_format=ROW`、`binlog_row_image=FULL`，MySQL 8 默认满足）
- Redis 7+（`docker compose up -d redis`，映射本机 `6380`；开发默认密码 `pass4Redis`，生产环境请用环境变量覆盖）
- Kafka 4.x（`docker compose up -d kafka`，秒杀异步建单与搜索同步必需）
- Elasticsearch 9.5.7（`docker compose up -d elasticsearch`，自定义镜像已内置 IK 中文分词与拼音插件，映射本机 `9200`）
- Canal 1.1.8（`docker compose up -d canal`，订阅 MySQL binlog 投递 Kafka 以增量同步 ES；配置在 `docker/canal/conf/`）

## 本地私有配置

数据库密码、Redis 密码、JWT 密钥不写入仓库。复制示例文件后填写本地值：

```bash
cp application-local.yml.example application-local.yml
```

`application-local.yml` 已被 `.gitignore` 忽略，`application.yml` 通过
`spring.config.import: optional:file:./application-local.yml` 加载它。也可以使用环境变量覆盖：

```bash
DB_MASTER_PASSWORD=... DB_READ_PASSWORD=... REDIS_PASSWORD=... JWT_SECRET=... ./mvnw spring-boot:run
```

JWT 密钥需为 Base64 编码、解码后至少 32 字节，可用 `openssl rand -base64 32` 生成。

### 敏感配置加密（ENC）

`application.yml` 中敏感项的默认值以 `ENC(密文)` 形式保存（AES-256-GCM；密文可以入库，主密钥不入库）。
启动时 `EncryptedPropertyPostProcessor` 用主密钥解密，主密钥来自环境变量 `CONFIG_MASTER_KEY`
或项目根目录下已被 `.gitignore` 忽略的 `config-master.key`：

```bash
node scripts/encrypt-config.mjs key              # 生成主密钥并写入 ./config-master.key
node scripts/encrypt-config.mjs "your-password"  # 加密明文，输出 ENC(密文) 填到配置文件
```

- 没有主密钥文件、也没有设置 `CONFIG_MASTER_KEY` 时，用环境变量覆盖敏感项（如 `DB_MASTER_PASSWORD`），
  或按示例文件 `application-local.yml.example` 填明文，同样可以启动。
- 支持 `${ENV:ENC(密文)}` 写法：设置了环境变量就直接使用环境变量，无需主密钥。
- `config-master.key` 丢失后已加密的配置无法解密；生产环境请用 KMS / 部署平台 Secret 托管主密钥。

## 数据库初始化

MySQL 8 实例中创建主库 `smart_learning` 与应用账号（密码请替换为强密码，并通过 `application-local.yml` 或环境变量配置给应用）：

```sql
CREATE DATABASE IF NOT EXISTS smart_learning
    DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;

CREATE USER IF NOT EXISTS 'smart_learning_app'@'%' IDENTIFIED BY '<MASTER_DB_PASSWORD>';
GRANT ALL PRIVILEGES ON smart_learning.* TO 'smart_learning_app'@'%';
FLUSH PRIVILEGES;
```

也可以先替换 `scripts/init-databases.sql` 中的密码占位符再执行：

```bash
mysql -h127.0.0.1 -P3306 -uroot -p --default-character-set=utf8mb4 < scripts/init-databases.sql
```

首次启动时 Flyway 只对主库执行迁移（当前 V1–V25，全部为 MySQL 方言），自动建表并灌入演示种子数据。
`scripts/init-databases.sql` 同时会创建 Canal 订阅账号 `canal`（需要 `REPLICATION SLAVE, REPLICATION CLIENT, SELECT` 权限），
密码需与 `docker/canal/conf/example/instance.properties` 一致；已有库可单独补执行其中 canal 账号那几行。
本机演示默认读库也指向 `smart_learning`（`application.yml` 中 `app.datasource.read.url`），无需额外同步；
如需独立只读库 `smart_learning_read`，按 `scripts/sync-read-db.sql` 中的 mysqldump 命令同步并修改读库配置。
生产环境请使用 MySQL 主从复制，详见 `docs/read-write-splitting.md`。

## 启动

秒杀需要 Redis 与 Kafka，搜索需要 Elasticsearch 与 Canal；首次使用先启动全部中间件（容器不随开机自启，每次打开 Docker Desktop 后手动执行）：

```bash
docker compose up -d
```

Redis 映射到本机 `6380`（与 6379 上的其他 Redis 实例隔离），密码为 `pass4Redis`。
Elasticsearch 首次启动约 30–60 秒，`docker compose ps` 显示 `healthy` 后再启动后端；索引为空时后端会自动从主库全量重建。
Canal 通过 binlog 把 `course` / `university` / `university_major` 的变更投递到 Kafka `search-sync`，同步说明与 binlog 要求见 `docs/search.md` 第 6 节。

后端：

```bash
./mvnw spring-boot:run
```

前端：

```bash
cd frontend
npm install
npm run dev
```

- 后端：http://localhost:8080
- 前端：http://localhost:5173
- Swagger：http://localhost:8080/swagger-ui/index.html
- 健康检查：http://localhost:8080/actuator/health

## 实时聊天

- 学生登录后，首页右下角「在线咨询」可以找授课老师，或使用「智能客服」。
- 老师登录后进入「会话工作台」`/admin/chats` 接待学生。
- 智能客服调用 OpenAI 兼容 API，把课程/老师等数据库信息拼进提示词回答，暂不做 RAG。
- 智能客服流式输出、支持快捷提问；管理员可在 `/admin/ai-settings` 填写/切换模型 Key。
- 在线状态、消息收发、未读、历史消息均已落库；实现说明见 `docs/实时聊天说明.md`。

### 多账号演示

登录页底部有「在新窗口登录其他账号」。登录态按标签页隔离（sessionStorage）：

- 同一个标签页刷新仍保持登录；
- 新窗口/新标签页默认未登录，可以分别登录 `admin`、`teacher`、`student` 演示三种角色，互不覆盖。

### 智能客服配置

推荐管理员登录后台，进入 **「智能客服设置」`/admin/ai-settings`** 填写/切换模型 Key，页面保存的 Key 会加密落库。

也可以在 `application-local.yml` 中配置默认值（该文件已被 git 忽略）：

```yaml
app:
  ai:
    base-url: https://api.deepseek.com
    api-key: ${LLM_API_KEY:}
    model: deepseek-chat
```

也可以直接设置环境变量 `LLM_API_KEY`。未配置 Key 时，智能客服会返回提示，不会编造答案。

多实例部署时开启 Redis Pub/Sub：

```yaml
app:
  chat:
    redis-pubsub-enabled: true
```

## 演示账号

| 账号 | 密码 | 分组 | 说明 |
|---|---|---|---|
| admin | Admin@123 | ADMIN | 全部权限，ALL 数据范围 |
| teacher | Teacher@123 | TEACHER | 管理端入口，OWN 数据范围 |
| student | Student@123 | STUDENT | 学员，SELF 数据范围 |
| teacher2 | Teacher@123 | TEACHER + STUDENT | 演示多分组权限并集 |

学生端的「客服」是智能问答客服，不需要登录客服账号；`service` 账号仅保留给后台内部使用。

邮箱登录演示：`student@example.com`。
开发环境（`app.auth.dev-mode=true`）验证码会输出到后端日志。

## 交易演示流程

1. `student` 登录 → 课程详情领取优惠券 → 立即报名 → 确认订单页选择优惠券 → 提交订单。
2. 模拟收银台选择「模拟支付宝 / 模拟微信」→ 确认支付 → 支付成功并开通课程。
3. 打开「我的中心」：我的订单、我的优惠券、我的课程均可见；再次进入课程详情显示已购买。
4. 我的订单 → 申请退款；`admin` 登录后台 → 退款审核 → 通过后撤销课程权限，订单变为已退款。
5. 待支付订单 30 分钟未支付会自动关闭并释放优惠券（后台每 60 秒清扫，活动库存与优惠券过期同样处理）。

自动化验收脚本（API/UI 冒烟会创建订单，建议先重置交易数据）：

```bash
mysql -h127.0.0.1 -P3306 -uroot -p --default-character-set=utf8mb4 smart_learning < scripts/reset-trade-data.sql
node scripts/trade-smoke.mjs              # 交易 API 全链路（领券→下单→支付→退款→审核）
node scripts/trade-scheduler-test.mjs     # 超时关单 + 优惠券释放/过期
node frontend/scripts/trade-ui-smoke.cjs  # 浏览器 UI 全链路（需前后端已启动）
```

`reset-trade-data.sql` 会清空订单/退款/支付/选课/用户优惠券并恢复优惠券库存与课程学习人数，不影响课程与用户数据。默认读库与主库同库，重置后无需额外同步；如果配置了独立只读库 `smart_learning_read`，需重新执行 `scripts/sync-read-db.sql` 中的 mysqldump 命令。

## 秒杀演示流程

1. `admin` 登录后台 → 秒杀活动 → 新增/编辑活动（课程、秒杀价、名额、时段），保存后自动预热 Redis。
2. 前台「秒杀专区」查看倒计时与剩余名额；`student` 登录后点「立即抢购」。
3. 后端 Lua 原子预扣库存 → 发送 Kafka 消息 → 消费者建单 → 页面每秒轮询结果，成功后跳转模拟收银台。
4. 15 分钟内支付 → 开通课程、秒杀记录变为 `PAID`；不支付则超时关单并回补库存，名额重新可抢。
5. 后台「抢购记录」查看每人状态；「对账」按有效记录重算 DB 库存并覆盖 Redis。

```bash
node scripts/seckill-smoke.mjs        # 创建活动 → 抢购 → 建单 → 支付 → 记录 PAID
node scripts/seckill-concurrency.mjs  # 20 用户 × 10 并发抢 10 个名额，断言不超卖、不重复
# 清理冒烟产生的秒杀订单/记录/临时用户并回补库存（保留 V11 演示活动）
mysql -h127.0.0.1 -P3306 -uroot -p --default-character-set=utf8mb4 smart_learning < scripts/reset-seckill-data.sql
```

秒杀设计细节（Redis 键、Lua 返回码、Kafka 重试/死信、对账口径）见 [docs/seckill.md](docs/seckill.md)。

## 学习演示流程

1. `student` 登录 → 购买并支付任意课程 → 课程详情按钮变为「去学习」。
2. 进入学习页：播放视频、切换章节；暂停/切课时自动保存进度，下次进入续播。
3. 在课时下方记录笔记（可编辑/删除），右上角收藏课程。
4. 学习进度达 100%（或手动标记完成）后提交课程评价；后台 `admin` → 评价审核 → 通过。
5. 课程详情页展示已通过评价，课程评分按通过评价重算；个人中心「我的课程/我的收藏」可继续学习。

```bash
mysql -h127.0.0.1 -P3306 -uroot -p --default-character-set=utf8mb4 smart_learning < scripts/reset-trade-data.sql
node scripts/learn-smoke.mjs       # API：购课 → 进度 → 笔记 → 收藏 → 评价 → 审核
node frontend/scripts/learn-ui-smoke.cjs  # 浏览器 UI 全链路（需前后端已启动）
```

学习设计细节见 [docs/learn.md](docs/learn.md)。

## 题库与考试演示流程

1. `admin` → 题库管理 → 新增题目（单选/多选/判断）并配置选项与正确答案；被试卷引用的题目不能停用。
2. 后台试卷管理 → 新增试卷 → 从题库添加题目、设置每题分值与考试时长 → 发布。
3. `student` → 题库 → 选择科目/章节开始章节练习：每题作答后立即判题并展示解析；答错自动进入错题本。
4. 结束练习查看成绩报告（答对/答错/未作答/得分率/逐题解析）。
5. 错题本查看答案、标记已掌握，或点击「错题重做」只抽未掌握错题；重做答对自动标记掌握。
6. 题库首页选择已发布试卷开始限时考试：倒计时结束自动交卷，交卷后服务端统一判分并生成成绩报告。

```bash
mysql -h127.0.0.1 -P3306 -uroot -p --default-character-set=utf8mb4 smart_learning < scripts/reset-practice-data.sql
node scripts/practice-smoke.mjs            # API：建题/组卷/发布 → 练习判题 → 错题本 → 套卷判分 → 权限
node frontend/scripts/practice-ui-smoke.cjs # 浏览器 UI 全链路（需前后端已启动）
```

题库设计细节（判分规则、快照、错题口径、权限）见 [docs/practice.md](docs/practice.md)。

## 院校与看板演示流程

1. 前台「院校库」按省份/层次/类型筛选，进入院校详情查看专业目录、历年分数线走势与报录比。
2. `admin` → 院校库管理 → 新增院校/专业/分数线/报录比；「招生数据」抽屉可维护三类数据。
3. 后台「数据看板」查看今日与累计成交、订单、新增用户、学习人次，切换近 7/14/30 天趋势；热销课程与订单状态分布按所选周期统计。
4. 用户管理可按状态/职位筛选，点击「活跃数据」查看订单、消费、选课、练习与错题；审计日志可按类型/动作/操作人/日期检索。

```bash
node scripts/university-smoke.mjs              # API：院校 CRUD → 前台检索 → 看板一致性 → 审计 → 权限
node frontend/scripts/university-ui-smoke.cjs  # 浏览器 UI 全链路（需前后端已启动）
mysql -h127.0.0.1 -P3306 -uroot -p --default-character-set=utf8mb4 smart_learning < scripts/reset-university-data.sql
```

院校与看板设计细节见 [docs/university-stats.md](docs/university-stats.md)。

## 核心接口

| 方法 | 路径 | 说明 |
|---|---|---|
| GET | `/api/v1/auth/captcha` | 获取图形验证码（Base64 图片，2 分钟有效） |
| POST | `/api/v1/auth/login` | 账号密码登录（需图形验证码） |
| POST | `/api/v1/auth/sms/code` | 发送短信验证码（模拟，用于手机号注册） |
| POST | `/api/v1/auth/email/code` | 发送邮箱验证码 |
| POST | `/api/v1/auth/email/login` | 邮箱验证码登录（需已注册 + 图形验证码） |
| POST | `/api/v1/auth/register` | 手机号/邮箱验证码注册，注册后自动登录 |
| POST | `/api/v1/auth/refresh` | 刷新令牌（轮换） |
| GET | `/api/v1/auth/me` | 当前用户 + 权限 + 菜单 |
| GET | `/api/v1/admin/groups` | 权限分组列表 |
| PUT | `/api/v1/admin/groups/{id}/privs` | 整组覆盖权限 |
| GET | `/api/v1/admin/users` | 用户分页/搜索 |
| GET/POST/PUT | `/api/v1/admin/positions...` | 职位字典与默认分组（选择职位自动带出分组） |
| PUT | `/api/v1/admin/users/{id}/groups` | 分配用户分组 |
| GET | `/api/v1/admin/users/{id}/permissions` | 有效权限预览 |
| GET | `/api/v1/admin/audit-logs` | 审计日志 |
| GET/POST/PUT/DELETE | `/api/v1/admin/courses...` | 课程 CRUD、上下架、章节课时 |
| GET/POST/PUT/DELETE | `/api/v1/admin/teachers...` | 讲师管理 |
| GET/POST/PUT/DELETE | `/api/v1/admin/articles...` | 文章管理 |
| GET/POST/PUT/DELETE | `/api/v1/admin/materials...` | 资料管理 |
| GET/POST/PUT/DELETE | `/api/v1/admin/banners...` | Banner 管理 |
| POST | `/api/v1/admin/upload` | 本地文件上传 |
| GET | `/api/v1/public/home` | 首页聚合数据 |
| GET | `/api/v1/public/courses`、`/courses/{id}` | 前台课程列表/详情（走从库） |
| GET | `/api/v1/public/teachers`、`/articles`、`/materials`、`/banners` | 前台内容 |
| GET | `/api/v1/public/coupons?courseId=` | 课程可领优惠券（走从库） |
| POST | `/api/v1/coupons/{id}/claim` | 领取优惠券 |
| GET | `/api/v1/my/coupons`、`/my/orders`、`/my/courses` | 我的优惠券/订单/课程（强一致主库） |
| GET | `/api/v1/my/purchase-status?courseId=` | 课程购买状态（已购/待支付） |
| POST | `/api/v1/orders/preview`、`/orders` | 订单预览计价 / 创建订单 |
| POST | `/api/v1/orders/{orderNo}/cancel`、`/refund` | 取消订单 / 申请退款 |
| GET | `/api/v1/payments/channels`、POST `/payments/{orderNo}/pay` | 支付渠道 / 模拟支付 |
| GET | `/api/v1/admin/orders`、`/admin/refunds` | 后台订单 / 退款审核 |
| GET/POST/PUT | `/api/v1/admin/coupons*` | 后台优惠券管理 |
| GET | `/api/v1/seckill/activities` | 秒杀专区列表（公开） |
| POST | `/api/v1/seckill/activities/{id}/claim` | 抢购（Redis 预扣 + Kafka 入队） |
| GET | `/api/v1/seckill/activities/{id}/result` | 轮询抢购/建单结果 |
| GET/POST/PUT/DELETE | `/api/v1/admin/seckill/activities...` | 后台秒杀活动、抢购记录、库存对账 |
| GET | `/api/v1/learn/courses/{courseId}` | 学习页数据（章节/课时/进度/收藏/我的评价） |
| POST | `/api/v1/learn/courses/{courseId}/lessons/{lessonId}/progress` | 上报学习进度 |
| GET/POST/PUT/DELETE | `/api/v1/learn/.../notes`、`/learn/notes/{id}` | 课时笔记 |
| GET/POST/DELETE | `/api/v1/learn/favorites` | 收藏列表 / 收藏 / 取消 |
| POST | `/api/v1/learn/courses/{courseId}/reviews` | 提交课程评价 |
| GET | `/api/v1/public/courses/{courseId}/reviews` | 公开评价汇总 |
| GET/PUT | `/api/v1/admin/reviews...` | 后台评价审核 |
| GET | `/api/v1/practice/overview` | 题库首页：科目/章节统计、已发布试卷、我的统计与记录 |
| POST | `/api/v1/practice/sessions` | 开始章节练习 / 错题重做 |
| POST | `/api/v1/exams` | 开始限时套卷 |
| GET/PUT | `/api/v1/exams/{recordId}`、`/answers` | 答题会话 / 保存答案（练习即时判题） |
| POST | `/api/v1/exams/{recordId}/submit` | 交卷并服务端判分 |
| GET | `/api/v1/exams/{recordId}/result`、`/exams/records` | 成绩报告 / 我的练习考试记录 |
| GET/PUT/DELETE | `/api/v1/wrong-questions...` | 错题本列表 / 标记掌握 / 移除 |
| GET/POST/PUT | `/api/v1/admin/questions...` | 后台题库 CRUD 与启停用 |
| GET/POST/PUT/DELETE | `/api/v1/admin/papers...` | 后台组卷、发布/下架、停用 |
| GET | `/api/v1/public/universities` | 院校检索（省份/层次/类型/关键词） |
| GET | `/api/v1/public/universities/{id}` | 院校详情：专业目录、分数线、报录比 |
| GET | `/api/v1/public/universities/featured` | 首页精选院校 |
| GET/POST/PUT/DELETE | `/api/v1/admin/universities...` | 后台院校/专业/分数线/报录比维护 |
| GET | `/api/v1/admin/stats/dashboard?days=` | 数据看板：汇总、趋势、热销课程、订单状态 |
| GET | `/api/v1/admin/users?status=&position=` | 用户状态/职位筛选 |
| GET | `/api/v1/admin/users/{id}/activity` | 用户活跃数据 |
| GET | `/api/v1/admin/audit-logs?targetType=&action=&userId=&from=&to=` | 审计多条件检索 |
| GET | `/api/v1/system/route-check/read` | 验证读路由（默认同库 `smart_learning`，可配置为 `smart_learning_read`） |
| GET | `/api/v1/system/route-check/master` | 验证写路由（`smart_learning`） |
| POST | `/api/v1/system/kafka-check` | Kafka 生产者冒烟（发送 `system-check`） |

## 项目代码地图

完整目录与「路径 ↔ 模块/功能」对照见 [docs/project-structure.md](docs/project-structure.md)。

- 权限模型：[docs/permission.md](docs/permission.md)
- 读写分离：[docs/read-write-splitting.md](docs/read-write-splitting.md)
- 秒杀设计：[docs/seckill.md](docs/seckill.md)
- 学习设计：[docs/learn.md](docs/learn.md)
- 题库考试设计：[docs/practice.md](docs/practice.md)
- 院校与看板设计：[docs/university-stats.md](docs/university-stats.md)
- 实时聊天：[docs/实时聊天说明.md](docs/实时聊天说明.md)
- 三分钟答辩演讲稿：[docs/三分钟答辩演讲稿.md](docs/三分钟答辩演讲稿.md)
- 文件分片与断点续传答辩稿：[docs/三分钟答辩演讲稿-文件分片与断点续传.md](docs/三分钟答辩演讲稿-文件分片与断点续传.md)
- 页面性能优化与实时聊天全流程：[docs/页面性能优化与实时聊天说明.md](docs/页面性能优化与实时聊天说明.md)
- 组员拉取与运行（含跨电脑差异）：[docs/组员拉取与运行说明.md](docs/组员拉取与运行说明.md)
- 后续优化与功能规划：[docs/后续优化与功能规划.md](docs/后续优化与功能规划.md)
- 2026-11-25 会话记录：[docs/chat-history-2026-11-25.md](docs/chat-history-2026-11-25.md)

## 后续模块

Elasticsearch 搜索等，按模块逐个交付，见 `docs/project-structure.md` 末尾规划。
