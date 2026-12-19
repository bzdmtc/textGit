-- 模块 4：秒杀权限点、管理员授权与演示活动

INSERT INTO sys_priv (module, method, name, type, menu_path, icon, sort, status)
SELECT * FROM (
    SELECT 'seckill' AS module, 'browse' AS method, '秒杀活动管理' AS name, 'VIEW' AS type, '/admin/seckill' AS menu_path, 'Timer' AS icon, 340 AS sort, 'ACTIVE' AS status
    UNION ALL SELECT 'seckill', 'create', '新增秒杀活动', 'ACTION', NULL, NULL, 341, 'ACTIVE'
    UNION ALL SELECT 'seckill', 'edit', '编辑/预热秒杀活动', 'ACTION', NULL, NULL, 342, 'ACTIVE'
    UNION ALL SELECT 'seckill', 'delete', '删除/停用秒杀活动', 'ACTION', NULL, NULL, 343, 'ACTIVE'
) AS v
WHERE NOT EXISTS (SELECT 1 FROM sys_priv p WHERE p.module = v.module AND p.method = v.method);

INSERT INTO sys_group_priv (group_id, priv_id)
SELECT g.id, p.id FROM sys_group g CROSS JOIN sys_priv p
WHERE g.code = 'ADMIN'
  AND p.module = 'seckill'
  AND NOT EXISTS (SELECT 1 FROM sys_group_priv gp WHERE gp.group_id = g.id AND gp.priv_id = p.id);

-- 演示活动：取前两个已上架课程，一个进行中、一个即将开始
INSERT INTO seckill_activity
    (course_id, seckill_price, total_stock, available_stock, per_user_limit, start_at, end_at, status)
SELECT id, CAST(price * 0.60 AS DECIMAL(10,2)), 50, 50, 1,
       DATE_ADD(UTC_TIMESTAMP(3), INTERVAL -1 HOUR), DATE_ADD(UTC_TIMESTAMP(3), INTERVAL 7 DAY), 'ON'
FROM course
WHERE status = 'PUBLISHED'
ORDER BY id
LIMIT 1 OFFSET 0;

INSERT INTO seckill_activity
    (course_id, seckill_price, total_stock, available_stock, per_user_limit, start_at, end_at, status)
SELECT id, CAST(price * 0.70 AS DECIMAL(10,2)), 30, 30, 1,
       DATE_ADD(UTC_TIMESTAMP(3), INTERVAL 1 DAY), DATE_ADD(UTC_TIMESTAMP(3), INTERVAL 8 DAY), 'ON'
FROM course
WHERE status = 'PUBLISHED'
ORDER BY id
LIMIT 1 OFFSET 1;
