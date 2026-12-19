-- 埋点事件与用户画像
-- MySQL 8 / InnoDB

CREATE TABLE behavior_event (
    id              BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    event_id        VARCHAR(64)   NOT NULL,              -- 客户端事件 ID，用于重试去重
    user_id         BIGINT         NULL,                  -- 登录用户；匿名访问时为空
    anonymous_id    VARCHAR(64)   NULL,                  -- 匿名设备/会话 ID
    event_type      VARCHAR(16)   NOT NULL,              -- CLICK/LIKE/FAVORITE/SHARE/VIEW/DWELL
    target_type     VARCHAR(32)   NULL,                  -- COURSE/ARTICLE/MATERIAL/UNIVERSITY/PAGE...
    target_id       BIGINT         NULL,
    page_path       VARCHAR(300)  NULL,
    subject         VARCHAR(32)   NULL,                  -- 课程科目，便于画像聚合
    duration_ms     INT            NULL,                  -- DWELL 事件停留毫秒
    metadata        LONGTEXT  NULL,                  -- 事件扩展信息（JSON）
    occurred_at     DATETIME(3)   NOT NULL,              -- 服务端接收时间（UTC）
    created_at      DATETIME(3)   NOT NULL DEFAULT (UTC_TIMESTAMP(3)),
    updated_at      DATETIME(3)   NOT NULL DEFAULT (UTC_TIMESTAMP(3)),
    CONSTRAINT fk_behavior_event_user FOREIGN KEY (user_id) REFERENCES sys_user(id)
);

CREATE UNIQUE INDEX ux_behavior_event_event_id ON behavior_event(event_id);
CREATE INDEX ix_behavior_event_user_time ON behavior_event(user_id, occurred_at DESC);
CREATE INDEX ix_behavior_event_type_time ON behavior_event(event_type, occurred_at);
CREATE INDEX ix_behavior_event_time ON behavior_event(occurred_at);

CREATE TABLE user_profile (
    id                  BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    user_id             BIGINT        NOT NULL,
    event_count         BIGINT        NOT NULL DEFAULT 0,
    click_count         BIGINT        NOT NULL DEFAULT 0,
    like_count          BIGINT        NOT NULL DEFAULT 0,
    favorite_count      BIGINT        NOT NULL DEFAULT 0,
    share_count         BIGINT        NOT NULL DEFAULT 0,
    view_count          BIGINT        NOT NULL DEFAULT 0,
    dwell_seconds       BIGINT        NOT NULL DEFAULT 0,
    active_days         INT           NOT NULL DEFAULT 0,
    preferred_subjects  VARCHAR(500) NULL,               -- JSON 数组：偏好科目
    interest_tags       VARCHAR(1000) NULL,              -- JSON 数组：画像标签
    target_affinity     LONGTEXT NULL,               -- JSON 数组：内容偏好（类型/ID/权重）
    active_score        DECIMAL(8,2)  NOT NULL DEFAULT 0,
    last_active_at      DATETIME(3)  NULL,
    computed_at         DATETIME(3)  NULL,
    created_at          DATETIME(3)  NOT NULL DEFAULT (UTC_TIMESTAMP(3)),
    updated_at          DATETIME(3)  NOT NULL DEFAULT (UTC_TIMESTAMP(3)),
    CONSTRAINT uq_user_profile_user UNIQUE (user_id),
    CONSTRAINT fk_user_profile_user FOREIGN KEY (user_id) REFERENCES sys_user(id)
);

CREATE INDEX ix_user_profile_score ON user_profile(active_score DESC);
CREATE INDEX ix_user_profile_last_active ON user_profile(last_active_at DESC);

-- 用户画像后台入口
INSERT INTO sys_priv (module, method, name, type, menu_path, icon, sort, status)
SELECT 'analytics', 'browse', '用户画像', 'VIEW', '/admin/profiles', 'DataAnalysis', 390, 'ACTIVE' FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_priv WHERE module = 'analytics' AND method = 'browse');

INSERT INTO sys_group_priv (group_id, priv_id)
SELECT g.id, p.id
FROM sys_group g CROSS JOIN sys_priv p
WHERE g.code = 'ADMIN' AND p.module = 'analytics' AND p.method = 'browse'
  AND NOT EXISTS (SELECT 1 FROM sys_group_priv x WHERE x.group_id = g.id AND x.priv_id = p.id);
