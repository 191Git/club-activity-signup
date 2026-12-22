# 社团活动报名平台（JavaEE 企业级开发 · 期末考查项目）

面向在校学生、社团管理员、学校审批员与超级管理员的一站式活动平台：

- **学生**：浏览已发布活动、在线报名 / 取消报名、发布或加入组队招募、分享活动
- **社团管理员**：创建活动 → 提交学校审批 → 审批通过后发布上线，并负责修改、删除
- **学校审批员**：审批社团提交的活动（通过 / 驳回），不修改活动内容
- **超级管理员**：拥有活动管理与学校审批的全部权限，可查看数据看板、处理举报（演示账号 `superadmin`，姓名李鹏）

活动简介为纯文本（选填，可换行）；活动起止时间用一个控件选择：点开后先选开始、再选结束（自动带出时长）。

> 当前版本：**v1.1.0**（2026-12-14）——在 v1.0.0 基础上新增超级管理员、互动子系统（匿名讨论 / 私信 / 举报拉黑 / 撒花）、活动评价与安全图片上传。

## 一、技术栈

| 项目 | 版本 / 说明 |
| --- | --- |
| Spring Boot | 4.1.1（4.x 系列；试卷/手册中的 4.1.11 为笔误，中央仓库无此版本） |
| Java | 21 |
| 数据库 | MySQL 8.0.40 |
| 构建 | Maven 3.9.16（工程内带 `mvnw`） |
| 持久层 | Spring Data JPA + Hibernate 7 |
| 前端（目标） | Vue 3 + Vite + Element Plus + Pinia + Vue Router（P3 起接入，当前在建） |
| 前端（历史） | Thymeleaf 页面已归档到 `legacy/`，只作迁移轨迹保留，不参与构建 |

## 二、角色与权限矩阵

| 功能 | 普通用户 STUDENT | 社团管理员 ADMIN | 学校审批员 SCHOOL | 超级管理员 SUPER_ADMIN |
| --- | :---: | :---: | :---: | :---: |
| 浏览已发布活动 / 搜索 / 数据看板 | ✔ | ✔ | ✔ | ✔ |
| 报名、取消报名、我的报名 | ✔ | ✔ | ✔ | ✔ |
| 分享活动 | ✔ | ✔ | ✔ | ✔ |
| 发布组队招募、加入 / 退出队伍 | ✔ | ✔ | ✔ | ✔ |
| 新建活动（草稿） | ✘ | ✔ | ✘ | ✔ |
| 修改 / 删除活动 | ✘ | ✔ | ✘ | ✔ |
| 提交学校审批 / 撤回申请 | ✘ | ✔ | ✘ | ✔ |
| 发布上线（审批通过后） | ✘ | ✔ | ✘ | ✔ |
| 学校审批（通过 / 驳回） | ✘ | ✘ | ✔ | ✔ |
| 查看未发布活动详情（预览） | ✘ | ✔ | ✔ | ✔ |
| 查看 / 处理举报 | ✘ | ✔ | ✔ | ✔ |

规则集中在 `common/Permissions`（遗留 Thymeleaf 页面）与 `entity/UserRole` + `@PreAuthorize` + 前端路由 `meta.roles`（现行 REST + Vue），页面按钮与后端接口共用同一套判断；普通用户直接访问受限地址会收到「没有权限」提示并被重定向。

## 三、活动审批流程

```
管理员填写活动 → 保存为草稿（DRAFT）
      ↓ 提交学校审批
  待学校审批（PENDING）── 驳回 → 已驳回（REJECTED）→ 修改后重新提交
      ↓ 学校通过
  已通过待发布（APPROVED）
      ↓ 管理员点击发布
  已发布（PUBLISHED）→ 学生可见、可报名；管理员仍可修改 / 删除
```

- 待审批期间禁止修改或删除，避免审批内容与上线内容不一致（可先撤回）
- 审核通过但未发布的活动，学生端不可见、不可报名
- 只有「已发布 + 报名中/进行中 + 未满员」才允许报名

## 四、工程结构

```
club-activity-signup/
├── README.md                    项目门面（本文件）
├── RULES.md                     写给 AI 的项目家规（技术栈 / 分层 / 安全红线）
├── AGENTS.md                    AI 工具桥接：先读 RULES.md
├── CHANGELOG.md                 版本更新记录
├── .env.example                 环境变量模板（不含真实密码）
├── .gitignore                   构建产物 / 密钥 / 备份过滤
├── scripts/
│   └── start-local.ps1          读取 .env 后启动后端
├── backend/                     后端（Spring Boot 4.1.1 + Java 21 + Maven）
│   ├── pom.xml  mvnw  mvnw.cmd  .mvn/
│   └── src/
│       ├── main/java/com/example/clubactivitysignup/
│       │   ├── common/          Result、Permissions
│       │   ├── config/          WebConfig、LoginInterceptor、CurrentUserAdvice、GlobalExceptionHandler
│       │   ├── controller/      页面控制器与 JSON 接口（P2 起改造为 REST）
│       │   ├── dto/  entity/  repository/  service/
│       │   └── ClubSignupApplication.java
│       ├── main/resources/application.yml
│       └── test/java/...        ActivityTest（7 个单元测试）
├── frontend/                    前端（Vue 3 + Vite，P3 起落地）
│   └── README.md                占位说明
├── sql/
│   ├── schema.sql               全新安装：建库 + 7 张核心表 + 演示数据
│   ├── migrations/              v2 权限/审批/组队、v4 浏览/期待/讨论
│   └── backups/                 本地数据库备份（已被 .gitignore 忽略）
├── docs/                        设计文档（00-全景图、09-目录说明，其余随课程补充）
└── legacy/
    └── thymeleaf-pages/         历史单体前端（templates + static），不参与构建
```

## 五、数据库

连接参数（`application.yml` 中已配置，账号密码从环境变量读取）：

| 参数 | 值 |
| --- | --- |
| 地址 / 端口 | `127.0.0.1:3306` |
| 账号 / 密码 | 环境变量 `DB_USERNAME` / `DB_PASSWORD`（本地未设置时默认 `root` / `root`） |
| 数据库 | `club_signup` |
| 字符集 | `utf8mb4` |

> 出于安全规范，仓库中不再硬编码数据库密码。首次运行前请按 `.env.example` 的说明设置环境变量；
> 本地开发若不设置，会使用默认值 `root` / `root`，仅适用于本机演示环境。

**全新安装**（会重建表与测试数据）：

```powershell
& "C:\Program Files\MySQL\MySQL Server 8.0\bin\mysql.exe" -u<你的数据库账号> -p --default-character-set=utf8mb4 `
    -e "source sql/schema.sql"
```

**旧库升级**（保留已有数据）：

```powershell
& "C:\Program Files\MySQL\MySQL Server 8.0\bin\mysql.exe" -u<你的数据库账号> -p --default-character-set=utf8mb4 `
    -e "source sql/migrations/migration_v2_permission_approval_team.sql"
```

（`-p` 后不直接写密码，执行时交互输入，避免密码留在命令行历史中。）

初始数据：6 个用户、15 场活动（12 已发布 + 1 草稿 + 1 待审批 + 1 已通过）、19 条报名、2 支组队招募、
17 条期待记录、4 条讨论留言，以及各活动累计 724 次浏览。

互动相关结构：`activity.view_count`（浏览数）、`activity_wish`（期待，联合唯一防重复）、
`activity_comment`（讨论区，staff 标记官方/负责人回复）。旧库升级执行
`sql/migrations/migration_v4_interaction.sql`（可重复执行）。

## 六、启动与测试账号

### 1. 准备数据库（MySQL 8）

```powershell
& "C:\Program Files\MySQL\MySQL Server 8.0\bin\mysql.exe" -u<你的数据库账号> -p --default-character-set=utf8mb4 `
    -e "source sql/schema.sql"
```

### 2. 配置密钥（不要把密码写进代码）

```powershell
Copy-Item .env.example .env
# 编辑 .env，把 DB_PASSWORD 改成你本机的 MySQL 密码；.env 已被 .gitignore 忽略
```

### 3. 启动后端（8080）

```powershell
powershell -ExecutionPolicy Bypass -File scripts/start-local.ps1
# 或在 IDEA 中运行 ClubSignupApplication，并在 Run Configuration 里设置环境变量 DB_PASSWORD
```

启动后访问 <http://localhost:8080/>（当前仍为历史 Thymeleaf 页面；P2/P3 完成 REST + Vue 后改由
<http://localhost:5173/> 访问）。

### 4. 启动前端（5173，P3 完成后可用）

```powershell
cd frontend
npm.cmd install
npm.cmd run dev
```

### 5. 默认测试账号（仅开发环境）

| 账号 | 密码 | 角色 | 可做的操作 |
| --- | --- | --- | --- |
| zhangsan | Test@1234 | 普通用户 | 浏览、报名、组队、期待、讨论、分享 |
| lisi / wangwu / zhaoliu | Test@1234 | 普通用户 | 验证多人报名与组队 |
| admin | Test@1234 | 社团管理员 | 活动全生命周期 + 提交审批 + 发布 |
| school | Test@1234 | 学校审批员（王教务） | 审批中心：通过 / 驳回 |
| superadmin | admin@123 | 超级管理员（李鹏） | 全部权限，含审批 / 统计 |

> 学生、社团管理员与学校审批员演示密码为 `Test@1234`；超级管理员演示密码为 `admin@123`。与 `sql/schema.sql` / 迁移脚本中的初始数据一致；生产环境必须改为加密存储。

## 七、页面路由

| 路由 | 权限 | 说明 |
| --- | --- | --- |
| `GET /` | 公开 | 首页：已发布活动概览、统计卡、最新活动 |
| `GET /activities` | 公开 | 活动广场：关键词 / 分类 / 状态 + 分页（仅已发布） |
| `GET /activities/{id}` | 公开* | 详情：活动简介（纯文本）、报名名单、组队招募、分享（*未发布仅管理员/学校可预览） |
| `GET /activities/new` | 管理员 | 发布活动页：单列表单、红色必填标记、统一时间控件、活动简介（选填）、组队开关 |
| `POST /activities` | 管理员 | 保存草稿 |
| `GET /activities/{id}/edit` | 管理员 | 编辑（待审批时不可编辑） |
| `POST /activities/{id}` | 管理员 | 保存修改 |
| `POST /activities/{id}/delete` | 管理员 | 删除（连带报名与组队） |
| `POST /activities/{id}/submit` | 管理员 | 提交学校审批 |
| `POST /activities/{id}/withdraw` | 管理员 | 撤回审批 |
| `POST /activities/{id}/publish` | 管理员 | 发布上线（需已通过） |
| `GET /manage/activities` | 管理员 | 活动管理：全部状态 + 流转按钮 |
| `GET /approvals` | 学校 | 审批中心：待审批 + 已处理 |
| `POST /approvals/{id}/approve` | 学校 | 通过（可填意见） |
| `POST /approvals/{id}/reject` | 学校 | 驳回（必须填原因） |
| `GET /teams` | 公开 | 组队招募广场 |
| `GET /teams/new` | 登录 | 发布招募页 |
| `POST /teams` | 登录 | 发布招募（队长自动入队） |
| `GET /teams/{id}` | 公开 | 招募详情 + 成员名单 |
| `POST /teams/{id}/join` / `leave` | 登录 | 加入 / 退出队伍 |
| `POST /teams/{id}/close` / `delete` | 队长或管理员 | 关闭 / 删除招募 |
| `POST /activities/{id}/signup` | 登录 | 报名（校验已发布、状态、重复、名额） |
| `POST /registrations/{id}/cancel` | 本人或管理员 | 取消报名 |
| `GET /my-registrations` | 登录 | 我的报名 |
| `GET /search?keyword=` | 公开 | 顶部搜索框快速检索 |
| `GET /stats` | 管理人员 | 数据看板页面（ADMIN / SCHOOL） |
| `GET /login` `POST /login` `GET /register` `POST /register` `POST /logout` | 公开 | 登录注册 |
| `GET /api/ping` | 公开 | 健康检查 |
| `GET /api/activities` `GET /api/activities/{id}` `GET /api/users` `GET /api/search` | 公开 | JSON 接口（`/api/users` 用 `Result`，其余用 `ApiResponse`） |
| `GET /api/stats/overview` | 管理人员 | 统计总览（`ApiResponse`，脱敏 DTO） |

## 八、功能清单

**基础要求**

> 架构迁移中：后端业务逻辑（审批 / 报名 / 组队 / 讨论 / 看板）已完成并可运行；
> 前端正按考核要求从 Thymeleaf 迁移到 Vue 3 + Element Plus（P3 起）。


- 活动完整 CRUD（新增 / 查询 / 修改 / 删除），页面操作真实读写 MySQL
- 分层结构 controller / entity / repository / service，另有 common / dto / config
- 模板、静态资源、配置文件分类存放，Thymeleaf 渲染
- 删除活动时连带清理报名与组队记录

**拓展与优化**

- 角色权限体系（三种角色 + 服务端强制校验 + 页面按角色显示入口）
- 学校审批流程（草稿 → 待审批 → 通过 / 驳回 → 发布），含审批意见与时间戳
- 组队招募：发布招人消息、加入 / 退出、满员自动置「已满员」、队长关闭 / 删除
- 活动分享：复制链接（含降级方案）+ 系统分享 API + Open Graph 元信息
- 活动简介纯文本输入与展示（选填、保留换行）
- 发布页单列表单、必填项红色标识、选填项黑色标识、统一时间控件（先选开始再选结束，自动算时长）、组队招募开关
- 已发布活动可在「编辑页 / 详情页」直接复制分享链接（含系统分享 API）
- 首页信息架构：正在报名 / 即将开始 / 往期活动回顾三大板块，游客端「三步搞定」置顶、已登录端第一步高亮
- 浏览次数：进入详情页停留满 5 秒计一次（前端上报 + 后端原子自增，卡片右下角显示）
- 活动热度：按「报名 ×3 + 期待 ×2 + 浏览 ÷5」计算，卡片右上角火花图标按等级显示亮红 / 橙红 / 淡红
- 期待（想看）：登录用户可一键期待 / 取消，无需报名，为热度提供依据（i 人友好）
- 讨论区：学生可向平台管理员或活动负责人提问，官方与负责人回复使用不同气泡与身份标签
- 数据看板权限收紧：仅平台管理人员（社团管理员 / 学校审批员）可见，学生端隐藏入口且接口返回 403
- 区块悬停跃动效果（上浮 + 微缩放 + 阴影加深）
- 导航栏重构：登录态用户菜单（头像 + 姓名 + 角色徽章 + 下拉菜单），按角色显示「活动管理 / 学校审批」
- 条件查询、分页、报名名额与重复校验、数据看板、JSON 接口、统一异常处理与友好错误页、7 个单元测试

## 九、演示建议（按角色串一遍）

1. **普通用户** `zhangsan`：浏览活动 → 打开详情（活动简介 / 报名名单 / 组队）→ 报名 → 我的报名 → 取消报名；
   发布一条招人消息 → 换 `lisi` 登录加入 → 满员状态变化
2. **社团管理员** `admin`：活动管理 → 新建活动（单列表单 + 红色必填 + 统一时间控件 + 纯文本简介 + 组队开关）→ 保存草稿 → 提交审批
3. **学校审批员** `school`：审批中心 → 展开活动简介 → 通过（或驳回并写原因）
4. **管理员** `admin`：活动管理 → 发布上线 → 学生端立刻可见可报名
5. **越权验证**：用 `zhangsan` 访问 `/activities/new`、`/manage/activities`、`/approvals`，
   均提示「没有权限」并被重定向；直接 POST 新建活动也不会落库
6. **数据落库验证**：MySQL 中 `SELECT title, approval_status FROM activity;` 观察状态变化

## 十、界面配色规范

配色按「60 / 30 / 10」法则设计，以藏青学术蓝承载信任感、珊瑚红承担行动召唤，全部 token 定义在
`legacy/thymeleaf-pages/static/css/style.css` 的 `:root` 中，暗色模式通过 `prefers-color-scheme: dark` 自动映射。

| 层级 | Token | 浅色 | 用途 |
| --- | --- | --- | --- |
| 主色 60% | `--bg` / `--bg-deep` | `#F5F7FA` / `#123A5E` | 页面画布与 Hero、页脚等大区块 |
| 次级 30% | `--card` / `--surface-2` / `--ink` | `#FFFFFF` / `#EEF2F7` / `#10243A` | 卡片、导航、标题与正文 |
| 点缀 10% | `--accent` / `--brand` | `#C63D22` / `#1F5C8B` | CTA 按钮、关键数字；链接与交互元素 |
| 中性色 | `--bg` `--surface-2` `--line` `--muted` `--ink` | `#F5F7FA` `#EEF2F7` `#DCE3EC` `#55677C` `#10243A` | 背景 → 表面 → 边框 → 次要文字 → 主文字 |
| 语义色 | `--green` `--amber` `--red` `--info` | `#157A56` `#B45309` `#B42318` `#1D4ED8` | 成功 / 警告 / 错误 / 信息 |
| 热度 | `--heat-hot` `--heat-warm` `--heat-cool` | `#D92D20` `#D9480F` `#E46A55` | 火花图标的三档热度 |

暗色模式主要取值：`--bg #0E1726`、`--card #162234`、`--line #2A3A50`、`--ink #E9F0F8`、
`--muted #A3B3C6`、`--brand #7FB3DD`、`--accent #FF8A6B`（按钮文字 `--on-accent #1A1005`）。

对比度（WCAG 2.1，用脚本实测）：正文/画布 14.65:1、正文/卡片 15.72:1、次要文字/卡片 5.81:1、
白字/CTA 5.13:1、白字/深色区块 11.72:1；暗色下正文/画布 15.64:1、次要文字/表面 7.48:1、
按钮文字/点缀 8.12:1 —— **正文均 ≥ 4.5:1，满足 AA**。

配色情绪逻辑：用大面积低饱和藏青蓝营造“可信、克制、耐看”的校园官方感，仅以 10% 的珊瑚红出现在
CTA 与关键数字上，形成“安静底色 + 明确行动点”的节奏。

## 十一、文档索引

| 文档 | 内容 |
| --- | --- |
| `docs/00-全景图.md` | 角色、模块、核心数据、外部依赖、暂不做范围 |
| `docs/09-目录说明.md` | 每个目录的职责与维护规则 |
| `docs/10-答辩问答.md` | 四类答辩问题、真实 bug 排查、自证回答 |
| `docs/11-演示脚本.md` | 5 分钟演示路线与演示前自查 |
| `docs/12-实验报告.md` | 可打印的实验报告（含验收表与加分项盘点） |
| `docs/13-截图清单.md` | 6~8 张截图的位置、要点与说明文字 |
| `RULES.md` | 技术栈、后端分层、接口约定、安全红线 |
| `CHANGELOG.md` | 版本与里程碑记录 |

## 十二、Git 与远程仓库

- 远程仓库：<https://github.com/191Git/club-activity-signup>
- 提交规范：`类型(范围): 说明`，类型取 `feat / fix / docs / refactor / test / chore`
- 分支约定：`feature/名称`、`fix/名称`、`docs/名称`
- 版本标签：按课程里程碑打 `v0.1.0` ~ `v0.7.0`、`v1.0.0`，当前交付 `v1.1.0`（新增角色、互动、评价与上传）
- 历史单体前端已归档到 `legacy/thymeleaf-pages/`，仅用于展示迁移轨迹，不参与构建

## 十三、进阶加分项（计划）

| 方向 | 现状 / 计划 |
| --- | --- |
| RBAC 多角色与安全鉴权 | 已有四角色权限矩阵（含超级管理员），JWT + 前端路由守卫 + 越权测试已完成 |
| 多条件搜索与后端分页 | 后端已支持；计划补 Vue 分页器联动 |
| 数据可视化看板 | 已用 ECharts 实现（分类占比饼图 + 热门活动柱状图） |
| 特色业务创新 | 审批状态机 + 组队 + 期待热度 + 讨论区（已完成） |
| AI 工程档案 / 自动化测试 | 已有 7 个单测；计划补 RULES、prompt-log、接口文档、JaCoCo |

## 十四、REST 认证接口（P2 已完成）

后端已引入 Spring Security 7 + JWT，`/api/**` 走无状态认证，历史页面不受影响。

| 接口 | 方法 | 权限 | 说明 |
| --- | --- | --- | --- |
| `/api/health` | GET | 公开 | 健康检查 |
| `/api/auth/register` | POST | 公开 | 注册（BCrypt 存储，直接返回 token） |
| `/api/auth/login` | POST | 公开 | 登录（账号密码错误统一 401） |
| `/api/auth/me` | GET | 需登录 | 当前用户（脱敏） |

```powershell
# 登录拿 token
$body = '{"username":"zhangsan","password":"Test@1234"}'
$resp = Invoke-RestMethod -Method Post -Uri http://localhost:8080/api/auth/login -ContentType "application/json" -Body $body
$token = $resp.data.token

# 带 token 访问
Invoke-RestMethod -Uri http://localhost:8080/api/auth/me -Headers @{ Authorization = "Bearer $token" }
```

**安全说明**

- 密码只存 BCrypt 密文（`sql/migrations/v5_bcrypt_password.sql`），库里没有明文
- JWT 密钥来自环境变量 `JWT_SECRET`（至少 32 字节）；`application.yml` 中的 dev-only 值仅供本地/离线测试
- CORS 只放行 `http://localhost:5173`（Vite 开发端口）
- 未登录返回 `401` JSON、越权返回 `403` JSON，不再 302 跳转

## 十五、前端工程（P3 已完成）

Vue 3 + Vite 6 + Element Plus + Pinia + Vue Router + Axios，位于 `frontend/`。

```powershell
cd frontend
& "C:\Program Files\nodejs\npm.cmd" install --cache D:\deepseek\.tools\npm-cache
& "C:\Program Files\nodejs\npm.cmd" run dev      # http://localhost:5173
```

- 开发端口固定 5173，`/api` 由 Vite 代理到 8080（后端 CORS 只放行 5173）
- 已实现：登录 / 注册（Element Plus 校验）、JWT 注入、401 自动清理跳转、路由守卫（requiresAuth / roles）、按角色显示菜单、占位首页
- 已完成（P4/P5/P6）：活动广场与搜索分页、详情与报名 / 期待 / 讨论 / 组队、活动管理、学校审批、ECharts 看板

## 十六、REST 接口（P4 后端补齐）

| 方法 | 路径 | 权限 | 说明 |
| --- | --- | --- | --- |
| GET | `/api/activities?keyword&category&page&size` | 公开 | 已发布活动分页列表 |
| GET | `/api/activities/{id}` | 公开 | 活动详情（`applicantName`，不含密码） |
| GET | `/api/search?keyword&category&page&size` | 公开 | 搜索（与列表同构） |
| POST | `/api/activities/{id}/view` | 公开 | 浏览数 +1 |
| POST | `/api/registrations` | 登录 | 报名 |
| DELETE | `/api/registrations/{id}` | 登录 | 取消本人报名（他人 403/1003） |
| GET | `/api/registrations/mine` | 登录 | 我的报名 |
| GET | `/api/stats/overview` | 管理人员 | 数据看板总览（分类占比 / 热门活动 / 最近报名） |

错误码：未登录 401/1002，越权 403/1003，业务错误 400（message 说明原因）。
详见 `docs/05-接口清单.md`。

## 十七、前端页面进展（P4）

| 路由 | 页面 | 说明 |
| --- | --- | --- |
| `/activities` | 活动广场 | 关键词 + 分类筛选 + 分页（每页 6 条） |
| `/activities/:id` | 活动详情 | 简介、报名 / 取消报名、浏览数上报（停留 5 秒） |
| `/` | 首页 | 最新活动 6 条，按角色显示入口 |

演示报名：执行 `sql/migrations/v6_demo_open_activity.sql` 后，用「人工智能前沿技术讲座」等
3 场活动演示（时间已刷新到未来、状态为报名中）。账号 `zhangsan / Test@1234`。

## 十八、REST 接口（P5 后端补齐）

管理端与学校审批也从 Session + redirect 迁到 REST，复用原有 Service 状态机，不新增业务方法。
全套接口与错误码见 `docs/05-接口清单.md`；本轮只改后端与文档，**前端页面仍走原来的调用方式**。

**管理端**（前缀 `/api/admin/activities`，仅 ADMIN）

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| GET | `/api/admin/activities?keyword&status&page&size` | 全部状态分页列表 |
| POST | `/api/admin/activities` | 新建草稿 |
| PUT | `/api/admin/activities/{id}` | 修改（PENDING 不可改；status / allowTeam 不传沿用原值） |
| DELETE | `/api/admin/activities/{id}` | 删除（PENDING 不可删） |
| POST | `/api/admin/activities/{id}/submit` | 提交学校审批 |
| POST | `/api/admin/activities/{id}/withdraw` | 撤回审批 |
| POST | `/api/admin/activities/{id}/publish` | 发布上线（须已审批通过） |

**学校审批**（前缀 `/api/approvals`，仅 SCHOOL）

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| GET | `/api/approvals/pending` | 待审批列表 |
| GET | `/api/approvals/processed` | 已处理列表 |
| POST | `/api/approvals/{id}/approve` | 通过，remark 选填 |
| POST | `/api/approvals/{id}/reject` | 驳回，remark 必填（空 → 400） |

**安全与测试**

- `SecurityConfig` 启用 `@EnableMethodSecurity`，用 `@PreAuthorize("hasRole('ADMIN')")`
  / `hasRole('SCHOOL')` 做方法级 RBAC：学生 403/1003，未登录 401/1002。
- `ApiExceptionHandler` 显式映射 `AccessDeniedException` → 403/1003、
  `AuthenticationException` → 401/1002；请求体非法 JSON 与 Bean Validation 失败统一 400/400，
  避免被通用兜底变成 500。
- `P5ApiContractTest` 覆盖 admin 创建 → 提交 → school 通过 → admin 发布全流程，
  以及四类角色越权、驳回缺原因、时间区间非法等契约（事务回滚，不污染演示数据）。

## 十八、部署（Docker）

系统支持「一个 jar 托管整站」与 Docker 一键编排：

```bash
cp .env.example .env      # 填写 DB_PASSWORD、JWT_SECRET（至少 32 字节）
docker compose up -d --build
docker compose logs -f club
```

- 三阶段 Dockerfile：Node 构建前端 → Maven 打包后端（dist 进 static）→ JRE 运行
- `SPRING_PROFILES_ACTIVE=spa`：旧页面控制器收起，前端路由统一转发 index.html
- `SPRING_FLYWAY_ENABLED=true`：首次启动由 Flyway 执行 `db/migration` 建表与种子数据
- 备份：`scripts/backup.sh`（数据库 + 上传目录，保留 7 天）

完整步骤（Ubuntu 放行端口、安装 Docker、更新、备份恢复、常见报错）见 `docs/07-部署.md`。

> Docker 构建与编排未在本机实跑，需在有 Docker 的环境按 `docs/07-部署.md` 验证。
> 本机实际验证的是「单 jar + `--spring.profiles.active=spa` 托管前端」这条路径。
> Docker 实际运行验证待在有 Docker 的机器上执行；当前开发机仅验证了单 jar 托管路径。
