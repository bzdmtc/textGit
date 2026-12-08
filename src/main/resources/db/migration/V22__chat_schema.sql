-- 实时聊天：会话、消息、权限、客服账号
-- SQL Server 2025 / T-SQL

CREATE TABLE chat_conversation (
    id                BIGINT IDENTITY(1,1) NOT NULL CONSTRAINT pk_chat_conversation PRIMARY KEY,
    kind              NVARCHAR(16)  NOT NULL,              -- TEACHER / SERVICE
    student_id        BIGINT        NOT NULL,
    peer_user_id      BIGINT        NOT NULL,              -- 老师/客服的 sys_user.id
    teacher_id        BIGINT        NULL,                  -- 老师会话对应的 teacher.id
    status            NVARCHAR(16)  NOT NULL CONSTRAINT df_chat_conv_status DEFAULT 'OPEN',
    next_seq          BIGINT        NOT NULL CONSTRAINT df_chat_conv_seq DEFAULT 0,
    student_unread    INT           NOT NULL CONSTRAINT df_chat_conv_su DEFAULT 0,
    peer_unread       INT           NOT NULL CONSTRAINT df_chat_conv_pu DEFAULT 0,
    last_message      NVARCHAR(200) NULL,
    last_message_at   DATETIME2(3)  NULL,
    created_at        DATETIME2(3)  NOT NULL CONSTRAINT df_chat_conv_created DEFAULT SYSUTCDATETIME(),
    updated_at        DATETIME2(3)  NOT NULL CONSTRAINT df_chat_conv_updated DEFAULT SYSUTCDATETIME(),
    CONSTRAINT fk_chat_conv_student FOREIGN KEY (student_id) REFERENCES sys_user(id),
    CONSTRAINT fk_chat_conv_peer FOREIGN KEY (peer_user_id) REFERENCES sys_user(id),
    CONSTRAINT fk_chat_conv_teacher FOREIGN KEY (teacher_id) REFERENCES teacher(id)
);

CREATE INDEX ix_chat_conv_student ON chat_conversation(student_id, last_message_at DESC);
CREATE INDEX ix_chat_conv_peer ON chat_conversation(peer_user_id, last_message_at DESC);
CREATE INDEX ix_chat_conv_status ON chat_conversation(status, last_message_at DESC);
CREATE UNIQUE INDEX ux_chat_conv_teacher_open
    ON chat_conversation(student_id, teacher_id)
    WHERE kind = 'TEACHER' AND status <> 'CLOSED';
CREATE UNIQUE INDEX ux_chat_conv_service_open
    ON chat_conversation(student_id, peer_user_id)
    WHERE kind = 'SERVICE' AND status <> 'CLOSED';

CREATE TABLE chat_message (
    id                BIGINT IDENTITY(1,1) NOT NULL CONSTRAINT pk_chat_message PRIMARY KEY,
    conversation_id   BIGINT        NOT NULL,
    sender_id         BIGINT        NOT NULL,
    receiver_id       BIGINT        NULL,
    client_msg_id     NVARCHAR(64)  NOT NULL,
    content           NVARCHAR(MAX) NOT NULL,
    content_type      NVARCHAR(16)  NOT NULL CONSTRAINT df_chat_msg_type DEFAULT 'TEXT',
    seq               BIGINT        NOT NULL,
    status            NVARCHAR(16)  NOT NULL CONSTRAINT df_chat_msg_status DEFAULT 'SENT',
    created_at        DATETIME2(3)  NOT NULL CONSTRAINT df_chat_msg_created DEFAULT SYSUTCDATETIME(),
    updated_at        DATETIME2(3)  NOT NULL CONSTRAINT df_chat_msg_updated DEFAULT SYSUTCDATETIME(),
    CONSTRAINT fk_chat_msg_conv FOREIGN KEY (conversation_id) REFERENCES chat_conversation(id),
    CONSTRAINT fk_chat_msg_sender FOREIGN KEY (sender_id) REFERENCES sys_user(id)
);

CREATE UNIQUE INDEX ux_chat_msg_client ON chat_message(conversation_id, client_msg_id);
CREATE INDEX ix_chat_msg_conv_seq ON chat_message(conversation_id, seq);

-- 客服分组与演示账号：service / Service@123
IF NOT EXISTS (SELECT 1 FROM sys_group WHERE code = 'SERVICE')
BEGIN
    INSERT INTO sys_group (code, name, role, data_scope, limited, scope_type, scope_id, status, sort)
    VALUES ('SERVICE', N'客服', 'SERVICE', 'ALL', 0, 'GLOBAL', 0, 'ACTIVE', 25);
END;

IF NOT EXISTS (SELECT 1 FROM sys_user WHERE account = 'service')
BEGIN
    INSERT INTO sys_user (account, password_hash, realname, nickname, status, priv_version)
    VALUES ('service', '$2a$10$ps.iDcv0QjqkKirgs3lhhusD3GMVl0mujdxvEgx7ol.9/lG5VXxKC',
            N'在线客服', N'客服小雨', 'ACTIVE', 0);
END;

INSERT INTO sys_user_group (user_id, group_id)
SELECT u.id, g.id
FROM sys_user u CROSS JOIN sys_group g
WHERE u.account = 'service' AND g.code = 'SERVICE'
  AND NOT EXISTS (SELECT 1 FROM sys_user_group x WHERE x.user_id = u.id AND x.group_id = g.id);

-- 聊天权限
IF NOT EXISTS (SELECT 1 FROM sys_priv WHERE module = 'chat' AND method = 'use')
    INSERT INTO sys_priv (module, method, name, type, menu_path, icon, sort, status)
    VALUES ('chat', 'use', N'在线咨询', 'VIEW', NULL, NULL, 400, 'ACTIVE');

IF NOT EXISTS (SELECT 1 FROM sys_priv WHERE module = 'chat' AND method = 'service')
    INSERT INTO sys_priv (module, method, name, type, menu_path, icon, sort, status)
    VALUES ('chat', 'service', N'会话工作台', 'VIEW', '/admin/chats', 'ChatDotRound', 401, 'ACTIVE');

IF NOT EXISTS (SELECT 1 FROM sys_priv WHERE module = 'chat' AND method = 'manage')
    INSERT INTO sys_priv (module, method, name, type, menu_path, icon, sort, status)
    VALUES ('chat', 'manage', N'会话管理', 'ACTION', NULL, NULL, 402, 'ACTIVE');

-- 管理员：全部聊天权限
INSERT INTO sys_group_priv (group_id, priv_id)
SELECT g.id, p.id
FROM sys_group g CROSS JOIN sys_priv p
WHERE g.code = 'ADMIN' AND p.module = 'chat'
  AND NOT EXISTS (SELECT 1 FROM sys_group_priv x WHERE x.group_id = g.id AND x.priv_id = p.id);

-- 老师：咨询 + 工作台
INSERT INTO sys_group_priv (group_id, priv_id)
SELECT g.id, p.id
FROM sys_group g CROSS JOIN sys_priv p
WHERE g.code = 'TEACHER' AND p.module = 'chat' AND p.method IN ('use', 'service')
  AND NOT EXISTS (SELECT 1 FROM sys_group_priv x WHERE x.group_id = g.id AND x.priv_id = p.id);

-- 学生：咨询
INSERT INTO sys_group_priv (group_id, priv_id)
SELECT g.id, p.id
FROM sys_group g CROSS JOIN sys_priv p
WHERE g.code = 'STUDENT' AND p.module = 'chat' AND p.method = 'use'
  AND NOT EXISTS (SELECT 1 FROM sys_group_priv x WHERE x.group_id = g.id AND x.priv_id = p.id);

-- 客服：咨询 + 工作台
INSERT INTO sys_group_priv (group_id, priv_id)
SELECT g.id, p.id
FROM sys_group g CROSS JOIN sys_priv p
WHERE g.code = 'SERVICE' AND p.module = 'chat' AND p.method IN ('use', 'service')
  AND NOT EXISTS (SELECT 1 FROM sys_group_priv x WHERE x.group_id = g.id AND x.priv_id = p.id);
