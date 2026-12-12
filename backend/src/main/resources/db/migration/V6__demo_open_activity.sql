-- ============================================================
-- 增量迁移 v6：刷新演示活动时间，保证现场可报名
-- 说明：schema.sql 中活动时间是相对 NOW() 的，但历史库里的数据会随时间变旧；
--       本脚本把 3 场活动改到未来并保持“报名中”，可重复执行（每次把时间往后推）。
-- ============================================================

USE club_signup;

UPDATE activity
SET start_time = DATE_ADD(NOW(), INTERVAL 5 DAY),
    end_time   = DATE_ADD(NOW(), INTERVAL 5 DAY) + INTERVAL 4 HOUR,
    status     = 'NOT_STARTED'
WHERE title = '程序设计竞赛校内选拔赛';

UPDATE activity
SET start_time = DATE_ADD(NOW(), INTERVAL 1 DAY),
    end_time   = DATE_ADD(NOW(), INTERVAL 1 DAY) + INTERVAL 2 HOUR,
    status     = 'NOT_STARTED'
WHERE title = '人工智能前沿技术讲座';

UPDATE activity
SET start_time = DATE_ADD(NOW(), INTERVAL 8 DAY),
    end_time   = DATE_ADD(NOW(), INTERVAL 8 DAY) + INTERVAL 3 HOUR,
    status     = 'NOT_STARTED'
WHERE title = '校园歌手大赛初赛';

SELECT id, title, status, start_time, end_time
FROM activity
WHERE title IN ('程序设计竞赛校内选拔赛', '人工智能前沿技术讲座', '校园歌手大赛初赛')
ORDER BY start_time;
