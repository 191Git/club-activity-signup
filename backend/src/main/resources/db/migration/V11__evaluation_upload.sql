-- ============================================================
-- 增量迁移 v11：活动评价 + 活动附件
-- 说明：评价一个用户对一个活动只能有一条；附件只记录元数据
-- ============================================================

USE club_signup;

CREATE TABLE IF NOT EXISTS activity_evaluation (
    id           BIGINT        NOT NULL AUTO_INCREMENT COMMENT '主键',
    activity_id  BIGINT        NOT NULL COMMENT '活动ID',
    user_id      BIGINT        NOT NULL COMMENT '评价人ID',
    rating       TINYINT       NOT NULL COMMENT '评分（1~5）',
    content      VARCHAR(1000) NOT NULL COMMENT '评价内容',
    is_anonymous TINYINT(1)    NOT NULL DEFAULT 0 COMMENT '是否匿名：1匿名 0实名',
    is_deleted   TINYINT(1)    NOT NULL DEFAULT 0 COMMENT '是否逻辑删除：1已删除 0正常',
    created_at   DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at   DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_eval_activity_user (activity_id, user_id),
    KEY idx_eval_activity_created (activity_id, created_at)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '活动评价';

CREATE TABLE IF NOT EXISTS activity_attachment (
    id           BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    activity_id  BIGINT       NOT NULL COMMENT '活动ID',
    file_name    VARCHAR(255) NOT NULL COMMENT '原文件名',
    stored_name  VARCHAR(255) NOT NULL COMMENT '存储文件名（UUID）',
    file_size    BIGINT       NOT NULL COMMENT '文件大小（字节）',
    content_type VARCHAR(100) NOT NULL COMMENT '文件类型',
    uploader_id  BIGINT       NOT NULL COMMENT '上传人ID',
    uploaded_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '上传时间',
    PRIMARY KEY (id),
    KEY idx_attach_activity (activity_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '活动附件';

SELECT COUNT(*) AS v11_tables FROM information_schema.TABLES
WHERE TABLE_SCHEMA = DATABASE()
  AND TABLE_NAME IN ('activity_evaluation', 'activity_attachment');
