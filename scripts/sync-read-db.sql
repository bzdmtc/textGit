-- 开发环境：把主库完整同步到只读从库 smart_learning_read（MySQL 版）
-- 本机演示默认读库也指向主库 smart_learning，无需执行本脚本；
-- 只有在 application.yml 中把读库 URL 改为 smart_learning_read 时才需要同步。
--
-- 步骤 1：创建空从库并授权（在 MySQL 中执行一次）
CREATE DATABASE IF NOT EXISTS smart_learning_read
    DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
GRANT SELECT ON smart_learning_read.* TO 'smart_learning_read'@'%';
FLUSH PRIVILEGES;

-- 步骤 2：先停止应用，再在终端用 mysqldump 同步主库数据到从库（Git Bash / Linux）：
--   mysqldump -h127.0.0.1 -P3306 -uroot -p --default-character-set=utf8mb4 \
--       --single-transaction --set-gtid-purged=OFF smart_learning \
--     | mysql -h127.0.0.1 -P3306 -uroot -p --default-character-set=utf8mb4 smart_learning_read
--
-- 注意：不要带 --databases/--all-databases，否则 SQL 内会写入 USE smart_learning，数据仍会进主库。
-- 生产环境请改用 MySQL 主从复制（replication），不要用本脚本。
