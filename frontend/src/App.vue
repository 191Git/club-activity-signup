<template>
  <el-container class="layout">
    <el-header class="header">
      <div class="header-inner">
        <router-link to="/" class="brand">
          <span class="brand-mark">社</span>
          <span class="brand-text">社团活动报名平台</span>
        </router-link>

        <nav class="nav">
          <router-link
            to="/"
            class="nav-item"
            exact-active-class="nav-active"
          >首页</router-link>
          <router-link
            to="/activities"
            class="nav-item"
            exact-active-class="nav-active"
          >活动广场</router-link>
          <router-link
            to="/teams"
            class="nav-item"
            exact-active-class="nav-active"
          >组队招募</router-link>

          <template v-if="!compact">
            <router-link
              v-for="item in extraItems"
              :key="item.to"
              :to="item.to"
              class="nav-item"
              exact-active-class="nav-active"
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
          </template>

          <el-dropdown v-else trigger="click" @command="go">
            <span class="nav-item more" :class="{ 'nav-active': isExtraActive }">更多</span>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item
                  v-for="item in extraItems"
                  :key="item.to"
                  :command="item.to"
                  :class="{ 'dropdown-active': isActive(item.to) }"
                >
                  <el-badge
                    v-if="item.to === '/messages'"
                    :value="unreadMessages"
                    :hidden="unreadMessages === 0"
                    :max="99"
                  >
                    <span>📩 {{ item.label }}</span>
                  </el-badge>
                  <template v-else>{{ item.label }}</template>
                </el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </nav>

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
const compact = ref(false)
const unreadMessages = ref(0)
const canManage = computed(() => ['ADMIN', 'SUPER_ADMIN'].includes(userStore.role))
const canApprove = computed(() => ['SCHOOL', 'SUPER_ADMIN'].includes(userStore.role))
const canViewStats = computed(() => ['ADMIN', 'SCHOOL', 'SUPER_ADMIN'].includes(userStore.role))
const canModerate = computed(() => ['ADMIN', 'SCHOOL', 'SUPER_ADMIN'].includes(userStore.role))

// 菜单较多时收进「更多」，避免挤压搜索框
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

const isExtraActive = computed(() => extraItems.value.some((item) => route.path === item.to))

function isActive(path) {
  return route.path === path
}

function go(path) {
  router.push(path)
}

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

function onSearch() {
  const text = keyword.value.trim()
  router.push({ path: '/activities', query: text ? { keyword: text } : {} })
}

function syncCompact() {
  compact.value = window.innerWidth < 1200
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
  refreshUnread()
})

onMounted(() => {
  syncCompact()
  window.addEventListener('resize', syncCompact)
  refreshUnread()
})

onUnmounted(() => {
  window.removeEventListener('resize', syncCompact)
})
</script>

<style scoped>
.layout {
  min-height: 100vh;
}

/* 白底导航 + 浅灰底边框 */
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
  max-width: 1240px;
  margin: 0 auto;
  height: 64px;
  display: flex;
  align-items: center;
  gap: 18px;
  padding: 0 20px;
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

.nav {
  display: flex;
  align-items: stretch;
  gap: 18px;
  flex: 1;
  min-width: 0;
  height: 64px;
  white-space: nowrap;
}

.nav-item {
  position: relative;
  display: inline-flex;
  align-items: center;
  color: #44546a;
  text-decoration: none;
  font-size: 14px;
  white-space: nowrap;
  flex: none;
  cursor: pointer;
}

.nav-item:hover {
  color: #123a5e;
}

.nav-active {
  color: #123a5e;
  font-weight: 600;
}

.nav-active::after {
  content: "";
  position: absolute;
  left: 50%;
  right: auto;
  bottom: 6px;
  width: 60%;
  transform: translateX(-50%);
  height: 3px;
  border-radius: 999px;
  background: var(--club-accent);
}

.nav-item.more {
  padding: 0 4px;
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
  transform: translate(8px, -8px);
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
  }

  .search {
    width: 180px;
  }

  .user-name {
    display: none;
  }
}

@media (max-width: 900px) {
  .search {
    display: none;
  }
}
</style>
