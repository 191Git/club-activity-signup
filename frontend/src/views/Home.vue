<template>
  <div class="page">
    <div class="card">
      <h2 class="title">你好，{{ userStore.displayName || '同学' }}</h2>
      <p class="text-muted">
        当前为 P3 前端骨架占位首页。业务页面（活动广场、报名、组队、管理、审批）将在 P4 / P5 接入。
      </p>

      <el-descriptions :column="2" border class="info">
        <el-descriptions-item label="账号">{{ userStore.user?.username || '-' }}</el-descriptions-item>
        <el-descriptions-item label="真实姓名">{{ userStore.user?.realName || '-' }}</el-descriptions-item>
        <el-descriptions-item label="学号">{{ userStore.user?.studentNo || '-' }}</el-descriptions-item>
        <el-descriptions-item label="角色">
          <el-tag size="small" :type="roleTagType">{{ userStore.user?.roleLabel || '-' }}</el-tag>
        </el-descriptions-item>
        <el-descriptions-item label="登录状态">
          <el-tag size="small" type="success">已登录（JWT）</el-tag>
        </el-descriptions-item>
        <el-descriptions-item label="Token">
          <span class="token">{{ tokenPreview }}</span>
        </el-descriptions-item>
      </el-descriptions>

      <el-alert
        class="tip"
        type="info"
        :closable="false"
        show-icon
        title="下一步（P4）：活动广场列表、搜索与分页、详情页、报名 / 取消报名、组队招募。"
      />

      <div class="actions">
        <el-button type="primary" @click="checkMe">调用 /api/auth/me 验证令牌</el-button>
        <el-button @click="checkHealth">调用 /api/health</el-button>
      </div>

      <pre v-if="lastResult" class="result">{{ lastResult }}</pre>
    </div>
  </div>
</template>

<script setup>
import { computed, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { fetchMe } from '../api/auth'
import request from '../api/request'
import { useUserStore } from '../stores/user'

const userStore = useUserStore()
const lastResult = ref('')

const tokenPreview = computed(() => {
  const t = userStore.token || ''
  return t ? `${t.slice(0, 18)}…${t.slice(-8)}` : '-'
})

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

async function checkMe() {
  try {
    const res = await fetchMe()
    userStore.setUser(res.data)
    lastResult.value = JSON.stringify(res, null, 2)
    ElMessage.success('令牌有效，已刷新用户信息')
  } catch (e) {
    ElMessage.error(e.message)
  }
}

async function checkHealth() {
  try {
    const res = await request.get('/health')
    lastResult.value = JSON.stringify(res, null, 2)
    ElMessage.success('后端健康检查通过')
  } catch (e) {
    ElMessage.error(e.message)
  }
}
</script>

<style scoped>
.title {
  margin: 0 0 8px;
  color: #10243a;
}

.info {
  margin-top: 18px;
}

.token {
  font-family: Consolas, monospace;
  font-size: 12px;
  color: #55677c;
}

.tip {
  margin-top: 18px;
}

.actions {
  margin-top: 18px;
  display: flex;
  gap: 10px;
}

.result {
  margin-top: 16px;
  background: #f5f7fa;
  border: 1px solid #dce3ec;
  border-radius: 8px;
  padding: 12px;
  font-size: 12px;
  max-height: 260px;
  overflow: auto;
}
</style>
