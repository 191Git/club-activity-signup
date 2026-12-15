<template>
  <div class="home">
    <!-- Hero -->
    <section class="hero">
      <div class="hero-inner">
        <span class="hero-tag">校园社团 · 学校审批 · 一站式活动发布与报名</span>
        <h1 class="hero-title">发现感兴趣的社团活动<br />一键报名，还能组队找队友</h1>
      </div>
    </section>

    <!-- 真实统计卡（数据来自 /api/stats/public） -->
    <div class="page-inner stats-wrap">
      <div class="stats">
        <div
          v-for="(item, i) in statCards"
          :key="item.label"
          v-reveal="i * 60"
          class="stat-card"
          title="点击查看列表"
          @click="router.push(item.to)"
        >
          <div class="stat-value">{{ item.value }}</div>
          <div class="stat-label">{{ item.label }}</div>
        </div>
      </div>
    </div>

    <!-- 三步搞定 -->
    <section v-if="!userStore.isLoggedIn" class="page-inner steps">
      <div class="section-head">
        <div>
          <h2>三步搞定</h2>
          <p class="sub">注册 → 挑活动 → 报名 / 组队</p>
        </div>
        <el-button v-if="!userStore.isLoggedIn" class="cta" size="large" @click="router.push('/register')">
          免费注册
        </el-button>
      </div>

      <div class="step-grid">
        <div v-reveal class="step-card">
          <span class="step-no">第一步</span>
          <h3>注册并登录</h3>
          <p>使用学号注册，注册成功后自动登录；账号角色由平台分配。</p>
        </div>
        <div v-reveal class="step-card">
          <span class="step-no">第二步</span>
          <h3>浏览筛选活动</h3>
          <p>按关键词、分类、状态检索，查看剩余名额与活动详情。</p>
        </div>
        <div v-reveal class="step-card">
          <span class="step-no">第三步</span>
          <h3>报名或组队</h3>
          <p>在线报名、取消报名；多人活动还能发布招人消息，让同学加入你的队伍。</p>
        </div>
      </div>
    </section>

    <!-- 已登录：角色快捷入口（三步引导仅游客可见） -->
    <section v-else class="page-inner quick">
      <div class="section-head">
        <div>
          <h2>快捷入口</h2>
          <p class="sub">{{ userStore.user?.roleLabel || '' }}可用的功能入口</p>
        </div>
      </div>
      <div class="quick-grid">
        <button v-reveal class="quick-card" @click="router.push('/activities')">
          <span class="quick-icon">🎪</span>
          <span class="quick-title">活动广场</span>
          <span class="quick-desc">浏览活动与组队信息</span>
        </button>
        <button v-if="canManage" v-reveal class="quick-card" @click="router.push('/admin/activities')">
          <span class="quick-icon">🗂</span>
          <span class="quick-title">活动管理</span>
          <span class="quick-desc">新建、提交审批与发布</span>
        </button>
        <button v-if="canApprove" v-reveal class="quick-card" @click="router.push('/approvals')">
          <span class="quick-icon">✅</span>
          <span class="quick-title">学校审批</span>
          <span class="quick-desc">通过或驳回活动申请</span>
        </button>
        <button v-if="canViewStats" v-reveal class="quick-card" @click="router.push('/stats')">
          <span class="quick-icon">📊</span>
          <span class="quick-title">数据看板</span>
          <span class="quick-desc">报名与活动统计</span>
        </button>
      </div>
    </section>

    <!-- 最新活动 -->
    <section class="page-inner latest">
      <div class="section-head">
        <h2>最新活动</h2>
        <el-button link type="primary" @click="router.push('/activities')">查看全部 →</el-button>
      </div>

      <div v-loading="loading" class="grid">
        <el-card
          v-for="(item, i) in latest"
          :key="item.id"
          v-reveal="i * 60"
          class="latest-card"
          :style="item.coverUrl ? { '--card-bg': 'url(' + item.coverUrl + ')' } : {}"
          shadow="hover"
          @click="router.push(`/activities/${item.id}`)"
        >
          <div class="latest-top">
            <el-tag size="small" effect="plain">{{ item.categoryLabel }}</el-tag>
            <div class="latest-tags">
              <span v-if="item.heatLevel === 'hot'" class="hot-badge">🔥 人气爆棚</span>
              <el-tag size="small" :type="statusType(item.status)">{{ item.statusLabel }}</el-tag>
            </div>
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
    </section>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { fetchActivities } from '../api/activity'
import { fetchPublicStats } from '../api/stats'
import { useUserStore } from '../stores/user'

const router = useRouter()
const userStore = useUserStore()

const latest = ref([])
const loading = ref(false)
const stats = ref({ activityCount: null, openActivityCount: null, registrationCount: null, teamCount: null })

const canManage = computed(() => ['ADMIN', 'SUPER_ADMIN'].includes(userStore.role))
const canApprove = computed(() => ['SCHOOL', 'SUPER_ADMIN'].includes(userStore.role))
const canViewStats = computed(() => ['ADMIN', 'SCHOOL', 'SUPER_ADMIN'].includes(userStore.role))

const statCards = computed(() => [
  { label: '已发布活动（场）', value: formatCount(stats.value.activityCount), to: '/activities' },
  { label: '正在接受报名的活动（场）', value: formatCount(stats.value.openActivityCount), to: '/activities?status=ONGOING' },
  { label: '累计报名（人次）', value: formatCount(stats.value.registrationCount), to: '/activities' },
  { label: '招募中的队伍（支）', value: formatCount(stats.value.teamCount), to: '/teams' }
])

function formatCount(value) {
  return value === null || value === undefined ? '-' : value
}

async function loadStats() {
  try {
    const res = await fetchPublicStats()
    stats.value = res.data
  } catch (e) {
    console.error('加载公开统计失败', e)
    stats.value = { activityCount: null, openActivityCount: null, registrationCount: null, teamCount: null }
  }
}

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

onMounted(() => {
  loadStats()
  loadLatest()
})
</script>

<style scoped>
/* ---------- Hero ---------- */
.hero {
  position: relative;
  overflow: hidden;
  background: linear-gradient(120deg, #123a5e 0%, #1f5f8b 100%);
  color: #fff;
  padding: 64px 20px 120px;
}

.hero::before,
.hero::after {
  content: "";
  position: absolute;
  border-radius: 50%;
  background: rgba(255, 255, 255, 0.08);
  pointer-events: none;
}

.hero::before {
  width: 360px;
  height: 360px;
  right: -90px;
  top: -120px;
}

.hero::after {
  width: 220px;
  height: 220px;
  right: 180px;
  bottom: -120px;
  background: rgba(255, 255, 255, 0.05);
}

.hero-inner {
  position: relative;
  z-index: 1;
  max-width: 1080px;
  margin: 0 auto;
}

.hero-tag {
  display: inline-block;
  padding: 6px 14px;
  border-radius: 999px;
  background: rgba(255, 255, 255, 0.14);
  font-size: 13px;
  letter-spacing: 0.3px;
}

.hero-title {
  margin: 20px 0 26px;
  font-size: 40px;
  line-height: 1.35;
  font-weight: 700;
}

/* ---------- 已登录快捷入口 ---------- */
.quick {
  margin-top: 44px;
}

.quick-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 16px;
}

.quick-card {
  display: flex;
  flex-direction: column;
  gap: 6px;
  text-align: left;
  background: #fff;
  border: 1px solid rgba(16, 36, 58, 0.08);
  border-radius: var(--radius-lg);
  padding: 20px;
  cursor: pointer;
  box-shadow: var(--shadow-soft);
  transition: transform 0.16s ease, box-shadow 0.16s ease;
}

.quick-card:hover {
  transform: translateY(-3px);
  box-shadow: 0 12px 26px rgba(18, 58, 94, 0.12);
}

.quick-icon {
  font-size: 22px;
}

.quick-title {
  font-size: 16px;
  font-weight: 600;
  color: #123a5e;
}

.quick-desc {
  font-size: 12.5px;
  color: #55677c;
}

@media (max-width: 1080px) {
  .quick-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}

/* ---------- 统计卡 ---------- */
.stats-wrap {
  margin-top: -64px;
  position: relative;
  z-index: 2;
}

.stats {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 18px;
  max-width: 760px;
  margin: 0 auto;
}

.stat-card {
  background: #fff;
  border-radius: var(--radius-lg);
  padding: 22px 24px;
  box-shadow: var(--shadow-soft);
  border: 1px solid rgba(16, 36, 58, 0.08);
  cursor: pointer;
  transition: transform 0.16s ease, box-shadow 0.16s ease;
}

.stat-card:hover {
  transform: translateY(-4px);
  box-shadow: 0 12px 32px rgba(16, 36, 58, 0.12);
}

.stat-value {
  font-size: 34px;
  font-weight: 700;
  color: #123a5e;
  line-height: 1.1;
}

.stat-label {
  margin-top: 8px;
  font-size: 13px;
  color: #55677c;
}

/* ---------- 三步搞定 ---------- */
.steps {
  margin-top: 44px;
}

.section-head {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 16px;
  margin-bottom: 16px;
}

.section-head h2 {
  margin: 0 0 4px;
  font-size: 24px;
  color: #10243a;
}

.sub {
  margin: 0;
  font-size: 13.5px;
  color: #55677c;
}

.cta {
  background: #e04a1f;
  border-color: #e04a1f;
  color: #fff;
  font-weight: 600;
}

.cta:hover {
  background: #c43f18;
  border-color: #c43f18;
  color: #fff;
}

.step-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 18px;
}

.step-card {
  background: #fff;
  border: 1px solid rgba(16, 36, 58, 0.08);
  border-radius: var(--radius-lg);
  padding: 22px 24px;
  box-shadow: var(--shadow-soft);
}

.step-no {
  display: inline-block;
  padding: 3px 12px;
  border-radius: 999px;
  background: #e9eff6;
  color: #2f5878;
  font-size: 12.5px;
}

.step-card h3 {
  margin: 14px 0 8px;
  font-size: 18px;
  color: #10243a;
}

.step-card p {
  margin: 0;
  font-size: 13.5px;
  line-height: 1.7;
  color: #55677c;
}

/* ---------- 最新活动 ---------- */
.latest {
  margin-top: 44px;
}

.grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 16px;
  min-height: 100px;
}

.latest-card {
  cursor: pointer;
  border-radius: var(--radius-lg);
  background-color: #fff;
  background-image: linear-gradient(rgba(255, 255, 255, 0.74), rgba(255, 255, 255, 0.84)), var(--card-bg, none);
  background-position: center;
  background-size: cover;
  background-repeat: no-repeat;
}

.latest-card :deep(.el-card__body) {
  padding: 16px;
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.latest-top {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.latest-tags {
  display: flex;
  align-items: center;
  gap: 6px;
}

.hot-badge {
  font-size: 12px;
  padding: 2px 8px;
  border-radius: 999px;
  background: #e04a1f;
  color: #fff;
  white-space: nowrap;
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
  border-top: 1px dashed #e6ebf2;
  padding-top: 8px;
  font-size: 12.5px;
  color: #55677c;
}

@media (max-width: 1080px) {
  .stats {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }

  .grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }

  .step-grid {
    grid-template-columns: 1fr;
  }

  .hero-title {
    font-size: 32px;
  }
}

@media (max-width: 720px) {
  .stats,
  .grid {
    grid-template-columns: 1fr;
  }

  .hero {
    padding: 44px 20px 100px;
  }

  .hero-title {
    font-size: 26px;
  }
}
</style>
