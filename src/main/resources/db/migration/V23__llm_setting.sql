-- 智能客服模型配置与后台设置入口
CREATE TABLE llm_setting (
    id              BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    provider        VARCHAR(32)  NOT NULL DEFAULT 'deepseek',
    base_url        VARCHAR(500) NOT NULL,
    model           VARCHAR(128) NOT NULL,
    api_key_enc     VARCHAR(1000) NULL,
    temperature     DECIMAL(3,2)  NOT NULL DEFAULT 0.30,
    max_tokens      INT           NOT NULL DEFAULT 800,
    enabled         TINYINT(1)           NOT NULL DEFAULT 1,
    updated_by      BIGINT        NULL,
    created_at      DATETIME(3)  NOT NULL DEFAULT (UTC_TIMESTAMP(3)),
    updated_at      DATETIME(3)  NOT NULL DEFAULT (UTC_TIMESTAMP(3))
);

INSERT INTO sys_priv (module, method, name, type, menu_path, icon, sort, status)
SELECT 'chat', 'settings', '智能客服设置', 'VIEW', '/admin/ai-settings', 'Setting', 403, 'ACTIVE' FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_priv WHERE module = 'chat' AND method = 'settings');

INSERT INTO sys_group_priv (group_id, priv_id)
SELECT g.id, p.id
FROM sys_group g CROSS JOIN sys_priv p
WHERE g.code = 'ADMIN' AND p.module = 'chat' AND p.method = 'settings'
  AND NOT EXISTS (SELECT 1 FROM sys_group_priv x WHERE x.group_id = g.id AND x.priv_id = p.id);
