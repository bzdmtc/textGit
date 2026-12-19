-- 建库与应用账号（在 MySQL 实例以 root 或管理员账号执行一次）
-- 用法：先替换下面两个密码占位符，再执行：
--   mysql -h127.0.0.1 -P3306 -uroot -p --default-character-set=utf8mb4 < scripts/init-databases.sql
-- 应用侧在 application-local.yml 或环境变量 DB_MASTER_PASSWORD / DB_READ_PASSWORD 中配置相同密码。

CREATE DATABASE IF NOT EXISTS smart_learning
    DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;

-- 主库读写账号（表结构由应用启动时的 Flyway 自动创建）
CREATE USER IF NOT EXISTS 'smart_learning_app'@'%' IDENTIFIED BY 'YOUR_MASTER_PASSWORD';
GRANT ALL PRIVILEGES ON smart_learning.* TO 'smart_learning_app'@'%';

-- 只读账号（可选：本机演示默认读库也指向 smart_learning，可继续用 app 账号；
-- 如需让读路由走只读账号，把 application.yml 的 app.datasource.read.username 改为 smart_learning_read）
CREATE USER IF NOT EXISTS 'smart_learning_read'@'%' IDENTIFIED BY 'YOUR_READ_PASSWORD';
GRANT SELECT ON smart_learning.* TO 'smart_learning_read'@'%';

-- Canal 订阅账号：订阅 MySQL binlog 同步 ES（密码需与 docker/canal/conf/example/instance.properties 一致）
CREATE USER IF NOT EXISTS 'canal'@'%' IDENTIFIED BY 'pass4Canal';
GRANT SELECT, REPLICATION SLAVE, REPLICATION CLIENT ON *.* TO 'canal'@'%';

FLUSH PRIVILEGES;
