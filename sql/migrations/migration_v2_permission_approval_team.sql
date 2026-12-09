-- ============================================================
-- 增量迁移脚本：权限划分 + 学校审批 + 组队招募
-- 适用对象：已经执行过 club_signup.sql 的旧库（数据保留）
-- 特点：可重复执行（所有改动都做了存在性判断）
-- ============================================================

USE club_signup;

-- ------------------------------------------------------------
-- 1. 用户角色：新增「学校审批员」，修正历史角色值
-- ------------------------------------------------------------
INSERT INTO sys_user (username, password, real_name, student_no, phone, role, created_at)
VALUES ('school', '123456', '王教务', 'T2023002', '13800009999', 'SCHOOL', NOW())
ON DUPLICATE KEY UPDATE real_name = VALUES(real_name), role = 'SCHOOL';

UPDATE sys_user SET role = 'ADMIN' WHERE username = 'admin';
UPDATE sys_user SET role = 'STUDENT' WHERE role IS NULL OR role = '';

-- ------------------------------------------------------------
-- 2. 活动表：新增审批 / 发布相关字段（逐列判断）
-- ------------------------------------------------------------
SET @exist := (SELECT COUNT(*) FROM information_schema.COLUMNS
               WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'activity' AND COLUMN_NAME = 'approval_status');
SET @ddl := IF(@exist = 0,
    'ALTER TABLE activity ADD COLUMN approval_status VARCHAR(20) NOT NULL DEFAULT ''PUBLISHED''',
    'DO 0');
PREPARE s FROM @ddl; EXECUTE s; DEALLOCATE PREPARE s;

SET @exist := (SELECT COUNT(*) FROM information_schema.COLUMNS
               WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'activity' AND COLUMN_NAME = 'approval_remark');
SET @ddl := IF(@exist = 0,
    'ALTER TABLE activity ADD COLUMN approval_remark VARCHAR(255) DEFAULT NULL',
    'DO 0');
PREPARE s FROM @ddl; EXECUTE s; DEALLOCATE PREPARE s;

SET @exist := (SELECT COUNT(*) FROM information_schema.COLUMNS
               WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'activity' AND COLUMN_NAME = 'submitted_at');
SET @ddl := IF(@exist = 0,
    'ALTER TABLE activity ADD COLUMN submitted_at DATETIME DEFAULT NULL',
    'DO 0');
PREPARE s FROM @ddl; EXECUTE s; DEALLOCATE PREPARE s;

SET @exist := (SELECT COUNT(*) FROM information_schema.COLUMNS
               WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'activity' AND COLUMN_NAME = 'approved_at');
SET @ddl := IF(@exist = 0,
    'ALTER TABLE activity ADD COLUMN approved_at DATETIME DEFAULT NULL',
    'DO 0');
PREPARE s FROM @ddl; EXECUTE s; DEALLOCATE PREPARE s;

SET @exist := (SELECT COUNT(*) FROM information_schema.COLUMNS
               WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'activity' AND COLUMN_NAME = 'published_at');
SET @ddl := IF(@exist = 0,
    'ALTER TABLE activity ADD COLUMN published_at DATETIME DEFAULT NULL',
    'DO 0');
PREPARE s FROM @ddl; EXECUTE s; DEALLOCATE PREPARE s;

SET @exist := (SELECT COUNT(*) FROM information_schema.COLUMNS
               WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'activity' AND COLUMN_NAME = 'applicant_id');
SET @ddl := IF(@exist = 0,
    'ALTER TABLE activity ADD COLUMN applicant_id BIGINT DEFAULT NULL',
    'DO 0');
PREPARE s FROM @ddl; EXECUTE s; DEALLOCATE PREPARE s;

-- 组队招募开关（v3）：是否允许学生发布招人消息，默认允许
SET @exist := (SELECT COUNT(*) FROM information_schema.COLUMNS
               WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'activity' AND COLUMN_NAME = 'allow_team');
SET @ddl := IF(@exist = 0,
    'ALTER TABLE activity ADD COLUMN allow_team TINYINT(1) NOT NULL DEFAULT 1',
    'DO 0');
PREPARE s FROM @ddl; EXECUTE s; DEALLOCATE PREPARE s;

-- 历史数据的审批状态：默认视为已发布，保证老活动仍然可见UPDATE activity SET approval_status = 'PUBLISHED' WHERE approval_status IS NULL OR approval_status = '';
UPDATE activity SET applicant_id = (SELECT id FROM sys_user WHERE username = 'admin') WHERE applicant_id IS NULL;
UPDATE activity SET published_at = created_at WHERE published_at IS NULL;

-- 活动简介改为纯文本、选填：去掉历史 Markdown 标记，并允许为空
ALTER TABLE activity MODIFY description TEXT NULL;

UPDATE activity SET description = REPLACE(description, '\n- ', '\n· ');
UPDATE activity SET description = REPLACE(description, '## ', '');
UPDATE activity SET description = REPLACE(description, '### ', '');
UPDATE activity SET description = REPLACE(description, '\n> ', '\n');
UPDATE activity SET description = REPLACE(description, '**', '');
UPDATE activity SET description = REPLACE(description, CHAR(96), '');
UPDATE activity SET description = REPLACE(description, '活动简介\n\n', '');
UPDATE activity SET description = REPLACE(description, '\n\n\n', '\n\n');
UPDATE activity SET description = TRIM(description);

-- ------------------------------------------------------------
-- 3. 组队招募：招募主表 + 成员表
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS team_recruit (
    id           BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    activity_id  BIGINT       NOT NULL COMMENT '对应活动',
    captain_id   BIGINT       NOT NULL COMMENT '队长',
    title        VARCHAR(60)  NOT NULL COMMENT '招募标题',
    description  TEXT         DEFAULT NULL COMMENT '招募说明',
    needed_count INT          NOT NULL COMMENT '队伍人数（含队长）',
    contact      VARCHAR(100) DEFAULT NULL COMMENT '联系方式',
    status       VARCHAR(20)  NOT NULL DEFAULT 'OPEN' COMMENT 'OPEN/FULL/CLOSED',
    created_at   DATETIME     NOT NULL COMMENT '发布时间',
    PRIMARY KEY (id),
    KEY idx_tr_activity (activity_id),
    KEY idx_tr_captain (captain_id),
    CONSTRAINT fk_tr_activity FOREIGN KEY (activity_id) REFERENCES activity (id) ON DELETE CASCADE,
    CONSTRAINT fk_tr_captain FOREIGN KEY (captain_id) REFERENCES sys_user (id) ON DELETE CASCADE
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '组队招募表';

CREATE TABLE IF NOT EXISTS team_member (
    id         BIGINT   NOT NULL AUTO_INCREMENT COMMENT '主键',
    recruit_id BIGINT   NOT NULL COMMENT '招募ID',
    user_id    BIGINT   NOT NULL COMMENT '成员用户ID',
    joined_at  DATETIME NOT NULL COMMENT '加入时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_team_member (recruit_id, user_id),
    KEY idx_tm_user (user_id),
    CONSTRAINT fk_tm_recruit FOREIGN KEY (recruit_id) REFERENCES team_recruit (id) ON DELETE CASCADE,
    CONSTRAINT fk_tm_user FOREIGN KEY (user_id) REFERENCES sys_user (id) ON DELETE CASCADE
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '队伍成员表';

-- ------------------------------------------------------------
-- 4. 演示数据：三种审批状态 + 组队招募
-- ------------------------------------------------------------
-- 草稿 / 待审批 / 已通过各一条，方便演示审批流程
INSERT INTO activity (title, category, organizer, location, start_time, end_time, capacity, status,
                      approval_status, approval_remark, submitted_at, approved_at, published_at,
                      applicant_id, description, created_at)
SELECT 'AI 创新工作坊（待发布草稿）', 'LECTURE', '软件工程协会', '实验楼 D402',
       DATE_ADD(NOW(), INTERVAL 10 DAY), DATE_ADD(NOW(), INTERVAL 10 DAY) + INTERVAL 3 HOUR,
       40, 'NOT_STARTED', 'DRAFT', NULL, NULL, NULL, NULL,
       (SELECT id FROM sys_user WHERE username = 'admin'),
       '## 活动简介\n\n围绕 AI 应用开发展开的工作坊，包含 **提示词工程** 与 **智能体搭建** 两个环节。\n\n### 参与要求\n\n- 自带笔记本电脑\n- 有 Java 或 Python 基础\n\n> 现场提供实验环境。',
       NOW()
WHERE NOT EXISTS (SELECT 1 FROM activity WHERE title = 'AI 创新工作坊（待发布草稿）');

INSERT INTO activity (title, category, organizer, location, start_time, end_time, capacity, status,
                      approval_status, approval_remark, submitted_at, approved_at, published_at,
                      applicant_id, description, created_at)
SELECT '校园开放日志愿者招募', 'VOLUNTEER', '青年志愿者协会', '校史馆前广场',
       DATE_ADD(NOW(), INTERVAL 6 DAY), DATE_ADD(NOW(), INTERVAL 6 DAY) + INTERVAL 4 HOUR,
       60, 'NOT_STARTED', 'PENDING', NULL, NOW(), NULL, NULL,
       (SELECT id FROM sys_user WHERE username = 'admin'),
       '## 活动简介\n\n校园开放日需要 60 名志愿者，负责引导、咨询与秩序维护。\n\n### 岗位说明\n\n1. 签到引导（20 人）\n2. 展位咨询（20 人）\n3. 秩序维护（20 人）\n\n> 服务时长可计入第二课堂成绩单。',
       NOW()
WHERE NOT EXISTS (SELECT 1 FROM activity WHERE title = '校园开放日志愿者招募');

INSERT INTO activity (title, category, organizer, location, start_time, end_time, capacity, status,
                      approval_status, approval_remark, submitted_at, approved_at, published_at,
                      applicant_id, description, created_at)
SELECT '毕业季草坪音乐会（已通过待发布）', 'ARTS', '大学生艺术团', '东区草坪',
       DATE_ADD(NOW(), INTERVAL 14 DAY), DATE_ADD(NOW(), INTERVAL 14 DAY) + INTERVAL 3 HOUR,
       200, 'NOT_STARTED', 'APPROVED', '内容与场地均无冲突，同意举办。', NOW(), NOW(), NULL,
       (SELECT id FROM sys_user WHERE username = 'admin'),
       '## 活动简介\n\n毕业季草坪音乐会，乐队与个人节目轮番上演。\n\n- 演出时长约 3 小时\n- 观众请自备坐垫\n\n---\n\n> 雨天顺延，请留意公众号通知。',
       NOW()
WHERE NOT EXISTS (SELECT 1 FROM activity WHERE title = '毕业季草坪音乐会（已通过待发布）');

-- 组队招募示例
INSERT INTO team_recruit (activity_id, captain_id, title, description, needed_count, contact, status, created_at)
SELECT a.id, (SELECT id FROM sys_user WHERE username = 'zhangsan'),
       '竞赛小队找两名队友', '希望队友会一点算法，赛前每周一起刷两套题。', 3, 'QQ 123456', 'OPEN', NOW()
FROM activity a
WHERE a.title = '程序设计竞赛校内选拔赛'
  AND NOT EXISTS (SELECT 1 FROM team_recruit WHERE title = '竞赛小队找两名队友');

INSERT INTO team_recruit (activity_id, captain_id, title, description, needed_count, contact, status, created_at)
SELECT a.id, (SELECT id FROM sys_user WHERE username = 'lisi'),
       '篮球社纳新交流赛组队', '寻找喜欢打篮球的同学，一起组队参加交流赛，零基础也欢迎。', 5, '微信 lisi_basketball', 'OPEN', NOW()
FROM activity a
WHERE a.title = '篮球社纳新交流赛'
  AND NOT EXISTS (SELECT 1 FROM team_recruit WHERE title = '篮球社纳新交流赛组队');

-- 队长自动入队
INSERT INTO team_member (recruit_id, user_id, joined_at)
SELECT r.id, r.captain_id, NOW()
FROM team_recruit r
WHERE NOT EXISTS (SELECT 1 FROM team_member m WHERE m.recruit_id = r.id AND m.user_id = r.captain_id);

-- ------------------------------------------------------------
-- 5. 校验
-- ------------------------------------------------------------
SELECT '用户角色' AS 检查项, username, real_name, role FROM sys_user ORDER BY id;
SELECT '审批状态分布' AS 检查项, approval_status, COUNT(*) AS 数量 FROM activity GROUP BY approval_status;
SELECT '组队招募' AS 检查项, id, title, needed_count, status FROM team_recruit;
