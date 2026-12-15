-- 第六批：活动背景图 / 部门盖章图片
ALTER TABLE activity
    ADD COLUMN cover_url VARCHAR(255) DEFAULT NULL COMMENT '活动背景图地址',
    ADD COLUMN stamp_url VARCHAR(255) DEFAULT NULL COMMENT '部门盖章图片地址';
