-- ============================================================
-- 增量迁移 v9：新增超级管理员账号
-- 用户名 superadmin / 密码 admin@123（BCrypt 密文，禁止明文）
-- 学号 20242122060，姓名 李鹏
-- ============================================================

USE club_signup;

INSERT INTO sys_user (username, password, real_name, student_no, phone, role, created_at)
SELECT 'superadmin',
       '$2a$10$zXVUKX1yNtWdCr/R.Haf0OlLlio.fUn5ud/dz21Bvb1lA8zHSKUNi',
       '李鹏',
       '20242122060',
       '19184031749',
       'SUPER_ADMIN',
       NOW()
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_user WHERE username = 'superadmin');

SELECT id, username, role, real_name, student_no FROM sys_user WHERE username = 'superadmin';
