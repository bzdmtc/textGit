-- 埋点事件与用户画像
-- SQL Server 2025 / T-SQL

CREATE TABLE behavior_event (
    id              BIGINT IDENTITY(1,1) NOT NULL CONSTRAINT pk_behavior_event PRIMARY KEY,
    event_id        NVARCHAR(64)   NOT NULL,              -- 客户端事件 ID，用于重试去重
    user_id         BIGINT         NULL,                  -- 登录用户；匿名访问时为空
    anonymous_id    NVARCHAR(64)   NULL,                  -- 匿名设备/会话 ID
    event_type      NVARCHAR(16)   NOT NULL,              -- CLICK/LIKE/FAVORITE/SHARE/VIEW/DWELL
    target_type     NVARCHAR(32)   NULL,                  -- COURSE/ARTICLE/MATERIAL/UNIVERSITY/PAGE...
    target_id       BIGINT         NULL,
    page_path       NVARCHAR(300)  NULL,
    subject         NVARCHAR(32)   NULL,                  -- 课程科目，便于画像聚合
    duration_ms     INT            NULL,                  -- DWELL 事件停留毫秒
    metadata        NVARCHAR(MAX)  NULL,                  -- 事件扩展信息（JSON）
    occurred_at     DATETIME2(3)   NOT NULL,              -- 服务端接收时间（UTC）
    created_at      DATETIME2(3)   NOT NULL CONSTRAINT df_behavior_event_created DEFAULT SYSUTCDATETIME(),
    updated_at      DATETIME2(3)   NOT NULL CONSTRAINT df_behavior_event_updated DEFAULT SYSUTCDATETIME(),
    CONSTRAINT fk_behavior_event_user FOREIGN KEY (user_id) REFERENCES sys_user(id)
);

CREATE UNIQUE INDEX ux_behavior_event_event_id ON behavior_event(event_id);
CREATE INDEX ix_behavior_event_user_time ON behavior_event(user_id, occurred_at DESC);
CREATE INDEX ix_behavior_event_type_time ON behavior_event(event_type, occurred_at);
CREATE INDEX ix_behavior_event_time ON behavior_event(occurred_at);

CREATE TABLE user_profile (
    id                  BIGINT IDENTITY(1,1) NOT NULL CONSTRAINT pk_user_profile PRIMARY KEY,
    user_id             BIGINT        NOT NULL,
    event_count         BIGINT        NOT NULL CONSTRAINT df_user_profile_event DEFAULT 0,
    click_count         BIGINT        NOT NULL CONSTRAINT df_user_profile_click DEFAULT 0,
    like_count          BIGINT        NOT NULL CONSTRAINT df_user_profile_like DEFAULT 0,
    favorite_count      BIGINT        NOT NULL CONSTRAINT df_user_profile_favorite DEFAULT 0,
    share_count         BIGINT        NOT NULL CONSTRAINT df_user_profile_share DEFAULT 0,
    view_count          BIGINT        NOT NULL CONSTRAINT df_user_profile_view DEFAULT 0,
    dwell_seconds       BIGINT        NOT NULL CONSTRAINT df_user_profile_dwell DEFAULT 0,
    active_days         INT           NOT NULL CONSTRAINT df_user_profile_days DEFAULT 0,
    preferred_subjects  NVARCHAR(500) NULL,               -- JSON 数组：偏好科目
    interest_tags       NVARCHAR(1000) NULL,              -- JSON 数组：画像标签
    target_affinity     NVARCHAR(MAX) NULL,               -- JSON 数组：内容偏好（类型/ID/权重）
    active_score        DECIMAL(8,2)  NOT NULL CONSTRAINT df_user_profile_score DEFAULT 0,
    last_active_at      DATETIME2(3)  NULL,
    computed_at         DATETIME2(3)  NULL,
    created_at          DATETIME2(3)  NOT NULL CONSTRAINT df_user_profile_created DEFAULT SYSUTCDATETIME(),
    updated_at          DATETIME2(3)  NOT NULL CONSTRAINT df_user_profile_updated DEFAULT SYSUTCDATETIME(),
    CONSTRAINT uq_user_profile_user UNIQUE (user_id),
    CONSTRAINT fk_user_profile_user FOREIGN KEY (user_id) REFERENCES sys_user(id)
);

CREATE INDEX ix_user_profile_score ON user_profile(active_score DESC);
CREATE INDEX ix_user_profile_last_active ON user_profile(last_active_at DESC);

-- 用户画像后台入口
IF NOT EXISTS (SELECT 1 FROM sys_priv WHERE module = 'analytics' AND method = 'browse')
    INSERT INTO sys_priv (module, method, name, type, menu_path, icon, sort, status)
    VALUES ('analytics', 'browse', N'用户画像', 'VIEW', '/admin/profiles', 'DataAnalysis', 390, 'ACTIVE');

INSERT INTO sys_group_priv (group_id, priv_id)
SELECT g.id, p.id
FROM sys_group g CROSS JOIN sys_priv p
WHERE g.code = 'ADMIN' AND p.module = 'analytics' AND p.method = 'browse'
  AND NOT EXISTS (SELECT 1 FROM sys_group_priv x WHERE x.group_id = g.id AND x.priv_id = p.id);
