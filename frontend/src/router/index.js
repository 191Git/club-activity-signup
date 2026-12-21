import { createRouter, createWebHistory } from 'vue-router'

const routes = [
  {
    path: '/',
    name: 'home',
    component: () => import('../views/Home.vue')
  },
  {
    path: '/login',
    name: 'login',
    component: () => import('../views/Login.vue')
  },
  {
    path: '/activities',
    name: 'activities',
    component: () => import('../views/ActivityList.vue')
  },
  {
    path: '/activities/:id',
    name: 'activity-detail',
    component: () => import('../views/ActivityDetail.vue')
  },
  {
    path: '/teams',
    name: 'teams',
    component: () => import('../views/Teams.vue')
  },
  {
    path: '/admin/activities',
    name: 'admin-activities',
    component: () => import('../views/ActivityManage.vue'),
    meta: { requiresAuth: true, roles: ['ADMIN', 'SUPER_ADMIN'] }
  },
  {
    path: '/approvals',
    name: 'approvals',
    component: () => import('../views/ApprovalCenter.vue'),
    meta: { requiresAuth: true, roles: ['SCHOOL', 'SUPER_ADMIN'] }
  },
  {
    path: '/stats',
    name: 'stats',
    component: () => import('../views/StatsDashboard.vue'),
    meta: { requiresAuth: true, roles: ['ADMIN', 'SCHOOL', 'SUPER_ADMIN'] }
  },
  {
    path: '/reports',
    name: 'reports',
    component: () => import('../views/ReportCenter.vue'),
    meta: { requiresAuth: true, roles: ['ADMIN', 'SCHOOL', 'SUPER_ADMIN'] }
  },
  {
    path: '/messages',
    name: 'messages',
    component: () => import('../views/MessageCenter.vue'),
    meta: { requiresAuth: true }
  },
  {
    path: '/register',
    name: 'register',
    component: () => import('../views/Register.vue')
  },
  {
    path: '/:pathMatch(.*)*',
    redirect: '/'
  }
]

const router = createRouter({
  history: createWebHistory(),
  routes
})

router.beforeEach((to) => {
  const token = localStorage.getItem('club_token')
  let user = null
  try {
    user = JSON.parse(localStorage.getItem('club_user') || 'null')
  } catch (e) {
    user = null
  }

  // 已登录用户不再进入登录/注册页
  if ((to.path === '/login' || to.path === '/register') && token) {
    return { path: '/' }
  }

  // 管理端登录后不进首页，直接到活动广场；普通用户/游客不受影响
  if (to.path === '/' && user && ['ADMIN', 'SCHOOL', 'SUPER_ADMIN'].includes(user.role)) {
    return { path: '/activities' }
  }

  if (to.meta.requiresAuth && !token) {
    return { path: '/login', query: { redirect: to.fullPath } }
  }

  if (to.meta.roles && token) {
    const roles = to.meta.roles
    if (!user || !roles.includes(user.role)) {
      return { path: '/' }
    }
  }

  return true
})

export default router
