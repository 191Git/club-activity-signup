-- ============================================================
-- 社团活动报名平台 数据库脚本（v3：权限 + 学校审批 + 组队招募）
-- 环境：MySQL 8.0.40
-- 用法：一次性完成建库、建表与测试数据初始化（会先 DROP 旧表）
-- 说明：
--   1. 三种角色：STUDENT 普通用户 / ADMIN 社团管理员 / SCHOOL 学校审批员
--   2. 活动审批流：DRAFT 草稿 → PENDING 待学校审批 → APPROVED 已通过 → PUBLISHED 已发布
--      驳回进入 REJECTED，管理员修改后重新提交
--   3. 活动简介为纯文本（选填）；allow_team 控制该活动是否允许发布组队招募
-- ============================================================

CREATE DATABASE IF NOT EXISTS club_signup
    DEFAULT CHARACTER SET utf8mb4
    DEFAULT COLLATE utf8mb4_general_ci;

USE club_signup;

DROP TABLE IF EXISTS team_member;
DROP TABLE IF EXISTS team_recruit;
DROP TABLE IF EXISTS registration;
DROP TABLE IF EXISTS activity;
DROP TABLE IF EXISTS sys_user;

CREATE TABLE sys_user (
    id          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    username    VARCHAR(50)  NOT NULL COMMENT '登录账号',
    password    VARCHAR(100) NOT NULL COMMENT '登录密码',
    real_name   VARCHAR(50)  NOT NULL COMMENT '真实姓名',
    student_no  VARCHAR(30)  DEFAULT NULL COMMENT '学号 / 工号',
    phone       VARCHAR(20)  DEFAULT NULL COMMENT '联系电话',
    role        VARCHAR(20)  NOT NULL DEFAULT 'STUDENT' COMMENT '角色：STUDENT/ADMIN/SCHOOL',
    created_at  DATETIME     NOT NULL COMMENT '注册时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_user_username (username),
    UNIQUE KEY uk_user_student_no (student_no)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '用户表';

CREATE TABLE activity (
    id              BIGINT        NOT NULL AUTO_INCREMENT COMMENT '主键',
    title           VARCHAR(100)  NOT NULL COMMENT '活动名称',
    category        VARCHAR(30)   NOT NULL COMMENT '活动分类',
    organizer       VARCHAR(60)   NOT NULL COMMENT '主办社团/单位',
    location        VARCHAR(100)  NOT NULL COMMENT '活动地点',
    start_time      DATETIME      NOT NULL COMMENT '开始时间',
    end_time        DATETIME      NOT NULL COMMENT '结束时间',
    capacity        INT           NOT NULL COMMENT '人数上限',
    status          VARCHAR(20)   NOT NULL DEFAULT 'NOT_STARTED' COMMENT '运行状态：NOT_STARTED/ONGOING/FINISHED/CANCELLED',
    approval_status VARCHAR(20)   NOT NULL DEFAULT 'DRAFT' COMMENT '审批状态：DRAFT/PENDING/APPROVED/REJECTED/PUBLISHED',
    approval_remark VARCHAR(255)  DEFAULT NULL COMMENT '学校审批意见',
    submitted_at    DATETIME      DEFAULT NULL COMMENT '提交审批时间',
    approved_at     DATETIME      DEFAULT NULL COMMENT '学校审批时间',
    published_at    DATETIME      DEFAULT NULL COMMENT '发布上线时间',
    applicant_id    BIGINT        DEFAULT NULL COMMENT '提交人（社团管理员）',
    allow_team      TINYINT(1)    NOT NULL DEFAULT 1 COMMENT '是否开放组队招募',
    view_count      INT           NOT NULL DEFAULT 0 COMMENT '浏览次数（停留 5 秒计一次）',
    description     TEXT          NULL COMMENT '活动简介（纯文本，选填）',
    created_at      DATETIME      NOT NULL COMMENT '创建时间',
    updated_at      DATETIME      DEFAULT NULL COMMENT '最后修改时间',
    PRIMARY KEY (id),
    KEY idx_activity_category (category),
    KEY idx_activity_status (status),
    KEY idx_activity_approval (approval_status),
    KEY idx_activity_start_time (start_time),
    KEY idx_activity_applicant (applicant_id),
    CONSTRAINT fk_activity_applicant FOREIGN KEY (applicant_id) REFERENCES sys_user (id) ON DELETE SET NULL
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '活动表';

CREATE TABLE registration (
    id          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    activity_id BIGINT       NOT NULL COMMENT '活动ID',
    user_id     BIGINT       NOT NULL COMMENT '报名用户ID',
    remark      VARCHAR(255) DEFAULT NULL COMMENT '报名备注',
    created_at  DATETIME     NOT NULL COMMENT '报名时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_reg_activity_user (activity_id, user_id),
    KEY idx_reg_user (user_id),
    KEY idx_reg_activity (activity_id),
    CONSTRAINT fk_reg_activity FOREIGN KEY (activity_id) REFERENCES activity (id) ON DELETE CASCADE,
    CONSTRAINT fk_reg_user FOREIGN KEY (user_id) REFERENCES sys_user (id) ON DELETE CASCADE
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '报名记录表';

CREATE TABLE team_recruit (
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

CREATE TABLE activity_wish (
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

CREATE TABLE activity_comment (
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

CREATE TABLE team_member (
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

-- ============================================================
-- 测试数据
-- ============================================================

INSERT INTO sys_user (username, password, real_name, student_no, phone, role, created_at) VALUES
('admin',    '$2a$10$GNDpSotgev1uWiRMl9qG7epJEm6NULPkxuHtrkGQpHs7eFyjXs1pm', '李慧敏', 'T2023001', '13800001111', 'ADMIN',   NOW()),
('school',   '$2a$10$GNDpSotgev1uWiRMl9qG7epJEm6NULPkxuHtrkGQpHs7eFyjXs1pm', '王教务', 'T2023002', '13800009999', 'SCHOOL',  NOW()),
('zhangsan', '$2a$10$GNDpSotgev1uWiRMl9qG7epJEm6NULPkxuHtrkGQpHs7eFyjXs1pm', '张三',   '2023010101', '13900002222', 'STUDENT', NOW()),
('lisi',     '$2a$10$GNDpSotgev1uWiRMl9qG7epJEm6NULPkxuHtrkGQpHs7eFyjXs1pm', '李四',   '2023010102', '13900003333', 'STUDENT', NOW()),
('wangwu',   '$2a$10$GNDpSotgev1uWiRMl9qG7epJEm6NULPkxuHtrkGQpHs7eFyjXs1pm', '王五',   '2023010103', '13900004444', 'STUDENT', NOW()),
('zhaoliu',  '$2a$10$GNDpSotgev1uWiRMl9qG7epJEm6NULPkxuHtrkGQpHs7eFyjXs1pm', '赵六',   '2023010104', '13900005555', 'STUDENT', NOW());

INSERT INTO activity (title, category, organizer, location, start_time, end_time, capacity, status,
                      approval_status, submitted_at, approved_at, published_at, applicant_id, allow_team, description, created_at) VALUES
('程序设计竞赛校内选拔赛', 'CONTEST', '计算机学院学生会', '实验楼 A301',
 DATE_ADD(NOW(), INTERVAL 5 DAY), DATE_ADD(NOW(), INTERVAL 5 DAY) + INTERVAL 4 HOUR, 60, 'NOT_STARTED',
 'PUBLISHED', DATE_SUB(NOW(), INTERVAL 3 DAY), DATE_SUB(NOW(), INTERVAL 2 DAY), DATE_SUB(NOW(), INTERVAL 1 DAY), 1, 1,
 '面向全校在读学生的程序设计竞赛校内选拔，考察算法与数据结构综合能力。\n\n个人赛，比赛时长 4 小时，优胜者将代表学校参加省级比赛。\n\n请自带笔记本电脑并提前 15 分钟入场。', NOW()),

('校园歌手大赛初赛', 'ARTS', '大学生艺术团', '大学生活动中心剧场',
 DATE_ADD(NOW(), INTERVAL 8 DAY), DATE_ADD(NOW(), INTERVAL 8 DAY) + INTERVAL 3 HOUR, 120, 'NOT_STARTED',
 'PUBLISHED', DATE_SUB(NOW(), INTERVAL 3 DAY), DATE_SUB(NOW(), INTERVAL 2 DAY), DATE_SUB(NOW(), INTERVAL 1 DAY), 1, 1,
 '一年一度的校园歌手大赛初赛，选手自选曲目演唱，评委现场打分。\n\n每位选手演唱 1 首歌曲，前 20 名进入决赛，伴奏请提前一天提交。\n\n欢迎各学院同学到场观赛。', NOW()),

('周末公益支教志愿活动', 'VOLUNTEER', '青年志愿者协会', '城郊希望小学',
 DATE_ADD(NOW(), INTERVAL 3 DAY), DATE_ADD(NOW(), INTERVAL 3 DAY) + INTERVAL 6 HOUR, 30, 'NOT_STARTED',
 'PUBLISHED', DATE_SUB(NOW(), INTERVAL 3 DAY), DATE_SUB(NOW(), INTERVAL 2 DAY), DATE_SUB(NOW(), INTERVAL 1 DAY), 1, 1,
 '走进城郊希望小学开展课业辅导与兴趣课程。\n\n统一乘车前往，车费由协会承担；请提前十分钟在图书馆门前集合。\n\n服务时长计入第二课堂成绩单。', NOW()),

('人工智能前沿技术讲座', 'LECTURE', '计算机学院', '图书馆报告厅',
 DATE_ADD(NOW(), INTERVAL 1 DAY), DATE_ADD(NOW(), INTERVAL 1 DAY) + INTERVAL 2 HOUR, 200, 'NOT_STARTED',
 'PUBLISHED', DATE_SUB(NOW(), INTERVAL 3 DAY), DATE_SUB(NOW(), INTERVAL 2 DAY), DATE_SUB(NOW(), INTERVAL 1 DAY), 1, 0,
 '邀请业内专家分享大模型与智能体的最新进展，含现场问答环节。\n\n内容涵盖大模型的能力边界、智能体工程实践与现场答疑。\n\n欢迎各专业同学参加，无需提前准备。', NOW()),

('篮球社纳新交流赛', 'SPORTS', '篮球社', '南校区篮球场',
 DATE_ADD(NOW(), INTERVAL 2 DAY), DATE_ADD(NOW(), INTERVAL 2 DAY) + INTERVAL 3 HOUR, 40, 'NOT_STARTED',
 'PUBLISHED', DATE_SUB(NOW(), INTERVAL 3 DAY), DATE_SUB(NOW(), INTERVAL 2 DAY), DATE_SUB(NOW(), INTERVAL 1 DAY), 1, 1,
 '篮球社新学期纳新活动，现场分组对抗交流。\n\n零基础同学同样欢迎，男女不限，现场提供饮用水。\n\n建议穿运动鞋参加。', NOW()),

('开源社区贡献工作坊', 'LECTURE', '开源技术俱乐部', '实验楼 B205',
 DATE_SUB(NOW(), INTERVAL 2 DAY), DATE_SUB(NOW(), INTERVAL 2 DAY) + INTERVAL 3 HOUR, 50, 'FINISHED',
 'PUBLISHED', DATE_SUB(NOW(), INTERVAL 10 DAY), DATE_SUB(NOW(), INTERVAL 9 DAY), DATE_SUB(NOW(), INTERVAL 8 DAY), 1, 1,
 '带领大家完成第一次开源项目 Pull Request。\n\n内容包括如何找 Issue、本地跑通项目、提交 PR 与评审流程。\n\n活动已结束，感谢参与。', NOW()),

('校园马拉松迷你跑', 'SPORTS', '学生会体育部', '东校区田径场',
 DATE_ADD(NOW(), INTERVAL 12 DAY), DATE_ADD(NOW(), INTERVAL 12 DAY) + INTERVAL 5 HOUR, 150, 'NOT_STARTED',
 'PUBLISHED', DATE_SUB(NOW(), INTERVAL 3 DAY), DATE_SUB(NOW(), INTERVAL 2 DAY), DATE_SUB(NOW(), INTERVAL 1 DAY), 1, 1,
 '5 公里迷你跑，完赛发放纪念奖牌与补给包。\n\n请根据自身身体状况酌情报名，现场设有医疗点。\n\n赛前请充分热身。', NOW()),

('摄影协会采风活动', 'ARTS', '摄影协会', '老城历史街区',
 DATE_ADD(NOW(), INTERVAL 6 DAY), DATE_ADD(NOW(), INTERVAL 6 DAY) + INTERVAL 4 HOUR, 25, 'NOT_STARTED',
 'PUBLISHED', DATE_SUB(NOW(), INTERVAL 3 DAY), DATE_SUB(NOW(), INTERVAL 2 DAY), DATE_SUB(NOW(), INTERVAL 1 DAY), 1, 1,
 '集体前往老城历史街区采风，协会学长现场讲解构图与后期技巧。\n\n自带相机或手机均可，返程统一乘车。\n\n优秀作品将在协会公众号展出。', NOW()),

('数学建模竞赛经验分享会', 'CONTEST', '数学建模协会', '教学楼 C108',
 DATE_ADD(NOW(), INTERVAL 9 DAY), DATE_ADD(NOW(), INTERVAL 9 DAY) + INTERVAL 2 HOUR, 80, 'NOT_STARTED',
 'PUBLISHED', DATE_SUB(NOW(), INTERVAL 3 DAY), DATE_SUB(NOW(), INTERVAL 2 DAY), DATE_SUB(NOW(), INTERVAL 1 DAY), 1, 1,
 '往年国赛获奖队伍分享选题思路、论文写作与团队分工经验。\n\n适合首次参赛以及想了解建模流程的同学。\n\n现场可提问交流。', NOW()),

('图书馆图书整理志愿服务', 'VOLUNTEER', '青年志愿者协会', '图书馆三楼书库',
 DATE_ADD(NOW(), INTERVAL 4 DAY), DATE_ADD(NOW(), INTERVAL 4 DAY) + INTERVAL 3 HOUR, 20, 'ONGOING',
 'PUBLISHED', DATE_SUB(NOW(), INTERVAL 3 DAY), DATE_SUB(NOW(), INTERVAL 2 DAY), DATE_SUB(NOW(), INTERVAL 1 DAY), 1, 1,
 '协助图书馆老师完成图书上架与排架整理。\n\n工作内容以搬运与排序为主，志愿服务时长可计入第二课堂。\n\n请穿舒适鞋子。', NOW()),

('英语角周末交流活动', 'LECTURE', '英语协会', '外语楼咖啡吧',
 DATE_ADD(NOW(), INTERVAL 7 DAY), DATE_ADD(NOW(), INTERVAL 7 DAY) + INTERVAL 2 HOUR, 35, 'NOT_STARTED',
 'PUBLISHED', DATE_SUB(NOW(), INTERVAL 3 DAY), DATE_SUB(NOW(), INTERVAL 2 DAY), DATE_SUB(NOW(), INTERVAL 1 DAY), 1, 0,
 '每周一次的英语角活动，本期主题为人工智能与生活。\n\n不设口语门槛，自由交流，提供免费饮品。\n\n欢迎带上你的观点来聊。', NOW()),

('已取消：户外露营体验', 'OTHER', '户外运动俱乐部', '西山营地',
 DATE_ADD(NOW(), INTERVAL 15 DAY), DATE_ADD(NOW(), INTERVAL 15 DAY) + INTERVAL 20 HOUR, 45, 'CANCELLED',
 'PUBLISHED', DATE_SUB(NOW(), INTERVAL 5 DAY), DATE_SUB(NOW(), INTERVAL 4 DAY), DATE_SUB(NOW(), INTERVAL 3 DAY), 1, 1,
 '因营地修缮临时取消，已报名同学可联系主办方退费。\n\n期待下次活动与你相遇。', NOW());

INSERT INTO activity (title, category, organizer, location, start_time, end_time, capacity, status,
                      approval_status, submitted_at, approved_at, published_at, applicant_id, allow_team, description, created_at) VALUES
('AI 创新工作坊（待发布草稿）', 'LECTURE', '软件工程协会', '实验楼 D402',
 DATE_ADD(NOW(), INTERVAL 10 DAY), DATE_ADD(NOW(), INTERVAL 10 DAY) + INTERVAL 3 HOUR, 40, 'NOT_STARTED',
 'DRAFT', NULL, NULL, NULL, 1, 1,
 '围绕 AI 应用开发展开的工作坊，包含提示词工程与智能体搭建两个环节。\n\n参与要求：自带笔记本电脑，有 Java 或 Python 基础。\n\n现场提供实验环境。', NOW()),

('校园开放日志愿者招募', 'VOLUNTEER', '青年志愿者协会', '校史馆前广场',
 DATE_ADD(NOW(), INTERVAL 6 DAY), DATE_ADD(NOW(), INTERVAL 6 DAY) + INTERVAL 4 HOUR, 60, 'NOT_STARTED',
 'PENDING', NOW(), NULL, NULL, 1, 1,
 '校园开放日需要 60 名志愿者，负责引导、咨询与秩序维护。\n\n岗位分为签到引导、展位咨询与秩序维护，各 20 人。\n\n服务时长可计入第二课堂成绩单。', NOW()),

('毕业季草坪音乐会（已通过待发布）', 'ARTS', '大学生艺术团', '东区草坪',
 DATE_ADD(NOW(), INTERVAL 14 DAY), DATE_ADD(NOW(), INTERVAL 14 DAY) + INTERVAL 3 HOUR, 200, 'NOT_STARTED',
 'APPROVED', NOW(), NOW(), NULL, 1, 1,
 '毕业季草坪音乐会，乐队与个人节目轮番上演。\n\n演出时长约 3 小时，观众请自备坐垫。\n\n雨天顺延，请留意公众号通知。', NOW());

UPDATE activity SET approval_remark = '内容与场地均无冲突，同意举办。' WHERE title = '毕业季草坪音乐会（已通过待发布）';

INSERT INTO registration (activity_id, user_id, remark, created_at) VALUES
(1, 2, '希望参加选拔赛，有过两次竞赛经验', NOW()),
(1, 3, NULL, NOW()),
(1, 4, '对算法很感兴趣', NOW()),
(2, 3, '演唱曲目：夜空中最亮的星', NOW()),
(3, 4, '有支教经验', NOW()),
(3, 5, NULL, NOW()),
(4, 2, NULL, NOW()),
(4, 3, NULL, NOW()),
(4, 4, NULL, NOW()),
(4, 5, NULL, NOW()),
(5, 5, '想加入篮球社', NOW()),
(6, 2, NULL, NOW()),
(6, 5, NULL, NOW()),
(7, 3, NULL, NOW()),
(8, 4, '自带相机', NOW()),
(9, 2, NULL, NOW()),
(10, 3, NULL, NOW()),
(10, 4, NULL, NOW()),
(11, 5, NULL, NOW());

INSERT INTO team_recruit (activity_id, captain_id, title, description, needed_count, contact, status, created_at) VALUES
(1, 2, '竞赛小队找两名队友', '希望队友会一点算法，赛前每周一起刷两套题。', 3, 'QQ Test@1234', 'OPEN', NOW()),
(5, 3, '篮球社纳新交流赛组队', '寻找喜欢打篮球的同学，一起组队参加交流赛，零基础也欢迎。', 5, '微信 lisi_basketball', 'OPEN', NOW());

INSERT INTO team_member (recruit_id, user_id, joined_at) VALUES
(1, 2, NOW()),
(2, 3, NOW());

-- 浏览数、期待与讨论区演示数据（热度 = 报名 ×3 + 期待 ×2 + 浏览 ÷5）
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

INSERT INTO activity_wish (activity_id, user_id, created_at) VALUES
(1, 3, NOW()), (1, 4, NOW()), (1, 5, NOW()),
(2, 2, NOW()), (2, 4, NOW()),
(3, 2, NOW()), (3, 3, NOW()), (3, 5, NOW()),
(4, 3, NOW()), (4, 4, NOW()), (4, 5, NOW()),
(5, 2, NOW()), (5, 4, NOW()),
(7, 3, NOW()), (7, 5, NOW()),
(10, 2, NOW()), (10, 5, NOW());

INSERT INTO activity_comment (activity_id, user_id, content, staff, created_at) VALUES
(1, 3, '请问比赛可以带纸质资料吗？', 0, NOW()),
(1, 1, '可以带纸质资料，但不能连接网络，现场会统一收取手机。', 1, NOW()),
(4, 5, '讲座需要提前报名吗？现场还能进吗？', 0, NOW()),
(4, 1, '建议提前报名占座，现场有余位也欢迎参加。', 1, NOW());

-- ============================================================
-- 校验查询（可单独执行）
-- ============================================================
-- SELECT username, real_name, role FROM sys_user;
-- SELECT approval_status, COUNT(*) FROM activity GROUP BY approval_status;
-- SELECT id, title, allow_team FROM activity WHERE approval_status = 'PUBLISHED';
-- SELECT t.title, COUNT(m.id) FROM team_recruit t LEFT JOIN team_member m ON m.recruit_id = t.id GROUP BY t.id;
