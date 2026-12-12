<template>
  <div class="page">
    <div class="card welcome">
      <div>
        <h2 class="title">你好，{{ userStore.displayName || '同学' }}</h2>
        <p class="text-muted welcome-sub">
          欢迎来到社团活动报名平台。活动广场、在线报名、活动管理与学校审批均已上线。
        </p>
      </div>
      <div class="welcome-actions">
        <el-tag size="small" :type="roleTagType">{{ userStore.user?.roleLabel || '-' }}</el-tag>
        <el-button type="primary" @click="router.push('/activities')">进入活动广场</el-button>
        <el-button v-if="userStore.role === 'ADMIN'" @click="router.push('/admin/activities')">活动管理</el-button>
        <el-button v-if="userStore.role === 'SCHOOL'" @click="router.push('/approvals')">学校审批</el-button>
        <el-button v-if="['ADMIN', 'SCHOOL'].includes(userStore.role)" @click="router.push('/stats')">数据看板</el-button>
      </div>
    </div>

    <div class="section-head">
      <h3 class="section-title">最新活动</h3>
      <el-button link type="primary" @click="router.push('/activities')">查看全部 →</el-button>
    </div>

    <div v-loading="loading" class="grid">
      <el-card
        v-for="item in latest"
        :key="item.id"
        class="latest-card"
        shadow="hover"
        @click="router.push(`/activities/${item.id}`)"
      >
        <div class="latest-top">
          <el-tag size="small" effect="plain">{{ item.categoryLabel }}</el-tag>
          <el-tag size="small" :type="statusType(item.status)">{{ item.statusLabel }}</el-tag>
        </div>
        <h4 class="latest-title">{{ item.title }}</h4>
        <div class="latest-meta">
          <span>🕒 {{ formatRange(item.startTime, item.endTime) }}</span>
          <span>📍 {{ item.location }}</span>
        </div>
        <div class="latest-foot">
          <span>{{ item.remainingSeats > 0 ? '剩余 ' + item.remainingSeats + ' 个名额' : '名额已满' }}</span>
          <span>👁 {{ item.viewCount }}</span>
        </div>
      </el-card>
    </div>

    <el-empty v-if="!loading && latest.length === 0" description="暂时没有已发布的活动" />
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { fetchActivities } from '../api/activity'
import { useUserStore } from '../stores/user'

const router = useRouter()
const userStore = useUserStore()

const latest = ref([])
const loading = ref(false)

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

async function loadLatest() {
  loading.value = true
  try {
    const res = await fetchActivities({ page: 0, size: 50 })
    const now = Date.now()
    const open = res.data.content
      .filter((item) => ['NOT_STARTED', 'ONGOING'].includes(item.status) && new Date(item.startTime).getTime() > now)
      .sort((a, b) => new Date(a.startTime) - new Date(b.startTime))
    const rest = res.data.content.filter((item) => !open.includes(item))
    latest.value = [...open, ...rest].slice(0, 6)
  } finally {
    loading.value = false
  }
}

function pad(n) {
  return String(n).padStart(2, '0')
}

function formatRange(start, end) {
  if (!start) return '-'
  const s = new Date(start)
  const e = end ? new Date(end) : null
  const head = `${pad(s.getMonth() + 1)}-${pad(s.getDate())} ${pad(s.getHours())}:${pad(s.getMinutes())}`
  return e ? `${head} ~ ${pad(e.getHours())}:${pad(e.getMinutes())}` : head
}

function statusType(status) {
  switch (status) {
    case 'NOT_STARTED':
      return 'success'
    case 'ONGOING':
      return 'warning'
    case 'CANCELLED':
      return 'danger'
    default:
      return 'info'
  }
}

onMounted(loadLatest)
</script>

<style scoped>
.welcome {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 16px;
  flex-wrap: wrap;
}

.title {
  margin: 0 0 6px;
  color: #10243a;
}

.welcome-sub {
  margin: 0;
  font-size: 13.5px;
}

.welcome-actions {
  display: flex;
  align-items: center;
  gap: 10px;
}

.section-head {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin: 22px 0 12px;
}

.section-title {
  margin: 0;
  color: #10243a;
  font-size: 17px;
}

.grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 14px;
  min-height: 100px;
}

@media (max-width: 1080px) {
  .grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}

@media (max-width: 720px) {
  .grid {
    grid-template-columns: 1fr;
  }
}

.latest-card {
  cursor: pointer;
  border-radius: 12px;
}

.latest-card :deep(.el-card__body) {
  padding: 14px;
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.latest-top {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.latest-title {
  margin: 0;
  font-size: 15px;
  color: #10243a;
  line-height: 1.4;
}

.latest-meta {
  display: flex;
  flex-direction: column;
  gap: 3px;
  font-size: 12.5px;
  color: #55677c;
}

.latest-foot {
  display: flex;
  justify-content: space-between;
  border-top: 1px dashed #dce3ec;
  padding-top: 8px;
  font-size: 12.5px;
  color: #55677c;
}
</style>
