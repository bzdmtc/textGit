-- 日志恢复数据权限点，并授予 ADMIN 分组
INSERT INTO sys_priv (module, method, name, type, menu_path, icon, sort, status)
SELECT 'audit', 'restore', N'日志恢复数据', 'ACTION', NULL, NULL, 141, 'ACTIVE'
WHERE NOT EXISTS (SELECT 1 FROM sys_priv WHERE module = 'audit' AND method = 'restore');

INSERT INTO sys_group_priv (group_id, priv_id)
SELECT g.id, p.id
FROM sys_group g
JOIN sys_priv p ON p.module = 'audit' AND p.method = 'restore'
WHERE g.code = 'ADMIN'
  AND NOT EXISTS (
      SELECT 1 FROM sys_group_priv gp WHERE gp.group_id = g.id AND gp.priv_id = p.id
  );
