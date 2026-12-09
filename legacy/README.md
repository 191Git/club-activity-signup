# legacy/：历史单体前端（不参与构建）

本目录保存迁移前的前端资产，仅用于展示架构迁移轨迹与答辩说明，**不参与 Maven / Vite 构建**。

- `thymeleaf-pages/templates/`：13 个 Thymeleaf 页面（首页、活动广场、详情、发布、管理、审批、组队、看板、登录注册、我的报名、错误页）
- `thymeleaf-pages/static/css/style.css`：当时全站样式（含 60/30/10 配色与暗色模式）

对应后端页面控制器仍在 `backend/` 中，P2 改造 REST 后一并移除；P3 起由 `frontend/` 的 Vue 3 页面接管。
