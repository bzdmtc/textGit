# RBAC 权限控制 答辩演讲稿

> 预计 6–8 分钟。  
> 【】内是动作提示，不用念出来。  
> 如果时间紧：重点讲清登录流程、JWT + 权限快照、`@RequiresPriv` 鉴权和权限即时生效。

---

## 开场（约 30 秒）

各位老师好，我负责的部分是 RBAC 权限控制，包括登录认证、接口权限、角色权限的增删改和 JWT。

我们系统的用户分为学员、讲师、管理员等，不同身份能访问的菜单和接口完全不同；而且权限不是写死在代码里的，管理员可以在后台动态新增权限分组、分配权限，修改后立即生效。下面我按模型设计、登录与 JWT、接口鉴权、分组权限管理四个部分汇报。

---

## 一、数据模型（约 1 分钟）

【切到数据库表 / `docs/permission.md`】

我们的权限模型是标准 RBAC 的变体，参考了禅道的权限分组设计：

- `sys_user` 用户表
- `sys_group` 权限分组，相当于 RBAC 里的角色
- `sys_priv` 权限点，用 `module + method` 唯一标识，比如 `course/create`、`group/browse`；`type` 分 VIEW 和 ACTION，VIEW 对应菜单，ACTION 对应按钮和写接口
- `sys_user_group` 用户和分组多对多；`sys_group_priv` 分组和权限多对多

一个用户可以属于多个分组，最终权限取所有分组的**并集**。比如演示账号 `teacher2` 同时属于 TEACHER 和 STUDENT，权限就是两者的并集。

除了功能权限，分组上还有 `data_scope` 数据范围：ALL 全部、OWN 只能看自己负责的数据、SELF 只能看本人数据。RBAC 解决“能不能操作”，数据范围解决“能操作哪些数据”。

权限点不是手写 SQL 维护的：代码里用 `PrivilegeRegistry` 声明，应用启动时 `PrivilegeSyncService` 自动同步到 `sys_priv`——缺失新增、已有更新、代码里删除的标记 DEPRECATED，保证权限字典和代码一致。

---

## 二、登录认证与 JWT（约 2.5 分钟）

【打开 `AuthController.java` → `AuthService.java` → `JwtService.java`】

先看登录流程。账号密码登录入口在 `AuthService.login`：

1. 先检查账号冷却时间，连续输错从第 3 次起会冷却 10 秒、20 秒、40 秒，最长 60 秒；
2. 必须通过图形验证码，验证码答案存在 Redis，2 分钟过期，验证一次就删除；
3. 按账号、手机号或邮箱查询用户；
4. 检查账号是 ACTIVE 状态；
5. 用 `BCryptPasswordEncoder` 比对密码；
6. 成功后清空失败计数，更新最后登录时间；
7. 加载用户权限快照，签发 access token 和 refresh token。

另外还有 IP 级限流 `AuthThrottleService`，比如登录每分钟最多 30 次，防止换账号绕过单账号冷却。还支持邮箱验证码登录，以及手机号/邮箱验证码注册，注册后自动加入 STUDENT 分组。

JWT 部分在 `JwtService`：

- Access Token 用 JJWT 做 HMAC 签名，载荷里有用户 ID、账号、权限版本 `pv`、类型 `access` 和唯一 `jti`，默认有效期 2 小时；
- Refresh Token 是随机串，数据库 `refresh_token` 表只存 SHA-256 哈希，默认 7 天；
- 刷新时会校验未撤销未过期，把旧 refresh token 标记撤销并轮换签发新的一对；登出会吊销该用户所有 refresh token。

每次请求进入 `JwtAuthenticationFilter`：取出 `Authorization: Bearer` 头，解析并验签，然后按用户 ID 从主库加载最新的用户和权限快照，写入 Spring Security 的 `SecurityContext`。Token 无效或过期时按匿名放行，受保护的接口由 `RestAuthEntryPoint` 返回 401。

前端这边，`api/http.ts` 请求拦截器自动带 Bearer；收到 401 时用 refresh token 刷新并重试原请求一次，用 Promise 单飞避免并发重复刷新；刷新失败就清空登录态跳登录页。

---

## 三、接口权限（约 1.5 分钟）

【打开 `SecurityConfig.java` → `PrivilegeInterceptor.java` → `PermissionService.java`】

接口鉴权分两层。

第一层是 `SecurityConfig`：系统是无状态的，关闭 CSRF 和 Session；登录、验证码、公开课程、埋点、健康检查这些放行，其余接口都要求认证。401 和 403 分别由 `RestAuthEntryPoint` 和 `RestAccessDeniedHandler` 返回统一 JSON。

第二层是细粒度权限：控制器方法上标 `@RequiresPriv(module = "group", method = "browse")` 这样的注解，`PrivilegeInterceptor` 拦截 `/api/**`，取出注解后检查当前用户的权限快照有没有这个权限点，没有就抛 `AccessDeniedException`，统一处理成 403。

权限快照在 `PermissionService` 里生成：

1. 查用户所有启用分组；
2. 查分组权限取并集；
3. 把 VIEW 且有菜单路径的权限生成动态菜单；
4. 计算最高数据范围 ALL > OWN > SELF；
5. 结果用 Caffeine 缓存，缓存键带用户 ID，并根据 `priv_version` 判断是否过期。

前端有路由守卫和 `v-priv` 指令，没有权限的菜单和按钮会隐藏，但这只是体验层；即使绕过前端直接调接口，后端也会返回 403。

---

## 四、角色权限增删改与即时生效（约 1.5 分钟）

【打开 `GroupService.java` / 后台权限分组页面】

权限分组的增删改接口都在 `GroupAdminController`，每个接口都有对应的 `@RequiresPriv` 权限点。

`GroupService` 里几个关键点：

- 新增/编辑分组时校验编码唯一；
- 分配权限时校验权限点必须存在且是启用状态，避免幽灵权限，然后先删除旧关系再批量插入；
- 删除实际上是停用，组里还有用户时禁止停用，数据保留便于追溯；
- 每次变更都通过 `AuditService` 写审计日志，记录操作人、IP、变更前后的 JSON。

最重要的是**权限修改即时生效**。我们的做法是：分组授权变化、用户分组变化或者状态变化时，递增受影响用户的 `priv_version`，同时清理 Caffeine 缓存。下一次请求 `JwtAuthenticationFilter` 会重新加载用户，`PermissionService` 发现缓存里的版本号和数据库不一致，就会重新查库生成权限快照。所以管理员改完权限，用户不用重新登录，下一个请求就生效。

---

## 五、演示（约 1 分钟）

【打开浏览器】

1. 管理员登录，进入「权限分组」，展示分组列表和分配权限弹窗；
2. 新标签页用 teacher 登录，菜单只有讲师权限，直接调用分组接口返回 403；
3. 管理员给 TEACHER 去掉一个权限，teacher 不重新登录，刷新后立即 403；恢复后立即恢复；
4. 打开审计日志，展示变更前后的差异记录。

---

## 结尾（约 30 秒）

总结一下：我们实现了完整的登录认证、JWT 无状态会话、基于权限分组并集的 RBAC 模型、`@RequiresPriv` 接口级鉴权、权限变更即时生效以及审计追溯，并且对登录暴力破解、验证码、Token 轮换等做了安全加固。

我的汇报到这里，请各位老师批评指正，谢谢。

---

## 附：时间紧时的删减建议

- 模型：保留用户—分组—权限点四级关系和并集取权限。
- 登录：保留验证码 + 失败冷却 + BCrypt + 签发双 Token。
- JWT：保留 Claims 内容和 refresh token 哈希轮换/吊销。
- 接口权限：保留 `@RequiresPriv` + 拦截器 + 权限快照 + 401/403 区别。
- 增删改：保留分配权限校验 + 审计 + `priv_version` 即时生效。
