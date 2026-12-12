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
          <router-link v-if="userStore.role === 'ADMIN'" to="/admin/activities" class="nav-item">活动管理</router-link>
          <router-link v-if="userStore.role === 'SCHOOL'" to="/approvals" class="nav-item">学校审批</router-link>
          <router-link v-if="['ADMIN', 'SCHOOL'].includes(userStore.role)" to="/stats" class="nav-item">数据看板</router-link>
        </nav>

        <div v-if="userStore.isLoggedIn" class="user-box">
          <el-tag size="small" :type="roleTagType">{{ userStore.user?.roleLabel || '未登录' }}</el-tag>
          <span class="user-name">{{ userStore.displayName }}</span>
          <el-button link type="danger" @click="logout">退出</el-button>
        </div>
        <div v-else class="user-box">
          <router-link to="/login"><el-button size="small">登录</el-button></router-link>
        </div>
      </div>
    </el-header>

    <el-main class="main">
      <router-view />
    </el-main>
  </el-container>
</template>

<script setup>
import { computed } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useUserStore } from './stores/user'

const router = useRouter()
const userStore = useUserStore()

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

.header {
  background: #123a5e;
  padding: 0;
}

.header-inner {
  max-width: 1120px;
  margin: 0 auto;
  height: 64px;
  display: flex;
  align-items: center;
  gap: 28px;
  padding: 0 20px;
}

.brand {
  display: flex;
  align-items: center;
  gap: 10px;
  color: #fff;
  text-decoration: none;
  flex: none;
}

.brand-mark {
  width: 30px;
  height: 30px;
  border-radius: 8px;
  background: #c63d22;
  display: grid;
  place-items: center;
  font-weight: 700;
}

.brand-text {
  font-weight: 600;
  letter-spacing: 0.5px;
}

.nav {
  display: flex;
  gap: 18px;
  flex: 1;
  min-width: 0;
}

.nav-item {
  color: rgba(255, 255, 255, 0.86);
  text-decoration: none;
  font-size: 14px;
  white-space: nowrap;
}

.nav-item.router-link-active,
.nav-item:hover {
  color: #fff;
}

.nav-item.disabled {
  color: rgba(255, 255, 255, 0.42);
  cursor: not-allowed;
}

.user-box {
  display: flex;
  align-items: center;
  gap: 10px;
  color: #fff;
}

.user-name {
  font-size: 14px;
}

.main {
  background: #f5f7fa;
  padding: 24px 20px 40px;
}
</style>
