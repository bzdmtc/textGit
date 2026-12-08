-- 智能客服模型配置与后台设置入口
CREATE TABLE llm_setting (
    id              BIGINT IDENTITY(1,1) NOT NULL CONSTRAINT pk_llm_setting PRIMARY KEY,
    provider        NVARCHAR(32)  NOT NULL CONSTRAINT df_llm_provider DEFAULT 'deepseek',
    base_url        NVARCHAR(500) NOT NULL,
    model           NVARCHAR(128) NOT NULL,
    api_key_enc     NVARCHAR(1000) NULL,
    temperature     DECIMAL(3,2)  NOT NULL CONSTRAINT df_llm_temp DEFAULT 0.30,
    max_tokens      INT           NOT NULL CONSTRAINT df_llm_tokens DEFAULT 800,
    enabled         BIT           NOT NULL CONSTRAINT df_llm_enabled DEFAULT 1,
    updated_by      BIGINT        NULL,
    created_at      DATETIME2(3)  NOT NULL CONSTRAINT df_llm_created DEFAULT SYSUTCDATETIME(),
    updated_at      DATETIME2(3)  NOT NULL CONSTRAINT df_llm_updated DEFAULT SYSUTCDATETIME()
);

IF NOT EXISTS (SELECT 1 FROM sys_priv WHERE module = 'chat' AND method = 'settings')
    INSERT INTO sys_priv (module, method, name, type, menu_path, icon, sort, status)
    VALUES ('chat', 'settings', N'智能客服设置', 'VIEW', '/admin/ai-settings', 'Setting', 403, 'ACTIVE');

INSERT INTO sys_group_priv (group_id, priv_id)
SELECT g.id, p.id
FROM sys_group g CROSS JOIN sys_priv p
WHERE g.code = 'ADMIN' AND p.module = 'chat' AND p.method = 'settings'
  AND NOT EXISTS (SELECT 1 FROM sys_group_priv x WHERE x.group_id = g.id AND x.priv_id = p.id);
