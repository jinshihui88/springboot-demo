-- 首次运行前执行一次：创建项目使用的数据库。
-- 表结构由 src/main/resources/schema.sql 在应用启动时自动创建。
CREATE DATABASE IF NOT EXISTS demo_db
    DEFAULT CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;
