-- 模块 5：评价审核权限点与管理员授权

INSERT INTO sys_priv (module, method, name, type, menu_path, icon, sort, status)
SELECT * FROM (
    SELECT 'review' AS module, 'browse' AS method, '评价审核' AS name, 'VIEW' AS type, '/admin/reviews' AS menu_path, 'ChatDotRound' AS icon, 350 AS sort, 'ACTIVE' AS status
    UNION ALL SELECT 'review', 'approve', '审核评价', 'ACTION', NULL, NULL, 351, 'ACTIVE'
) AS v
WHERE NOT EXISTS (SELECT 1 FROM sys_priv p WHERE p.module = v.module AND p.method = v.method);

INSERT INTO sys_group_priv (group_id, priv_id)
SELECT g.id, p.id FROM sys_group g CROSS JOIN sys_priv p
WHERE g.code = 'ADMIN'
  AND p.module = 'review'
  AND NOT EXISTS (SELECT 1 FROM sys_group_priv gp WHERE gp.group_id = g.id AND gp.priv_id = p.id);
