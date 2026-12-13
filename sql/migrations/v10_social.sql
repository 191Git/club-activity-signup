-- ============================================================
-- 增量迁移 v10：互动子系统（私信 / 拉黑 / 举报 / 撒花）
-- 全部使用 utf8mb4；不记录任何明文密码
-- ============================================================

USE club_signup;

CREATE TABLE IF NOT EXISTS private_message (
    id           BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    from_user_id BIGINT       NOT NULL COMMENT '发送人',
    to_user_id   BIGINT       NOT NULL COMMENT '接收人',
    activity_id  BIGINT       NULL COMMENT '关联活动',
    content      VARCHAR(500) NOT NULL COMMENT '内容',
    reply_to_id  BIGINT       NULL COMMENT '回复的消息ID',
    is_read      TINYINT(1)   NOT NULL DEFAULT 0 COMMENT '接收方是否已读',
    created_at   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    KEY idx_msg_pair (from_user_id, to_user_id, created_at),
    KEY idx_msg_to_read (to_user_id, is_read)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '私信';

CREATE TABLE IF NOT EXISTS user_block (
    id         BIGINT   NOT NULL AUTO_INCREMENT,
    blocker_id BIGINT   NOT NULL COMMENT '拉黑发起人',
    blocked_id BIGINT   NOT NULL COMMENT '被拉黑人',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_block_pair (blocker_id, blocked_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '拉黑关系';

CREATE TABLE IF NOT EXISTS report (
    id            BIGINT       NOT NULL AUTO_INCREMENT,
    reporter_id   BIGINT       NOT NULL COMMENT '举报人',
    target_type   VARCHAR(20)  NOT NULL COMMENT 'COMMENT / MESSAGE',
    target_id     BIGINT       NOT NULL COMMENT '被举报内容ID',
    reason        VARCHAR(200) NOT NULL COMMENT '举报原因',
    status        VARCHAR(20)  NOT NULL DEFAULT 'PENDING' COMMENT 'PENDING / PROCESSED',
    handler_id    BIGINT       NULL COMMENT '处理人',
    handle_remark VARCHAR(200) NULL COMMENT '处理备注',
    created_at    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    handled_at    DATETIME     NULL COMMENT '处理时间',
    PRIMARY KEY (id),
    KEY idx_report_status (status, created_at)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '举报';

CREATE TABLE IF NOT EXISTS activity_celebration (
    id          BIGINT      NOT NULL AUTO_INCREMENT,
    activity_id BIGINT      NOT NULL COMMENT '活动',
    user_id     BIGINT      NOT NULL COMMENT '点击人',
    type        VARCHAR(20) NOT NULL COMMENT 'WISH / CELEBRATE',
    created_at  DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    KEY idx_celebration_activity (activity_id, type)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '期待/撒花点击记录';

SELECT COUNT(*) AS social_tables FROM information_schema.TABLES
WHERE TABLE_SCHEMA = DATABASE()
  AND TABLE_NAME IN ('private_message', 'user_block', 'report', 'activity_celebration');
