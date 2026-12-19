-- 系统底座：禅道式权限分组 + 用户 + 刷新令牌
-- MySQL 8 / InnoDB

CREATE TABLE sys_user (
    id              BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    account         VARCHAR(64)  NOT NULL,
    password_hash   VARCHAR(100) NULL,
    phone           VARCHAR(32)  NULL,
    email           VARCHAR(128) NULL,
    realname        VARCHAR(64)  NULL,
    nickname        VARCHAR(64)  NULL,
    avatar          VARCHAR(500) NULL,
    dept_id         BIGINT        NULL,
    status          VARCHAR(32)  NOT NULL DEFAULT 'ACTIVE',
    priv_version    BIGINT        NOT NULL DEFAULT 0,
    last_login_at   DATETIME(3)  NULL,
    created_at      DATETIME(3)  NOT NULL DEFAULT (UTC_TIMESTAMP(3)),
    updated_at      DATETIME(3)  NOT NULL DEFAULT (UTC_TIMESTAMP(3))
);

CREATE UNIQUE INDEX ux_sys_user_account ON sys_user(account);
-- MySQL 唯一索引允许多个 NULL，与 SQL Server 的过滤唯一索引（WHERE phone IS NOT NULL）语义一致
CREATE UNIQUE INDEX ux_sys_user_phone ON sys_user(phone);
CREATE UNIQUE INDEX ux_sys_user_email ON sys_user(email);

CREATE TABLE sys_group (
    id              BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    code            VARCHAR(64)  NOT NULL,
    name            VARCHAR(128) NOT NULL,
    role            VARCHAR(32)  NULL,
    data_scope      VARCHAR(16)  NOT NULL DEFAULT 'SELF',
    limited         TINYINT(1)           NOT NULL DEFAULT 0,
    scope_type      VARCHAR(16)  NOT NULL DEFAULT 'GLOBAL',
    scope_id        BIGINT        NOT NULL DEFAULT 0,
    status          VARCHAR(16)  NOT NULL DEFAULT 'ACTIVE',
    sort            INT           NOT NULL DEFAULT 0,
    created_at      DATETIME(3)  NOT NULL DEFAULT (UTC_TIMESTAMP(3)),
    updated_at      DATETIME(3)  NOT NULL DEFAULT (UTC_TIMESTAMP(3))
);

CREATE UNIQUE INDEX ux_sys_group_code ON sys_group(code);
CREATE INDEX ix_sys_group_status_sort ON sys_group(status, sort);

CREATE TABLE sys_user_group (
    id              BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    user_id         BIGINT NOT NULL,
    group_id        BIGINT NOT NULL,
    CONSTRAINT fk_user_group_user FOREIGN KEY (user_id) REFERENCES sys_user(id),
    CONSTRAINT fk_user_group_group FOREIGN KEY (group_id) REFERENCES sys_group(id)
);

CREATE UNIQUE INDEX ux_sys_user_group ON sys_user_group(user_id, group_id);
CREATE INDEX ix_sys_user_group_group ON sys_user_group(group_id);

CREATE TABLE sys_priv (
    id              BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    module          VARCHAR(64)  NOT NULL,
    method          VARCHAR(64)  NOT NULL,
    name            VARCHAR(128) NOT NULL,
    type            VARCHAR(16)  NOT NULL DEFAULT 'ACTION',
    parent_id       BIGINT        NULL,
    menu_path       VARCHAR(255) NULL,
    icon            VARCHAR(64)  NULL,
    sort            INT           NOT NULL DEFAULT 0,
    status          VARCHAR(16)  NOT NULL DEFAULT 'ACTIVE',
    created_at      DATETIME(3)  NOT NULL DEFAULT (UTC_TIMESTAMP(3)),
    updated_at      DATETIME(3)  NOT NULL DEFAULT (UTC_TIMESTAMP(3))
);

CREATE UNIQUE INDEX ux_sys_priv_module_method ON sys_priv(module, method);
CREATE INDEX ix_sys_priv_status ON sys_priv(status);

CREATE TABLE sys_group_priv (
    id              BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    group_id        BIGINT NOT NULL,
    priv_id         BIGINT NOT NULL,
    CONSTRAINT fk_group_priv_group FOREIGN KEY (group_id) REFERENCES sys_group(id),
    CONSTRAINT fk_group_priv_priv FOREIGN KEY (priv_id) REFERENCES sys_priv(id)
);

CREATE UNIQUE INDEX ux_sys_group_priv ON sys_group_priv(group_id, priv_id);
CREATE INDEX ix_sys_group_priv_group ON sys_group_priv(group_id);

CREATE TABLE sys_dept (
    id              BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    name            VARCHAR(128) NOT NULL,
    parent_id       BIGINT        NULL,
    sort            INT           NOT NULL DEFAULT 0,
    created_at      DATETIME(3)  NOT NULL DEFAULT (UTC_TIMESTAMP(3)),
    updated_at      DATETIME(3)  NOT NULL DEFAULT (UTC_TIMESTAMP(3))
);

CREATE TABLE sys_audit_log (
    id              BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    user_id         BIGINT        NULL,
    action          VARCHAR(64)  NOT NULL,
    target_type     VARCHAR(64)  NOT NULL,
    target_id       VARCHAR(64)  NULL,
    before_json     LONGTEXT NULL,
    after_json      LONGTEXT NULL,
    ip              VARCHAR(64)  NULL,
    created_at      DATETIME(3)  NOT NULL DEFAULT (UTC_TIMESTAMP(3))
);

CREATE INDEX ix_sys_audit_log_created ON sys_audit_log(created_at);
CREATE INDEX ix_sys_audit_log_target ON sys_audit_log(target_type, target_id);

CREATE TABLE refresh_token (
    id              BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    user_id         BIGINT        NOT NULL,
    token_hash      VARCHAR(128) NOT NULL,
    expires_at      DATETIME(3)  NOT NULL,
    revoked         TINYINT(1)           NOT NULL DEFAULT 0,
    rotated_at      DATETIME(3)  NULL,
    created_at      DATETIME(3)  NOT NULL DEFAULT (UTC_TIMESTAMP(3)),
    CONSTRAINT fk_refresh_token_user FOREIGN KEY (user_id) REFERENCES sys_user(id)
);

CREATE UNIQUE INDEX ux_refresh_token_hash ON refresh_token(token_hash);
CREATE INDEX ix_refresh_token_user ON refresh_token(user_id, revoked);
