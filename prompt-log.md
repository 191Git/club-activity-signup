# AI 协作过程档案（prompt-log，精简版）

> 完整对话记录不在此展开，本文件只保留每个阶段「让 AI 做什么 / 产出是什么 / 我怎么验收」。
> 详细测试与覆盖率见 `docs/06-测试报告.md`，接口见 `docs/05-接口清单.md`。

| 阶段 | 提示词目标 | 主要产出 | 验收方式 |
| --- | --- | --- | --- |
| P0 止血 | 初始化 Git、对齐远程历史、移除明文数据库密码 | `.gitignore`、`.env.example`、`scripts/start-local.ps1`、首批提交 | `git status` 无敏感文件；远程可见分阶段提交 |
| P1 结构重构 | 拆成 backend / frontend / sql / docs / legacy | 目录结构、`legacy/README.md`、README 重写 | 构建通过；目录树与试卷要求一致 |
| P2 认证 | Spring Security + JWT + 注册/登录/me + 统一响应 | `AuthService`、`JwtService`、`ApiResponse`、`AuthApiTest` | curl 实测 401/200；测试全绿 |
| P3 前端骨架 | Vite + Vue 3 + Element Plus + Pinia + Router + Axios | 登录/注册/占位首页、`request.js` 拦截器、路由守卫 | `npm run build` + 浏览器实测 |
| P4 活动闭环 | 活动广场、搜索分页、详情、报名/取消 | 列表/详情页、`registration.js`、REST 报名接口 | curl 走 5173 代理；重复报名 400 |
| P5 管理审批 | 管理端 CRUD + 状态流转 + 学校审批页 | `AdminActivityApiController`、`ApprovalApiController`、两个 Vue 页面 | admin/school 全流程 curl；学生 403/1003 |
| P6 数据看板 | 统计接口 REST 化 + ECharts | `StatsApiController`、`StatsOverviewDto`、`StatsDashboard.vue` | 接口 code=0；图表渲染；学生不可见 |
| P7 质量加固 | 安全审查、登录锁定、安全头、请求体上限、MDC、审计、JaCoCo | 45 个测试、`docs/06-测试报告.md`、`audit_logs` | 45/45 通过；service 行覆盖 94.1% |
| P8 部署准备 | 配置外置、SPA 单 jar、Flyway、Docker 编排、备份脚本 | `Dockerfile`、`docker-compose.yml`、`db/migration`、`docs/07-部署.md` | 单 jar + spa profile 实测；Docker 未实跑 |
| 第 10 课 交付 | 答辩问答、演示脚本、实验报告、截图清单 | `docs/10~13`、`CHANGELOG`、`v1.0.0` | 文档事实核对；`git tag` 与远程一致 |

## 使用 AI 的三条原则（本项目实际执行）

1. **先给规格再让写代码**：接口字段、状态机、错误码先写清楚，AI 按规格实现，避免「猜字段」。
2. **不只看页面，回查数据库**：每个功能用真实请求验证，并 `SELECT` 核对落库结果。
3. **出错先复现再修**：保留失败输出（日志/响应体），修完补回归测试，避免同一问题复发。
