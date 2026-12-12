# 更新记录

## v1.0.0 - 2026-12-12
- 交付材料齐备：答辩问答（docs/10）、演示脚本（docs/11）、实验报告（docs/12）、截图清单（docs/13）
- 工程档案补齐：prompt-log.md、CHANGELOG、README 文档索引
- 总结：45 个自动化测试全部通过，service 行覆盖率 401/426 = 94.1%

## v0.7.0 - 2026-12-12
- 第 8 课安全、测试与质量：登录锁定、安全响应头、请求体上限、MDC requestId、audit_logs
- service 覆盖率补齐至 94.1%（ServiceCoverageTest）
- feature/quality 分支以 --no-ff 合并，删除分支

## 部署准备（P8） - 2026-12-12
- 配置外置：端口 / DB_URL / 账号密码 / CORS / 上传目录 / Flyway 开关全部走环境变量
- SPA 单 jar 托管：`@Profile("!spa")` 收起旧页面控制器，`SpaForwardController` 转发前端路由
- Flyway 迁移：`backend/src/main/resources/db/migration/V1/V2/V4/V5/V6/V8`
- Docker 三阶段构建与 docker-compose、`scripts/backup.sh`、`docs/07-部署.md`
- 说明：Docker 配置就绪，本机无 Docker 环境未实跑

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
