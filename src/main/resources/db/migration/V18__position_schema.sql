-- 职位字典：职位绑定默认权限分组（对齐禅道「选职位自动带出权限分组」）
CREATE TABLE sys_position (
    id         BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    name       VARCHAR(64) NOT NULL,
    group_id   BIGINT       NOT NULL,
    status     VARCHAR(16) NOT NULL DEFAULT 'ACTIVE', -- ACTIVE / DISABLED
    sort       INT          NOT NULL DEFAULT 0,
    created_at DATETIME(3) NOT NULL DEFAULT (UTC_TIMESTAMP(3)),
    updated_at DATETIME(3) NOT NULL DEFAULT (UTC_TIMESTAMP(3)),
    CONSTRAINT ux_sys_position_name UNIQUE (name),
    CONSTRAINT ck_sys_position_status CHECK (status IN ('ACTIVE', 'DISABLED')),
    CONSTRAINT fk_sys_position_group FOREIGN KEY (group_id) REFERENCES sys_group(id)
);

CREATE INDEX ix_sys_position_status_sort ON sys_position(status, sort);
CREATE INDEX ix_sys_position_group ON sys_position(group_id);
