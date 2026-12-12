# frontend/：Vue 3 前端

前后端分离架构的前端工程，技术栈：Vue 3 + Vite 6 + Element Plus + Pinia + Vue Router + Axios。

## 启动

```powershell
cd D:\deepseek\club-activity-signup\frontend

# 本机 npm 缓存目录在沙箱/权限受限时需显式指定
& "C:\Program Files\nodejs\npm.cmd" install --cache D:\deepseek\.tools\npm-cache

& "C:\Program Files\nodejs\npm.cmd" run dev     # http://localhost:5173
```

开发端口固定 **5173**（`strictPort`），`/api` 由 Vite 代理到后端 `http://localhost:8080`，
因此后端 CORS 只需要放行 5173。

## 目录

```
frontend/
├── index.html
├── package.json
├── vite.config.js          # 端口 5173 + /api 代理
└── src/
    ├── main.js             # createApp + Pinia + Router + Element Plus
    ├── App.vue             # 顶部导航（按角色显示）+ 退出登录
    ├── api/
    │   ├── request.js      # axios 实例：baseURL=/api、Bearer 注入、401/1002 拦截
    │   └── auth.js         # login / register / me
    ├── stores/user.js      # token / user / role（localStorage 持久化）
    ├── router/index.js     # 路由守卫（requiresAuth / roles）
    ├── styles/global.css
    └── views/
        ├── Login.vue       # 登录（Element Plus 校验）
        ├── Register.vue    # 注册（两次密码一致性校验）
        └── Home.vue        # P3 占位首页（显示当前用户与角色）
```

## 已完成（P3）

- 登录 / 注册表单校验与真实接口联调（`Test@1234` 可登录）
- JWT 注入与 401 自动清理、跳转登录
- 路由守卫：未登录跳 `/login`，已登录不能回到 `/login`、`/register`
- 按角色显示菜单入口（管理员 / 学校审批先占位）

## 待完成（P4 / P5）

活动广场（搜索、分页）、活动详情（报名 / 取消 / 期待 / 讨论 / 组队）、我的报名、
活动管理（发布 → 提交审批 → 发布上线）、学校审批中心、数据看板（ECharts）。
