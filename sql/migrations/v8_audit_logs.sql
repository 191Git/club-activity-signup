-- ============================================================
-- 增量迁移 v8：审计日志表
-- 记录管理员/学校审批员的关键操作；不记录 token、密码与请求体
-- ============================================================

USE club_signup;

CREATE TABLE IF NOT EXISTS audit_logs (
    id          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    actor_id    BIGINT       NULL COMMENT '操作人ID',
    actor_name  VARCHAR(50)  NULL COMMENT '操作人姓名（冗余，便于审计留存）',
    action      VARCHAR(50)  NOT NULL COMMENT '动作，如 CREATE_ACTIVITY / APPROVE_ACTIVITY',
    target_type VARCHAR(30)  NOT NULL COMMENT '目标类型，如 ACTIVITY',
    target_id   BIGINT       NULL COMMENT '目标ID',
    detail      VARCHAR(500) NULL COMMENT '简述（不含敏感信息）',
    success     TINYINT(1)   NOT NULL DEFAULT 1 COMMENT '是否成功',
    created_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '时间',
    PRIMARY KEY (id),
    KEY idx_audit_action_target (action, target_id),
    KEY idx_audit_created (created_at)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '关键操作审计日志';

SELECT COUNT(*) AS audit_logs_exists FROM information_schema.TABLES
WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'audit_logs';
