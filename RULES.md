# 社团活动报名平台 项目规则（AI 必读）

## 技术栈（不得擅自更换）
- 后端：Java 21 + Spring Boot 4.1.1（4.x 系列）+ Maven + Spring Data JPA
- 数据库：MySQL 8（utf8mb4），初始化脚本放 `sql/schema.sql`
- 前端：Vue 3 + Vite + Element Plus + Pinia + Vue Router + Axios
- 历史前端：Thymeleaf 页面在 `legacy/`，只读，不再维护

## 工作方式
1. 动手前先读 `docs/` 与 `README.md`，不确定就问，不要猜
2. 一次只做一件事，不顺手重构无关文件
3. 修改前先列出要改动的文件，等确认
4. 终端命令先解释作用；涉及覆盖 / 删除 / 强推必须先问
5. 完成后输出：改了哪些文件 / 怎么验证 / 有什么风险

## 后端分层（违反即视为错误）
- controller：只接收参数、校验、调用 service、返回统一响应，不写业务判断
- service：业务规则（状态机、权限、事务）都在这里
- repository：继承 JpaRepository，禁止拼接 SQL 字符串
- entity 与 dto 分离，禁止把实体直接暴露给前端

## 接口约定
- 统一返回 `{ code, message, data }`，成功 code 为 0
- 列表接口分页：page 从 1 开始，pageSize 默认 20、最大 50
- 写接口必须校验登录、角色权限与参数

## 安全红线
- 数据库密码、JWT 密钥不得写进代码或提交到 Git
- 不得明文返回密码字段
- 严禁拼接原生 SQL
- 提交前检查 `git diff --cached` 不含敏感信息

## 命名与提交
- Java 类大驼峰、方法与变量小驼峰；数据库表字段小写下划线；前端文件小写短横线
- 提交说明：`类型(范围): 说明`，如 `feat(activity): 新增活动审批状态机`
