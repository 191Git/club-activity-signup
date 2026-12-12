# frontend/：Vue 3 前端

前后端分离架构的前端工程：Vue 3 + Vite 6 + Element Plus + Pinia + Vue Router + Axios。

## 启动

```powershell
cd D:\deepseek\club-activity-signup\frontend
& "C:\Program Files\nodejs\npm.cmd" install --cache D:\deepseek\.tools\npm-cache
& "C:\Program Files\nodejs\npm.cmd" run dev     # http://localhost:5173
```

开发端口固定 **5173**（`strictPort`），`/api` 由 Vite 代理到后端 `http://localhost:8080`。

## 页面（P3 + P4）

| 路由 | 页面 | 说明 |
| --- | --- | --- |
| `/login` | Login.vue | 登录（Element Plus 校验） |
| `/register` | Register.vue | 注册（两次密码一致性校验） |
| `/` | Home.vue | 最新活动 6 条 + 角色信息（需登录） |
| `/activities` | ActivityList.vue | 活动广场：关键词 + 分类 + 分页 |
| `/activities/:id` | ActivityDetail.vue | 详情：简介、报名/取消、5 秒浏览上报 |

## 已实现

- JWT 注入、401/1002 自动清理并跳登录、路由守卫（requiresAuth / roles）
- 活动列表/搜索/分页与详情页对接真实 REST 接口（字段按后端 DTO）
- 报名、取消报名、我的报名状态联动
- 顶部菜单按角色显示入口（管理 / 审批为 P5 占位）

## 演示数据

`sql/migrations/v6_demo_open_activity.sql` 会把 3 场活动刷新到未来时间并保持「报名中」，
现场演示报名请使用这几场（如「人工智能前沿技术讲座」）。
