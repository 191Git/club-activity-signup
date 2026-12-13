<template>
  <el-container class="layout">
    <el-header class="header">
      <div class="header-inner">
        <router-link to="/" class="brand">
          <span class="brand-mark">社</span>
          <span class="brand-text">社团活动报名平台</span>
        </router-link>

        <nav class="nav">
          <router-link to="/" class="nav-item">首页</router-link>
          <router-link to="/activities" class="nav-item">活动广场</router-link>
          <router-link v-if="userStore.isLoggedIn && userStore.role !== 'STUDENT'" to="/activities" class="nav-item">组队招募</router-link>
          <router-link v-if="userStore.isLoggedIn" to="/messages" class="nav-item">我的私信</router-link>
          <router-link v-if="canModerate" to="/reports" class="nav-item">举报管理</router-link>
          <router-link v-if="canViewStats" to="/stats" class="nav-item">数据看板</router-link>
          <router-link v-if="canManage" to="/admin/activities" class="nav-item">活动管理</router-link>
          <router-link v-if="canApprove" to="/approvals" class="nav-item">学校审批</router-link>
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
import { computed, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useUserStore } from './stores/user'

const router = useRouter()
const userStore = useUserStore()
const keyword = ref('')
const canManage = computed(() => ['ADMIN', 'SUPER_ADMIN'].includes(userStore.role))
const canApprove = computed(() => ['SCHOOL', 'SUPER_ADMIN'].includes(userStore.role))
const canViewStats = computed(() => ['ADMIN', 'SCHOOL', 'SUPER_ADMIN'].includes(userStore.role))
const canModerate = computed(() => ['ADMIN', 'SCHOOL', 'SUPER_ADMIN'].includes(userStore.role))

const roleTagType = computed(() => {
  switch (userStore.role) {
    case 'ADMIN':
      return 'warning'
    case 'SCHOOL':
      return 'success'
    default:
      return 'info'
  }
})

function onSearch() {
  const text = keyword.value.trim()
  router.push({ path: '/activities', query: text ? { keyword: text } : {} })
}

function logout() {
  userStore.clear()
  ElMessage.success('已退出登录')
  router.replace('/login')
}
</script>

<style scoped>
.layout {
  min-height: 100vh;
}

/* 白底导航 + 浅灰底边框 */
.header {
  background: #ffffff;
  padding: 0;
  border-bottom: 1px solid #e6ebf2;
}

.header-inner {
  max-width: 1180px;
  margin: 0 auto;
  height: 64px;
  display: flex;
  align-items: center;
  gap: 26px;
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
  gap: 20px;
  flex: 1;
  min-width: 0;
  height: 64px;
}

.nav-item {
  position: relative;
  display: flex;
  align-items: center;
  color: #44546a;
  text-decoration: none;
  font-size: 14px;
  white-space: nowrap;
}

.nav-item:hover {
  color: #123a5e;
}

.nav-item.router-link-active {
  color: #123a5e;
  font-weight: 600;
}

.nav-item.router-link-active::after {
  content: "";
  position: absolute;
  left: 0;
  right: 0;
  bottom: 0;
  height: 3px;
  border-radius: 3px 3px 0 0;
  background: #e04a1f;
}

.search {
  display: flex;
  align-items: center;
  flex: none;
  height: 34px;
  border: 1px solid #dfe6ef;
  border-radius: 8px;
  overflow: hidden;
  background: #f8fafc;
}

.search input {
  width: 190px;
  border: 0;
  outline: 0;
  background: transparent;
  padding: 0 12px;
  font-size: 13px;
  color: #10243a;
}

.search button {
  height: 100%;
  border: 0;
  padding: 0 14px;
  background: #123a5e;
  color: #fff;
  font-size: 13px;
  cursor: pointer;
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
  .search {
    display: none;
  }
}
</style>
