# RBAC 权限控制 答辩材料

> 对应评分点：登录认证、接口权限、角色权限增删改、JWT
> 对应代码：`src/main/java/com/example/smart_learning/auth/`、`security/`、`permission/`
> 对应文档：`docs/permission.md`

---

## 一、答辩主线（一句话）

> 项目基于 Spring Security + JWT 实现无状态认证，用「用户 — 权限分组 — 权限点」的 RBAC 模型（分组即角色，支持一人多组、权限取并集）配合 `@RequiresPriv` 注解做接口级鉴权，并辅以数据范围（ALL/OWN/SELF）、权限版本号即时生效和审计日志。

---

## 二、整体架构

```text
┌──────────────┐   登录/注册/刷新/登出    ┌─────────────────────────┐
│   前端 Vue3   │ ──────────────────────▶ │ AuthController          │
│  LoginView   │ ◀── access + refresh ─── │ AuthService             │
│  auth store  │                           │ CaptchaService(Redis)   │
│  router守卫   │                           │ AuthThrottleService     │
│  v-priv 指令  │                           └───────────┬─────────────┘
└──────┬───────┘                                       │ 签发 JWT / 存 refresh hash
       │ Authorization: Bearer <access>                ▼
       ▼                                     ┌──────────────────┐
┌──────────────────────┐                     │ sys_user         │
│ JwtAuthenticationFilter│──解析 JWT──▶ userId │ refresh_token    │
│  加载 LoginUser 权限快照 │                     └──────────────────┘
└──────┬───────────────┘
       ▼
┌──────────────────┐  无权限 403   ┌────────────────────────────┐
│ SecurityFilterChain │ ─────────▶ │ RestAuthEntryPoint(401)     │
│ PrivilegeInterceptor│            │ RestAccessDeniedHandler(403)│
│  @RequiresPriv(module, method)   │ GlobalExceptionHandler      │
└──────┬───────────┘                └────────────────────────────┘
       ▼ 权限快照
┌──────────────────────────────────────────────────────────────┐
│ sys_user_group ─ sys_group ─ sys_group_priv ─ sys_priv        │
│ 多分组权限并集 + 最高数据范围 + VIEW 权限生成动态菜单            │
└──────────────────────────────────────────────────────────────┘
```

---

## 三、数据模型（RBAC）

| 表 | 作用 |
|---|---|
| `sys_user` | 用户，含 `password_hash`、`status`、`priv_version`（权限版本）、`position`（职位） |
| `sys_group` | 权限分组（相当于角色），含 `code`、`name`、`description`、`data_scope`(ALL/OWN/SELF)、`limited`、`status` |
| `sys_user_group` | 用户—分组多对多，`UNIQUE(user_id, group_id)` |
| `sys_priv` | 权限字典，唯一键 `(module, method)`；`type` 为 VIEW（菜单）/ACTION（操作） |
| `sys_group_priv` | 分组—权限多对多，`UNIQUE(group_id, priv_id)` |
| `sys_position` | 职位字典，绑定一个默认权限分组（只是组织岗位，不直接鉴权） |
| `sys_audit_log` | 权限/用户变更审计（操作人、动作、前后 JSON、IP） |
| `refresh_token` | 刷新令牌，只存 SHA-256 哈希、过期时间、revoked、rotated_at |

**模型说明**：用户可属于多个分组，有效权限取并集；权限点由代码 `PrivilegeRegistry` 声明，应用启动时 `PrivilegeSyncService` 同步到 `sys_priv`（缺失新增、已有更新、代码移除的标 `DEPRECATED` 不物理删除）。

---

## 四、逐项实现

### 1. 登录认证（`AuthController` / `AuthService`）

接口：

| 方法 | 路径 | 说明 |
|---|---|---|
| GET | `/api/v1/auth/captcha` | 生成 4 位图形验证码，答案存 Redis `auth:captcha:{id}`，TTL 2 分钟，一次性 |
| POST | `/api/v1/auth/login` | 账号密码登录（账号/手机号/邮箱均可作为 account） |
| POST | `/api/v1/auth/email/code` | 发送邮箱验证码 |
| POST | `/api/v1/auth/email/login` | 邮箱验证码登录 |
| POST | `/api/v1/auth/sms/code` | 发送短信验证码 |
| POST | `/api/v1/auth/register` | 手机号/邮箱验证码注册 |
| POST | `/api/v1/auth/refresh` | refresh token 轮换刷新 |
| POST | `/api/v1/auth/logout` | 吊销当前用户全部 refresh token |
| GET | `/api/v1/auth/me` | 当前用户信息 + 权限 + 菜单 + 数据范围 |

账号密码登录流程（`AuthService.login`）：
1. 检查账号冷却：连续失败第 3 次起冷却 10s/20s/40s，上限 60s（Redis `auth:login:fail:*`、`auth:login:cooldown:*`，账号转小写防绕过）
2. 校验图形验证码（Redis 删除即一次性）
3. 按账号 / 手机号 / 邮箱查找用户
4. 检查账号状态 `status == ACTIVE`
5. BCrypt 校验密码（`BCryptPasswordEncoder`）
6. 清空失败计数，更新 `last_login_at`
7. 加载 `LoginUser` 权限快照，签发 access + refresh
- IP 级限流：`AuthThrottleService` 固定窗口计数，登录 30 次/分钟、验证码 60 次/分钟、发码 10 次/分钟等，防止换账号绕过冷却
- 注册：同一目标 Redis 分布式锁 `auth:register:lock:*` 防并发重复创建；自动加入 `STUDENT` 分组

### 2. JWT（`JwtService` / `JwtAuthenticationFilter` / `http.ts`）

- Access Token：JJWT HMAC 签名，Claims：
  - `sub = userId`
  - `account`
  - `pv = priv_version`（权限版本）
  - `type = access`
  - `jti = UUID`（唯一标识，便于后续黑名单）
  - 默认有效期 2 小时（`app.jwt.access-ttl:PT2H`）
- Refresh Token：随机 64 位十六进制串，数据库只存 SHA-256 哈希，默认 7 天（`P7D`）
  - `refresh()` 校验存在、未撤销、未过期 → 旧 token 标记 `revoked + rotated_at` → 轮换签发新的一对
  - `logout()` 调用 `revokeAllByUserId(userId)` 吊销全部 refresh token
- 请求认证（`JwtAuthenticationFilter extends OncePerRequestFilter`）：
  1. 读 `Authorization: Bearer xxx`
  2. `jwtService.parseAccessToken` 验签、校验 `type=access`
  3. 按 `userId` 调 `userDetailsService.loadById`（主库）加载最新用户与权限快照
  4. `user.isEnabled()` 为真才写入 `SecurityContext`
  5. 无效/过期 Token 不抛异常，按匿名继续 → 受保护接口由 `RestAuthEntryPoint` 返回 401
- 前端（`frontend/src/api/http.ts`、`stores/auth.ts`）：
  - 请求拦截器自动带 Bearer
  - 响应 401 时用 refresh token 自动刷新并重试原请求一次；`refreshing` Promise 单飞避免并发重复刷新
  - 刷新失败清空 Token 跳转登录
  - Token 存 `sessionStorage`，实现多账号标签页隔离（admin/teacher/student 可同时演示）

### 3. 接口权限

- 过滤链（`SecurityConfig`）：
  - `STATELESS` 会话策略，禁用 CSRF（JWT 放 Header，不依赖 Cookie）
  - `permitAll`：登录/验证码/注册/刷新、`/api/v1/public/**`、`/api/v1/track/**`、秒杀活动列表、`/uploads/**`、`/ws/**`、健康检查、Swagger
  - 其余 `.anyRequest().authenticated()`
  - 401 → `RestAuthEntryPoint`；403 → `RestAccessDeniedHandler`
- 细粒度鉴权：
  - 注解 `@RequiresPriv(module, method)`（可标方法或类）
  - `PrivilegeInterceptor` 在 `WebConfig` 注册拦截 `/api/**`，读取注解后校验 `LoginUser.hasPriv(module, method)`
  - 不通过抛 `AccessDeniedException`，由 `GlobalExceptionHandler` 统一返回 403 JSON
- 权限快照（`PermissionService.getSnapshot`）：
  1. 查用户所有启用分组的 `groupIds`
  2. 查这些分组的权限点（`sys_group_priv`）取并集 → `rights: Map<module, Set<method>>`
  3. `type = VIEW` 且有 `menu_path` 的权限生成菜单 `menus`（按 sort 排序）
  4. 数据范围：取分组 `data_scope` 最高优先级 ALL > OWN > SELF
  5. `limited`：所有分组都受限才为 true
  6. Caffeine 本地缓存（最多 10000 条、10 分钟写过期），命中条件是 `cached.privVersion == user.privVersion`
- 前端体验层：
  - `/auth/me` 返回 `rights / menus / dataScope`
  - 路由 `meta.requiresAuth`、`meta.priv` 守卫（`router/index.ts`）
  - `v-priv="{ module, method }"` 指令无权限直接从 DOM 移除按钮
  - 菜单由后端菜单数据生成
  - **强调：前端隐藏只是体验，后端 `@RequiresPriv` 与 Spring Security 才是最终安全边界**

### 4. 角色（权限分组）权限增删改

接口（`GroupAdminController`，均需 `@RequiresPriv`）：

| 方法 | 路径 | 权限点 | 作用 |
|---|---|---|---|
| GET | `/api/v1/admin/groups` | `group/browse` | 分组列表（含人数） |
| GET | `/api/v1/admin/groups/{id}/privs` | `group/browse` | 查询分组已授权限 ID |
| GET | `/api/v1/admin/groups/{id}/users` | `group/browse` | 查看组内用户 |
| POST | `/api/v1/admin/groups` | `group/create` | 新增分组 |
| PUT | `/api/v1/admin/groups/{id}` | `group/edit` | 编辑名称/描述/数据范围/排序 |
| PUT | `/api/v1/admin/groups/{id}/privs` | `group/assign-priv` | 分配权限（整组覆盖） |
| DELETE | `/api/v1/admin/groups/{id}` | `group/delete` | 停用分组（有用户时禁止） |

`GroupService` 关键逻辑：
- 新增/编辑：编码转大写并校验唯一
- 分配权限：校验权限点全部存在且 `ACTIVE`，去重后删除旧关系再批量插入（先 `flush` 再插入）
- 停用：仅当组内无用户允许，保留数据不物理删除，便于审计追溯
- 用户管理（`UserAdminService`）：新增/编辑/状态/分配分组；空 `groupIds` 与 `null` 语义区分；切换职位自动移除旧职位默认分组、加入新职位默认分组、保留手动分组
- 审计：`AuditService.record(action, targetType, targetId, before, after)` 写入 `sys_audit_log`，含操作人（`SecurityUtils.currentUserId()`）、IP、前后 JSON

### 5. 权限即时生效

- `sys_user.priv_version` 初始 0
- 分组授权变化 / 用户分组变化 / 用户状态变化 / 分组数据范围变化时：
  - `userRepository.bumpPrivVersionByGroupId(groupId)` 或 `bumpPrivVersion(userId)`
  - `permissionService.evictAll()` / `evict(userId)`
- 下一次请求 `JwtAuthenticationFilter` 加载 `LoginUser` → `getSnapshot(user)` 发现缓存版本落后 → 从主库重建快照
- 结论：管理员改完权限，用户**不需要重新登录**，下一次请求立即按新权限判断

### 6. 数据范围与审计（加分项）

- `DataScopeService`：ALL 不限制；OWN 仅 `owner_user_id = 当前用户`；SELF 仅本人数据；`assertOwnerAccess()` 在课程/题库等模块做行级校验
- 审计日志：权限分组增删改、分配权限、用户增改、状态变更均有审计记录；后台可按目标类型/动作/操作人/时间检索

---

## 五、代码地图（答辩时按顺序打开）

| 路径 | 说明 |
|---|---|
| `auth/controller/AuthController.java` | 认证接口入口 + IP 限流 |
| `auth/service/AuthService.java` | 登录/注册/刷新/登出核心逻辑 |
| `auth/service/CaptchaService.java` | Redis 图形验证码（一次性） |
| `auth/service/AuthThrottleService.java` | IP 固定窗口限流 |
| `security/SecurityConfig.java` | 过滤链、白名单、无状态、401/403、BCrypt、CORS |
| `security/JwtService.java` | 签发/解析 Access Token |
| `security/JwtAuthenticationFilter.java` | 解析 Bearer → 加载用户 → 写 SecurityContext |
| `security/UserDetailsServiceImpl.java` | 加载用户 + 权限快照，组装 `LoginUser` |
| `security/PrivilegeInterceptor.java` | `@RequiresPriv` 校验拦截器 |
| `security/LoginUser.java` | 权限集合转 `GrantedAuthority`（`module:method`、`ROLE_xxx`） |
| `permission/service/PermissionService.java` | 权限并集、菜单、数据范围、Caffeine 缓存 |
| `permission/service/GroupService.java` | 分组增删改与授权、缓存失效、审计 |
| `permission/service/PrivilegeSyncService.java` | 启动同步 `PrivilegeRegistry` 到 `sys_priv` |
| `permission/service/DataScopeService.java` | 数据范围判断 |
| `frontend/src/stores/auth.ts` | 前端登录态、权限判断、菜单 |
| `frontend/src/api/http.ts` | Bearer 注入 + 401 自动刷新重试 |
| `frontend/src/router/index.ts` | 路由守卫 |
| `frontend/src/directives/privilege.ts` | `v-priv` 按钮权限 |
| `frontend/src/views/admin/GroupListView.vue` | 权限分组管理页 |

---

## 六、现场演示流程（3 分钟）

1. `admin / Admin@123` 登录 → 后台「权限分组」页
   - 展示 ADMIN / TEACHER / STUDENT / LIMITED 四个分组、人数、描述
   - 点开「分配权限」弹窗，展示按模块分组的权限点勾选
2. 新开标签页用 `teacher / Teacher@123` 登录
   - 菜单只显示讲师有权限的后台入口
   - 用 teacher 的 Token 请求 `GET /api/v1/admin/groups` → 403
   - 无权限按钮不显示（`v-priv`）
3. 回到 admin 给 TEACHER 移除 `group/browse`（或 `course/edit`）
   - teacher 不重新登录，刷新/调用接口立即 403
   - 再恢复后立即恢复访问（`priv_version` + Caffeine 缓存失效）
4. 打开「审计日志」展示分组权限变更的前后 JSON
5. 浏览器 DevTools → Network 展示 `Authorization: Bearer eyJ...`，`/auth/me` 返回 `rights/menus/dataScope`
6. 可选：错误 Token/清空 Token 请求受保护接口返回 401；refresh 流程

---

## 七、常见答辩问题与回答

### Q1：这算标准 RBAC 吗？为什么叫权限分组而不是角色？
算。RBAC = 用户—角色—权限。项目里 `sys_group` 承担“角色”的职责，`sys_group_priv` 是角色权限，`sys_user_group` 是用户角色；之所以叫“权限分组”是参考禅道的交互模型，好处是支持一个用户属于多个分组、权限取并集（演示账号 `teacher2` = TEACHER + STUDENT）。`position` 只是组织岗位，通过 `sys_position.group_id` 带出默认分组，本身不直接鉴权。

### Q2：密码怎么存的？安全吗？
BCrypt 加盐哈希（`BCryptPasswordEncoder`），数据库中不保存明文；登录时 `matches` 比对。数据库账号敏感配置在 `application-local.yml` 本地私有文件中，不会提交到仓库。

### Q3：JWT 里都放了什么？为什么权限不直接放 Token 里？
Token 放 `sub(userId)`、`account`、`pv(权限版本)`、`type=access`、`jti`、签发/过期时间。权限不放 Token 里：
- 管理员改权限后不需要等 Token 过期或强制重新登录
- Token 泄露也拿不到完整权限列表
- 每次请求从主库加载快照 + Caffeine 按版本号缓存，性能可控
`pv` 用于和缓存快照版本比对，保证权限变更即时生效。

### Q4：JWT 过期/被篡改/用户被禁用怎么办？
- 篡改或过期：`parseAccessToken` 验签失败抛异常，过滤器按匿名处理 → 受保护接口 401
- 前端收到 401 会用 refresh token 自动刷新并重试一次
- refresh token 也失效/被吊销 → 清空登录态跳登录页
- 用户被禁用：每次请求重新按 userId 加载 `LoginUser`，`isEnabled()` 为 false 不写入认证信息 → 401；同时 `setStatus` 会 bump 权限版本、清缓存

### Q5：登出之后 Access Token 还能用吗？
无状态 JWT 在 2 小时有效期内仍能通过验签；登出会吊销该用户所有 refresh token，无法再刷新。已知边界：若要求立即失效，可增加 Redis 黑名单（存 `jti`，TTL 等于剩余有效期）或缩短 access TTL；Token 里预留了 `jti` 就是这个演进方向。

### Q6：权限修改如何做到立即生效？
- 分组授权/用户分组/数据范围/状态变化时递增 `sys_user.priv_version`，并清除 Caffeine 缓存
- 下一次请求加载用户时 `PermissionService` 发现缓存版本与数据库版本不一致，重新查库构建快照
- 实测：给 TEACHER 移除 `group/browse` 后，teacher 不重新登录，下一次请求立即返回 403；恢复后立即恢复

### Q7：401 和 403 的区别？
- 401 Unauthorized：未登录、未携带 Token 或 Token 无效/过期 → `RestAuthEntryPoint`
- 403 Forbidden：已认证，但缺少 `@RequiresPriv` 要求的权限点，或 `DataScopeService` 越权访问他人数据 → `RestAccessDeniedHandler` / `GlobalExceptionHandler`

### Q8：前端隐藏按钮是不是就能防住了？
不够，前端 `v-priv` 和路由守卫只做体验层；真正的校验在后端 `PrivilegeInterceptor` + `@RequiresPriv`。即使绕过前端直接调接口也会 403；`SecurityConfig` 对所有非白名单接口要求认证。

### Q9：为什么关闭 CSRF？
项目是前后端分离、无状态 JWT 认证，Token 放在 `Authorization` Header 中而不是 Cookie，浏览器不会自动携带，CSRF 攻击难以生效；同时服务端不创建 Session。CORS 只放行本地前端源并允许凭据。

### Q10：怎么防暴力破解和验证码滥用？
- 账号维度：连续失败计数，第 3 次起冷却 10s/20s/40s，封顶 60s；账号大小写不敏感
- IP 维度：`AuthThrottleService` 固定窗口限流（登录 30 次/分钟、发码 10 次/分钟、注册 10 次/分钟等）
- 图形验证码答案存 Redis、2 分钟过期、验证后立即删除（一次性）
- 不锁定账号（避免被人恶意锁号），而是逐级冷却

### Q11：权限点很多，怎么维护？
`PrivilegeRegistry` 在代码中声明所有权限点（module/method/名称/类型/菜单/图标/排序），启动时 `PrivilegeSyncService` 自动同步到 `sys_priv`：缺失插入、已有更新、移除标 `DEPRECATED`。新旧模块迁移只需在注册表加声明，不改数据库手工脚本。

### Q12：本地 Caffeine 缓存和多实例部署怎么办？
单机项目用 Caffeine 足够；多实例时本地缓存各自失效会有一致性问题，可改为 Redis 集中缓存，或通过 Redis Pub/Sub / MQ 广播 `evict` 消息，或缩短缓存 TTL 作为兜底。这是已知的演进方向。

### Q13：审计日志记录了什么？有什么用？
`AuditService` 记录动作（如 `GROUP_ASSIGN_PRIV`、`USER_UPDATE`）、目标类型和 ID、操作人（从 SecurityContext 取）、IP、变更前后 JSON。用于权限变更追溯和责任定位，后台可通过目标类型/动作/操作人/日期筛选。

---

## 八、一页纸速记

- 认证：账号密码 + 图形验证码 + 邮箱验证码；BCrypt；失败逐级冷却 10/20/40/60s；IP 限流
- Token：Access 2h（HMAC，sub/account/pv/type/jti）；Refresh 7d 数据库存 SHA-256 哈希，轮换 + 吊销
- 401 vs 403：未认证 vs 已认证无权限
- 权限模型：`sys_user — sys_user_group — sys_group — sys_group_priv — sys_priv`，多分组并集
- 鉴权：`SecurityConfig` 认证 + `@RequiresPriv(module, method)` + `PrivilegeInterceptor`
- 生效：`priv_version` 递增 + Caffeine 快照按版本失效，下一次请求生效
- 菜单：`/auth/me` 返回 VIEW 权限生成的动态菜单；前端守卫/`v-priv` 只是体验层
- 数据范围：ALL > OWN > SELF；审计记录前后 JSON
- 关键取舍：无状态 JWT 换水平扩展；权限不塞 Token 换即时生效；登出 Access 残留靠短有效期/黑名单演进
