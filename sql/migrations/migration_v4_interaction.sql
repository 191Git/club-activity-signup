-- ============================================================
-- 增量迁移 v4：浏览数 / 期待 / 讨论区
-- 适用：已执行过 v2/v3 脚本的数据库；可重复执行
-- ============================================================

USE club_signup;

-- 1. 活动浏览次数
SET @exist := (SELECT COUNT(*) FROM information_schema.COLUMNS
               WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'activity' AND COLUMN_NAME = 'view_count');
SET @ddl := IF(@exist = 0,
    'ALTER TABLE activity ADD COLUMN view_count INT NOT NULL DEFAULT 0 COMMENT ''浏览次数''',
    'DO 0');
PREPARE s FROM @ddl; EXECUTE s; DEALLOCATE PREPARE s;

-- 2. 期待（想看）表：一人对一个活动只能点一次
CREATE TABLE IF NOT EXISTS activity_wish (
    id          BIGINT   NOT NULL AUTO_INCREMENT COMMENT '主键',
    activity_id BIGINT   NOT NULL COMMENT '活动ID',
    user_id     BIGINT   NOT NULL COMMENT '用户ID',
    created_at  DATETIME NOT NULL COMMENT '时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_wish_activity_user (activity_id, user_id),
    KEY idx_wish_activity (activity_id),
    CONSTRAINT fk_wish_activity FOREIGN KEY (activity_id) REFERENCES activity (id) ON DELETE CASCADE,
    CONSTRAINT fk_wish_user FOREIGN KEY (user_id) REFERENCES sys_user (id) ON DELETE CASCADE
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '活动期待表';

-- 3. 讨论区留言表：staff=1 表示平台管理员 / 学校审批员 / 活动负责人
CREATE TABLE IF NOT EXISTS activity_comment (
    id          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    activity_id BIGINT       NOT NULL COMMENT '活动ID',
    user_id     BIGINT       NOT NULL COMMENT '留言用户ID',
    content     VARCHAR(500) NOT NULL COMMENT '留言内容',
    staff       TINYINT(1)   NOT NULL DEFAULT 0 COMMENT '是否官方/负责人回复',
    created_at  DATETIME     NOT NULL COMMENT '留言时间',
    PRIMARY KEY (id),
    KEY idx_comment_activity (activity_id),
    CONSTRAINT fk_comment_activity FOREIGN KEY (activity_id) REFERENCES activity (id) ON DELETE CASCADE,
    CONSTRAINT fk_comment_user FOREIGN KEY (user_id) REFERENCES sys_user (id) ON DELETE CASCADE
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '活动讨论区留言';

-- 4. 演示数据：浏览数、期待、讨论
UPDATE activity SET view_count = 128 WHERE id = 1;
UPDATE activity SET view_count = 96  WHERE id = 2;
UPDATE activity SET view_count = 74  WHERE id = 3;
UPDATE activity SET view_count = 210 WHERE id = 4;
UPDATE activity SET view_count = 58  WHERE id = 5;
UPDATE activity SET view_count = 35  WHERE id = 6;
UPDATE activity SET view_count = 41  WHERE id = 7;
UPDATE activity SET view_count = 22  WHERE id = 8;
UPDATE activity SET view_count = 19  WHERE id = 9;
UPDATE activity SET view_count = 27  WHERE id = 10;
UPDATE activity SET view_count = 14  WHERE id = 11;

INSERT IGNORE INTO activity_wish (activity_id, user_id, created_at) VALUES
(1, 3, NOW()), (1, 4, NOW()), (1, 5, NOW()),
(2, 2, NOW()), (2, 4, NOW()),
(3, 2, NOW()), (3, 3, NOW()), (3, 5, NOW()),
(4, 3, NOW()), (4, 4, NOW()), (4, 5, NOW()),
(5, 2, NOW()), (5, 4, NOW()),
(7, 3, NOW()), (7, 5, NOW()),
(10, 2, NOW()), (10, 5, NOW());

INSERT INTO activity_comment (activity_id, user_id, content, staff, created_at)
SELECT 1, 3, '请问比赛可以带纸质资料吗？', 0, NOW()
WHERE NOT EXISTS (SELECT 1 FROM activity_comment WHERE activity_id = 1 AND content LIKE '请问比赛%');

INSERT INTO activity_comment (activity_id, user_id, content, staff, created_at)
SELECT 1, 1, '可以带纸质资料，但不能连接网络，现场会统一收取手机。', 1, NOW()
WHERE NOT EXISTS (SELECT 1 FROM activity_comment WHERE activity_id = 1 AND staff = 1);

INSERT INTO activity_comment (activity_id, user_id, content, staff, created_at)
SELECT 4, 5, '讲座需要提前报名吗？现场还能进吗？', 0, NOW()
WHERE NOT EXISTS (SELECT 1 FROM activity_comment WHERE activity_id = 4 AND content LIKE '讲座需要%');

INSERT INTO activity_comment (activity_id, user_id, content, staff, created_at)
SELECT 4, 1, '建议提前报名占座，现场有余位也欢迎参加。', 1, NOW()
WHERE NOT EXISTS (SELECT 1 FROM activity_comment WHERE activity_id = 4 AND staff = 1);

-- 校验
SELECT '迁移完成' AS 状态,
       (SELECT COUNT(*) FROM information_schema.COLUMNS
        WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'activity' AND COLUMN_NAME = 'view_count') AS 浏览字段,
       (SELECT COUNT(*) FROM activity_wish) AS 期待数,
       (SELECT COUNT(*) FROM activity_comment) AS 留言数;
