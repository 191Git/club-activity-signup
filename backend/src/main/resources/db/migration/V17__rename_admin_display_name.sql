-- 将社团管理员账号（admin）的展示姓名改为「活动发布人」
UPDATE sys_user SET real_name = '活动发布人' WHERE username = 'admin';
