<template>
  <div class="detail">
    <el-page-header class="back" @back="router.back()" content="活动详情" />

    <div v-loading="loading" class="detail-wrap">
      <template v-if="detail">
        <!-- 热度角标：在 hero 之外 -->
        <div class="heat-badge" :class="'heat-' + detail.heatLevel" :title="'热度：' + detail.heatLevel">
          🔥 {{ heatLabel }}
        </div>

        <div class="hero">
          <div class="hero-title-row">
            <h1 class="hero-title">{{ detail.title }}</h1>
            <el-tag size="small" class="status-tag" :type="statusType(detail.status)">{{ detail.statusLabel }}</el-tag>
          </div>
          <div class="hero-meta">
            <span>👁 {{ detail.viewCount }} 次浏览</span>
          </div>
        </div>

        <div class="content-grid">
          <div class="main-col">
            <el-card shadow="never" class="block">
              <h3 class="block-title">活动信息</h3>
              <div class="info-grid">
                <div><span class="label">活动地点</span><span>{{ detail.location }}</span></div>
                <div><span class="label">开始时间</span><span>{{ formatTime(detail.startTime) }}</span></div>
                <div><span class="label">结束时间</span><span>{{ formatTime(detail.endTime) }}</span></div>
                <div><span class="label">主办社团</span><span>{{ detail.organizer }}</span></div>
                <div><span class="label">报名名额</span><span>{{ detail.registeredCount }} / {{ detail.capacity }} 人</span></div>
                <div><span class="label">提交人</span><span>{{ detail.applicantName || '-' }}</span></div>
                <div v-if="!canSignup"><span class="label">审批状态</span><span>{{ detail.approvalStatusLabel }}</span></div>
              </div>
            </el-card>

            <el-card shadow="never" class="block">
              <h3 class="block-title">活动简介</h3>
              <p v-if="detail.description" class="description">{{ detail.description }}</p>
              <p v-else class="text-muted">主办方暂未填写活动简介。</p>
            </el-card>

            <el-card shadow="never" class="block">
              <h3 class="block-title">本活动的组队招募</h3>
              <div v-if="teamsLoading" class="text-muted">加载中…</div>
              <div v-else-if="teams.length === 0" class="text-muted">暂无组队</div>
              <div v-else class="team-list">
                <div v-for="team in teams" :key="team.id" class="team-item">
                  <div class="team-top">
                    <span class="team-title">{{ team.title }}</span>
                    <el-tag size="small" effect="plain">{{ team.statusLabel }}</el-tag>
                  </div>
                  <p class="team-desc">{{ team.description || '队长暂未填写招募说明。' }}</p>
                  <div class="team-meta">
                    <span>已加入 {{ team.memberCount }} / {{ team.neededCount }} 人</span>
                    <span>还差 {{ team.remaining }} 人</span>
                  </div>
                </div>
              </div>
            </el-card>
          </div>

          <div class="side-col">
            <el-card shadow="never" class="block">
              <h3 class="block-title">报名情况</h3>
              <div class="seats-big">
                <span class="seats-num">{{ detail.remainingSeats }}</span>
                <span class="text-muted">/ {{ detail.capacity }} 个名额</span>
              </div>
              <el-progress
                :percentage="percent"
                :status="detail.remainingSeats <= 0 ? 'exception' : undefined"
                :stroke-width="8"
              />
              <p class="text-muted small">已报名 {{ detail.registeredCount }} 人</p>

              <template v-if="myRegistration">
                <el-alert
                  type="success"
                  :closable="false"
                  show-icon
                  :title="'你已报名（' + (myRegistration.remark || '无备注') + '）'"
                  class="alert"
                />
                <el-button type="danger" plain class="full-btn" :loading="submitting" @click="onCancel">
                  取消报名
                </el-button>
              </template>

              <template v-else>
                <el-button
                  v-if="isClosed"
                  class="full-btn"
                  disabled
                >{{ detail.status === 'FINISHED' ? '活动已结束' : '活动已取消' }}</el-button>
                <el-button
                  v-else-if="detail.remainingSeats <= 0"
                  class="full-btn"
                  disabled
                >名额已满</el-button>
                <el-button
                  v-else-if="!userStore.isLoggedIn"
                  type="primary"
                  class="full-btn"
                  @click="goLogin"
                >登录后报名</el-button>
                <el-button
                  v-else
                  type="primary"
                  class="full-btn"
                  :loading="submitting"
                  @click="onSignup"
                >立即报名</el-button>
              </template>

              <p class="text-muted small tip">报名成功后可在「我的报名」查看；活动开始前可取消。</p>
            </el-card>
          </div>
        </div>
      </template>

      <el-empty v-else-if="!loading" description="活动不存在或未发布" />
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, onUnmounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { fetchActivity, fetchActivityTeams, reportView } from '../api/activity'
import { cancelRegistration, fetchMyRegistrations, signup } from '../api/registration'
import { useUserStore } from '../stores/user'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()

const activityId = Number(route.params.id)
const detail = ref(null)
const myRegistration = ref(null)
const teams = ref([])
const loading = ref(false)
const teamsLoading = ref(false)
const submitting = ref(false)
let viewTimer = null

const isClosed = computed(() => ['FINISHED', 'CANCELLED'].includes(detail.value?.status))
const canSignup = computed(() => {
  if (!detail.value || isClosed.value) return false
  return !['FINISHED', 'CANCELLED'].includes(detail.value.status)
})
const percent = computed(() => {
  if (!detail.value || !detail.value.capacity) return 0
  return Math.min(100, Math.round((detail.value.registeredCount * 100) / detail.value.capacity))
})
const heatLabel = computed(() => {
  switch (detail.value?.heatLevel) {
    case 'hot':
      return '人气爆棚'
    case 'warm':
      return '热度上升'
    default:
      return '刚刚起步'
  }
})

async function loadDetail() {
  loading.value = true
  try {
    const res = await fetchActivity(activityId)
    detail.value = res.data
  } catch (e) {
    detail.value = null
    ElMessage.error(e.message)
  } finally {
    loading.value = false
  }
}

async function loadMyRegistration() {
  if (!userStore.isLoggedIn) {
    myRegistration.value = null
    return
  }
  try {
    const res = await fetchMyRegistrations()
    myRegistration.value = (res.data || []).find((item) => item.activityId === activityId) || null
  } catch (e) {
    myRegistration.value = null
  }
}

async function loadTeams() {
  teamsLoading.value = true
  try {
    const res = await fetchActivityTeams(activityId)
    teams.value = res.data || []
  } catch (e) {
    teams.value = []
  } finally {
    teamsLoading.value = false
  }
}

async function onSignup() {
  submitting.value = true
  try {
    await signup({ activityId, remark: '' })
    ElMessage.success('报名成功')
    await loadDetail()
    await loadMyRegistration()
  } catch (e) {
    ElMessage.error(e.message)
  } finally {
    submitting.value = false
  }
}

async function onCancel() {
  if (!myRegistration.value) return
  submitting.value = true
  try {
    await cancelRegistration(myRegistration.value.id)
    ElMessage.success('已取消报名')
    myRegistration.value = null
    await loadDetail()
    await loadMyRegistration()
  } catch (e) {
    ElMessage.error(e.message)
  } finally {
    submitting.value = false
  }
}

function goLogin() {
  router.push({ path: '/login', query: { redirect: route.fullPath } })
}

function pad(n) {
  return String(n).padStart(2, '0')
}

function formatTime(value) {
  if (!value) return '-'
  const d = new Date(value)
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())} ${pad(d.getHours())}:${pad(d.getMinutes())}`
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

onMounted(async () => {
  await loadDetail()
  await loadMyRegistration()
  loadTeams()

  const viewKey = 'view_counted_' + activityId
  viewTimer = window.setTimeout(async () => {
    if (sessionStorage.getItem(viewKey)) return
    try {
      await reportView(activityId)
      sessionStorage.setItem(viewKey, '1')
      if (detail.value) detail.value.viewCount = (detail.value.viewCount || 0) + 1
    } catch (e) {
      // 浏览计数失败不影响页面
    }
  }, 5000)
})

onUnmounted(() => {
  if (viewTimer) clearTimeout(viewTimer)
})
</script>

<style scoped>
.back {
  margin-bottom: 14px;
}

.detail-wrap {
  position: relative;
}

/* hero 外的热度角标 */
.heat-badge {
  position: absolute;
  top: -6px;
  right: 0;
  z-index: 3;
  padding: 6px 14px;
  border-radius: 999px;
  background: #fff;
  border: 1px solid #e6ebf2;
  box-shadow: 0 8px 18px rgba(18, 58, 94, 0.12);
  font-size: 13px;
  color: #c2410c;
}

.heat-hot {
  color: #b42318;
  font-weight: 600;
}

.heat-warm {
  color: #c2410c;
}

.hero {
  background: linear-gradient(120deg, #123a5e, #1f5f8b);
  color: #fff;
  border-radius: 14px;
  padding: 26px 24px;
}

.hero-title-row {
  display: flex;
  align-items: center;
  gap: 12px;
  flex-wrap: wrap;
}

.hero-title {
  margin: 0;
  font-size: 26px;
  line-height: 1.35;
}

.status-tag {
  background: rgba(255, 255, 255, 0.16);
  border-color: rgba(255, 255, 255, 0.5);
  color: #fff;
}

.hero-meta {
  display: flex;
  gap: 18px;
  flex-wrap: wrap;
  margin-top: 10px;
  font-size: 13px;
  color: rgba(255, 255, 255, 0.86);
}

.content-grid {
  display: grid;
  grid-template-columns: minmax(0, 1.6fr) minmax(0, 1fr);
  gap: 16px;
  margin-top: 16px;
}

@media (max-width: 900px) {
  .content-grid {
    grid-template-columns: 1fr;
  }
}

.block {
  border-radius: 12px;
  margin-bottom: 16px;
}

.block-title {
  margin: 0 0 12px;
  color: #10243a;
  font-size: 16px;
}

.info-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 12px 18px;
  font-size: 13.5px;
}

.label {
  display: block;
  color: #55677c;
  font-size: 12px;
  margin-bottom: 2px;
}

.description {
  margin: 0;
  white-space: pre-wrap;
  line-height: 1.8;
  color: #10243a;
  font-size: 14px;
}

/* 组队区块 */
.team-list {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.team-item {
  border: 1px solid #e6ebf2;
  border-radius: 10px;
  padding: 12px 14px;
}

.team-top {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 8px;
}

.team-title {
  font-weight: 600;
  color: #10243a;
}

.team-desc {
  margin: 6px 0;
  font-size: 13px;
  color: #55677c;
  line-height: 1.5;
}

.team-meta {
  display: flex;
  gap: 16px;
  font-size: 12.5px;
  color: #2f5878;
}

.seats-big {
  display: flex;
  align-items: baseline;
  gap: 6px;
  margin-bottom: 8px;
}

.seats-num {
  font-size: 30px;
  font-weight: 700;
  color: #1f5c8b;
}

.small {
  font-size: 12.5px;
}

.alert {
  margin: 10px 0;
}

.full-btn {
  width: 100%;
  margin-top: 10px;
}

.tip {
  margin-top: 10px;
}
</style>
