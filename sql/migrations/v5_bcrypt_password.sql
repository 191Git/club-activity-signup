-- ============================================================
-- 增量迁移 v5：密码改为 BCrypt 存储
-- 默认开发密码仍为 Test@1234（下面为 BCrypt 哈希，不可逆）
-- 可重复执行；执行后旧明文密码立即失效为密文比对
-- ============================================================

USE club_signup;

-- 旧库 password 可能是 varchar(30)，BCrypt 密文为 60 字符，先扩列
ALTER TABLE sys_user MODIFY COLUMN password VARCHAR(100) NOT NULL COMMENT '登录密码（BCrypt）';

UPDATE sys_user
SET password = '$2a$10$GNDpSotgev1uWiRMl9qG7epJEm6NULPkxuHtrkGQpHs7eFyjXs1pm'
WHERE username IN ('admin', 'school', 'zhangsan', 'lisi', 'wangwu', 'zhaoliu');

SELECT username, role, LEFT(password, 7) AS hash_prefix FROM sys_user;
