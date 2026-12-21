<template>
  <el-container class="layout">
    <el-aside class="aside" :class="{ 'aside-open': asideOpen }">
      <nav class="nav">
        <router-link
          to="/"
          class="nav-item"
          :class="{ 'nav-active': navActive('/') }"
          @click="asideOpen = false"
        >首页</router-link>
        <router-link
          to="/activities"
          class="nav-item"
          :class="{ 'nav-active': navActive('/activities') }"
          @click="asideOpen = false"
        >活动广场</router-link>
        <router-link
          to="/teams"
          class="nav-item"
          :class="{ 'nav-active': navActive('/teams') }"
          @click="asideOpen = false"
        >组队招募</router-link>

        <router-link
          v-for="item in extraItems"
          :key="item.to"
          :to="item.to"
          class="nav-item"
          :class="{ 'nav-active': navActive(item.to) }"
          @click="asideOpen = false"
        >
          <el-badge
            v-if="item.to === '/messages'"
            :value="unreadMessages"
            :hidden="unreadMessages === 0"
            :max="99"
            class="nav-badge"
          >
            <span class="nav-msg">📩 {{ item.label }}</span>
          </el-badge>
          <template v-else>{{ item.label }}</template>
        </router-link>
      </nav>
    </el-aside>

    <div v-if="asideOpen" class="aside-mask" @click="asideOpen = false"></div>

    <el-container class="content-col">
      <el-header class="header">
        <div class="header-inner">
          <el-button
            v-if="narrow"
            class="aside-toggle"
            text
            aria-label="展开导航"
            @click="asideOpen = !asideOpen"
          >☰</el-button>

          <router-link to="/" class="brand">
            <span class="brand-mark">社</span>
            <span class="brand-text">社团活动报名平台</span>
          </router-link>

          <form class="search" @submit.prevent="onSearch">
            <input v-model="keyword" type="text" placeholder="搜索活动 / 主办方" aria-label="搜索活动" />
            <button type="submit">搜索</button>
          </form>

          <div v-if="userStore.isLoggedIn" class="user-box">
            <el-tag size="small" :type="roleTagType">{{ userStore.user?.roleLabel || '' }}</el-tag>
            <span class="user-name">{{ userStore.displayName }}</span>
            <el-button link type="danger" @click="logout">退出</el-button>
          </div>
          <div v-else class="user-box">
            <router-link to="/login"><el-button size="small">登录</el-button></router-link>
            <router-link to="/register"><el-button size="small" class="register-btn">注册</el-button></router-link>
          </div>
        </div>
      </el-header>

      <el-main class="main">
        <router-view />
      </el-main>
    </el-container>
  </el-container>
</template>

<script setup>
import { computed, onMounted, onUnmounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useUserStore } from './stores/user'
import { fetchConversations } from './api/social'

const router = useRouter()
const route = useRoute()
const userStore = useUserStore()
const keyword = ref('')
const narrow = ref(false)
const asideOpen = ref(false)
const unreadMessages = ref(0)
const canManage = computed(() => ['ADMIN', 'SUPER_ADMIN'].includes(userStore.role))
const canApprove = computed(() => ['SCHOOL', 'SUPER_ADMIN'].includes(userStore.role))
const canViewStats = computed(() => ['ADMIN', 'SCHOOL', 'SUPER_ADMIN'].includes(userStore.role))
const canModerate = computed(() => ['ADMIN', 'SCHOOL', 'SUPER_ADMIN'].includes(userStore.role))

// 菜单按角色生成；未登录只显示公共入口
const extraItems = computed(() => {
  const items = []
  if (userStore.isLoggedIn) {
    items.push({ label: '我的私信', to: '/messages' })
  }
  if (canModerate.value) items.push({ label: '举报管理', to: '/reports' })
  if (canViewStats.value) items.push({ label: '数据看板', to: '/stats' })
  if (canManage.value) items.push({ label: '活动管理', to: '/admin/activities' })
  if (canApprove.value) items.push({ label: '学校审批', to: '/approvals' })
  return items
})

const roleTagType = computed(() => {
  switch (userStore.role) {
    case 'ADMIN':
      return 'warning'
    case 'SCHOOL':
      return 'success'
    case 'SUPER_ADMIN':
      return 'danger'
    default:
      return 'info'
  }
})

// 导航高亮：详情页等子路径仍高亮对应菜单（首页仅精确匹配）
function navActive(path) {
  if (path === '/') return route.path === '/'
  return route.path === path || route.path.startsWith(path + '/')
}

function onSearch() {
  const text = keyword.value.trim()
  router.push({ path: '/activities', query: text ? { keyword: text } : {} })
}

function syncNarrow() {
  narrow.value = window.innerWidth < 900
  if (!narrow.value) {
    asideOpen.value = false
  }
}

function logout() {
  userStore.clear()
  ElMessage.success('已退出登录')
  router.replace('/login')
}

async function refreshUnread() {
  if (!userStore.isLoggedIn) {
    unreadMessages.value = 0
    return
  }
  try {
    const res = await fetchConversations()
    unreadMessages.value = (res.data || []).reduce((sum, item) => sum + (item.unreadCount || 0), 0)
  } catch (e) {
    // 未读统计失败不影响导航
  }
}

watch(() => route.fullPath, () => {
  asideOpen.value = false
  refreshUnread()
})

onMounted(() => {
  syncNarrow()
  window.addEventListener('resize', syncNarrow)
  refreshUnread()
})

onUnmounted(() => {
  window.removeEventListener('resize', syncNarrow)
})
</script>

<style scoped>
.layout {
  min-height: 100vh;
  flex-direction: row;
  align-items: stretch;
}

/* ---------- 左侧竖向导航 ---------- */
.aside {
  width: 200px;
  flex: none;
  background: #ffffff;
  border-right: 1px solid rgba(0, 0, 0, 0.06);
  padding: 18px 10px;
  box-sizing: border-box;
  overflow-y: auto;
}

.nav {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.nav-item {
  position: relative;
  display: flex;
  align-items: center;
  padding: 11px 12px 11px 20px;
  border-radius: 10px;
  color: #44546a;
  text-decoration: none;
  font-size: 14px;
  white-space: nowrap;
  cursor: pointer;
  transition: background 0.16s ease, color 0.16s ease;
}

.nav-item:hover {
  background: #f2f6fb;
  color: #123a5e;
}

.nav-active {
  background: rgba(224, 74, 31, 0.08);
  color: #123a5e;
  font-weight: 600;
}

/* 左侧短竖条指示器 */
.nav-active::after {
  content: "";
  position: absolute;
  left: 6px;
  top: 50%;
  transform: translateY(-50%);
  width: 3px;
  height: 18px;
  border-radius: 999px;
  background: var(--club-accent);
}

.nav-msg {
  display: inline-flex;
  align-items: center;
  gap: 2px;
}

.nav-badge {
  display: inline-flex;
  align-items: center;
}

.nav-badge :deep(.el-badge__content) {
  transform: translate(10px, -8px);
}

.aside-mask {
  display: none;
}

/* ---------- 右侧内容区 ---------- */
.content-col {
  flex: 1;
  min-width: 0;
  flex-direction: column;
}

.header {
  position: sticky;
  top: 0;
  z-index: 1000;
  background: var(--glass-bg);
  -webkit-backdrop-filter: saturate(180%) blur(18px);
  backdrop-filter: saturate(180%) blur(18px);
  padding: 0;
  border-bottom: 1px solid rgba(0, 0, 0, 0.06);
}

.header-inner {
  height: 64px;
  display: flex;
  align-items: center;
  gap: 18px;
  padding: 0 24px;
}

.aside-toggle {
  font-size: 18px;
  padding: 4px 8px;
  flex: none;
}

.brand {
  display: flex;
  align-items: center;
  gap: 10px;
  text-decoration: none;
  flex: none;
}

.brand-mark {
  width: 32px;
  height: 32px;
  border-radius: 9px;
  background: #123a5e;
  color: #fff;
  display: grid;
  place-items: center;
  font-weight: 700;
}

.brand-text {
  font-weight: 700;
  letter-spacing: 0.5px;
  color: #123a5e;
  white-space: nowrap;
}

.search {
  display: flex;
  align-items: center;
  flex: none;
  width: 220px;
  height: 34px;
  margin-left: auto;
  border: 1px solid #dfe6ef;
  border-radius: 8px;
  overflow: hidden;
  background: #f8fafc;
}

.search input {
  flex: 1;
  min-width: 0;
  border: 0;
  outline: 0;
  background: transparent;
  padding: 0 10px;
  font-size: 13px;
  color: #10243a;
}

.search button {
  height: 100%;
  border: 0;
  padding: 0 12px;
  background: #123a5e;
  color: #fff;
  font-size: 13px;
  cursor: pointer;
  flex: none;
}

.user-box {
  display: flex;
  align-items: center;
  gap: 8px;
  flex: none;
}

.user-name {
  font-size: 14px;
  color: #10243a;
  white-space: nowrap;
}

.register-btn {
  background: #e04a1f;
  border-color: #e04a1f;
  color: #fff;
}

.register-btn:hover {
  background: #c43f18;
  border-color: #c43f18;
  color: #fff;
}

.main {
  background: #f5f7fa;
  padding: 0 0 40px;
}

@media (max-width: 1080px) {
  .header-inner {
    gap: 12px;
    padding: 0 16px;
  }

  .search {
    width: 180px;
  }

  .user-name {
    display: none;
  }
}

/* 窄屏：侧边栏折叠为抽屉，顶部显示汉堡按钮 */
@media (max-width: 900px) {
  .aside {
    position: fixed;
    top: 0;
    left: 0;
    bottom: 0;
    z-index: 2100;
    transform: translateX(-100%);
    transition: transform 0.2s ease;
    box-shadow: 0 0 24px rgba(16, 36, 58, 0.16);
  }

  .aside.aside-open {
    transform: translateX(0);
  }

  .aside-mask {
    display: block;
    position: fixed;
    inset: 0;
    z-index: 2000;
    background: rgba(16, 36, 58, 0.35);
  }

  .search {
    display: none;
  }
}

@media (max-width: 640px) {
  .brand-text {
    display: none;
  }
}
</style>
