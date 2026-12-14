-- ============================================================
-- 增量迁移 v14：活动新增主办学院与活动负责人
-- leaders 支持多人，用英文逗号分隔
-- ============================================================
ALTER TABLE activity ADD COLUMN college VARCHAR(100) DEFAULT NULL COMMENT '主办学院';
ALTER TABLE activity ADD COLUMN leaders VARCHAR(255) DEFAULT NULL COMMENT '活动负责人，多人用逗号分隔';
