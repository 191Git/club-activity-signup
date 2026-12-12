# 更新记录

## v0.4.0 - 2026-12-12
- 新增 Vue 3 前端骨架：Vite 6 + Element Plus + Pinia + Vue Router + Axios
- 登录 / 注册页对接 REST 认证接口，JWT 持久化与 401 自动跳转
- 路由守卫（requiresAuth / roles）与按角色菜单、占位首页

## v0.3.0 - 2026-12-12
- 引入 Spring Security 7 + JWT（HS256），`/api/**` 无状态认证
- 新增注册 / 登录 / 当前用户 / 健康检查接口，统一 `ApiResponse` 与全局异常
- 密码迁移为 BCrypt（v5 迁移脚本），`Test@1234` 仅作开发环境初始密码
- 新增 CORS 配置（仅 5173）与 401/403 JSON 响应

## v0.1.0 - 2026-12-08
- 初始化单体版本：活动审批流、三角色权限、报名、组队、讨论区、数据看板
- 建立远程仓库与基础 README

## v0.1.1 - 2026-12-09
- 安全加固：移除数据库密码默认值，新增 .env.example 与本地启动脚本
- 目录重构：拆分 backend/、frontend/、sql/、docs/、legacy/
